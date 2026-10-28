package com.ultimate_kevin.mirror_moon_engine.rpg.model;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;

/** Literal text/font markup used by the native teaching tables. Never evaluates script or expressions. */
public final class Jx3GuideText {
    private static final Pattern TEXT = Pattern.compile("\\s*text=\"(.*)\"(?:\\s*font=([0-9]{1,4}))?\\s*", Pattern.DOTALL);
    public record Fragment(String text, int font) {}
    public record Run(String text, int font, float x, float y) {}
    public record Flow(List<Run> runs, float width, float height) {}
    public interface Metrics {
        double width(int font, String text);
        double height(int font);
    }
    private Jx3GuideText() {}

    public static List<Fragment> parse(String source) {
        return parse(source,-1);
    }

    /** Help strings inherit the TipPanel body font when their text node omits font=. */
    public static List<Fragment> parse(String source,int defaultFont) {
        if(defaultFont < -1 || defaultFont > 9999)throw new IllegalArgumentException("原说明默认字体无效");
        if (source == null || source.length() > 65536) throw new IllegalArgumentException("原教学文字过长");
        var fragments = new ArrayList<Fragment>();
        int end = 0;
        int start;
        while ((start = source.indexOf("<text>", end)) >= 0) {
            if (!source.substring(end, start).isBlank() || fragments.size() >= 4096)
                throw new IllegalArgumentException("不支持的原教学文字格式");
            int close = source.indexOf("</text>", start + 6);
            if (close < 0) throw new IllegalArgumentException("原教学文字标签不完整");
            // Native teaching text includes literal unescaped quotes (锐意/经脉循行).
            // Delimit the text node first, then its final font attribute, rather than using XML quoting.
            var matcher = TEXT.matcher(source.substring(start + 6, close));
            if (!matcher.matches()) throw new IllegalArgumentException("不支持的原教学文字属性");
            if(matcher.group(2)==null&&defaultFont<0)throw new IllegalArgumentException("原教学文字缺少字体");
            fragments.add(new Fragment(unescape(matcher.group(1)),matcher.group(2)==null?defaultFont:Integer.parseInt(matcher.group(2))));
            end = close + 7;
        }
        if (!source.substring(end).isBlank()) throw new IllegalArgumentException("不支持的原教学文字格式");
        return List.copyOf(fragments);
    }

    private static String unescape(String source) {
        // Teaching tables encode their line breaks through the S-field and text-markup
        // layers (three backslashes followed by n). Keep that token out of visible text.
        source = source.replace("\\\\\\n", "\n");
        var value = new StringBuilder();
        for (int at = 0; at < source.length(); at++) {
            char character = source.charAt(at);
            if (character != '\\') { value.append(character); continue; }
            if (++at == source.length()) throw new IllegalArgumentException("原教学文字转义不完整");
            value.append(switch (source.charAt(at)) {
                case 'n' -> '\n'; case 'r' -> '\r'; case 't' -> '\t';
                case '\\' -> '\\'; case '"' -> '"';
                default -> throw new IllegalArgumentException("不支持的原教学文字转义");
            });
        }
        return value.toString();
    }

    public static Flow flow(List<Fragment> fragments, float width, Metrics metrics) {
        if (fragments == null || fragments.size() > 4096 || !Float.isFinite(width) || width <= 0)
            throw new IllegalArgumentException("原教学文字区域无效");
        var result = new ArrayList<Run>();
        var row = new ArrayList<Run>();
        float x = 0, y = 0, rowHeight = 0, maximum = 0;
        int characters = 0;
        for (var fragment : fragments) {
            if (fragment == null || fragment.text() == null || fragment.font() < 0 || fragment.font() > 9999
                    || (characters += fragment.text().length()) > 65536) throw new IllegalArgumentException("原教学文字片段无效");
            float height = (float) metrics.height(fragment.font());
            if (!Float.isFinite(height) || height <= 0) throw new IllegalArgumentException("原教学字体行高无效");
            var text = new StringBuilder();
            float start = x;
            for (int at = 0; at < fragment.text().length();) {
                int codepoint = fragment.text().codePointAt(at);
                at += Character.charCount(codepoint);
                if (codepoint == '\r') continue;
                String glyph = new String(Character.toChars(codepoint));
                float advance = codepoint == '\n' ? 0 : (float) metrics.width(fragment.font(), glyph);
                if (!Float.isFinite(advance) || advance < 0) throw new IllegalArgumentException("原教学字形宽度无效");
                if (codepoint == '\n' || x > 0 && x + advance > width) {
                    if (!text.isEmpty()) { row.add(new Run(text.toString(), fragment.font(), start, y)); text.setLength(0); }
                    result.addAll(row); row.clear(); maximum = Math.max(maximum, x);
                    y += Math.max(rowHeight, height); x = 0; start = 0; rowHeight = 0;
                    if (codepoint == '\n') continue;
                }
                rowHeight = Math.max(rowHeight, height);
                text.append(glyph); x += advance;
            }
            if (!text.isEmpty()) row.add(new Run(text.toString(), fragment.font(), start, y));
        }
        result.addAll(row);
        return new Flow(List.copyOf(result), Math.max(maximum, x), y + rowHeight);
    }
}
