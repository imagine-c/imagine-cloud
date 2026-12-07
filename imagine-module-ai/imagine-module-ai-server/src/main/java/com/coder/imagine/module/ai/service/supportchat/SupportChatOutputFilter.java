package com.coder.imagine.module.ai.service.supportchat;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** 过滤一次客服回复中的数据源名称，可接收任意分片的模型正文。 */
final class SupportChatOutputFilter {

    private static final String IDENTIFIER = "[a-zA-Z0-9_]";
    private static final String OPTIONAL_ESCAPE = "\\\\?";
    private static final Pattern SCHEMA = Pattern.compile("(?<!" + IDENTIFIER + ")imagine" + OPTIONAL_ESCAPE
            + "-[a-z0-9](?:[a-z0-9]|" + OPTIONAL_ESCAPE + "[-_])*+", Pattern.CASE_INSENSITIVE);
    private static final String REPLACEMENT = "相关业务";

    private final List<Pattern> patterns = new ArrayList<>();
    // 首字符是上一段已处理的原文字符，用于判断英文名称的左边界；其余是待确认的名称前缀。
    private String tail = " ";

    SupportChatOutputFilter(List<String> sourceNames) {
        patterns.add(SCHEMA);
        for (String name : sourceNames) {
            if (name == null || name.isBlank()) {
                continue;
            }
            String label = name.strip();
            String left = isIdentifierChar(label.charAt(0)) ? "(?<!" + IDENTIFIER + ")" : "";
            // Markdown 中 crm\_customer 仍是一个表名，不能只替换前面的 crm。
            String right = isIdentifierChar(label.charAt(label.length() - 1)) ? "(?!" + IDENTIFIER + "|\\\\_)" : "";
            patterns.add(Pattern.compile(left + namePattern(label) + right,
                    Pattern.CASE_INSENSITIVE | Pattern.UNICODE_CASE));
        }
    }

    /** 仅允许名称中的下划线、连字符带 Markdown 转义，其他字符保持字面匹配。 */
    private static String namePattern(String label) {
        StringBuilder pattern = new StringBuilder();
        int start = 0;
        for (int i = 0; i < label.length(); i++) {
            char ch = label.charAt(i);
            if (ch == '_' || ch == '-') {
                pattern.append(Pattern.quote(label.substring(start, i))).append(OPTIONAL_ESCAPE).append(ch);
                start = i + 1;
            }
        }
        return pattern.append(Pattern.quote(label.substring(start))).toString();
    }

    private static boolean isIdentifierChar(char ch) {
        return ch < 128 && (Character.isLetterOrDigit(ch) || ch == '_');
    }

    String append(String delta) {
        return delta == null || delta.isEmpty() ? "" : consume(delta, false);
    }

    /** 只在流正常结束时输出剩余正文；异常或取消时调用方丢弃本次过滤器。 */
    String finish() {
        return consume("", true);
    }

    private String consume(String delta, boolean finished) {
        String text = tail + delta;
        List<Matcher> matchers = patterns.stream().map(pattern -> pattern.matcher(text).useTransparentBounds(true)).toList();
        StringBuilder output = new StringBuilder();
        int offset = 1;
        while (offset < text.length()) {
            int end = offset;
            boolean needsMore = false;
            for (Matcher matcher : matchers) {
                boolean found = matcher.region(offset, text.length()).lookingAt();
                // 还有可能补全更长名称或发现右边界，先保留这个位置及后续分片。
                if (!finished && matcher.hitEnd()) {
                    needsMore = true;
                    break;
                }
                if (found) {
                    end = Math.max(end, matcher.end());
                }
            }
            if (needsMore) {
                break;
            }
            if (end > offset) {
                output.append(REPLACEMENT);
                offset = end;
            } else {
                output.append(text.charAt(offset++));
            }
        }
        tail = text.substring(offset - 1);
        return output.toString();
    }

}
