package com.ultimate_kevin.mirror_moon_engine.rpg.model;

import java.nio.charset.Charset;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;

/** OTActionBar's original table chooses controls; existing skills supply the cast state. */
public final class Jx3CastBar {
    public record Style(String handle, String text, String progress, String gcd, String delay,
                        String divide, String divideMiddle, String special) {}
    public record Progress(double elapsedTicks, double totalTicks, double percentage, String text) {}
    private final Map<String, Style> styles;
    private static final Map<String, String> SCHOOL_HANDLES = Map.ofEntries(
            Map.entry("天策", "Handle_TianCe"), Map.entry("万花", "Handle_WanHua"),
            Map.entry("纯阳", "Handle_ChunYang"), Map.entry("七秀", "Handle_QiXiu"),
            Map.entry("少林", "Handle_ShaoLin"), Map.entry("藏剑", "Handle_CangJian"),
            Map.entry("丐帮", "Handle_GaiBang_Nomal"), Map.entry("明教", "Handle_MingJiao"),
            Map.entry("五毒", "Handle_WuDu"), Map.entry("唐门", "Handle_TangMen"),
            Map.entry("苍云", "Handle_CangYun_Common"), Map.entry("长歌", "Handle_ChangGe"),
            Map.entry("霸刀", "Handle_BaDao"), Map.entry("蓬莱", "Handle_PengLai"),
            Map.entry("凌雪阁", "Handle_LingXueGe"), Map.entry("衍天宗", "Handle_YanTianZong"),
            Map.entry("北天药宗", "Handle_YaoZong"), Map.entry("刀宗", "Handle_DaoZong"),
            Map.entry("万灵山庄", "Handle_WanLing"), Map.entry("段氏", "Handle_DuanShi"),
            Map.entry("无相楼", "Handle_WuXiangLou"));

    private Jx3CastBar(Map<String, Style> styles) { this.styles = Map.copyOf(styles); }

    public static Jx3CastBar read(byte[] source) {
        if (source.length == 0 || source.length > 65536) throw new IllegalArgumentException("原运功条表长度无效");
        String[] lines = new String(source, Charset.forName("GB18030")).split("\\r?\\n");
        String header = "ID\tComment\tHandleMod\tTextName\tImageProgress\tHandleGCD\tImageDelay\tHandleDevide\tHandleDevideM\tHandleSpecial";
        if (!lines[0].equals(header)) throw new IllegalArgumentException("原运功条表列无效");
        var styles = new LinkedHashMap<String, Style>();
        for (int index = 1; index < lines.length; index++) {
            if (lines[index].isBlank()) continue;
            String[] fields = lines[index].split("\t", -1);
            if (fields.length != 10 || !fields[0].matches("[0-9]{1,3}")) throw new IllegalArgumentException("原运功条记录无效");
            if (fields[0].equals("0")) continue;
            for (int column = 2; column < fields.length; column++)
                if (!fields[column].matches("[A-Za-z0-9_]{0,80}")) throw new IllegalArgumentException("原运功条控件名无效");
            if (fields[2].isEmpty() || fields[4].isEmpty() || styles.put(fields[0],
                    new Style(fields[2], fields[3], fields[4], fields[5], fields[6], fields[7], fields[8], fields[9])) != null)
                throw new IllegalArgumentException("原运功条模板无效");
        }
        if (!styles.containsKey("1") || !styles.get("1").handle().equals("Handle_Common"))
            throw new IllegalArgumentException("原通用运功条缺失");
        return new Jx3CastBar(styles);
    }

    public Map<String, Style> styles() { return styles; }

    public Style forSchool(String school) {
        String handle = SCHOOL_HANDLES.getOrDefault(school == null ? "" : school, "Handle_Common");
        return styles.values().stream().filter(style -> style.handle().equals(handle)).findFirst().orElse(styles.get("1"));
    }

    /** Original SetProgress shows elapsed/total seconds even while a channel's fill decreases. */
    public static Progress progress(String name, double elapsedTicks, double totalTicks, boolean channel) {
        if (!Double.isFinite(elapsedTicks) || !Double.isFinite(totalTicks) || totalTicks <= 0)
            throw new IllegalArgumentException("运功时间无效");
        double elapsed = Math.max(0, Math.min(totalTicks, elapsedTicks));
        double percentage = elapsed / totalTicks;
        return new Progress(elapsed, totalTicks, channel ? 1 - percentage : percentage,
                String.format(Locale.ROOT, "%s (%.2f/%.2f)", name, elapsed / 20, totalTicks / 20));
    }
}
