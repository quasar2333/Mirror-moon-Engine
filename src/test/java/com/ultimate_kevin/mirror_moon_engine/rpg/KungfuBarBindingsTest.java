package com.ultimate_kevin.mirror_moon_engine.rpg;

import com.ultimate_kevin.mirror_moon_engine.rpg.model.*;
import com.ultimate_kevin.mirror_moon_engine.rpg.runtime.*;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class KungfuBarBindingsTest {
    private static SkillDefinition heart() {
        var heart = new SkillDefinition();
        heart.id = "test:heart";
        heart.kungfu.mountId = 10026;
        return heart;
    }

    @Test void selectsExistingPagesWithoutReplacingSlotsOrCurrencies() {
        var character = new PlayerProgress.Character();
        character.loadout.set(0, "test:first");
        character.loadout.set(16, "test:second");
        character.copper = 73;
        character.coin = 9;
        var slots = java.util.List.copyOf(character.loadout);
        assertEquals("", KungfuBarBindings.bind(character, heart(), 0, 5));
        assertEquals(5, KungfuBarBindings.page(character, "test:heart"));
        assertEquals("", KungfuBarBindings.bind(character, heart(), 5, 2));
        assertEquals(2, KungfuBarBindings.page(character, "test:heart"));
        assertEquals(slots, character.loadout);
        assertEquals(73, character.copper);
        assertEquals(9, character.coin);
        assertTrue(character.activeKungfu.isEmpty());
        assertEquals("", KungfuBarBindings.bind(character, heart(), 2, 0));
        assertEquals(0, KungfuBarBindings.page(character, "test:heart"));
        assertTrue(character.kungfuBarPages.isEmpty());
    }

    @Test void rejectsStaleInvalidAndUnlearnedChangesWithoutMutatingTheBinding() {
        var character = new PlayerProgress.Character();
        character.kungfuBarPages.put("test:heart", 3);
        var heart = heart();
        for (int page : new int[]{-1, 6, Integer.MAX_VALUE})
            assertFalse(KungfuBarBindings.bind(character, heart, 3, page).isEmpty());
        assertFalse(KungfuBarBindings.bind(character, heart, 0, 1).isEmpty());
        assertFalse(KungfuBarBindings.bind(character, null, 3, 1).isEmpty());
        assertFalse(KungfuBarBindings.bind(character, new SkillDefinition(), 3, 1).isEmpty());
        heart.growth.initiallyLearned = false;
        assertFalse(KungfuBarBindings.bind(character, heart, 3, 1).isEmpty());
        assertEquals(java.util.Map.of("test:heart", 3), character.kungfuBarPages);
    }

    @Test void persistsPerPlayerAndRemovesDeletedOrMalformedBindings() {
        var progress = new PlayerProgress();
        var rules = new RpgRules();
        var first = UUID.randomUUID();
        var second = UUID.randomUUID();
        progress.character(first, rules).kungfuBarPages.put("test:heart", 2);
        progress.character(second, rules).kungfuBarPages.put("test:heart", 5);
        var character = progress.character(first, rules);
        character.kungfuBarPages.put("../unsafe", 1);
        character.kungfuBarPages.put("test:invalid", 6);
        var loaded = PlayerProgress.load(progress.save(new net.minecraft.nbt.CompoundTag()));
        assertEquals(java.util.Map.of("test:heart", 2), loaded.character(first, rules).kungfuBarPages);
        assertEquals(java.util.Map.of("test:heart", 5), loaded.character(second, rules).kungfuBarPages);
        loaded.removeSkillBindings("test:heart");
        assertTrue(loaded.character(first, rules).kungfuBarPages.isEmpty());
        assertTrue(loaded.character(second, rules).kungfuBarPages.isEmpty());
    }
}
