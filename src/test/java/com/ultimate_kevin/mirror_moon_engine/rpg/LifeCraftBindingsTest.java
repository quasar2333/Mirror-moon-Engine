package com.ultimate_kevin.mirror_moon_engine.rpg;

import com.ultimate_kevin.mirror_moon_engine.rpg.model.*;
import com.ultimate_kevin.mirror_moon_engine.rpg.runtime.*;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class LifeCraftBindingsTest {
    @Test void craftAndSkillExchangePreservesOtherBindingsAndCurrencies() {
        var c = new PlayerProgress.Character();
        c.loadout.set(0, "test:heal"); c.loadout.set(127, "test:attack"); c.copper = 777;
        assertTrue(LifeCraftBindings.bind(c, 80, 6));
        assertTrue(LifeCraftBindings.swap(c, 80, 0));
        assertEquals("test:heal", c.loadout.get(80));
        assertTrue(c.loadout.get(0).isEmpty());
        assertEquals(Map.of(0, 6), c.lifeCraftShortcuts);
        assertEquals("test:attack", c.loadout.get(127));
        assertEquals(777, c.copper);
        assertTrue(LifeCraftBindings.swap(c, 0, 0));
        assertEquals(Map.of(0, 6), c.lifeCraftShortcuts);
    }

    @Test void itemAndCraftExchangeMovesBothKindsAndReplacingClearsPreviousKind() {
        var c = new PlayerProgress.Character();
        var item = new Jx3ItemShortcut("minecraft:apple", "tag", "苹果");
        c.itemShortcuts.put(96, item);
        LifeCraftBindings.bind(c, 112, 4);
        assertTrue(LifeCraftBindings.swap(c, 96, 112));
        assertEquals(Map.of(112, item), c.itemShortcuts);
        assertEquals(Map.of(96, 4), c.lifeCraftShortcuts);
        assertTrue(LifeCraftBindings.bind(c, 112, 15));
        assertTrue(c.itemShortcuts.isEmpty());
        assertEquals(Map.of(96, 4, 112, 15), c.lifeCraftShortcuts);
    }

    @Test void invalidOrUnavailableEntriesCannotDestroyExistingBinding() {
        var c = new PlayerProgress.Character(); c.loadout.set(0, "test:heal");
        for (int id : new int[]{-1, 0, 1, 2, 3, 12, 100, 999}) assertFalse(LifeCraftBindings.bind(c, 0, id));
        for (int slot : new int[]{-1, 128, Integer.MAX_VALUE}) {
            assertFalse(LifeCraftBindings.bind(c, slot, 6));
            assertFalse(LifeCraftBindings.swap(c, 0, slot));
        }
        assertEquals("test:heal", c.loadout.get(0));
        assertTrue(c.lifeCraftShortcuts.isEmpty());
    }

    @Test void savesPerPlayerAndLoadsLegacyCharactersWithoutChangingTheirSkills() {
        var progress = new PlayerProgress(); var rules = new RpgRules();
        var first = UUID.randomUUID(); var second = UUID.randomUUID();
        LifeCraftBindings.bind(progress.character(first, rules), 16, 5);
        LifeCraftBindings.bind(progress.character(second, rules), 16, 7);
        var character = progress.character(first, rules);
        character.loadout.set(0, "test:heal"); character.lifeCraftShortcuts.put(0, 6);
        character.lifeCraftShortcuts.put(129, 6); character.lifeCraftShortcuts.put(17, 999);
        var saved = progress.save(new net.minecraft.nbt.CompoundTag());
        var loaded = PlayerProgress.load(saved);
        assertEquals(Map.of(16, 5), loaded.character(first, rules).lifeCraftShortcuts);
        assertEquals(Map.of(16, 7), loaded.character(second, rules).lifeCraftShortcuts);
        var legacy = SkillCodec.GSON.fromJson(saved.getString(first.toString()), com.google.gson.JsonObject.class);
        legacy.remove("lifeCraftShortcuts"); saved.putString(first.toString(), legacy.toString());
        var old = PlayerProgress.load(saved).character(first, rules);
        assertTrue(old.lifeCraftShortcuts.isEmpty());
        assertEquals("test:heal", old.loadout.get(0));
    }
}
