package com.ddmc.common.utils.html;

import org.jsoup.Jsoup;
import org.jsoup.safety.Safelist;

/**
 * 富文本 HTML 净化工具（复用项目已有的 Jsoup 依赖，防止存储型 XSS）
 */
public final class HtmlSanitizer
{
    /**
     * 富文本白名单：保留常用排版标签与相对路径图片，移除脚本、事件属性、iframe、form 等危险内容
     */
    private static final Safelist RICH_TEXT_SAFELIST = Safelist.relaxed()
            .preserveRelativeLinks(true)
            .addAttributes("p", "class")
            .addAttributes("span", "class")
            .addAttributes("img", "class");

    private HtmlSanitizer()
    {
    }

    /**
     * 净化富文本内容
     *
     * @param html 原始富文本
     * @return 净化后的富文本；入参为空时原样返回
     */
    public static String cleanRichText(String html)
    {
        if (html == null || html.isBlank())
        {
            return html;
        }
        return Jsoup.clean(html, "", RICH_TEXT_SAFELIST);
    }
}
