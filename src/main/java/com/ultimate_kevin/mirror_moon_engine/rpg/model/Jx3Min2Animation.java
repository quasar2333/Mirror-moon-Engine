package com.ultimate_kevin.mirror_moon_engine.rpg.model;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.charset.Charset;
import java.util.ArrayList;
import java.util.BitSet;
import java.util.HashSet;
import java.util.List;

/** Original MIN2 animation profile, verified against the F2 normal idle.
 * Header layout, initial NEWRTS transforms, track mapping and packed quaternion
 * scale were checked against the original native loader. Modern ANIM/SKEL files
 * and unverified transform/track types are deliberately rejected.
 */
public final class Jx3Min2Animation {
    public record Vector(float x, float y, float z) {}
    public record Rotation(float x, float y, float z, float w) {}
    public record Pose(Vector translation, Vector scale, Rotation rotation) {}
    public record Bone(String name, int transformType, int track, Pose initial) {}
    private record Track(Rotation[] rotations, Vector[] translations) {}
    private final List<Bone> bones;
    private final List<Track> tracks;
    private final int frameCount;
    private final float frameMillis;
    private final byte[] originalHeader;

    private Jx3Min2Animation(List<Bone> bones, List<Track> tracks, int frameCount, float frameMillis, byte[] originalHeader) {
        this.bones = List.copyOf(bones); this.tracks = List.copyOf(tracks);
        this.frameCount = frameCount; this.frameMillis = frameMillis; this.originalHeader = originalHeader.clone();
    }
    public List<Bone> bones() { return bones; }
    public int trackCount() { return tracks.size(); }
    public int frameCount() { return frameCount; }
    public float frameMillis() { return frameMillis; }
    public float durationMillis() { return (frameCount - 1) * frameMillis; }
    /** Preserve unassigned native header fields without giving them guessed meanings. */
    public byte[] originalHeader() { return originalHeader.clone(); }
    public Pose pose(int boneIndex, int frame) {
        if (frame < 0 || frame >= frameCount) throw new IndexOutOfBoundsException("原动画帧越界");
        var bone = bones.get(boneIndex);
        if (bone.track < 0) return bone.initial;
        var track = tracks.get(bone.track);
        return new Pose(track.translations == null ? bone.initial.translation : track.translations[frame],
                bone.initial.scale, track.rotations[frame]);
    }

