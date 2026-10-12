package com.ultimate_kevin.mirror_moon_engine.rpg.model;

import com.google.gson.*;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.charset.Charset;
import java.util.*;
import java.util.function.Function;

/** Reads named original material data. Shader formulas and animation remain opaque. */
public final class Jx3ParticleMaterials {
    private static final Charset SOURCE_CHARSET = Charset.forName("GB18030");
    private static final int MAX_CONSTANT_BYTES = 4096;
    public enum Kind {
        Texture(260), Float(4), Float2(8), Color(16);
        final int bytes;
        Kind(int bytes) { this.bytes = bytes; }
    }
    public record Parameter(String name, String register, Kind kind, String texture,
                            List<Float> values, int sourceOffset, boolean overridden) {
        public Parameter { values = List.copyOf(values); }
    }
    public static final class Material {
        public final String sourceMaterial, sourceShader;
        public final int headerVariant, recordStart, staticBytes;
        public final List<Parameter> parameters;
        private final byte[] constants, renderState, suffix;
        private Material(String sourceMaterial, String sourceShader, int variant, int start, int staticBytes,
                         List<Parameter> parameters, byte[] constants, byte[] renderState, byte[] suffix) {
            this.sourceMaterial = sourceMaterial; this.sourceShader = sourceShader;
            this.headerVariant = variant; this.recordStart = start; this.staticBytes = staticBytes;
            this.parameters = List.copyOf(parameters); this.constants = constants;
            this.renderState = renderState; this.suffix = suffix;
        }
        public boolean constantOffsetsVerified() { return constants != null; }
        public byte[] originalConstants() { return constants == null ? null : constants.clone(); }
        public byte[] uninterpretedRenderState() { return renderState.clone(); }
        public byte[] uninterpretedSuffix() { return suffix.clone(); }
    }
    private record Declaration(String name, String register, Kind kind, String texture, List<Float> values, int offset) {}
    private record Override(Kind kind, String texture, List<Float> values) {}
    private Jx3ParticleMaterials() {}

    public static List<Material> read(byte[] pss, Function<String, byte[]> definitions) {
        if (pss == null || pss.length < 16 || pss.length > 32 * 1024 * 1024) throw bad("PSS大小");
        var data = buffer(pss);
        if (data.getInt(0) != 0x00524150) throw bad("PSS标识");
        int version = data.getInt(4), primary = data.getInt(8), count = data.getInt(12);
        if ((version != 0x10001 && version != 0x10032) || count < 1 || count > 256) throw bad("PSS版本或数量");
        int cursor = 16 + count * 12;
        if (primary < cursor || primary > pss.length) throw bad("PSS主体边界");
        var result = new ArrayList<Material>();
        for (int i = 0; i < count; i++) {
            int kind = data.getInt(16 + i * 12), offset = data.getInt(20 + i * 12), size = data.getInt(24 + i * 12);
            if (kind < 0 || kind > 2 || offset != cursor || size < 1 || size > primary - offset) throw bad("PSS分段边界");
            if (kind == 1) result.add(instance(Arrays.copyOfRange(pss, offset, offset + size), definitions));
            cursor = offset + size;
        }
        if (cursor != primary) throw bad("PSS主体不连续");
        return List.copyOf(result);
    }

