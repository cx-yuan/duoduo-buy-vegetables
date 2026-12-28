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
import java.nio.file.StandardOpenOption;
import java.util.Iterator;
import java.util.Locale;
import java.util.UUID;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * 消费者头像存储（jsj-service）
 *
 * <p>与 jsj-admin 的公开头像资源映射保持一致：</p>
 * <ul>
 *     <li>磁盘目录由 {@code jsj.file.avatar-dir} 配置（默认 D:/jsj/uploadPath/avatar，对应 jsj-admin 的 ruoyi.profile + /avatar）</li>
 *     <li>消费者头像使用独立命名空间 {@code /profile/avatar/consumer/{userId}/{uuid}.{ext}}，
 *         磁盘位置为 {baseDir}/consumer/{userId}/{uuid}.{ext}，与后台管理员/团长头像（/profile/avatar/yyyy/MM/dd/...）隔离；
 *         仅该命名空间且 userId 与当前消费者一致的文件才视为当前消费者拥有，历史路径、外部地址、后台路径一律不自动删除</li>
 *     <li>消费者端通过 resolveResourceUrl 解析相对路径访问，仍由 /profile/avatar/** 静态资源映射提供</li>
 *     <li>仅接受真实 jpg/jpeg/png/gif/bmp 图片：校验扩展名、文件大小（2MB）、文件头魔数、ImageIO 可解码性及像素尺寸</li>
 *     <li>使用唯一 UUID 文件名且以 CREATE_NEW 写入，不覆盖已有文件；不接受客户端传入任何本地路径</li>
 * </ul>
 */
@Slf4j
@Component
public class AvatarStorage {

    /** 头像相对访问路径前缀（jsj-admin 静态资源映射为 /profile/avatar/**） */
    public static final String URL_PREFIX = "/profile/avatar/";
    /** 消费者头像独立命名空间前缀（路径） */
    private static final String CONSUMER_NAMESPACE = "consumer/";
    /** 消费者头像相对路径格式：/profile/avatar/consumer/{userId}/{uuid}.{ext} */
    private static final Pattern CONSUMER_AVATAR_PATH = Pattern.compile(
            "^/profile/avatar/consumer/(\\d+)/([a-f0-9]{32}\\.(?:jpg|jpeg|png|gif|bmp))$");
    /** 允许的图片扩展名 */
    private static final Pattern EXT_PATTERN = Pattern.compile("^(jpg|jpeg|png|gif|bmp)$");
    /** 头像最大 2MB */
    private static final long MAX_AVATAR_BYTES = 2 * 1024 * 1024L;
    /** 最大像素数（防止解压炸弹） */
    private static final long MAX_IMAGE_PIXELS = 16_000_000L;
    private static final int MIN_DIMENSION = 16;
    private static final int MAX_DIMENSION = 4096;

    @Value("${jsj.file.avatar-dir:}")
    private String avatarDir;

    private Path baseDir;

    @PostConstruct
    public void init() {
        if (!StringUtils.hasText(avatarDir)) {
            avatarDir = System.getProperty("user.dir") + "/uploadPath/avatar";
            log.warn("未配置 jsj.file.avatar-dir，消费者头像使用默认目录: {}", avatarDir);
        }
        this.baseDir = Paths.get(avatarDir).toAbsolutePath().normalize();
        try {
            Files.createDirectories(baseDir);
        } catch (IOException e) {
            log.error("创建消费者头像存储目录失败: {}", baseDir, e);
        }
        log.info("消费者头像存储目录: {}", baseDir);
    }

