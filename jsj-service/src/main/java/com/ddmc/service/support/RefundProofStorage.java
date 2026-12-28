package com.ddmc.service.support;

import com.ddmc.common.exception.BusinessException;
import jakarta.annotation.PostConstruct;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

import javax.imageio.ImageIO;
import javax.imageio.ImageReader;
import javax.imageio.stream.ImageInputStream;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * 售后退款凭证存储（jsj-admin 与 jsj-mini 共用同一配置目录）
 *
 * <p>路径约定（统一解析逻辑）：</p>
 * <ul>
 *     <li>数据库保存相对路径：refund-proof/{userId}/{uuid}.{ext}</li>
 *     <li>磁盘实际位置：{baseDir}/{userId}/{uuid}.{ext}（baseDir 即 jsj.file.refund-proof-dir，两个后端共享同一目录）</li>
 *     <li>上传、路径校验、文件读取统一通过 resolveStoredPath 解析，避免重复拼接 refund-proof 目录</li>
 * </ul>
 *
 * <p>安全规则：</p>
 * <ul>
 *     <li>仅允许常见安全图片格式（jpg/jpeg/png/gif/bmp/webp），校验扩展名、真实图片内容（ImageIO 完整解码校验/WebP 结构校验）及单张最大 5MB</li>
 *     <li>按消费者身份隔离存储，禁止目录穿越、任意外链及其他用户文件</li>
 *     <li>凭证不作为公开静态资源，只能通过带权限校验的预览接口访问</li>
 * </ul>
 */
@Slf4j
@Component
public class RefundProofStorage {

    /** 相对路径前缀（数据库中保存的格式） */
    public static final String PATH_PREFIX = "refund-proof/";
    /** 允许的图片扩展名 */
    private static final Pattern EXT_PATTERN = Pattern.compile("^(jpg|jpeg|png|gif|bmp|webp)$");
    /** 合法相对路径格式：refund-proof/{userId}/{uuid}.{ext} */
    private static final Pattern RELATIVE_PATH_PATTERN =
            Pattern.compile("^refund-proof/(\\d+)/([A-Za-z0-9_-]{8,64}\\.(?:jpg|jpeg|png|gif|bmp|webp))$");
    /** 图片最大像素数（防止解压炸弹，25MP） */
    private static final long MAX_IMAGE_PIXELS = 25_000_000L;

    /** 售后凭证存储根目录（两个后端通过统一配置访问同一目录） */
    @Value("${jsj.file.refund-proof-dir:}")
    private String refundProofDir;

    private Path baseDir;

    @PostConstruct
    public void init() {
        if (!StringUtils.hasText(refundProofDir)) {
            refundProofDir = System.getProperty("user.dir") + "/uploadPath/refund-proof";
            log.warn("未配置 jsj.file.refund-proof-dir，售后凭证使用默认目录: {}", refundProofDir);
        }
        this.baseDir = Paths.get(refundProofDir).toAbsolutePath().normalize();
        try {
            Files.createDirectories(baseDir);
        } catch (IOException e) {
            log.error("创建售后凭证存储目录失败: {}", baseDir, e);
        }
        log.info("售后凭证存储目录: {}", baseDir);
    }

    /**
     * 保存消费者上传的售后凭证图片
     *
     * @return 数据库保存的相对路径 refund-proof/{userId}/{uuid}.{ext}
     */
    public String storeProof(Long userId, String originalFilename, byte[] content) {
        if (userId == null) {
            throw new BusinessException("未登录");
        }
        if (content == null || content.length == 0) {
            throw new BusinessException("请选择要上传的凭证图片");
        }
        if (content.length > RefundConstants.MAX_PROOF_IMAGE_BYTES) {
            throw new BusinessException("单张凭证图片大小不能超过5MB");
        }
        String ext = resolveExtension(originalFilename);
        if (!verifyImageContent(ext, content)) {
            throw new BusinessException("凭证图片内容校验失败，请上传有效的 jpg/jpeg/png/gif/bmp/webp 图片");
        }
        String fileName = UUID.randomUUID().toString().replace("-", "") + "." + ext;
        String relativePath = PATH_PREFIX + userId + "/" + fileName;
        Path target = resolveStoredPath(relativePath);
        try {
            Files.createDirectories(target.getParent());
            Files.write(target, content);
        } catch (IOException e) {
            log.error("保存售后凭证图片失败, userId={}", userId, e);
            throw new BusinessException("凭证图片保存失败，请重试");
        }
        return relativePath;
    }

