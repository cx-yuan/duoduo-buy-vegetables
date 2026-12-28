package com.ddmc.service.support;

import com.ddmc.common.exception.BusinessException;
import jakarta.annotation.PostConstruct;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import java.util.regex.Pattern;

/**
 * 售后退款凭证存储（jsj-admin 与 jsj-mini 共用同一配置目录）
 *
 * <p>安全规则：</p>
 * <ul>
 *     <li>仅允许常见安全图片格式（jpg/jpeg/png/gif/bmp/webp），校验扩展名、真实图片魔数及单张最大 5MB</li>
 *     <li>按消费者身份隔离存储：refund-proof/{userId}/{uuid}.{ext}，数据库保存相对项目路径</li>
 *     <li>禁止目录穿越、任意外链及其他用户文件；凭证不作为公开静态资源，只能通过带权限校验的预览接口访问</li>
 * </ul>
 */
@Slf4j
@Component
public class RefundProofStorage {

    /** 相对路径前缀 */
    public static final String PATH_PREFIX = "refund-proof/";
    /** 允许的图片扩展名 */
    private static final Pattern EXT_PATTERN = Pattern.compile("^(jpg|jpeg|png|gif|bmp|webp)$");
    /** 合法相对路径格式：refund-proof/{userId}/{uuid}.{ext} */
    private static final Pattern RELATIVE_PATH_PATTERN =
            Pattern.compile("^refund-proof/(\\d+)/[A-Za-z0-9_-]{8,64}\\.(jpg|jpeg|png|gif|bmp|webp)$");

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
        if (!matchesImageMagic(ext, content)) {
            throw new BusinessException("凭证图片内容与格式不符，仅支持 jpg/jpeg/png/gif/bmp/webp 图片");
        }
        String fileName = UUID.randomUUID().toString().replace("-", "") + "." + ext;
        Path userDir = baseDir.resolve(String.valueOf(userId)).normalize();
        if (!userDir.startsWith(baseDir)) {
            throw new BusinessException("凭证存储路径不合法");
        }
        try {
            Files.createDirectories(userDir);
            Path target = userDir.resolve(fileName).normalize();
            if (!target.startsWith(userDir)) {
                throw new BusinessException("凭证存储路径不合法");
            }
            Files.write(target, content);
        } catch (IOException e) {
            log.error("保存售后凭证图片失败, userId={}", userId, e);
            throw new BusinessException("凭证图片保存失败，请重试");
        }
        return PATH_PREFIX + userId + "/" + fileName;
    }

    /**
     * 校验消费者提交的凭证相对路径（数量、格式、归属当前用户）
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
            if (!Files.isRegularFile(resolveSafe(trimmed))) {
                throw new BusinessException("退款凭证图片不存在，请重新上传");
            }
        }
    }

    /**
     * 读取凭证图片内容
     *
     * @param relativePath 相对路径 refund-proof/{userId}/{uuid}.{ext}
     * @param ownerUserId  为空表示管理员预览（不校验归属），非空时校验必须属于该消费者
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
        Path path = resolveSafe(trimmed);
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

    private Path resolveSafe(String relativePath) {
        Path resolved = baseDir.resolve(relativePath).normalize();
        if (!resolved.startsWith(baseDir)) {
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
