package com.ultimate_kevin.mirror_moon_engine.rpg.model;

import java.nio.charset.Charset;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;

/** Original MDL-referenced bone-name tree. Spaces inside bone names are significant. */
public final class Jx3BoneHierarchy {
    public record Bone(String name, int parent, List<Integer> children) {
        public Bone { children = List.copyOf(children); }
    }
    private final List<Bone> bones;
    private final HashMap<String, Integer> names;
    private final List<String> sourceTrailer;
    private Jx3BoneHierarchy(List<Bone> bones, HashMap<String, Integer> names, List<String> sourceTrailer) {
        this.bones = List.copyOf(bones); this.names = new HashMap<>(names);
        this.sourceTrailer = List.copyOf(sourceTrailer);
    }
    public List<Bone> bones() { return bones; }
    /** Two original metadata lines; their application semantics remain unassigned. */
    public List<String> sourceTrailer() { return sourceTrailer; }
    /** The source animation stores lower-case names; the MDL tree retains their original case. */
    public int index(String name) { return names.getOrDefault(key(name), -1); }
    public static Jx3BoneHierarchy read(byte[] original) {
        if (original.length < 3 || original.length > 1024 * 1024) throw invalid("原骨骼树大小无效");
        var lines = new String(original, Charset.forName("GB18030")).lines().filter(line -> !line.isBlank()).toList();
        if (lines.isEmpty()) throw invalid("原骨骼树缺少数据");
        final int count;
        try { count = Integer.parseInt(lines.get(0).trim()); }
        catch (NumberFormatException failure) { throw invalid("原骨骼树数量无效"); }
        if (count < 1 || count > 4096 || lines.size() != count + 1 && lines.size() != count + 3)
            throw invalid("原骨骼树行数无效");
        var trailer = lines.subList(count + 1, lines.size());
        if (!trailer.isEmpty() && !trailer.equals(List.of("1", "0"))) throw invalid("未核实的原骨骼树附加数据");
        var entries = new ArrayList<String[]>(); var names = new HashMap<String, Integer>();
        for (int i = 0; i < count; i++) {
            // The original text uses at least two spaces (or tabs) between names,
            // while names such as "Bip01 L Finger0" contain single spaces.
            String[] row = lines.get(i + 1).strip().split("(?: {2,}|\\t+)");
            if (row[0].isBlank() || names.putIfAbsent(key(row[0]), i) != null) throw invalid("原骨骼树名称重复");
            entries.add(row);
        }
        int[] parents = new int[count]; java.util.Arrays.fill(parents, -1);
        var children = new ArrayList<List<Integer>>();
        for (int i = 0; i < count; i++) {
            var row = entries.get(i); var childIndices = new ArrayList<Integer>(); var seen = new HashSet<Integer>();
            for (int j = 1; j < row.length; j++) {
                Integer child = names.get(key(row[j]));
                if (child == null || child == i || !seen.add(child) || parents[child] != -1)
                    throw invalid("原骨骼树子节点无效");
                parents[child] = i; childIndices.add(child);
            }
            children.add(childIndices);
        }
        int roots = 0;
        for (int i = 0; i < count; i++) {
            if (parents[i] == -1) roots++;
            int at = i; var visited = new HashSet<Integer>();
            while (at != -1) {
                if (!visited.add(at)) throw invalid("原骨骼树存在循环");
                at = parents[at];
            }
        }
        if (roots != 1) throw invalid("原骨骼树根节点数量无效");
        var bones = new ArrayList<Bone>();
        for (int i = 0; i < count; i++) bones.add(new Bone(entries.get(i)[0], parents[i], children.get(i)));
        return new Jx3BoneHierarchy(bones, names, trailer);
    }
    private static String key(String name) { return name.toLowerCase(Locale.ROOT); }
    private static IllegalArgumentException invalid(String message) { return new IllegalArgumentException(message); }
}