    /**
     * 校验消费者提交的凭证相对路径（数量、格式、归属当前用户、文件存在）
     */
    public void validateConsumerProofPaths(Long userId, List<String> paths) {
        if (paths == null || paths.isEmpty()) {
            return;
        }
        if (paths.size() > RefundConstants.MAX_PROOF_IMAGE_COUNT) {
            throw new BusinessException("退款凭证图片最多上传" + RefundConstants.MAX_PROOF_IMAGE_COUNT + "张");
        }
        String userPrefix = PATH_PREFIX + userId + "/";
        for (String path : paths) {
            if (!StringUtils.hasText(path)) {
                throw new BusinessException("退款凭证图片路径不合法");
            }
            String trimmed = path.trim();
            if (!trimmed.equals(path) || !RELATIVE_PATH_PATTERN.matcher(trimmed).matches()) {
                throw new BusinessException("退款凭证图片路径不合法");
            }
            if (!trimmed.startsWith(userPrefix)) {
                throw new BusinessException("退款凭证图片不属于当前用户");
            }
            if (!Files.isRegularFile(resolveStoredPath(trimmed))) {
                throw new BusinessException("退款凭证图片不存在，请重新上传");
            }
        }
    }

    /**
     * 读取凭证图片内容
     *
     * @param relativePath 相对路径 refund-proof/{userId}/{uuid}.{ext}
     * @param ownerUserId  为空表示管理员预览（由调用方校验退款记录归属），非空时校验必须属于该消费者
     */
    public byte[] loadProof(String relativePath, Long ownerUserId) {
        if (!StringUtils.hasText(relativePath)) {
            throw new BusinessException("凭证图片路径不能为空");
        }
        String trimmed = relativePath.trim();
        if (!trimmed.equals(relativePath) || !RELATIVE_PATH_PATTERN.matcher(trimmed).matches()) {
            throw new BusinessException("凭证图片路径不合法");
        }
        if (ownerUserId != null) {
            String expectedPrefix = PATH_PREFIX + ownerUserId + "/";
            if (!trimmed.startsWith(expectedPrefix)) {
                throw new BusinessException("凭证图片不存在或无权查看");
            }
        }
        Path path = resolveStoredPath(trimmed);
        if (!Files.isRegularFile(path)) {
            throw new BusinessException("凭证图片不存在");
        }
        try {
            return Files.readAllBytes(path);
        } catch (IOException e) {
            log.error("读取售后凭证图片失败: {}", trimmed, e);
            throw new BusinessException("凭证图片读取失败");
        }
    }

    /**
     * 根据相对路径推断图片 Content-Type
     */
    public String contentType(String relativePath) {
        String ext = "";
        if (relativePath != null) {
            int idx = relativePath.lastIndexOf('.');
            if (idx >= 0) {
                ext = relativePath.substring(idx + 1).toLowerCase(Locale.ROOT);
            }
        }
        switch (ext) {
            case "jpg":
            case "jpeg":
                return "image/jpeg";
            case "png":
                return "image/png";
            case "gif":
                return "image/gif";
            case "bmp":
                return "image/bmp";
            case "webp":
                return "image/webp";
            default:
                return "application/octet-stream";
        }
    }

    /**
     * 统一路径解析：校验相对路径格式并映射为 baseDir 下的真实文件路径
     * （refund-proof/{userId}/{fileName} -> {baseDir}/{userId}/{fileName}，仅剥离一次 refund-proof 前缀）
     */
    private Path resolveStoredPath(String relativePath) {
        if (!StringUtils.hasText(relativePath)) {
            throw new BusinessException("凭证图片路径不合法");
        }
        Matcher matcher = RELATIVE_PATH_PATTERN.matcher(relativePath);
        if (!matcher.matches()) {
            throw new BusinessException("凭证图片路径不合法");
        }
        String userDirName = matcher.group(1);
        String fileName = matcher.group(2);
        Path resolved = baseDir.resolve(userDirName).resolve(fileName).normalize();
        // 目录穿越防护：解析后的真实路径必须位于 baseDir 之内
        if (!resolved.startsWith(baseDir) || resolved.equals(baseDir)) {
            throw new BusinessException("凭证图片路径不合法");
        }
        return resolved;
    }

    private String resolveExtension(String originalFilename) {
        if (!StringUtils.hasText(originalFilename)) {
            throw new BusinessException("凭证图片文件名不能为空");
        }
        String name = originalFilename.trim();
        int idx = name.lastIndexOf('.');
        if (idx < 0 || idx == name.length() - 1) {
            throw new BusinessException("仅支持 jpg/jpeg/png/gif/bmp/webp 图片");
        }
        String ext = name.substring(idx + 1).toLowerCase(Locale.ROOT);
        if (!EXT_PATTERN.matcher(ext).matches()) {
            throw new BusinessException("仅支持 jpg/jpeg/png/gif/bmp/webp 图片");
        }
        return ext;
    }

