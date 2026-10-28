package com.ultimate_kevin.mirror_moon_engine.rpg.client;

import com.ultimate_kevin.mirror_moon_engine.rpg.model.Jx3EquipmentSlot;
import com.ultimate_kevin.mirror_moon_engine.rpg.model.Jx3RefiningRules;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

class Jx3StrengthenGeometryTest {
    private Jx3Layout original() throws Exception {
        String root = System.getenv("JX3_MATERIAL_RESOURCES"); assumeTrue(root != null, "Original client layouts unavailable");
        return Jx3Layout.read(Files.readAllBytes(Path.of(root, "UI/Config/Default/CharacterPanel.ini")));
    }
    @Test void nativeRightColumnFollowsPreviousBottomAndIgnoresStoredPositionForTypeTen() throws Exception {
        var source = original(); var geometry = Jx3StrengthenGeometry.of(source); var layout = geometry.layout();
        assertEquals(376, geometry.width());
        assertEquals(87, source.number("Handle_PantsSt", "Top", 0));
        assertEquals(99, layout.number("Handle_PantsSt", "Top", 0));
        assertEquals(330, layout.number("Handle_PantsSt", "Left", 0));
        assertEquals(149, layout.number("Handle_BootsSt", "Top", 0));
        assertEquals(349, layout.number("Handle_RightRingSt", "Top", 0));
        var left = layout.rectangle("Handle_LeftRingSt", 0, 0); var right = layout.rectangle("Handle_RightRingSt", 0, 0);
        assertEquals(left.y() + left.height(), right.y());
    }
    @Test void nativeCangjianUsesThreeSeparateHitsAndHeavySwordSharesOnlyTheSavedProgress() throws Exception {
        var layout = Jx3StrengthenGeometry.of(original()).layout();
        assertEquals(12, Jx3StrengthenGeometry.positions(false).size());
        assertEquals(13, Jx3StrengthenGeometry.positions(true).size());
        assertEquals("LightSwordSt", Jx3StrengthenGeometry.stem(Jx3EquipmentSlot.MELEE_WEAPON, true));
        assertEquals("HeavySwordSt", Jx3StrengthenGeometry.stem(Jx3EquipmentSlot.BIG_SWORD, true));
        assertEquals(5, layout.number("Handle_LightSwordSt", "Top", 0));
        assertEquals(55, layout.number("Handle_HeavySwordSt", "Top", 0));
        assertEquals(105, layout.number("Handle_RangeWeaponCJSt", "Top", 0));
        assertEquals(48, layout.number("Box_LightSwordSt", "Width", 0));
        assertEquals(Jx3RefiningRules.nativeBox(Jx3EquipmentSlot.MELEE_WEAPON), Jx3RefiningRules.nativeBox(Jx3EquipmentSlot.BIG_SWORD));
        assertNotEquals(Jx3RefiningRules.nativeBox(Jx3EquipmentSlot.LEFT_RING), Jx3RefiningRules.nativeBox(Jx3EquipmentSlot.RIGHT_RING));
    }
    @Test void originalSixLevelColorThresholdIsIndependentOfTheEightLevelWeaponMaximum() {
        assertEquals(0xFF00C848, Jx3StrengthenGeometry.levelColor(new Jx3RefiningRules.Progress(5, 43900), 43900));
        assertEquals(0xFFFFFF00, Jx3StrengthenGeometry.levelColor(new Jx3RefiningRules.Progress(6, 43900), 43900));
        assertEquals(0xFFFFFFFF, Jx3StrengthenGeometry.levelColor(new Jx3RefiningRules.Progress(6, 27800), 43900));
    }
    @Test void everyNativeRolePositionHasItsOwnUsableHitCenter() throws Exception {
        var layout = Jx3StrengthenGeometry.of(original()).layout();
        for (boolean cangjian : new boolean[]{false, true}) {
            var positions = Jx3StrengthenGeometry.positions(cangjian);
            for (var position : positions) {
                var box = layout.rectangle("Handle_" + Jx3StrengthenGeometry.stem(position, cangjian), 0, 0);
                assertTrue(box.width() > 0 && box.height() > 0, position.toString());
                assertEquals(1, positions.stream().filter(other -> layout.rectangle("Handle_" + Jx3StrengthenGeometry.stem(other, cangjian), 0, 0)
                        .contains(box.x() + box.width() / 2d, box.y() + box.height() / 2d)).count(), position.toString());
            }
        }
    }
}
