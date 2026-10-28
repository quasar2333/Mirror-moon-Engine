package com.ultimate_kevin.mirror_moon_engine.rpg;

import com.ultimate_kevin.mirror_moon_engine.rpg.model.Jx3FacingProfile;
import com.ultimate_kevin.mirror_moon_engine.rpg.model.Jx3StaticMesh;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

class Jx3FacingProfileTest {
    private byte[] original() throws Exception {
        var path = Path.of("examples/acceptance/jx3-original-facing-60.pss");
        assumeTrue(Files.isRegularFile(path), "Restore the private facing PSS before original-source checks");
        var bytes = Files.readAllBytes(path);
        assertEquals("4045a9e2307b3ce030112b7b5dde30a003f5e6530566f1556b5e53e8cc7fa4e1",
                java.util.HexFormat.of().formatHex(java.security.MessageDigest.getInstance("SHA-256").digest(bytes)));
        return bytes;
    }
    @Test void readsTheActiveMeshConstantDimensionsRotationAndOpacityFromTheOriginal() throws Exception {
        var profile = Jx3FacingProfile.read(original());
        assertTrue(profile.meshPath().toLowerCase(java.util.Locale.ROOT).endsWith("j_角色箭头02.mesh"));
        assertEquals(210, profile.sizeX()); assertEquals(200, profile.sizeY()); assertEquals(210, profile.sizeZ());
        assertEquals(-90, profile.rotationY());
        assertEquals(.784314f, profile.color().alpha());
        assertEquals(1, profile.color().red()); assertEquals(1, profile.color().green()); assertEquals(1, profile.color().blue());
    }
    @Test void theOriginalTipStaysAtTheEntityAndTheFanFollowsMinecraftBodyYaw() throws Exception {
        var profile = Jx3FacingProfile.read(original());
        var path = Path.of("examples/acceptance/jx3-original-direction-arrow.mesh");
        assumeTrue(Files.isRegularFile(path));
        var mesh = Jx3StaticMesh.read(Files.readAllBytes(path));
        float units = profile.unitsForLength(mesh, 2);
        var tip = profile.point(mesh.vertex(5), 0, units);
        assertEquals(0, tip.x(), .001); assertEquals(0, tip.z(), .001);
        var far = mesh.vertex(22);
        for (int yaw : new int[]{0, 90, 180, 270}) {
            var point = profile.point(far, yaw, units);
            assertEquals(-Math.sin(Math.toRadians(yaw)) * 2, point.x(), .001);
            assertEquals(Math.cos(Math.toRadians(yaw)) * 2, point.z(), .001);
        }
        assertThrows(IllegalArgumentException.class, () -> profile.unitsForLength(mesh, Float.NaN));
        assertThrows(IllegalArgumentException.class, () -> profile.unitsForLength(mesh, 0));
    }
    @Test void retainsAllFourLayerSizesTranslationsColorsAndUvTimeModes() throws Exception {
        var layers = Jx3FacingProfile.readLayers(original());
        assertEquals(4, layers.size());
        for (int i = 0; i < layers.size(); i++) {
            var layer = layers.get(i);
            assertEquals(1, layer.lifetimeSeconds());
            assertEquals(i == 1, layer.resetUv());
            assertEquals(-90, layer.rotationY());
            assertEquals(i == 3 ? 40 : 210, layer.sizeX());
            assertEquals(i == 3 ? 135 : 210, layer.sizeZ());
            assertEquals(i == 3 ? -373 : 0, layer.translationZ());
        }
        assertEquals(.392157f, layers.get(1).color().alpha());
        assertEquals(.313726f, layers.get(2).color().alpha());
        assertEquals(.588235f, layers.get(3).color().alpha());
        assertEquals(.502464f, layers.get(3).color().green());
        assertEquals(.173083f, layers.get(3).color().blue());
    }
    @Test void percentageDimensionsAndTranslationAgreeWithTheOriginalHorizontalBounds() throws Exception {
        var layers = Jx3FacingProfile.readLayers(original());
        var path = Path.of("examples/acceptance/jx3-original-direction-arrow.mesh");
        assumeTrue(Files.isRegularFile(path));
        var mesh = Jx3StaticMesh.read(Files.readAllBytes(path));
        float minX = Float.POSITIVE_INFINITY, minZ = Float.POSITIVE_INFINITY, maxZ = Float.NEGATIVE_INFINITY;
        for (var layer : layers) for (int i = 0; i < mesh.vertexCount(); i++) {
            var vertex = mesh.vertex(i);
            minX = Math.min(minX, vertex.x() * layer.sizeX() / 100 + layer.translationX());
            minZ = Math.min(minZ, vertex.z() * layer.sizeZ() / 100 + layer.translationZ());
            maxZ = Math.max(maxZ, vertex.z() * layer.sizeZ() / 100 + layer.translationZ());
        }
        // AABBoxMin_X/Min_Z/Max_Z from this original PSEF, before attachment rotation.
        assertEquals(-682.752, minX, .001); assertEquals(-592.456, minZ, .001); assertEquals(341.376, maxZ, .001);
    }
    @Test void theTranslatedOrnamentStaysInFrontOfTheTargetAtEveryBodyYaw() throws Exception {
        var layers = Jx3FacingProfile.readLayers(original());
        var path = Path.of("examples/acceptance/jx3-original-direction-arrow.mesh");
        assumeTrue(Files.isRegularFile(path));
        var mesh = Jx3StaticMesh.read(Files.readAllBytes(path));
        float units = layers.get(0).unitsForLength(mesh, 8);
        for (int yaw : new int[]{0, 90, 180, 270}) {
            double forwardX = -Math.sin(Math.toRadians(yaw)), forwardZ = Math.cos(Math.toRadians(yaw));
            for (int i = 0; i < mesh.vertexCount(); i++) {
                var point = layers.get(3).point(mesh.vertex(i), yaw, units);
                double forward = point.x() * forwardX + point.z() * forwardZ;
                assertTrue(forward > 4.3 && forward < 6, "Original edge ornament must occupy the forward rim, yaw=" + yaw);
            }
        }
    }
    @Test void rejectsTruncatedArchivesAndUnverifiedSectionLayouts() throws Exception {
        var original = original();
        assertThrows(IllegalArgumentException.class, () -> Jx3FacingProfile.read(java.util.Arrays.copyOf(original, original.length - 1)));
        for (int[] change : new int[][]{{4, 0x10032}, {12, 8}, {20, 0}, {24, Integer.MAX_VALUE}, {14453, 0}, {14457, -1}}) {
            var bytes = original.clone();
            ByteBuffer.wrap(bytes).order(ByteOrder.LITTLE_ENDIAN).putInt(change[0], change[1]);
            assertThrows(IllegalArgumentException.class, () -> Jx3FacingProfile.read(bytes));
        }
    }
    @Test void readsTheOriginalThirtyAndNinetyDegreeOrnamentDimensions() throws Exception {
        String root = System.getenv("JX3_MATERIAL_RESOURCES");
        assumeTrue(root != null, "Restore the private original resource directory");
        for (int angle : new int[]{30, 90}) {
            var path = Path.of(root, "data/source/other/hd特效/其他/pss/J_角色箭头面向_" + angle + "°.pss");
            var layers = Jx3FacingProfile.readLayers(Files.readAllBytes(path));
            assertEquals(4, layers.size());
            assertEquals(210, layers.get(0).sizeX()); assertEquals(210, layers.get(0).sizeZ());
            var edge = layers.get(3);
            assertEquals(angle == 30 ? 30 : 50, edge.sizeX());
            assertEquals(angle == 30 ? 70 : 185, edge.sizeZ());
            assertEquals(angle == 30 ? -420 : -320, edge.translationZ());
        }
    }
}