    /**
     * 保存消费者头像图片，返回相对访问路径 /profile/avatar/consumer/{userId}/{uuid}.{ext}
     */
    public String storeAvatar(Long userId, String originalFilename, byte[] content) {
        if (userId == null) {
            throw new BusinessException("未登录");
        }
        if (content == null || content.length == 0) {
            throw new BusinessException("请选择要上传的头像图片");
        }
        if (content.length > MAX_AVATAR_BYTES) {
            throw new BusinessException("头像图片大小不能超过2MB");
        }
        String ext = resolveExtension(originalFilename);
        if (!verifyImageContent(ext, content)) {
            throw new BusinessException("头像图片校验失败，请上传有效的 jpg/jpeg/png/gif/bmp 图片（尺寸16-4096像素）");
        }
        String fileName = UUID.randomUUID().toString().replace("-", "") + "." + ext;
        Path userDir = consumerUserDir(userId);
        Path target = userDir.resolve(fileName).normalize();
        if (!target.startsWith(userDir) || !target.startsWith(baseDir)) {
            throw new BusinessException("头像存储路径不合法");
        }
        try {
            Files.createDirectories(userDir);
            // CREATE_NEW：唯一文件名且绝不覆盖已有文件
            Files.write(target, content, StandardOpenOption.CREATE_NEW, StandardOpenOption.WRITE);
        } catch (IOException e) {
            log.error("保存消费者头像失败: {}", target, e);
            throw new BusinessException("头像保存失败，请重试");
        }
        return URL_PREFIX + CONSUMER_NAMESPACE + userId + "/" + fileName;
    }

    /**
     * 判断路径是否为当前消费者通过本接口上传的头像（独立命名空间 + userId 归属匹配）。
     * 历史头像路径、外部 URL、后台管理员/团长头像路径均返回 false。
     */
    public boolean isOwnedConsumerAvatarPath(Long userId, String urlPath) {
        if (userId == null || urlPath == null) {
            return false;
        }
        Matcher matcher = CONSUMER_AVATAR_PATH.matcher(urlPath);
        return matcher.matches() && String.valueOf(userId).equals(matcher.group(1));
    }

    /**
     * 仅删除明确属于当前消费者的头像文件（独立命名空间 + 路径穿越防护），失败只记录告警
     */
    public void deleteOwnedAvatarQuietly(Long userId, String urlPath) {
        if (!isOwnedConsumerAvatarPath(userId, urlPath)) {
            return;
        }
        Matcher matcher = CONSUMER_AVATAR_PATH.matcher(urlPath);
        if (!matcher.matches()) {
            return;
        }
        Path userDir = consumerUserDir(userId);
        Path target = userDir.resolve(matcher.group(2)).normalize();
        if (!target.startsWith(userDir) || !target.startsWith(baseDir) || target.equals(userDir)) {
            return;
        }
        try {
            Files.deleteIfExists(target);
        } catch (IOException e) {
            log.warn("清理消费者旧头像文件失败: userId={}", userId);
        }
    }

    private Path consumerUserDir(Long userId) {
        Path consumerRoot = baseDir.resolve("consumer").normalize();
        Path userDir = consumerRoot.resolve(String.valueOf(userId)).normalize();
        if (!userDir.startsWith(consumerRoot) || !userDir.startsWith(baseDir)) {
            throw new BusinessException("头像存储路径不合法");
        }
        return userDir;
    }

    private String resolveExtension(String originalFilename) {
        if (!StringUtils.hasText(originalFilename)) {
            throw new BusinessException("头像图片文件名不能为空");
        }
        String name = originalFilename.trim();
        int idx = name.lastIndexOf('.');
        if (idx < 0 || idx == name.length() - 1) {
            throw new BusinessException("仅支持 jpg/jpeg/png/gif/bmp 图片");
        }
        String ext = name.substring(idx + 1).toLowerCase(Locale.ROOT);
        if (!EXT_PATTERN.matcher(ext).matches()) {
            throw new BusinessException("仅支持 jpg/jpeg/png/gif/bmp 图片");
        }
        return ext;
    }

    /**
     * 图片内容有效性校验：魔数 + 真实解码 + 像素尺寸限制
     */
    private boolean verifyImageContent(String ext, byte[] content) {
        if (!matchesImageMagic(ext, content)) {
            return false;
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
                    if (width < MIN_DIMENSION || height < MIN_DIMENSION
                            || width > MAX_DIMENSION || height > MAX_DIMENSION) {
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
            log.debug("头像图片内容校验失败: {}", e.getMessage());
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
            default:
                return false;
        }
    }
}