    public static Material instance(byte[] raw, Function<String, byte[]> definitions) {
        if (raw == null || raw.length < 468 || raw.length > 4 * 1024 * 1024) throw bad("材质长度");
        var data = buffer(raw);
        int variant = data.getInt(272), start = switch (variant) { case 2 -> 316; case 3 -> 336; default -> -1; };
        if (data.getInt(0) != 12 || data.getInt(8) != 0 || start < 0 || raw.length < start + 152) throw bad("材质头部结构");
        long endLong = Integer.toUnsignedLong(data.getInt(4)) + 120;
        if (endLong < start + 152 || endLong > raw.length) throw bad("声明材质边界");
        int end = (int) endLong;
        int[] counts = new int[6];
        for (int i = 0; i < counts.length; i++) {
            counts[i] = data.getInt(276 + i * 4);
            if (counts[i] < 0 || counts[i] > 64) throw bad("材质参数数量");
        }
        if (counts[3] != 0 || counts[4] != 0) throw bad("尚未核实的Float3/Float4数组");
        String materialPath = path(string(raw, 12));
        byte[] definitionBytes = definitions.apply(materialPath);
        if (definitionBytes == null || definitionBytes.length < 1 || definitionBytes.length > 2 * 1024 * 1024) throw bad("材质定义长度");
        JsonObject definition = JsonParser.parseString(new String(definitionBytes, SOURCE_CHARSET)).getAsJsonObject();
        var array = definition.getAsJsonArray("Param");
        if (array == null || array.size() < 1 || array.size() > 256) throw bad("材质定义参数数量");
        var declared = new LinkedHashMap<String, Declaration>();
        var occupied = new BitSet(MAX_CONSTANT_BYTES);
        boolean offsetsVerified = true;
        int highest = 0;
        for (var element : array) {
            var value = element.getAsJsonObject();
            String name = text(value, "Name"), register = text(value, "RegisterName");
            Kind kind;
            try { kind = Kind.valueOf(text(value, "Type")); }
            catch (RuntimeException error) { throw bad("未支持的材质参数类型"); }
            if (declared.containsKey(name)) throw bad("重复材质参数名");
            String texture = null; List<Float> numbers = List.of(); int offset = -1;
            if (kind == Kind.Texture) texture = path(text(value, "Value"));
            else {
                numbers = numbers(value.get("Value"), kind.bytes / 4);
                if (value.has("Offset")) {
                    offset = integer(value.get("Offset"));
                    if (offset < 0 || offset % 4 != 0 || offset > MAX_CONSTANT_BYTES - kind.bytes) throw bad("常量位置越界或未对齐");
                    int nextUsed = occupied.nextSetBit(offset);
                    if (nextUsed >= 0 && nextUsed < offset + kind.bytes) throw bad("常量位置重叠");
                    occupied.set(offset, offset + kind.bytes); highest = Math.max(highest, offset + kind.bytes);
                } else offsetsVerified = false;
            }
            declared.put(name, new Declaration(name, register, kind, texture, numbers, offset));
        }
        int constantSize = definition.has("MaterialLocalParams Cbuffer Size") ? integer(definition.get("MaterialLocalParams Cbuffer Size")) : highest;
        if (constantSize < highest || constantSize > MAX_CONSTANT_BYTES) throw bad("声明常量区长度");
        var overrides = new HashMap<String, Override>();
        int cursor = start;
        Kind[] kinds = {Kind.Texture, Kind.Float, Kind.Float2, Kind.Color};
        int[] decodedCounts = {counts[0], counts[1], counts[2], counts[5]};
        for (int k = 0; k < kinds.length; k++) {
            Kind kind = kinds[k];
            for (int i = 0; i < decodedCounts[k]; i++) {
                if (cursor > end - 152 - 260 - kind.bytes) throw bad("材质参数记录越界");
                String name = string(raw, cursor); cursor += 260;
                var original = declared.get(name);
                if (original == null || original.kind != kind || overrides.containsKey(name)) throw bad("参数名/类型与原定义不匹配");
                String texture = null; var values = new ArrayList<Float>();
                if (kind == Kind.Texture) texture = path(string(raw, cursor));
                else for (int j = 0; j < kind.bytes / 4; j++) {
                    float v = data.getFloat(cursor + j * 4);
                    if (!Float.isFinite(v)) throw bad("原参数不是有限float32");
                    values.add(v);
                }
                cursor += kind.bytes;
                overrides.put(name, new Override(kind, texture, List.copyOf(values)));
            }
        }
        if (cursor != end - 152) throw bad("原参数长度与材质声明不一致");
        byte[] constants = offsetsVerified ? new byte[constantSize] : null;
        var result = new ArrayList<Parameter>();
        for (var original : declared.values()) {
            var override = overrides.get(original.name);
            String texture = override == null ? original.texture : override.texture;
            List<Float> values = override == null ? original.values : override.values;
            if (constants != null && original.kind != Kind.Texture) {
                var destination = buffer(constants);
                for (int i = 0; i < values.size(); i++) destination.putFloat(original.offset + i * 4, values.get(i));
            }
            result.add(new Parameter(original.name, original.register, original.kind, texture, values, original.offset, override != null));
        }
        String shader = path(text(definition.getAsJsonObject("Info"), "Shader"));
        return new Material(materialPath, shader, variant, start, end, result, constants,
                Arrays.copyOfRange(raw, cursor, end), Arrays.copyOfRange(raw, end, raw.length));
    }

    private static ByteBuffer buffer(byte[] bytes) { return ByteBuffer.wrap(bytes).order(ByteOrder.LITTLE_ENDIAN); }
    private static String string(byte[] bytes, int offset) {
        if (offset < 0 || offset > bytes.length - 260) throw bad("原字符串边界");
        int end = offset;
        while (end < offset + 260 && bytes[end] != 0) end++;
        if (end == offset + 260) throw bad("原字符串缺结束标记");
        return new String(bytes, offset, end - offset, SOURCE_CHARSET);
    }
    private static String path(String value) {
        value = value.replace('\\', '/');
        if (value.isEmpty() || value.startsWith("/") || value.contains(":") || Arrays.asList(value.split("/", -1)).contains("..")) throw bad("原引用越出目录");
        return value;
    }
    private static String text(JsonObject object, String key) {
        if (object == null || !object.has(key) || !object.get(key).isJsonPrimitive() || !object.getAsJsonPrimitive(key).isString()) throw bad("原文本字段");
        String value = object.get(key).getAsString();
        if (value.isEmpty()) throw bad("原文本字段为空");
        return value;
    }
    private static int integer(JsonElement value) {
        if (!value.isJsonPrimitive() || !value.getAsJsonPrimitive().isNumber()) throw bad("原整数字段");
        try { return value.getAsBigDecimal().intValueExact(); }
        catch (ArithmeticException error) { throw bad("原整数字段不是有界整数"); }
    }
    private static List<Float> numbers(JsonElement value, int length) {
        if (value == null) throw bad("缺原数值字段");
        JsonArray array = value.isJsonArray() ? value.getAsJsonArray() : new JsonArray();
        if (!value.isJsonArray()) array.add(value);
        if (array.size() != length) throw bad("原数值字段形状");
        var result = new ArrayList<Float>();
        for (var item : array) {
            if (!item.isJsonPrimitive() || !item.getAsJsonPrimitive().isNumber()) throw bad("原数值字段类型");
            float v = item.getAsFloat();
            if (!Float.isFinite(v)) throw bad("原数值不是有限float32");
            result.add(v);
        }
        return List.copyOf(result);
    }
    private static IllegalArgumentException bad(String detail) { return new IllegalArgumentException("原PSS材质无效：" + detail); }
}
