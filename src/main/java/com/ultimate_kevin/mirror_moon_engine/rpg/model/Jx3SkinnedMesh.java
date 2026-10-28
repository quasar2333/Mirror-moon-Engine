package com.ultimate_kevin.mirror_moon_engine.rpg.model;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.charset.Charset;
import java.util.ArrayList;
import java.util.BitSet;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;

/** Original compressed skinned MESH profile, verified against body parts and four MetaFace heads.
 * Packed normals/tangents, colors and all three source bone matrices are retained;
 * their native shader/animation semantics are not inferred by this reader.
 */
public final class Jx3SkinnedMesh {
    public record Texcoord(float u, float v, float w) {}
    public record Vertex(float x, float y, float z, float u, float v, float w,
                         int packedNormal, int packedTangent, Integer color, Integer secondColor,
                         Texcoord secondTexcoord, Texcoord thirdTexcoord) {}
    public record Influence(int vertex, float weight) {}
    public static final class Matrix {
        private final float[] values;
        private Matrix(float[] values) { this.values = values.clone(); }
        public float get(int index) { return values[index]; }
        public float[] values() { return values.clone(); }
    }
    /** Older exports contain a second 64-byte bone block with non-matrix data. */
    public static final class LegacyBoneData {
        private final byte[] bytes;
        private LegacyBoneData(byte[] bytes) { this.bytes = bytes.clone(); }
        public byte[] bytes() { return bytes.clone(); }
    }
    public record Bone(String name, String parent, List<String> children,
                       List<Matrix> matrices, List<Influence> influences, LegacyBoneData legacyData) {
        public Bone { children = List.copyOf(children); matrices = List.copyOf(matrices); influences = List.copyOf(influences); }
    }
    public record Socket(String name, String bone, Matrix matrix) {}
    private record Span(String name, int start, int size) {}
    private final List<Vertex> vertices;
    private final int[] indices;
    private final int[] subsets;
    private final int subsetCount;
    private final List<Bone> bones;
    private final List<Socket> sockets;

    private Jx3SkinnedMesh(List<Vertex> vertices, int[] indices, int[] subsets, int subsetCount,
                           List<Bone> bones, List<Socket> sockets) {
        this.vertices = List.copyOf(vertices); this.indices = indices.clone(); this.subsets = subsets.clone();
        this.subsetCount = subsetCount; this.bones = List.copyOf(bones); this.sockets = List.copyOf(sockets);
    }
    public int vertexCount() { return vertices.size(); }
    public int triangleCount() { return subsets.length; }
    public int subsetCount() { return subsetCount; }
    public Vertex vertex(int index) { return vertices.get(index); }
    public int index(int offset) { return indices[offset]; }
    public int subset(int triangle) { return subsets[triangle]; }
    public List<Bone> bones() { return bones; }
    public List<Socket> sockets() { return sockets; }

