package com.ultimate_kevin.mirror_moon_engine.rpg;

import com.ultimate_kevin.mirror_moon_engine.rpg.model.Jx3BoneHierarchy;
import com.ultimate_kevin.mirror_moon_engine.rpg.model.Jx3Min2Animation;
import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;

class Jx3BoneHierarchyTest {
    private static Jx3BoneHierarchy text(String source) {
        return Jx3BoneHierarchy.read(source.getBytes(StandardCharsets.US_ASCII));
    }
    private static byte[] fixture(String name) throws Exception {
        Path path = Path.of("examples/acceptance/" + name);
        org.junit.jupiter.api.Assumptions.assumeTrue(Files.isRegularFile(path), "Original skeleton is local only");
        return Files.readAllBytes(path);
    }
    @Test void namesKeepInternalSpacesAndMatchAnimationCaseWithoutChangingSourceCase() {
        var tree = text("3\r\nBip01  Bip01 Pelvis\r\nBip01 Pelvis\tBip01 L Finger0\r\nBip01 L Finger0\r\n");
        assertEquals(3, tree.bones().size()); assertEquals(0, tree.index("bip01"));
        assertEquals("Bip01 Pelvis", tree.bones().get(1).name()); assertEquals(1, tree.bones().get(2).parent());
        assertEquals(-1, tree.index("missing")); assertEquals(java.util.List.of(1), tree.bones().get(0).children());
        assertThrows(UnsupportedOperationException.class, () -> tree.bones().get(0).children().clear());
    }
    @Test void missingDuplicateOrMultiplyParentedChildrenAreRejected() {
        for (String invalid : new String[]{"1\nBip01  Missing", "2\nRoot  Child  Child\nChild", "2\nRoot  root\nROOT",
                "3\nRoot  Child  Other\nChild  Other\nOther", "\n\n\n", "99999999999999\nRoot"})
            assertThrows(IllegalArgumentException.class, () -> text(invalid), invalid);
    }
    @Test void cyclesMultipleRootsAndWrongCountsAreRejected() {
        for (String invalid : new String[]{"2\nRoot  Child\nChild  Root", "2\nRoot\nOther", "2\nRoot", "1\nRoot  Root", "1\nRoot\n1\n9"})
            assertThrows(IllegalArgumentException.class, () -> text(invalid), invalid);
    }
    @Test void allEightOriginalBodyAndMetaFaceTreesHaveOneCompleteConnectedHierarchy() throws Exception {
        for (String name : new String[]{"m2", "f2", "m1", "f1", "m2-face", "f2-face", "m1-face", "f1-face"}) {
            var tree = Jx3BoneHierarchy.read(fixture("jx3-original-skeleton-" + name + ".txt"));
            assertEquals(java.util.List.of("1", "0"), tree.sourceTrailer());
            assertEquals(1, tree.bones().stream().filter(bone -> bone.parent() == -1).count());
            if (name.endsWith("-face")) assertEquals(115, tree.bones().size());
            else assertTrue(tree.index("Bip01 Head") >= 0);
        }
    }
    @Test void everyOriginalF2IdleBoneMatchesItsMdlTreeWithSourceCasePreserved() throws Exception {
        var tree = Jx3BoneHierarchy.read(fixture("jx3-original-skeleton-f2.txt"));
        var animation = Jx3Min2Animation.read(fixture("jx3-original-f2-normal-idle.ani"));
        assertEquals(203, tree.bones().size());
        for (int i = 0; i < animation.bones().size(); i++) {
            var bone = animation.bones().get(i); assertEquals(i, tree.index(bone.name()), bone.name());
            assertEquals(bone.name().toLowerCase(java.util.Locale.ROOT), tree.bones().get(i).name().toLowerCase(java.util.Locale.ROOT));
        }
    }
}
