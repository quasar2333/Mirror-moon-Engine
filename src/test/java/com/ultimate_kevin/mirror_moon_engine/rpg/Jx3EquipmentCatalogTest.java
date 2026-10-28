package com.ultimate_kevin.mirror_moon_engine.rpg;

import com.ultimate_kevin.mirror_moon_engine.rpg.model.Jx3EquipmentCatalog;
import com.ultimate_kevin.mirror_moon_engine.rpg.model.Jx3EquipmentSlot;
import com.ultimate_kevin.mirror_moon_engine.rpg.model.SkillCodec;
import com.ultimate_kevin.mirror_moon_engine.rpg.model.UiSkinDefinition;
import java.io.ByteArrayInputStream;
import java.nio.charset.Charset;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.zip.ZipFile;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

class Jx3EquipmentCatalogTest {
    @Test void keepsOriginalIdentityAndEmptyFieldsWithoutUsingTheInvalidRowAsDefaults() throws Exception {
        var reads = new AtomicInteger();
        var catalog = new Jx3EquipmentCatalog(path -> {
            reads.incrementAndGet();
            String data = path.endsWith("Item.txt") ? "ItemID\tName\tIconID\n100\t原戒指\t321\n" :
                    "ID\tName\tUiID\tGenre\tSubType\tPrice\tMagic1Type\n0\t无效装备\t0\t9\t0\t0\t0\n8\t内部测试名\t100\t\t7\t120\t999\n";
            return new ByteArrayInputStream(data.getBytes(Charset.forName("GB18030")));
        });
        assertEquals(0, reads.get());
        var entry = catalog.find(8, 8);
        assertEquals("原戒指", entry.name()); assertEquals(321, entry.iconId()); assertTrue(entry.displayAvailable());
        assertEquals("内部测试名", entry.original().get("Name")); assertEquals("", entry.original().get("Genre"));
        assertEquals(0, entry.integer("Genre")); assertEquals(120, entry.integer("Price"));
        assertEquals(999, entry.integer("Magic1Type"));
        assertEquals(List.of(Jx3EquipmentSlot.LEFT_RING, Jx3EquipmentSlot.RIGHT_RING), entry.positions());
        assertSame(entry, catalog.find(8, 8)); assertEquals(2, reads.get());
        assertNull(catalog.find(5, 8)); assertNull(catalog.find(8, 0)); assertNull(catalog.find(8, 999));
    }

    @Test void missingOriginalUiIdentityDoesNotFabricateAnItemNameOrIcon() throws Exception {
        var catalog = new Jx3EquipmentCatalog(path -> new ByteArrayInputStream((path.endsWith("Item.txt") ?
                "ItemID\tName\tIconID\n0\t\t0\n" : "ID\tName\tUiID\tSubType\n0\t默认\t0\t0\n1\t内部名\t500\t3\n").getBytes(Charset.forName("GB18030"))));
        var entry = catalog.find(7, 1);
        assertEquals(500, entry.uiId()); assertFalse(entry.displayAvailable()); assertEquals("", entry.name()); assertEquals(0, entry.iconId());
        assertEquals(List.of(Jx3EquipmentSlot.HELM), entry.positions());
    }

    @Test void allFourteenPositionsUseNativeBoxesAndSeparateRingPositions() {
        assertEquals(14, Jx3EquipmentSlot.values().length);
        assertEquals("Box_LightSword", Jx3EquipmentSlot.MELEE_WEAPON.box(true));
        assertEquals("Box_MeleeWeapon", Jx3EquipmentSlot.MELEE_WEAPON.box(false));
        assertEquals("Box_RangeWeaponCJ", Jx3EquipmentSlot.RANGE_WEAPON.box(true));
        assertEquals("Box_AmmoPouchCJ", Jx3EquipmentSlot.ARROW.box(true));
        assertTrue(Jx3EquipmentSlot.BIG_SWORD.accepts(6, 0));
        assertFalse(Jx3EquipmentSlot.HELM.accepts(7, 2));
        assertFalse(Jx3EquipmentSlot.LEFT_RING.accepts(8, 4));
    }

    @Test void original9976TablesResolveTheirRealDisplayRowsAndEquipmentPositions() throws Exception {
        String directory = System.getenv("JX3_MATERIAL_RESOURCES");
        assumeTrue(directory != null && Files.isRegularFile(Path.of(directory, "settings/item/Custom_Armor.tab")), "Original 9976 client tables unavailable");
        var root = Path.of(directory); var catalog = new Jx3EquipmentCatalog(path -> Files.newInputStream(root.resolve(path)));
        assertEquals(80370, catalog.size(7)); assertEquals(45390, catalog.size(6)); assertEquals(47346, catalog.size(8));
        var chest = catalog.find(7, 1);
        assertEquals(1986, chest.uiId()); assertEquals("侠少上衣", chest.name()); assertEquals(List.of(Jx3EquipmentSlot.CHEST), chest.positions());
        assertEquals(36, chest.integer("Base1Min")); assertEquals("atPhysicsShieldBase", chest.value("Base1Type"));
        var weapon = catalog.find(6, 176);
        assertEquals(24754, weapon.uiId()); assertEquals("铁剑", weapon.name()); assertEquals(2470, weapon.iconId());
        assertEquals(List.of(Jx3EquipmentSlot.MELEE_WEAPON, Jx3EquipmentSlot.BIG_SWORD), weapon.positions());
        var arrow = catalog.find(6, 100);
        assertEquals("石子", arrow.name()); assertEquals(List.of(Jx3EquipmentSlot.ARROW), arrow.positions());
        // Keep missing source/UI joins visible, rather than substituting an unrelated icon.
        assertFalse(catalog.find(6, 13662).displayAvailable());
    }

    @Test void completeOriginalEquipmentArtworkFitsTheBoundedRuntimeSpriteSchema() throws Exception {
        String artifact = System.getenv("JX3_EQUIPMENT_ARTIFACT");
        assumeTrue(artifact != null && Files.isRegularFile(Path.of(artifact)), "Original equipment staging artifact unavailable");
        try (var zip = new ZipFile(artifact)) {
            var entry = zip.getEntry("assets/mirror_moon_engine/ui/jx3_skin.json");
            var json = new String(zip.getInputStream(entry).readAllBytes(), java.nio.charset.StandardCharsets.UTF_8);
            var skin = SkillCodec.GSON.fromJson(json, UiSkinDefinition.class); skin.validate();
            assertEquals(11186, skin.sprites.size());
            assertFalse(skin.sprites.containsKey("equipment/2068"));
            assertTrue(skin.sprites.containsKey("equipment/2470"));
            for (var sprite : skin.sprites.values()) {
                String path = "assets/" + sprite.texture.replace(':', '/');
                assertNotNull(zip.getEntry(path), path);
            }
        }
    }
}
