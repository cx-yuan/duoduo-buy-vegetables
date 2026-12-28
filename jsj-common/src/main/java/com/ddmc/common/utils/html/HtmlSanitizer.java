package com.ddmc.common.utils.html;

import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;
import org.jsoup.safety.Safelist;

/**
 * 富文本 HTML 净化与资源路径规范化工具（公共模块，jsj-admin / jsj-mini 统一复用）
 *
 * <p>安全策略：</p>
 * <ul>
 *     <li>使用 Jsoup 白名单净化，移除脚本、样式、iframe、表单等危险标签与事件属性、非法协议</li>
 *     <li>保留常用排版标签与合法图片地址（含相对路径图片）</li>
 *     <li>将富文本图片地址规范为统一的相对资源路径：去掉历史数据中的 /dev-api、/prod-api、/stage-api 等代理前缀，
 *         以及带已知代理前缀的绝对地址中的域名部分；外部图片地址保持原样，避免错误改写或重复拼接域名</li>
 * </ul>
 */
public final class HtmlSanitizer {

    /** 富文本白名单：保留常用排版标签与相对路径图片，移除脚本、事件属性、iframe、form 等危险内容 */
    private static final Safelist RICH_TEXT_SAFELIST = Safelist.relaxed()
            .preserveRelativeLinks(true)
            .addAttributes("p", "class")
            .addAttributes("span", "class")
            .addAttributes("img", "class");

    /** 已知代理前缀（历史富文本图片可能带有这些前缀） */
    private static final String[] KNOWN_PROXY_PREFIXES = { "/dev-api", "/prod-api", "/stage-api" };

    /** 绝对地址匹配：提取域名后的路径部分 */
    private static final Pattern ABSOLUTE_URL_PATTERN = Pattern.compile("^(?:https?:)?//[^/]+(/.*)$", Pattern.CASE_INSENSITIVE);

    private HtmlSanitizer() {
    }

    /**
     * 净化富文本内容并规范化图片资源路径
     *
     * @param html 原始富文本
     * @return 净化后的富文本；入参为空时原样返回
     */
    public static String cleanRichText(String html) {
        if (html == null || html.isBlank()) {
            return html;
        }
        String cleaned = Jsoup.clean(html, "", RICH_TEXT_SAFELIST);
        return normalizeRichTextImages(cleaned);
    }

    /**
     * 规范化富文本中图片的相对资源路径（仅处理 img 的 src，不影响普通链接与其他图片字段）
     *
     * @param html 富文本 HTML
     * @return 图片地址已规范化的 HTML
     */
    public static String normalizeRichTextImages(String html) {
        if (html == null || html.isBlank()) {
            return html;
        }
        Document doc = Jsoup.parseBodyFragment(html);
        doc.outputSettings().prettyPrint(false);
        for (Element img : doc.select("img[src]")) {
            String src = img.attr("src");
            String normalized = normalizeResourceUrl(src);
            if (normalized != null && !normalized.equals(src)) {
                img.attr("src", normalized);
            }
        }
        return doc.body().html();
    }

    /**
     * 将单个资源地址规范为相对路径：
     * <ul>
     *     <li>相对地址：去掉已知代理前缀（/dev-api 等），保留 /profile/... 相对资源路径</li>
     *     <li>绝对地址：仅当路径为「已知代理前缀 + /profile/...」时还原为相对资源路径，其余（如外部图片）原样返回</li>
     * </ul>
     *
     * @param url 原始资源地址
     * @return 规范化后的地址
     */
    public static String normalizeResourceUrl(String url) {
        if (url == null) {
            return null;
        }
        String value = url.trim();
        if (value.isEmpty()) {
            return value;
        }
        String lower = value.toLowerCase(Locale.ROOT);
        if (lower.startsWith("http://") || lower.startsWith("https://") || lower.startsWith("//")) {
            Matcher matcher = ABSOLUTE_URL_PATTERN.matcher(value);
            if (matcher.matches()) {
                String path = matcher.group(1);
                String stripped = stripProxyPrefix(path);
                if (!stripped.equals(path) && stripped.startsWith("/profile/")) {
                    return stripped;
                }
            }
            return value;
        }
        String stripped = stripProxyPrefix(value);
        if (stripped.startsWith("profile/")) {
            stripped = "/" + stripped;
        }
        return stripped;
    }

    /**
     * 去掉已知代理前缀（仅当去掉后仍以 /profile/ 开头时处理，避免误改普通站内链接）
     */
    private static String stripProxyPrefix(String path) {
        if (path == null) {
            return null;
        }
        for (String prefix : KNOWN_PROXY_PREFIXES) {
            if (path.startsWith(prefix + "/profile/")) {
                return path.substring(prefix.length());
            }
        }
        return path;
    }
}