    /**
     * 图片内容有效性校验：魔数 + 真实内容解析（ImageIO 完整解码并限制像素数；WebP 校验 RIFF 结构与 VP8 块标识）
     */
    private boolean verifyImageContent(String ext, byte[] content) {
        if (!matchesImageMagic(ext, content)) {
            return false;
        }
        if ("webp".equals(ext)) {
            return verifyWebpStructure(content);
        }
        String expectedFormat = expectedImageIoFormat(ext);
        if (expectedFormat == null) {
            return false;
        }
        try (ImageInputStream imageInput = ImageIO.createImageInputStream(new ByteArrayInputStream(content))) {
            if (imageInput == null) {
                return false;
            }
            Iterator<ImageReader> readers = ImageIO.getImageReaders(imageInput);
            while (readers.hasNext()) {
                ImageReader reader = readers.next();
                try {
                    String format = reader.getFormatName();
                    if (format == null || !format.equalsIgnoreCase(expectedFormat)) {
                        continue;
                    }
                    reader.setInput(imageInput, true, true);
                    int width = reader.getWidth(0);
                    int height = reader.getHeight(0);
                    if (width <= 0 || height <= 0) {
                        return false;
                    }
                    if ((long) width * height > MAX_IMAGE_PIXELS) {
                        return false;
                    }
                    // 完整解码一帧，确保不是仅有文件头的伪造图片
                    BufferedImage image = reader.read(0);
                    if (image == null || image.getWidth() <= 0 || image.getHeight() <= 0) {
                        return false;
                    }
                    return true;
                } finally {
                    reader.dispose();
                }
            }
        } catch (Exception e) {
            log.debug("图片内容校验失败: {}", e.getMessage());
            return false;
        }
        return false;
    }

    private String expectedImageIoFormat(String ext) {
        switch (ext) {
            case "jpg":
            case "jpeg":
                return "JPEG";
            case "png":
                return "PNG";
            case "gif":
                return "GIF";
            case "bmp":
                return "BMP";
            default:
                return null;
        }
    }

    /**
     * WebP 结构校验：RIFF 头 + 文件长度与 RIFF size 一致 + 首块为 VP8 / VP8L / VP8X
     */
    private boolean verifyWebpStructure(byte[] content) {
        if (content == null || content.length < 20) {
            return false;
        }
        long riffSize = (content[4] & 0xFFL)
                | ((content[5] & 0xFFL) << 8)
                | ((content[6] & 0xFFL) << 16)
                | ((content[7] & 0xFFL) << 24);
        // RIFF size 表示除前 8 字节外的文件长度，允许少量尾随填充但不得超过实际内容
        if (riffSize < 12 || riffSize + 8 > content.length) {
            return false;
        }
        boolean vp8 = content[12] == 'V' && content[13] == 'P' && content[14] == '8'
                && (content[15] == ' ' || content[15] == 'L' || content[15] == 'X');
        return vp8;
    }

    /**
     * 校验真实图片内容（魔数）与扩展名匹配
     */
    private boolean matchesImageMagic(String ext, byte[] content) {
        switch (ext) {
            case "jpg":
            case "jpeg":
                return content.length >= 3 && (content[0] & 0xFF) == 0xFF && (content[1] & 0xFF) == 0xD8
                        && (content[2] & 0xFF) == 0xFF;
            case "png":
                return content.length >= 8 && (content[0] & 0xFF) == 0x89 && content[1] == 0x50
                        && content[2] == 0x4E && content[3] == 0x47 && content[4] == 0x0D
                        && content[5] == 0x0A && content[6] == 0x1A && content[7] == 0x0A;
            case "gif":
                return content.length >= 6 && content[0] == 'G' && content[1] == 'I' && content[2] == 'F'
                        && content[3] == '8' && (content[4] == '7' || content[4] == '9') && content[5] == 'a';
            case "bmp":
                return content.length >= 2 && content[0] == 'B' && content[1] == 'M';
            case "webp":
                return content.length >= 12 && content[0] == 'R' && content[1] == 'I' && content[2] == 'F'
                        && content[3] == 'F' && content[8] == 'W' && content[9] == 'E'
                        && content[10] == 'B' && content[11] == 'P';
            default:
                return false;
        }
    }
}
