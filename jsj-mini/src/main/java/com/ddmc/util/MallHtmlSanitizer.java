package com.ddmc.util;

import java.util.regex.Pattern;

/**
 * 消费者端富文本防御性净化（商城公告、商品详情等）
 *
 * <p>管理端写入时已使用 Jsoup 白名单净化；消费者端在输出前再次移除脚本、样式、内嵌框架、
 * 表单及事件属性等危险内容，避免历史数据或异常数据被直接渲染。</p>
 */
public final class MallHtmlSanitizer {

    /** 危险标签（成对出现时连同内容一并移除） */
    private static final Pattern DANGEROUS_BLOCK = Pattern.compile(
            "(?is)<(script|style|iframe|object|embed|form|noscript|template|svg|math|base|link|meta)\\b[^>]*>.*?</\\1\\s*>");

    /** 危险标签（自闭合或未闭合） */
    private static final Pattern DANGEROUS_SINGLE = Pattern.compile(
            "(?is)<(script|style|iframe|object|embed|form|noscript|template|svg|math|base|link|meta)\\b[^>]*/?>");

    /** 内联事件属性（onclick/onerror/onload 等）与 srcdoc */
    private static final Pattern EVENT_ATTRIBUTE = Pattern.compile(
            "(?i)\\s+(on[a-z]+|srcdoc)\\s*=\\s*(\"[^\"]*\"|'[^']*'|[^\\s>]+)");

    /** javascript: / vbscript: / data:text/html 协议链接 */
    private static final Pattern DANGEROUS_URL = Pattern.compile(
            "(?i)(href|src|xlink:href)\\s*=\\s*(\"|')\\s*(javascript|vbscript|data:text/html)[^\"']*\\2");

    private MallHtmlSanitizer() {
    }

    /**
     * 净化富文本内容
     *
     * @param html 原始 HTML
     * @return 净化后的 HTML；入参为空时原样返回
     */
    public static String clean(String html) {
        if (html == null || html.isBlank()) {
            return html;
        }
        String result = html;
        // 循环移除成对危险标签，处理嵌套/多层包裹
        for (int i = 0; i < 5; i++) {
            String next = DANGEROUS_BLOCK.matcher(result).replaceAll("");
            if (next.equals(result)) {
                break;
            }
            result = next;
        }
        result = DANGEROUS_SINGLE.matcher(result).replaceAll("");
        result = EVENT_ATTRIBUTE.matcher(result).replaceAll("");
        result = DANGEROUS_URL.matcher(result).replaceAll("$1=\"#\"");
        return result;
    }
}
