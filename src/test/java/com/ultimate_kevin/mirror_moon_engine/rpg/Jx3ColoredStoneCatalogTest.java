package com.ultimate_kevin.mirror_moon_engine.rpg;

import com.ultimate_kevin.mirror_moon_engine.rpg.model.*;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class Jx3ColoredStoneCatalogTest {
    private static final String ROOT = "/assets/mirror_moon_engine/ui/refining/";
    @Test void everyOriginalColoredStoneKeepsItsOwnDisplayAndUniqueEnchant() throws Exception {
        var catalog = Jx3ColoredStoneCatalog.bundled();
        assertEquals(8741, catalog.all().size());
        assertEquals(27, catalog.all().stream().map(Jx3StoneCatalog.Entry::icon).distinct().count());
        for (var item : catalog.all()) {
            assertEquals(11, item.genre());
            assertFalse(item.refinable());
            assertTrue(item.displayAvailable());
            assertEquals(item, catalog.enchant(Integer.parseInt(item.effective().get("EnchantID"))));
            assertFalse(Jx3SocketRules.bundled().enchant(Integer.parseInt(item.effective().get("EnchantID"))).isEmpty());
        }
        assertEquals("彩·锐刃·急速·无双(陆)", catalog.find(75298).name());
        assertEquals(6, catalog.find(75298).level());
        assertEquals("15777", catalog.find(75298).effective().get("EnchantID"));
    }
    @Test void legacyNonStackableAndModernInheritedDefaultsRetainDifferentLimits() throws Exception {
        var catalog = Jx3ColoredStoneCatalog.bundled();
        assertEquals(1, catalog.find(8853).maximumStack());
        assertEquals(0, catalog.find(8853).level());
        assertEquals(200, catalog.find(12001).maximumStack());
        assertEquals(100, catalog.find(12003).maximumStack());
        assertEquals(20, catalog.find(12005).maximumStack());
        var inherited = catalog.all().stream().filter(item -> item.original().get("CanStack").isBlank()).findFirst().orElseThrow();
        assertEquals("1", inherited.effective().get("CanStack"));
        assertNull(catalog.find(0));assertNull(catalog.enchant(0));assertNull(catalog.find(24423));
    }
    @Test void coloredAttributePairsAreDirectValuesAndKeepIndependentOriginalConditions() throws Exception {
        var effects = Jx3ColoredStoneAttributes.resolve(15777);
        assertEquals(3, effects.size());
        assertEquals("atPhysicsAttackPowerBase", effects.get(0).attribute().type());
        assertEquals(397, effects.get(0).attribute().minimum());
        assertEquals(397, effects.get(0).attribute().secondMinimum());
        assertEquals(2925, effects.get(1).attribute().minimum());
        assertEquals(5850, effects.get(2).attribute().minimum());
        assertEquals(java.util.List.of(14, 16, 18), effects.stream().map(Jx3ColoredStoneAttributes.Effect::count).toList());
        assertEquals(java.util.List.of(50, 90, 108), effects.stream().map(Jx3ColoredStoneAttributes.Effect::intensity).toList());
        assertTrue(effects.stream().allMatch(effect -> effect.diamondType() == 5 && effect.comparison() == 3));
        var old = Jx3ColoredStoneAttributes.resolve(300);
        assertEquals(java.util.List.of(5, 4, 2), old.stream().map(Jx3ColoredStoneAttributes.Effect::diamondType).toList());
        assertThrows(IllegalArgumentException.class, () -> Jx3ColoredStoneAttributes.resolve(6211));
    }
    @Test void missingThirdAttributeIsOmittedAndChangedSourceRowsAreRejected() throws Exception {
        for(var stone:Jx3ColoredStoneCatalog.bundled().all()) {
            int enchant=Integer.parseInt(stone.effective().get("EnchantID"));
            if(Jx3SocketRules.bundled().enchant(enchant).get("Attribute3ID").isBlank()) {
                assertEquals(2,Jx3ColoredStoneAttributes.resolve(enchant).size());break;
            }
        }
        try(var input=getClass().getResourceAsStream(ROOT+"colored_stones.json")){
            assertThrows(IOException.class,()->new Jx3ColoredStoneCatalog(input,name->{
                byte[] bytes=getClass().getResourceAsStream(ROOT+name).readAllBytes();bytes[bytes.length-5]^=1;
                return new ByteArrayInputStream(bytes);
            }));
        }
    }
    @Test void actualMaterialDescriptionsDoNotShowEscapedNewlinesOrTheNativeSpiStoneToken() throws Exception {
        for(var item:Jx3ColoredStoneCatalog.bundled().all()) {
            var text=Jx3MaterialDescription.lines(item);
            assertEquals(1,text.size(),Integer.toString(item.id()));
            assertEquals(105,text.get(0).fontScheme());
            assertFalse(text.get(0).text().contains("\\"),Integer.toString(item.id()));
            assertFalse(text.get(0).text().contains("SpiStone"));
            assertTrue(item.display().get("Desc").contains("<SpiStone"));
        }
        assertEquals("使用：熔嵌到武器上，可给武器带来强大的威力。",Jx3MaterialDescription.lines(Jx3ColoredStoneCatalog.bundled().find(75298)).get(0).text());
        assertEquals("使用：可用于五行石精炼、装备栏熔嵌和装备栏精炼。",Jx3MaterialDescription.lines(Jx3StoneCatalog.bundled().find(24423)).get(0).text());
    }
}