    public static Jx3SkinnedMesh read(byte[] original) {
        if (original.length < 276 || original.length > 32 * 1024 * 1024) throw invalid("蒙皮模型大小无效");
        var b = ByteBuffer.wrap(original).order(ByteOrder.LITTLE_ENDIAN);
        if (b.getInt(84) != 0x4d455348 || b.getInt(88) != original.length
                || b.getInt(92) != 0xe4000000 && b.getInt(92) != 0xe0000000
                || b.getInt(140) != 1) throw invalid("未核实的蒙皮模型格式");
        int count = b.getInt(144), triangles = b.getInt(148), subsetCount = b.getInt(152);
        if (count < 3 || count > 262144 || triangles < 1 || triangles > 1048576 || subsetCount < 1 || subsetCount > 4096)
            throw invalid("蒙皮模型数量无效");
        for (int field : new int[]{192, 196, 200, 204, 212, 216, 224, 228, 232, 236, 240, 244, 248, 252, 256, 260, 264, 268, 272})
            if (b.getInt(field) != 0) throw invalid("蒙皮模型出现未核实通道");
        int position = b.getInt(156), normal = b.getInt(160), color = b.getInt(164), uv = b.getInt(168);
        int secondUv = b.getInt(172), thirdUv = b.getInt(176);
        int index = b.getInt(180), subset = b.getInt(184), skin = b.getInt(188), tangent = b.getInt(208), secondColor = b.getInt(220);
        var spans = new ArrayList<Span>();
        add(spans, "position", position, 24 + count * 6, original.length);
        add(spans, "normal", normal, count * 3, original.length);
        add(spans, "uv", uv, 12 + count * 6, original.length);
        if (secondUv != 0) add(spans, "secondUv", secondUv, 12 + count * 6, original.length);
        if (thirdUv != 0) add(spans, "thirdUv", thirdUv, 12 + count * 6, original.length);
        add(spans, "index", index, triangles * 12, original.length);
        add(spans, "subset", subset, triangles * 2, original.length);
        add(spans, "tangent", tangent, count * 4, original.length);
        if (color != 0) add(spans, "color", color, count * 4, original.length);
        if (secondColor != 0) add(spans, "secondColor", secondColor, count * 4, original.length);
        if (position != 276 || skin < 276 || skin >= original.length) throw invalid("蒙皮模型通道偏移无效");
        int skinEnd = original.length;
        for (var span : spans) if (span.start > skin) skinEnd = Math.min(skinEnd, span.start);
        var cursor = new Cursor(b, skin, skinEnd);
        int boneCount = cursor.count(1024);
        if (boneCount == 0) throw invalid("蒙皮模型缺少骨骼");
        var bones = new ArrayList<Bone>();
        boolean legacy = b.getInt(92) == 0xe0000000;
        var names = new HashSet<String>();
        double[] sums = new double[count];
        for (int i = 0; i < boneCount; i++) {
            String name = cursor.name(), parent = cursor.name();
            if (name.isBlank() || !names.add(name) || name.equals(parent)) throw invalid("蒙皮骨骼重名或自引用");
            int childCount = cursor.count(1024);
            var children = new ArrayList<String>();
            for (int child = 0; child < childCount; child++) children.add(cursor.name());
            if (children.stream().anyMatch(String::isBlank) || new HashSet<>(children).size() != childCount || children.contains(name))
                throw invalid("蒙皮骨骼子节点无效");
            var matrices = legacy ? List.of(cursor.matrix()) : List.of(cursor.matrix(), cursor.matrix(), cursor.matrix());
            LegacyBoneData legacyData = legacy ? new LegacyBoneData(cursor.bytes(64)) : null;
            int influenceCount = cursor.count(count);
            int[] affected = new int[influenceCount];
            var seen = new BitSet(count);
            for (int j = 0; j < influenceCount; j++) {
                int vertex = cursor.integer();
                if (vertex < 0 || vertex >= count || seen.get(vertex)) throw invalid("蒙皮权重顶点无效");
                seen.set(vertex); affected[j] = vertex;
            }
            var influences = new ArrayList<Influence>();
            for (int j = 0; j < influenceCount; j++) {
                float weight = cursor.number();
                // Original exports contain tiny negative float residuals; retain their exact values.
                if (weight < -.000001f || weight > 1.000001f) throw invalid("原蒙皮权重超出范围");
                influences.add(new Influence(affected[j], weight)); sums[affected[j]] += weight;
            }
            bones.add(new Bone(name, parent, children, matrices, influences, legacyData));
        }
        for (double sum : sums) if (Math.abs(sum - 1) > .0001) throw invalid("蒙皮权重缺失或重复");
        var parents = new HashMap<String, String>();
        for (var bone : bones) parents.put(bone.name, bone.parent);
        for (var bone : bones) {
            var visited = new HashSet<String>();
            String name = bone.name;
            while (parents.containsKey(name)) {
                if (!visited.add(name)) throw invalid("蒙皮骨骼层级循环");
                name = parents.get(name);
            }
        }
        int socketCount = cursor.count(4096);
        var sockets = new ArrayList<Socket>();
        names.clear();
        for (int i = 0; i < socketCount; i++) {
            String name = cursor.name(), bone = cursor.name();
            if (name.isBlank() || bone.isBlank() || !names.add(name)) throw invalid("蒙皮插槽无效");
            sockets.add(new Socket(name, bone, cursor.matrix()));
        }
        add(spans, "skin", skin, cursor.position - skin, original.length);
        spans.sort(Comparator.comparingInt(Span::start));
        for (int i = 0; i < spans.size(); i++) {
            var span = spans.get(i);
            int next = i + 1 < spans.size() ? spans.get(i + 1).start : original.length;
            int remaining = next - span.start - span.size;
            if (remaining != 0 && (remaining != 4 || b.getInt(next - 4) != -1))
                throw invalid("蒙皮模型通道重叠、缺失或结束标记损坏：" + span.name);
        }
        float[] low = new float[3], high = new float[3];
        float[] scale = uvScale(b, uv), secondScale = secondUv == 0 ? null : uvScale(b, secondUv);
        float[] thirdScale = thirdUv == 0 ? null : uvScale(b, thirdUv);
        for (int axis = 0; axis < 3; axis++) {
            low[axis] = finite(b.getFloat(position + axis * 4)); high[axis] = finite(b.getFloat(position + 12 + axis * 4));
            if (low[axis] > high[axis]) throw invalid("蒙皮压缩范围无效");
        }
        var vertices = new ArrayList<Vertex>();
        for (int i = 0; i < count; i++) {
            float[] xyz = new float[3], tex = new float[3];
            for (int axis = 0; axis < 3; axis++) {
                int p = Short.toUnsignedInt(b.getShort(position + 24 + i * 6 + axis * 2));
                int t = Short.toUnsignedInt(b.getShort(uv + 12 + i * 6 + axis * 2));
                xyz[axis] = finite(low[axis] + (high[axis] - low[axis]) * (p / 65400f));
                tex[axis] = finite(scale[axis] * ((t - 32700) / 32700f));
            }
            int packedNormal = Byte.toUnsignedInt(b.get(normal + i * 3)) | Byte.toUnsignedInt(b.get(normal + i * 3 + 1)) << 8
                    | Byte.toUnsignedInt(b.get(normal + i * 3 + 2)) << 16;
            vertices.add(new Vertex(xyz[0], xyz[1], xyz[2], tex[0], tex[1], tex[2], packedNormal, b.getInt(tangent + i * 4),
                    color == 0 ? null : b.getInt(color + i * 4), secondColor == 0 ? null : b.getInt(secondColor + i * 4),
                    secondUv == 0 ? null : texcoord(b, secondUv, secondScale, i),
                    thirdUv == 0 ? null : texcoord(b, thirdUv, thirdScale, i)));
        }
        int[] indices = new int[triangles * 3], subsets = new int[triangles];
        for (int i = 0; i < indices.length; i++) {
            indices[i] = b.getInt(index + i * 4);
            if (indices[i] < 0 || indices[i] >= count) throw invalid("蒙皮模型三角面顶点越界");
        }
        for (int i = 0; i < triangles; i++) {
            subsets[i] = Short.toUnsignedInt(b.getShort(subset + i * 2));
            if (subsets[i] >= subsetCount) throw invalid("蒙皮模型材质分组越界");
        }
        return new Jx3SkinnedMesh(vertices, indices, subsets, subsetCount, bones, sockets);
    }

