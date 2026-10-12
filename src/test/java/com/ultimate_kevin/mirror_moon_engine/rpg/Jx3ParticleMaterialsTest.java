package com.ultimate_kevin.mirror_moon_engine.rpg;

import com.ultimate_kevin.mirror_moon_engine.rpg.model.Jx3ParticleMaterials;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.file.*;
import java.util.*;
import org.junit.jupiter.api.*;
import static org.junit.jupiter.api.Assertions.*;

class Jx3ParticleMaterialsTest {
    private Path root;
    private static final String GOLD = "data/source/other/hd特效/其他/pss/x_选中角色ui_mb.pss";
    private static final String CIRCLE = "data/source/other/hd特效/其他/pss/T_提示圈圆_6尺红.pss";
    private byte[] definition(String name) {
        try { return Files.readAllBytes(root.resolve(name)); }
        catch (Exception failure) { throw new IllegalArgumentException(failure); }
    }
    private List<Jx3ParticleMaterials.Material> read(String name) throws Exception {
        return Jx3ParticleMaterials.read(Files.readAllBytes(root.resolve(name)), this::definition);
    }
    private Jx3ParticleMaterials.Parameter parameter(Jx3ParticleMaterials.Material material, String name) {
        return material.parameters.stream().filter(p -> p.name().equals(name)).findFirst().orElseThrow();
    }
    @BeforeEach void requireLocalOriginalFiles() {
        String folder = System.getenv("JX3_MATERIAL_RESOURCES");
        Assumptions.assumeTrue(folder != null, "原素材不上传；设置JX3_MATERIAL_RESOURCES后重跑原文件检查，缺素材不算通过");
        root = Path.of(folder);
        Assumptions.assumeTrue(Files.isRegularFile(root.resolve(GOLD)) && Files.isRegularFile(root.resolve(CIRCLE)));
    }

    @Test void readsBothActualHeadersAndPreservesTheOriginalFloatBitsAndSpacedNames() throws Exception {
        var gold = read(GOLD);
        assertEquals(2, gold.size());
        var first = gold.get(0);
        assertEquals(2, first.headerVariant); assertEquals(316, first.recordStart); assertEquals(2308, first.staticBytes);
        assertEquals(List.of(180f), parameter(first, "通道UV旋转").values());
        assertEquals(List.of(0f, 0f), parameter(first, "通道UV速度 ").values());
        assertEquals(180f, ByteBuffer.wrap(first.originalConstants()).order(ByteOrder.LITTLE_ENDIAN).getFloat(96));
        var circle = read(CIRCLE).get(0);
        assertEquals(3, circle.headerVariant); assertEquals(336, circle.recordStart); assertEquals(1808, circle.staticBytes);
        assertEquals(List.of(-90f), parameter(circle, "UV旋转").values());
        assertEquals(List.of(0f, .01f), parameter(circle, "UV偏移").values());
    }

    @Test void keepsActualHdrValuesAndLeavesTheMaterialAnimationSuffixUninterpreted() throws Exception {
        var material = read("data/source/other/hd特效/其他/pss/T_提示圈扇_6尺红.pss").stream()
                .filter(m -> m.uninterpretedSuffix().length == 756).findFirst().orElseThrow();
        assertEquals(2596, material.staticBytes);
        assertEquals(List.of(50f), parameter(material, "亮度").values());
        assertEquals(List.of(4f, 1f), parameter(material, "通道UV缩放").values());
        var ball = read("data/source/other/hd特效/其他/pss/Y_预警球形5M_01.pss");
        assertEquals(30f, parameter(ball.get(0), "轮廓光强度&颜色").values().get(3));
    }

    @Test void registerOnlyOriginalDefinitionsHaveNoInventedOffsetsAndReturnedBuffersCannotMutateCachedData() throws Exception {
        var old = read("data/source/other/hd特效/其他/pss/J_角色箭头面向.pss").get(0);
        assertFalse(old.constantOffsetsVerified()); assertNull(old.originalConstants());
        assertTrue(old.parameters.stream().anyMatch(p -> p.kind() != Jx3ParticleMaterials.Kind.Texture && p.sourceOffset() == -1));
        var gold = read(GOLD).get(0);
        byte[] first = gold.originalConstants(); first[0] = 7;
        assertEquals(0, gold.originalConstants()[0]);
        byte[] state = gold.uninterpretedRenderState(); state[0] = 0;
        assertEquals(2, gold.uninterpretedRenderState()[0]);
        assertThrows(UnsupportedOperationException.class, () -> parameter(gold, "通道UV旋转").values().set(0, 0f));
    }

    @Test void readsAll230OriginalMaterialSectionsAcrossThe23LocallyExtractedFiles() throws Exception {
        int files = 0, materials = 0, suffixes = 0;
        var variants = new HashSet<Integer>();
        try (var paths = Files.walk(root)) {
            for (var path : paths.filter(p -> p.toString().toLowerCase(Locale.ROOT).endsWith(".pss")).toList()) {
                files++;
                for (var material : Jx3ParticleMaterials.read(Files.readAllBytes(path), this::definition)) {
                    materials++; variants.add(material.headerVariant);
                    if (material.uninterpretedSuffix().length > 0) suffixes++;
                    assertEquals(152, material.uninterpretedRenderState().length);
                    for (var p : material.parameters) for (var value : p.values()) assertTrue(Float.isFinite(value));
                }
            }
        }
        assertEquals(23, files); assertEquals(230, materials); assertEquals(9, suffixes); assertEquals(Set.of(2, 3), variants);
    }

    @Test void rejectsMalformedContainersUnknownArrayShapesTruncationAndNonfiniteOriginalValues() throws Exception {
        byte[] original = Files.readAllBytes(root.resolve(GOLD));
        var source = ByteBuffer.wrap(original).order(ByteOrder.LITTLE_ENDIAN);
        int offset = source.getInt(32), size = source.getInt(36);
        byte[] block = Arrays.copyOfRange(original, offset, offset + size);
        assertThrows(IllegalArgumentException.class, () -> Jx3ParticleMaterials.instance(Arrays.copyOf(block, block.length - 1), this::definition));
        for (int[] mutation : new int[][]{{0, 13}, {4, Integer.MAX_VALUE}, {8, 1}, {272, 4}, {276, 65}, {288, 1}}) {
            byte[] changed = block.clone(); ByteBuffer.wrap(changed).order(ByteOrder.LITTLE_ENDIAN).putInt(mutation[0], mutation[1]);
            assertThrows(IllegalArgumentException.class, () -> Jx3ParticleMaterials.instance(changed, this::definition));
        }
        byte[] nan = block.clone(); ByteBuffer.wrap(nan).order(ByteOrder.LITTLE_ENDIAN).putFloat(1616, Float.NaN);
        assertThrows(IllegalArgumentException.class, () -> Jx3ParticleMaterials.instance(nan, this::definition));
        byte[] overlap = original.clone(); ByteBuffer.wrap(overlap).order(ByteOrder.LITTLE_ENDIAN).putInt(32, offset + 1);
        assertThrows(IllegalArgumentException.class, () -> Jx3ParticleMaterials.read(overlap, this::definition));
        assertThrows(IllegalArgumentException.class, () -> Jx3ParticleMaterials.read(new byte[15], this::definition));
    }
}
