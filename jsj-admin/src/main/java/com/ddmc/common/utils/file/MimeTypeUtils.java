package com.ddmc.common.utils.file;

/**
 * 媒体类型工具类
 * 
 * @author ruoyi
 */
public class MimeTypeUtils
{
    public static final String IMAGE_PNG = "image/png";

    public static final String IMAGE_JPG = "image/jpg";

    public static final String IMAGE_JPEG = "image/jpeg";

    public static final String IMAGE_BMP = "image/bmp";

    public static final String IMAGE_GIF = "image/gif";

    public static final String IMAGE_WEBP = "image/webp";

    /** 公开图片允许的扩展名（仅安全位图类型，不包含 svg/html/htm 等可执行活动内容的文件） */
    public static final String[] IMAGE_EXTENSION = { "bmp", "gif", "jpg", "jpeg", "png", "webp" };

    public static final String[] FLASH_EXTENSION = { "swf", "flv" };

    public static final String[] MEDIA_EXTENSION = { "swf", "flv", "mp3", "wav", "wma", "wmv", "mid", "avi", "mpg",
            "asf", "rm", "rmvb" };

    public static final String[] VIDEO_EXTENSION = { "mp4", "avi", "rmvb" };

    /**
     * 通用文件上传允许的扩展名（非公开存储目录）
     * 不包含任何图片类型：图片必须通过图片上传接口并校验真实内容，防止绕过图片内容校验
     */
    public static final String[] GENERAL_FILE_EXTENSION = {
            // word excel powerpoint
            "doc", "docx", "xls", "xlsx", "ppt", "pptx", "txt",
            // 压缩文件
            "rar", "zip", "gz", "bz2",
            // 视频格式
            "mp4", "avi", "rmvb",
            // pdf
            "pdf" };

    /**
     * 允许通过受控下载接口下载的资源扩展名（兼容历史公开图片与通用文件）
     */
    public static final String[] DOWNLOAD_ALLOWED_EXTENSION = {
            // 历史/公开图片
            "bmp", "gif", "jpg", "jpeg", "png", "webp",
            // word excel powerpoint
            "doc", "docx", "xls", "xlsx", "ppt", "pptx", "txt",
            // 压缩文件
            "rar", "zip", "gz", "bz2",
            // 视频格式
            "mp4", "avi", "rmvb",
            // pdf
            "pdf" };

    /**
     * 兼容旧引用：通用文件上传默认允许的扩展名（仅通用文件，不含图片）
     */
    public static final String[] DEFAULT_ALLOWED_EXTENSION = GENERAL_FILE_EXTENSION;

    public static String getExtension(String prefix)
    {
        switch (prefix)
        {
            case IMAGE_PNG:
                return "png";
            case IMAGE_JPG:
                return "jpg";
            case IMAGE_JPEG:
                return "jpeg";
            case IMAGE_BMP:
                return "bmp";
            case IMAGE_GIF:
                return "gif";
            case IMAGE_WEBP:
                return "webp";
            default:
                return "";
        }
    }
}