    private static float[] uvScale(ByteBuffer source, int offset) {
        float[] scale = new float[3];
        for (int i = 0; i < 3; i++) {
            scale[i] = finite(source.getFloat(offset + i * 4));
            if (scale[i] < 0) throw invalid("蒙皮贴图坐标压缩范围无效");
        }
        return scale;
    }
    private static Texcoord texcoord(ByteBuffer source, int offset, float[] scale, int vertex) {
        float[] values = new float[3];
        for (int i = 0; i < 3; i++)
            values[i] = finite(scale[i] * ((Short.toUnsignedInt(source.getShort(offset + 12 + vertex * 6 + i * 2)) - 32700) / 32700f));
        return new Texcoord(values[0], values[1], values[2]);
    }

    private static void add(List<Span> spans, String name, int start, int size, int limit) {
        if (start < 276 || size < 0 || (long) start + size > limit) throw invalid("蒙皮模型数据越界：" + name);
        spans.add(new Span(name, start, size));
    }
    private static final class Cursor {
        private final ByteBuffer source;
        private final int limit;
        private int position;
        private Cursor(ByteBuffer source, int position, int limit) { this.source = source; this.position = position; this.limit = limit; }
        private void require(int size) { if (size < 0 || (long) position + size > limit) throw invalid("蒙皮骨骼数据截断"); }
        private int integer() { require(4); int n = source.getInt(position); position += 4; return n; }
        private int count(int maximum) { int n = integer(); if (n < 0 || n > maximum) throw invalid("蒙皮骨骼数据数量无效"); return n; }
        private float number() { require(4); float n = finite(source.getFloat(position)); position += 4; return n; }
        private byte[] bytes(int count) {
            require(count); byte[] bytes = new byte[count];
            for (int i = 0; i < count; i++) bytes[i] = source.get(position + i);
            position += count; return bytes;
        }
        private String name() {
            require(30); byte[] bytes = new byte[30];
            for (int i = 0; i < bytes.length; i++) bytes[i] = source.get(position + i);
            position += 30;
            int length = 0; while (length < bytes.length && bytes[length] != 0) length++;
            if (length == bytes.length) throw invalid("原骨骼名称未结束");
            return new String(bytes, 0, length, Charset.forName("GB18030"));
        }
        private Matrix matrix() { float[] values = new float[16]; for (int i = 0; i < 16; i++) values[i] = number(); return new Matrix(values); }
    }
    private static float finite(float value) {
        if (!Float.isFinite(value) || Math.abs(value) > 1000000) throw invalid("原蒙皮模型数值无效");
        return value;
    }
    private static IllegalArgumentException invalid(String message) { return new IllegalArgumentException(message); }
}
