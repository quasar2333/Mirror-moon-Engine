package com.ultimate_kevin.mirror_moon_engine.rpg.model;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.ArrayList;
import java.util.List;

/** Reads the two verified static MESH profiles from original selection/area assets.
 * Original vertices, UVs and triangle indices are retained. Other attributes
 * remain opaque; this is not a skeleton, particle or native material emulator.
 */
public final class Jx3StaticMesh {
    public record Vertex(float x, float y, float z, float u, float v, float w) {}
    private final List<Vertex> vertices;
    private final int[] indices;

    private Jx3StaticMesh(List<Vertex> vertices, int[] indices) {
        this.vertices = List.copyOf(vertices);
        this.indices = indices.clone();
    }
    public int vertexCount() { return vertices.size(); }
    public int triangleCount() { return indices.length / 3; }
    public Vertex vertex(int index) { return vertices.get(index); }
    public int index(int offset) { return indices[offset]; }

    /** Interpolate retained source positions/UVs before a curved projection; no artwork is replaced. */
    public Jx3StaticMesh subdivide(int steps) {
        if (steps < 1 || steps > 32) throw invalid("模型细分数量无效");
        var points = new ArrayList<Vertex>();
        var faces = new ArrayList<Integer>();
        for (int triangle = 0; triangle < triangleCount(); triangle++) {
            var a = vertex(index(triangle * 3));
            var b = vertex(index(triangle * 3 + 1));
            var c = vertex(index(triangle * 3 + 2));
            int[][] grid = new int[steps + 1][];
            for (int i = 0; i <= steps; i++) {
                grid[i] = new int[steps - i + 1];
                for (int j = 0; j <= steps - i; j++) {
                    float wb = i / (float) steps, wc = j / (float) steps, wa = 1 - wb - wc;
                    grid[i][j] = points.size();
                    points.add(new Vertex(a.x()*wa+b.x()*wb+c.x()*wc, a.y()*wa+b.y()*wb+c.y()*wc,
                            a.z()*wa+b.z()*wb+c.z()*wc, a.u()*wa+b.u()*wb+c.u()*wc,
                            a.v()*wa+b.v()*wb+c.v()*wc, a.w()*wa+b.w()*wb+c.w()*wc));
                }
            }
            for (int i = 0; i < steps; i++) for (int j = 0; j < steps - i; j++) {
                faces.add(grid[i][j]); faces.add(grid[i+1][j]); faces.add(grid[i][j+1]);
                if (j < steps - i - 1) { faces.add(grid[i+1][j]); faces.add(grid[i+1][j+1]); faces.add(grid[i][j+1]); }
            }
        }
        return new Jx3StaticMesh(points, faces.stream().mapToInt(Integer::intValue).toArray());
    }

    public static Jx3StaticMesh read(byte[] original) {
        if (original.length < 276 || original.length > 4 * 1024 * 1024)
            throw invalid("模型大小无效");
        var b = ByteBuffer.wrap(original).order(ByteOrder.LITTLE_ENDIAN);
        if (b.getInt(84) != 0x4d455348 || b.getInt(88) != original.length)
            throw invalid("模型标识或长度无效");
        int flags = b.getInt(92), count = b.getInt(144), triangles = b.getInt(148);
        boolean compressed = flags == 0xe0000000;
        if ((!compressed && flags != 2) || b.getInt(140) != 1 || b.getInt(152) != 1
                || count < 3 || count > 4096 || triangles < 1 || triangles > 8192)
            throw invalid("未核实的模型格式或数量");
        int positions = b.getInt(156), normals = b.getInt(160), extra = b.getInt(164);
        int uv = b.getInt(168), indices = b.getInt(180), subsets = b.getInt(184), tangent = b.getInt(208);
        int endPositions = 276 + (compressed ? 24 + count * 6 : count * 12 + 4);
        int endNormals = endPositions + (compressed ? count * 3 : count * 12 + 4);
        int endTangent = endNormals + (compressed ? count * 4 : 0);
        int endExtra = endTangent + (extra == 0 ? 0 : count * 4);
        int endUv = endExtra + (compressed ? 12 + count * 6 : count * 12 + 4);
        int endIndices = endUv + triangles * 12 + (compressed ? 0 : 4);
        int endSubsets = endIndices + triangles * 2 + (compressed ? 0 : 4);
        if (positions != 276 || normals != endPositions || uv != endExtra || indices != endUv
                || subsets != endIndices || endSubsets != original.length
                || tangent != (compressed ? endNormals : 0) || (extra != 0 && extra != endTangent)
                || b.getInt(172) != 0 || b.getInt(176) != 0)
            throw invalid("模型数据越界、重叠或出现未核实通道");
        if (!compressed) {
            // The verified uncompressed profile terminates each stream with
            // FFFFFFFF. These are sentinels, not invented CRC values.
            for (int end : new int[]{endPositions, endNormals, endUv, endIndices, endSubsets})
                if (b.getInt(end - 4) != -1) throw invalid("原模型通道结束标记损坏");
        }
        var vertices = new ArrayList<Vertex>(count);
        float[] low = new float[3], high = new float[3], scale = new float[3];
        if (compressed) {
            for (int axis = 0; axis < 3; axis++) {
                low[axis] = finite(b.getFloat(positions + axis * 4));
                high[axis] = finite(b.getFloat(positions + 12 + axis * 4));
                scale[axis] = finite(b.getFloat(uv + axis * 4));
                if (high[axis] < low[axis] || scale[axis] < 0) throw invalid("原模型压缩范围无效");
            }
        }
        for (int i = 0; i < count; i++) {
            float[] p = new float[3], t = new float[3];
            for (int axis = 0; axis < 3; axis++) {
                if (compressed) {
                    int position = Short.toUnsignedInt(b.getShort(positions + 24 + i * 6 + axis * 2));
                    int texcoord = Short.toUnsignedInt(b.getShort(uv + 12 + i * 6 + axis * 2));
                    // 32700/65400 are also present beside the normal packing
                    // constants in the signed original KG3DEngine binary.
                    p[axis] = finite(low[axis] + (high[axis] - low[axis]) * (position / 65400f));
                    t[axis] = finite(scale[axis] * ((texcoord - 32700) / 32700f));
                } else {
                    p[axis] = finite(b.getFloat(positions + i * 12 + axis * 4));
                    t[axis] = finite(b.getFloat(uv + i * 12 + axis * 4));
                }
            }
            vertices.add(new Vertex(p[0], p[1], p[2], t[0], t[1], t[2]));
        }
        int[] faces = new int[triangles * 3];
        for (int i = 0; i < faces.length; i++) {
            faces[i] = b.getInt(indices + i * 4);
            if (faces[i] < 0 || faces[i] >= count) throw invalid("原模型三角面引用越界");
        }
        return new Jx3StaticMesh(vertices, faces);
    }

    private static float finite(float value) {
        if (!Float.isFinite(value) || Math.abs(value) > 1_000_000) throw invalid("原模型坐标无效");
        return value;
    }
    private static IllegalArgumentException invalid(String reason) {
        return new IllegalArgumentException(reason);
    }
}
