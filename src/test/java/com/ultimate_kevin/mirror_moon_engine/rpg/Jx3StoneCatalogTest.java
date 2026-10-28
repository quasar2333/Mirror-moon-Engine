package com.ultimate_kevin.mirror_moon_engine.rpg;

import com.ultimate_kevin.mirror_moon_engine.rpg.model.Jx3StoneCatalog;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class Jx3StoneCatalogTest {
    private static final String ROOT = "/assets/mirror_moon_engine/ui/refining/";

    @Test void everyOriginalMaterialRetainsItsOwnIdentityNameLevelAndBinding() throws Exception {
        var catalog = Jx3StoneCatalog.bundled();
        assertEquals(107, catalog.all().size());
        assertEquals(106, catalog.all().stream().filter(Jx3StoneCatalog.Entry::refinable).count());
        for (var item : catalog.all()) {
            assertTrue(item.displayAvailable(), "Original display missing: " + item.id());
            assertTrue(item.refinable() ? item.level() >= 1 && item.level() <= 9 : item.id() == 6413 && item.level() == 0);
            assertEquals(item.id() == 6413 ? "3" : "10", item.effective().get("Genre"));
            assertEquals(Integer.toString(item.id()), item.original().get("ID"));
        }
        assertEquals(1, catalog.find(24423).level());
        assertEquals(8, catalog.find(24430).level());
        assertEquals(1, catalog.find(24423).binding());
        assertEquals(3, catalog.find(24442).binding());
    }

    @Test void blankModernFlagsInheritTheOriginalDefaultRowWithoutChangingRawRows() throws Exception {
        var modern = Jx3StoneCatalog.bundled().find(24423);
        assertEquals("", modern.original().get("CanStack"));
        assertEquals("1", modern.effective().get("CanStack"));
        assertEquals("", modern.original().get("BindType"));
        assertEquals("1", modern.effective().get("BindType"));
        assertThrows(UnsupportedOperationException.class, () -> modern.original().put("Genre", "0"));
    }

    @Test void sourceMaxDurabilityIsTheNativeMaterialStackLimit() throws Exception {
        var catalog = Jx3StoneCatalog.bundled();
        assertEquals(200, catalog.find(6337).maximumStack());
        assertEquals(2000, catalog.find(24423).maximumStack());
        assertEquals(2000, catalog.find(24442).maximumStack());
        assertNull(catalog.find(0));
        assertNull(catalog.find(-1));
        assertNull(catalog.find(1_000_001));
    }

    @Test void originalMixedCaseItemMarkupRetainsTheActualUsageTextAndFont() throws Exception {
        var item = Jx3StoneCatalog.bundled().find(24423);
        var text = com.ultimate_kevin.mirror_moon_engine.rpg.model.Jx3AttributeText.format(item.display().get("Desc"));
        assertEquals(java.util.List.of(new com.ultimate_kevin.mirror_moon_engine.rpg.model.Jx3AttributeText.Fragment(
                "使用：可用于五行石精炼、装备栏熔嵌和装备栏精炼。", 105)), text);
    }

    @Test void changedSelectedRowsAreRejectedBeforeTheirStatsCanBeUsed() throws Exception {
        try (var manifest = getClass().getResourceAsStream(ROOT + "stones.json")) {
            assertNotNull(manifest);
            assertThrows(IOException.class, () -> new Jx3StoneCatalog(manifest, name -> {
                try (var input = getClass().getResourceAsStream(ROOT + name)) {
                    assertNotNull(input);
                    byte[] raw = input.readAllBytes();
                    if (name.equals("other_stones.tab")) raw[raw.length - 5] ^= 1;
                    return new ByteArrayInputStream(raw);
                }
            }));
        }
    }
}
