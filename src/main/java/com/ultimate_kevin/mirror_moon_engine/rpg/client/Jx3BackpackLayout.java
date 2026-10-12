package com.ultimate_kevin.mirror_moon_engine.rpg.client;

import java.nio.charset.Charset;
import java.util.LinkedHashMap;
import java.util.Map;

/** Reads the original INI as data; the engine-dependent Lua bytecode is never executed. */
public final class Jx3BackpackLayout {
    private final Map<String, Map<String, String>> sections;

    private Jx3BackpackLayout(Map<String, Map<String, String>> sections) {
        this.sections = sections;
    }

    public static Jx3BackpackLayout read(byte[] original) {
        if (original.length > 4 * 1024 * 1024) throw new IllegalArgumentException("背包配置过大");
        var sections = new LinkedHashMap<String, Map<String, String>>();
        Map<String, String> current = null;
        for (String raw : new String(original, Charset.forName("GB18030")).split("[\\r\\n]+")) {
            String line = raw.strip();
            if (line.startsWith("[") && line.endsWith("]")) {
                current = sections.computeIfAbsent(line.substring(1, line.length() - 1), ignored -> new LinkedHashMap<>());
            } else if (current != null && !line.startsWith(";") && !line.startsWith("#")) {
                int separator = line.indexOf('=');
                if (separator > 0) current.put(line.substring(0, separator).strip(), line.substring(separator + 1).strip());
            }
        }
        for (String name : new String[]{"BigBagPanel", "Handle_Bag_Compact", "Box", "Edit_Search", "Btn_CU", "Btn_Split", "Btn_Stack"}) {
            if (!sections.containsKey(name)) throw new IllegalArgumentException("原背包配置缺少：" + name);
        }
        return new Jx3BackpackLayout(sections);
    }

    public int number(String section, String key, int fallback) {
        String value = sections.getOrDefault(section, Map.of()).get(key);
        if (value == null || value.isBlank()) return fallback;
        int number = Integer.parseInt(value);
        if (Math.abs((long) number) > 8192) throw new IllegalArgumentException("原布局坐标越界");
        return number;
    }
}
