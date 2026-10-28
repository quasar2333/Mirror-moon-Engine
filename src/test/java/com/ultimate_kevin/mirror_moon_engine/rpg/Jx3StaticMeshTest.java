package com.ultimate_kevin.mirror_moon_engine.rpg;

import com.ultimate_kevin.mirror_moon_engine.rpg.model.Jx3StaticMesh;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class Jx3StaticMeshTest {
    @Test void curvedProjectionSubdivisionKeepsTheOriginalTextureDomainAndValidTopology() throws Exception {
        var source=Jx3StaticMesh.read(original("direction-arrow"));var derived=source.subdivide(2);
        assertEquals(source.triangleCount()*4,derived.triangleCount());
        for(int i=0;i<derived.triangleCount()*3;i++)assertTrue(derived.index(i)>=0&&derived.index(i)<derived.vertexCount());
        for(int i=0;i<derived.vertexCount();i++) {
            assertTrue(derived.vertex(i).u()>=0&&derived.vertex(i).u()<=1);
            assertTrue(derived.vertex(i).v()>=0&&derived.vertex(i).v()<=1);
        }
    }
    @org.junit.jupiter.api.BeforeEach void requireLocallyExtractedOriginalFixtures() {
        org.junit.jupiter.api.Assumptions.assumeTrue(
                java.util.List.of("direction-arrow", "cone60", "cone90").stream().allMatch(name ->
                        Files.isRegularFile(Path.of("examples/acceptance/jx3-original-" + name + ".mesh"))),
                "原素材不上传；请按 handoff/jx3/fixture-manifest.json 在本机提取。缺素材时跳过，不算通过。");
    }
    private byte[] original(String name) throws Exception {
        return Files.readAllBytes(Path.of("examples/acceptance/jx3-original-" + name + ".mesh"));
    }

    @Test void originalArrowRetainsFullTextureCoordinatesAndItsActualTriangleTopology() throws Exception {
        var mesh = Jx3StaticMesh.read(original("direction-arrow"));
        assertEquals(25, mesh.vertexCount());
        assertEquals(32, mesh.triangleCount());
        assertEquals(0, mesh.index(0)); assertEquals(1, mesh.index(1)); assertEquals(2, mesh.index(2));
        // The source grid covers the entire bitmap, not its top-right quarter.
        assertEquals(0, mesh.vertex(0).u(), .00001);
        assertEquals(.75, mesh.vertex(0).v(), .00001);
        assertEquals(1, mesh.vertex(9).u(), .00001);
        assertEquals(1, mesh.vertex(9).v(), .00001);
        assertEquals(0, mesh.vertex(20).u(), .00001);
        assertEquals(0, mesh.vertex(20).v(), .00001);
        assertEquals(-325.12, mesh.vertex(20).x(), .001);
        assertEquals(-81.28993, mesh.vertex(0).x(), .001);
        assertEquals(-162.55998, mesh.vertex(0).z(), .001);
    }

    @Test void compressedAndUncompressedOriginalAreaMeshesKeepTheirDifferentNativeCounts() throws Exception {
        var compressed = Jx3StaticMesh.read(original("cone60"));
        var uncompressed = Jx3StaticMesh.read(original("cone90"));
        assertEquals(132, compressed.vertexCount()); assertEquals(200, compressed.triangleCount());
        assertEquals(192, uncompressed.vertexCount()); assertEquals(300, uncompressed.triangleCount());
        assertEquals(.020385822, uncompressed.vertex(0).x(), .0000001);
        assertEquals(-.021806294, uncompressed.vertex(0).z(), .0000001);
        assertEquals(0, uncompressed.vertex(0).u(), .000001);
        assertEquals(1, uncompressed.vertex(0).v(), .000001);
    }

    @Test void rejectsTruncationExcessCountsOverlappingStreamsInvalidVerticesAndDamagedSentinels() throws Exception {
        byte[] raw = original("direction-arrow");
        assertThrows(IllegalArgumentException.class, () -> Jx3StaticMesh.read(java.util.Arrays.copyOf(raw, raw.length - 1)));
        for (int[] mutation : new int[][]{{144, Integer.MAX_VALUE}, {148, 8193}, {156, 275},
                {160, 449}, {168, -1}, {180, 600}, {787, 25}, {787, -1},
                {276, Float.floatToIntBits(Float.NaN)}}) {
            byte[] bad = raw.clone();
            ByteBuffer.wrap(bad).order(ByteOrder.LITTLE_ENDIAN).putInt(mutation[0], mutation[1]);
            assertThrows(IllegalArgumentException.class, () -> Jx3StaticMesh.read(bad));
        }
        byte[] plain = original("cone90"); plain[2580] = 0;
        assertThrows(IllegalArgumentException.class, () -> Jx3StaticMesh.read(plain));
    }
}
