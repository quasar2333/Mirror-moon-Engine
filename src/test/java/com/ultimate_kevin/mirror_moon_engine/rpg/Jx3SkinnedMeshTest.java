package com.ultimate_kevin.mirror_moon_engine.rpg;

import com.ultimate_kevin.mirror_moon_engine.rpg.model.Jx3SkinnedMesh;
import org.junit.jupiter.api.Test;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.file.Files;
import java.nio.file.Path;
import static org.junit.jupiter.api.Assertions.*;

class Jx3SkinnedMeshTest {
    private static byte[] source(String part) throws Exception {
        Path path = Path.of("examples/acceptance/jx3-original-skin-" + part + ".mesh");
        org.junit.jupiter.api.Assumptions.assumeTrue(Files.isRegularFile(path), "Original model fixture is local only");
        return Files.readAllBytes(path);
    }
    private static ByteBuffer buffer(byte[] data) { return ByteBuffer.wrap(data).order(ByteOrder.LITTLE_ENDIAN); }
    private static int firstWeight(byte[] data) {
        var b = buffer(data); int start = b.getInt(188) + 4;
        int countOffset = start + 64 + b.getInt(start + 60) * 30 + 192;
        return countOffset + 4 + b.getInt(countOffset) * 4;
    }
    @Test void originalEightBodyPartsPreserveGeometryBonesSocketsAndUnitWeightSums() throws Exception {
        for (String part : new String[]{"f2-body", "f2-belt", "f2-leg", "f2-hand", "m2-body", "m2-belt", "m2-leg", "m2-hand"}) {
            byte[] raw = source(part); var mesh = Jx3SkinnedMesh.read(raw); var b = buffer(raw);
            assertEquals(b.getInt(144), mesh.vertexCount()); assertEquals(b.getInt(148), mesh.triangleCount());
            assertEquals(b.getInt(152), mesh.subsetCount());
            double[] weights = new double[mesh.vertexCount()];
            for (var bone : mesh.bones()) {
                assertEquals(3, bone.matrices().size());
                for (var influence : bone.influences()) weights[influence.vertex()] += influence.weight();
            }
            for (double sum : weights) assertEquals(1, sum, .000001, part);
            for (int triangle = 0; triangle < mesh.triangleCount(); triangle++) assertTrue(mesh.subset(triangle) < mesh.subsetCount());
        }
        var body = Jx3SkinnedMesh.read(source("f2-body"));
        assertEquals(2608, body.vertexCount()); assertEquals(3837, body.triangleCount());
        assertEquals(25, body.bones().size()); assertEquals(10, body.sockets().size());
        assertEquals("Bip01 Pelvis", body.bones().get(0).name());
        assertTrue(body.sockets().stream().anyMatch(socket -> socket.name().equals("S_Face") && socket.bone().equals("Bip01 Head")));
    }
    @Test void originalZeroPrefixVariantRetainsBothColorsAndEarlierTangentStream() throws Exception {
        var mesh = Jx3SkinnedMesh.read(source("m2-body"));
        assertEquals(3229, mesh.vertexCount()); assertEquals(28, mesh.bones().size());
        assertNotNull(mesh.vertex(0).color()); assertNotNull(mesh.vertex(0).secondColor());
        assertNull(Jx3SkinnedMesh.read(source("f2-body")).vertex(0).color());
    }
    @Test void originalMetaFaceHeadsPreserveAllThreeTextureCoordinateChannels() throws Exception {
        for (String role : new String[]{"m2", "f2", "m1", "f1"}) {
            byte[] raw = source(role + "-meta-face"); var b = buffer(raw); var mesh = Jx3SkinnedMesh.read(raw);
            assertEquals(b.getInt(144), mesh.vertexCount()); assertEquals(b.getInt(148), mesh.triangleCount());
            assertEquals(7, mesh.subsetCount()); assertEquals(115, mesh.bones().size()); assertTrue(mesh.sockets().isEmpty());
            assertTrue(mesh.bones().stream().anyMatch(bone -> bone.name().equals("Faceroot")));
            for (int i = 0; i < mesh.vertexCount(); i++) {
                var vertex = mesh.vertex(i);
                if (b.getInt(172) == 0) assertNull(vertex.secondTexcoord());
                else {
                    assertNotNull(vertex.secondTexcoord());
                    // The original zero scales retain either sign of floating-point zero.
                    assertEquals(0, vertex.secondTexcoord().u(), 0); assertEquals(0, vertex.secondTexcoord().v(), 0);
                    assertEquals(0, vertex.secondTexcoord().w(), 0);
                }
                if (b.getInt(176) == 0) assertNull(vertex.thirdTexcoord());
                else {
                    assertNotNull(vertex.thirdTexcoord());
                    assertEquals(0, vertex.thirdTexcoord().u(), 0); assertEquals(0, vertex.thirdTexcoord().v(), 0);
                    assertEquals(0, vertex.thirdTexcoord().w(), 0);
                }
            }
        }
    }
    @Test void additionalTextureCoordinatesStillRejectOverlapAndNonFiniteScale() throws Exception {
        byte[] overlap = source("m2-meta-face"); var b = buffer(overlap); b.putInt(172, b.getInt(168));
        assertThrows(IllegalArgumentException.class, () -> Jx3SkinnedMesh.read(overlap));
        byte[] nonFinite = source("m1-meta-face"); b = buffer(nonFinite); b.putFloat(b.getInt(176), Float.NaN);
        assertThrows(IllegalArgumentException.class, () -> Jx3SkinnedMesh.read(nonFinite));
    }
    @Test void originalHdHairUsesTheSamePackedChannelsWithTheOlderProfileFlag() throws Exception {
        for (String role : new String[]{"m2", "f2"}) {
            byte[] raw = source(role + "-hair"); var b = buffer(raw); var mesh = Jx3SkinnedMesh.read(raw);
            assertEquals(0xe0000000, b.getInt(92)); assertEquals(b.getInt(144), mesh.vertexCount());
            assertEquals(b.getInt(148), mesh.triangleCount()); assertEquals(2, mesh.subsetCount());
            assertFalse(mesh.bones().isEmpty());
            for (var bone : mesh.bones()) {
                assertEquals(1, bone.matrices().size()); assertNotNull(bone.legacyData());
                byte[] legacy = bone.legacyData().bytes(); assertEquals(64, legacy.length);
                legacy[0] ^= 1; assertNotEquals(legacy[0], bone.legacyData().bytes()[0]);
            }
            int first = b.getInt(188) + 4;
            int extra = first + 64 + b.getInt(first + 60) * 30 + 64;
            assertArrayEquals(java.util.Arrays.copyOfRange(raw, extra, extra + 64), mesh.bones().get(0).legacyData().bytes());
            double[] sums = new double[mesh.vertexCount()];
            for (var bone : mesh.bones()) for (var influence : bone.influences()) sums[influence.vertex()] += influence.weight();
            for (double sum : sums) assertEquals(1, sum, .000001);
        }
    }
    @Test void matrixAndBoneCollectionsCannotBeChangedByPreviewCallers() throws Exception {
        var mesh = Jx3SkinnedMesh.read(source("f2-body")); var bone = mesh.bones().get(0);
        assertThrows(UnsupportedOperationException.class, () -> mesh.bones().clear());
        assertThrows(UnsupportedOperationException.class, () -> bone.children().clear());
        float value = bone.matrices().get(0).get(0); float[] exported = bone.matrices().get(0).values(); exported[0] = 999;
        assertEquals(value, bone.matrices().get(0).get(0));
    }
    @Test void malformedLengthAndOverlappingChannelsAreRejected() throws Exception {
        byte[] raw = source("f2-body");
        assertThrows(IllegalArgumentException.class, () -> Jx3SkinnedMesh.read(java.util.Arrays.copyOf(raw, raw.length - 1)));
        byte[] changed = raw.clone(); buffer(changed).putInt(168, buffer(changed).getInt(160));
        assertThrows(IllegalArgumentException.class, () -> Jx3SkinnedMesh.read(changed));
    }
    @Test void invalidVertexAndMaterialReferencesAreRejected() throws Exception {
        byte[] raw = source("f2-body"); var b = buffer(raw); b.putInt(b.getInt(180), b.getInt(144));
        assertThrows(IllegalArgumentException.class, () -> Jx3SkinnedMesh.read(raw));
        byte[] material = source("f2-body"); b = buffer(material); b.putShort(b.getInt(184), (short)b.getInt(152));
        assertThrows(IllegalArgumentException.class, () -> Jx3SkinnedMesh.read(material));
    }
    @Test void nonFiniteAndMissingOriginalWeightsAreRejected() throws Exception {
        byte[] raw = source("f2-body"); buffer(raw).putFloat(firstWeight(raw), Float.NaN);
        assertThrows(IllegalArgumentException.class, () -> Jx3SkinnedMesh.read(raw));
        byte[] missing = source("f2-body"); buffer(missing).putFloat(firstWeight(missing), 0);
        assertThrows(IllegalArgumentException.class, () -> Jx3SkinnedMesh.read(missing));
    }
    @Test void damagedStreamSentinelIsRejected() throws Exception {
        byte[] raw = source("f2-body"); var b = buffer(raw); b.putInt(b.getInt(160) - 4, 0);
        assertThrows(IllegalArgumentException.class, () -> Jx3SkinnedMesh.read(raw));
    }
    @Test void aBoneCannotParentItself() throws Exception {
        byte[] raw = source("f2-body"); int start = buffer(raw).getInt(188) + 4;
        System.arraycopy(raw, start, raw, start + 30, 30);
        assertThrows(IllegalArgumentException.class, () -> Jx3SkinnedMesh.read(raw));
    }
}
