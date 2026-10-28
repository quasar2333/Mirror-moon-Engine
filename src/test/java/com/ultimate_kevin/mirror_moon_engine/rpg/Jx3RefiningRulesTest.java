package com.ultimate_kevin.mirror_moon_engine.rpg;

import com.google.gson.JsonParser;
import com.ultimate_kevin.mirror_moon_engine.rpg.model.Jx3EquipmentSlot;
import com.ultimate_kevin.mirror_moon_engine.rpg.model.Jx3RefiningRules;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.charset.Charset;
import java.security.MessageDigest;
import java.util.HexFormat;
import org.junit.jupiter.api.Test;
import static com.ultimate_kevin.mirror_moon_engine.rpg.model.Jx3EquipmentSlot.*;
import static org.junit.jupiter.api.Assertions.*;

class Jx3RefiningRulesTest {
    private static final String ROOT = "/assets/mirror_moon_engine/ui/refining/";

    @Test void actualCurrentTablesHaveTheNativeQualityAndDifferentSlotLimits() throws Exception {
        var rules = Jx3RefiningRules.bundled();
        for (var slot : Jx3EquipmentSlot.values()) {
            if (slot == ARROW) continue;
            boolean eight = slot == MELEE_WEAPON || slot == BIG_SWORD || slot == LEFT_RING || slot == RIGHT_RING || slot == PENDANT;
            assertEquals(eight ? 8 : 6, rules.box(slot).maximumLevel(), slot.name());
            assertEquals(43900, rules.box(slot).maximumQuality());
        }
        assertEquals("近身武器", rules.box(MELEE_WEAPON).name());
        assertEquals("左手戒指", rules.box(LEFT_RING).name());
    }

    @Test void heavySwordAliasesMeleeWhileTheTwoRingsHaveIndependentNativeIdentities() throws Exception {
        var rules = Jx3RefiningRules.bundled();
        assertSame(rules.box(MELEE_WEAPON), rules.box(BIG_SWORD));
        assertEquals(0, Jx3RefiningRules.nativeBox(BIG_SWORD));
        assertEquals(6, Jx3RefiningRules.nativeBox(LEFT_RING));
        assertEquals(7, Jx3RefiningRules.nativeBox(RIGHT_RING));
        assertThrows(IllegalArgumentException.class, () -> rules.box(ARROW));
    }

    @Test void nativeEnchantPositionsExcludeRingsAndRetainThreeWeaponHoles() throws Exception {
        var rules = Jx3RefiningRules.bundled();
        assertEquals(3, rules.box(MELEE_WEAPON).gems().size());
        assertEquals(2, rules.box(CHEST).gems().size());
        assertEquals(1, rules.box(RANGE_WEAPON).gems().size());
        assertTrue(rules.box(LEFT_RING).gems().isEmpty());
        assertTrue(rules.box(RIGHT_RING).gems().isEmpty());
        assertEquals(new Jx3RefiningRules.GemSlot(2, 43900), rules.box(BIG_SWORD).gems().get(2));
        assertThrows(UnsupportedOperationException.class, () -> rules.box(CHEST).gems().clear());
    }

    @Test void outdatedSlotQualityResetsEffectiveLevelWithoutDiscardingStoredProgress() throws Exception {
        var rules = Jx3RefiningRules.bundled();
        var old = new Jx3RefiningRules.Progress(8, 22000);
        assertEquals(0, rules.effectiveLevel(CHEST, old));
        assertFalse(rules.atMaximum(CHEST, old));
        assertEquals(25, rules.vigorCost(CHEST, old));
        assertEquals(8, old.level());
        assertEquals(22000, old.quality());
        var current = new Jx3RefiningRules.Progress(5, 43900);
        assertEquals(150, rules.vigorCost(CHEST, current));
        assertTrue(rules.atMaximum(CHEST, new Jx3RefiningRules.Progress(6, 43900)));
        assertFalse(rules.atMaximum(MELEE_WEAPON, new Jx3RefiningRules.Progress(6, 43900)));
        assertThrows(IllegalArgumentException.class, () -> rules.vigorCost(CHEST, new Jx3RefiningRules.Progress(6, 43900)));
    }

    @Test void theOriginalThreatModifierStrengthensItsSecondValue() throws Exception {
        var rules = Jx3RefiningRules.bundled();
        assertEquals(new Jx3RefiningRules.Strengthable(true, false), rules.strengthable("atPhysicsAttackPowerBase"));
        assertEquals(new Jx3RefiningRules.Strengthable(false, true), rules.strengthable("atActiveThreatCoefficient"));
        assertEquals(new Jx3RefiningRules.Strengthable(false, false), rules.strengthable("atWeaponDamageBase"));
        assertEquals(6, rules.integerConstant("MaxDiamondLevel"));
        assertEquals("0.3", rules.constants().get("StrengthEquipScriptDiscountCof"));
    }

    @Test void duplicatedNativeBoxesCannotSilentlyReplaceDefinitions() {
        assertThrows(IOException.class, () -> new Jx3RefiningRules(name -> {
            var input = getClass().getResourceAsStream(ROOT + name);
            assertNotNull(input);
            try (input) {
                byte[] raw = input.readAllBytes();
                if (name.equals("equip_box_strength.tab")) {
                    var text = new String(raw, Charset.forName("GB18030"));
                    raw = (text + "\r\n0\t8\t43900\t重复\r\n").getBytes(Charset.forName("GB18030"));
                }
                return new ByteArrayInputStream(raw);
            }
        }));
        assertThrows(IllegalArgumentException.class, () -> new Jx3RefiningRules.Progress(9, 43900));
    }

    @Test void theSingleJarContainsByteExactSourcesListedInTheProvenanceManifest() throws Exception {
        try (var input = getClass().getResourceAsStream(ROOT + "sources.json")) {
            assertNotNull(input);
            var manifest = JsonParser.parseString(new String(input.readAllBytes(), java.nio.charset.StandardCharsets.UTF_8)).getAsJsonObject();
            assertEquals("1.5.0.9976", manifest.get("clientVersion").getAsString());
            assertEquals(8, manifest.getAsJsonArray("sources").size());
            for (var entry : manifest.getAsJsonArray("sources")) {
                var row = entry.getAsJsonObject();
                try (var resource = getClass().getResourceAsStream(ROOT + row.get("resource").getAsString())) {
                    assertNotNull(resource);
                    byte[] bytes = resource.readAllBytes();
                    assertEquals(row.get("bytes").getAsInt(), bytes.length);
                    assertEquals(row.get("sha256").getAsString(), HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(bytes)));
                }
            }
        }
    }
}