    public static Jx3Min2Animation read(byte[] original) {
        if (original.length < 74 || original.length > 16 * 1024 * 1024) throw invalid("原MIN2动画大小无效");
        var source = ByteBuffer.wrap(original).order(ByteOrder.LITTLE_ENDIAN);
        if (source.getInt(0) != 0x324e494d || source.getInt(12) != 13) throw invalid("未核实的原MIN2动画格式");
        int boneCount = source.getInt(46), trackCount = source.getInt(50), frameCount = source.getInt(54);
        float frameMillis = finite(source.getFloat(58));
        if (boneCount < 1 || boneCount > 1024 || trackCount < 0 || trackCount > boneCount
                || frameCount < 1 || frameCount > 4096 || frameMillis <= 0 || frameMillis > 10000)
            throw invalid("原MIN2动画数量或帧间隔无效");
        var cursor = new Cursor(source, 70);
        var names = new ArrayList<String>(); var uniqueNames = new HashSet<String>();
        for (int i = 0; i < boneCount; i++) {
            String name = cursor.name();
            if (name.isBlank() || !uniqueNames.add(name)) throw invalid("原MIN2骨骼名称无效");
            names.add(name);
        }
        var initial = new ArrayList<Pose>(); int[] transformTypes = new int[boneCount];
        for (int i = 0; i < boneCount; i++) {
            int start = cursor.take(60); int type = Byte.toUnsignedInt(source.get(start));
            if (type != 2 && type != 3 && type != 8) throw invalid("未核实的原MIN2初始变换类型");
            transformTypes[i] = type;
            // Native NEWRTS padding and unused components can contain exporter
            // memory. Read only components selected by the actual type.
            Vector translation = vector(source, start + 4);
            Vector scale = type == 3 ? vector(source, start + 16) : new Vector(1, 1, 1);
            if (scale.x <= 0 || scale.y <= 0 || scale.z <= 0) throw invalid("原MIN2动画缩放无效");
            Rotation rotation = type == 8 ? new Rotation(0, 0, 0, 1) : rotation(source, start + 28);
            initial.add(new Pose(translation, scale, rotation));
        }
        int[] mapping = new int[boneCount]; var seenTracks = new BitSet(trackCount);
        for (int i = 0; i < boneCount; i++) {
            int track = cursor.integer();
            if (track < -boneCount || track >= trackCount || track >= 0 && seenTracks.get(track))
                throw invalid("原MIN2动画轨道映射无效");
            if (track >= 0) seenTracks.set(track);
            mapping[i] = track;
        }
        if (seenTracks.cardinality() != trackCount) throw invalid("原MIN2动画轨道未被引用");
        int typesStart = cursor.take(trackCount); int[] trackTypes = new int[trackCount];
        for (int i = 0; i < trackCount; i++) {
            int type = Byte.toUnsignedInt(source.get(typesStart + i));
            if (type != 1 && type != 2) throw invalid("未核实的原MIN2动画轨道类型");
            trackTypes[i] = type;
        }
        var tracks = new ArrayList<Track>();
        for (int type : trackTypes) {
            var rotations = new Rotation[frameCount]; Vector[] translations = type == 2 ? new Vector[frameCount] : null;
            for (int frame = 0; frame < frameCount; frame++) {
                int at = cursor.take(8);
                // Exact constant used by the original signed-short quaternion reader.
                float factor = 1f / 32767f;
                rotations[frame] = validRotation(new Rotation(source.getShort(at) * factor, source.getShort(at + 2) * factor,
                        source.getShort(at + 4) * factor, source.getShort(at + 6) * factor));
            }
            if (translations != null) for (int frame = 0; frame < frameCount; frame++)
                translations[frame] = vector(source, cursor.take(12));
            tracks.add(new Track(rotations, translations));
        }
        if (cursor.integer() != -1 || cursor.position != original.length) throw invalid("原MIN2动画结束标记或长度无效");
        var bones = new ArrayList<Bone>();
        for (int i = 0; i < boneCount; i++) bones.add(new Bone(names.get(i), transformTypes[i], mapping[i], initial.get(i)));
        return new Jx3Min2Animation(bones, tracks, frameCount, frameMillis, java.util.Arrays.copyOf(original, 70));
    }
    private static Vector vector(ByteBuffer source, int offset) {
        return new Vector(finite(source.getFloat(offset)), finite(source.getFloat(offset + 4)), finite(source.getFloat(offset + 8)));
    }
    private static Rotation rotation(ByteBuffer source, int offset) {
        return validRotation(new Rotation(finite(source.getFloat(offset)), finite(source.getFloat(offset + 4)),
                finite(source.getFloat(offset + 8)), finite(source.getFloat(offset + 12))));
    }
    private static Rotation validRotation(Rotation rotation) {
        float norm = rotation.x * rotation.x + rotation.y * rotation.y + rotation.z * rotation.z + rotation.w * rotation.w;
        if (!Float.isFinite(norm) || Math.abs(norm - 1) > .001f) throw invalid("原MIN2动画旋转无效");
        return rotation;
    }
    private static float finite(float value) {
        if (!Float.isFinite(value) || Math.abs(value) > 1000000) throw invalid("原MIN2动画数值无效");
        return value;
    }
    private static final class Cursor {
        private final ByteBuffer source; private int position;
        private Cursor(ByteBuffer source, int position) { this.source = source; this.position = position; }
        private int take(int size) {
            if (size < 0 || (long) position + size > source.limit()) throw invalid("原MIN2动画数据截断");
            int start = position; position += size; return start;
        }
        private int integer() { return source.getInt(take(4)); }
        private String name() {
            int start = take(30), length = 0;
            while (length < 30 && source.get(start + length) != 0) length++;
            if (length == 30) throw invalid("原MIN2骨骼名称未结束");
            byte[] name = new byte[length];
            for (int i = 0; i < length; i++) name[i] = source.get(start + i);
            return new String(name, Charset.forName("GB18030"));
        }
    }
    private static IllegalArgumentException invalid(String message) { return new IllegalArgumentException(message); }
}
