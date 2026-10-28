package com.ultimate_kevin.mirror_moon_engine.rpg;

import com.ultimate_kevin.mirror_moon_engine.rpg.model.Jx3Min2Animation;
import org.junit.jupiter.api.Test;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;

class Jx3Min2AnimationTest {
    private static byte[] source() throws Exception {
        Path path = Path.of("examples/acceptance/jx3-original-f2-normal-idle.ani");
        org.junit.jupiter.api.Assumptions.assumeTrue(Files.isRegularFile(path), "Original idle animation is local only");
        return Files.readAllBytes(path);
    }
    private static ByteBuffer buffer(byte[] bytes) { return ByteBuffer.wrap(bytes).order(ByteOrder.LITTLE_ENDIAN); }
    @Test void originalIdleRetainsAllBonesTracksFramesAndNativeDuration() throws Exception {
        var animation = Jx3Min2Animation.read(source());
        assertEquals(203, animation.bones().size()); assertEquals(160, animation.trackCount());
        assertEquals(31, animation.frameCount()); assertEquals(120, animation.frameMillis());
        assertEquals(3600, animation.durationMillis()); assertEquals("bip01", animation.bones().get(0).name());
        assertEquals(43, animation.bones().stream().filter(bone -> bone.track() < 0).count());
        assertEquals(8, animation.bones().stream().filter(bone -> bone.transformType() == 8).count());
        for (int bone = 0; bone < animation.bones().size(); bone++) for (int frame = 0; frame < 31; frame++) {
            var pose = animation.pose(bone, frame); var q = pose.rotation();
            assertEquals(1, q.x() * q.x() + q.y() * q.y() + q.z() * q.z() + q.w() * q.w(), .001);
            assertTrue(Float.isFinite(pose.translation().x())); assertTrue(pose.scale().x() > 0);
        }
    }
    @Test void originalRootFrameMatchesPackedQuaternionAndTranslationSourceValues() throws Exception {
        var animation = Jx3Min2Animation.read(source()); var pose = animation.pose(0, 0);
        assertEquals(-.137562558054924f, pose.translation().x()); assertEquals(93.22074890136719f, pose.translation().y());
        assertEquals(-1.1191961765289307f, pose.translation().z()); assertEquals(2.5400002002716064f, pose.scale().x());
        assertEquals(0, pose.rotation().x()); assertEquals(23794 * (1f / 32767f), pose.rotation().y());
        assertEquals(0, pose.rotation().z()); assertEquals(22527 * (1f / 32767f), pose.rotation().w());
        assertNotEquals(pose, animation.pose(0, 1));
        assertNotEquals(pose, animation.pose(0, 15));
    }
    @Test void constantBonesUseInitialTransformsAndUnusedNativePaddingIsIgnored() throws Exception {
        byte[] raw = source(); var animation = Jx3Min2Animation.read(raw);
        int bone = java.util.stream.IntStream.range(0, 203)
                .filter(index -> animation.bones().get(index).track() < 0 && animation.bones().get(index).transformType() == 8)
                .findFirst().orElseThrow();
        assertEquals(animation.bones().get(bone).initial(), animation.pose(bone, 30));
        int initial = 70 + 203 * 30 + bone * 60;
        buffer(raw).putFloat(initial + 16, Float.NaN); buffer(raw).putFloat(initial + 28, Float.NaN);
        assertEquals(animation.pose(bone, 30), Jx3Min2Animation.read(raw).pose(bone, 30));
        assertThrows(UnsupportedOperationException.class, () -> animation.bones().clear());
        byte[] header = animation.originalHeader(); header[0] = 0;
        assertEquals('M', (char) animation.originalHeader()[0]);
    }
    @Test void modernOrDamagedAnimationProfilesAreRejected() throws Exception {
        byte[] raw = source(); buffer(raw).putInt(0, 0x4d494e41);
        assertThrows(IllegalArgumentException.class, () -> Jx3Min2Animation.read(raw));
        byte[] truncated = java.util.Arrays.copyOf(source(), 60111);
        assertThrows(IllegalArgumentException.class, () -> Jx3Min2Animation.read(truncated));
        byte[] suffix = java.util.Arrays.copyOf(source(), 60113);
        assertThrows(IllegalArgumentException.class, () -> Jx3Min2Animation.read(suffix));
        byte[] badEnd = source(); buffer(badEnd).putInt(60108, 0);
        assertThrows(IllegalArgumentException.class, () -> Jx3Min2Animation.read(badEnd));
    }
    @Test void invalidCountsTrackMappingsAndTransformTypesAreRejected() throws Exception {
        byte[] count = source(); buffer(count).putInt(46, Integer.MAX_VALUE);
        assertThrows(IllegalArgumentException.class, () -> Jx3Min2Animation.read(count));
        byte[] mapping = source(); buffer(mapping).putInt(70 + 203 * 90, 160);
        assertThrows(IllegalArgumentException.class, () -> Jx3Min2Animation.read(mapping));
        byte[] type = source(); type[70 + 203 * 94] = 3;
        assertThrows(IllegalArgumentException.class, () -> Jx3Min2Animation.read(type));
        byte[] transform = source(); transform[70 + 203 * 30] = 64;
        assertThrows(IllegalArgumentException.class, () -> Jx3Min2Animation.read(transform));
    }
    @Test void nonFiniteTransformsAndInvalidRotationsAreRejected() throws Exception {
        byte[] nonFinite = source(); buffer(nonFinite).putFloat(58, Float.NaN);
        assertThrows(IllegalArgumentException.class, () -> Jx3Min2Animation.read(nonFinite));
        byte[] rotation = source(); buffer(rotation).putFloat(70 + 203 * 30 + 28, Float.NaN);
        assertThrows(IllegalArgumentException.class, () -> Jx3Min2Animation.read(rotation));
        byte[] packed = source(); buffer(packed).putLong(19312, 0);
        assertThrows(IllegalArgumentException.class, () -> Jx3Min2Animation.read(packed));
        var animation = Jx3Min2Animation.read(source());
        assertThrows(IndexOutOfBoundsException.class, () -> animation.pose(0, -1));
        assertThrows(IndexOutOfBoundsException.class, () -> animation.pose(0, 31));
    }
}
