package com.ultimate_kevin.mirror_moon_engine.rpg;

import com.ultimate_kevin.mirror_moon_engine.rpg.model.*;
import com.ultimate_kevin.mirror_moon_engine.rpg.runtime.*;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class CombatPresetsTest {
    private static CombatPreset preset() { return new CombatPreset("test:heart", 4, 5, 5, 5); }

    @Test void savesSixReferenceTuplesWithoutCopyingOrChangingLiveLoadout() {
        var c = new PlayerProgress.Character();c.activeKungfu = "test:other";c.loadout.set(0, "test:skill");
        c.talents.put("test:pool", "test:talent");c.copper = 17;c.coin = 9;
        for (int i = 1; i <= 6; i++) assertEquals("", CombatPresets.save(c, i, i - 1, preset()));
        assertEquals(6, c.combatPresets.size());assertEquals(6, c.combatPresetRevision);
        assertEquals("test:other", c.activeKungfu);assertEquals("test:skill", c.loadout.get(0));
        assertEquals(Map.of("test:pool", "test:talent"), c.talents);assertEquals(17, c.copper);assertEquals(9, c.coin);
        assertEquals("", CombatPresets.save(c, 6, 6, CombatPreset.EMPTY));
        assertFalse(c.combatPresets.containsKey(6));assertEquals(7, c.combatPresetRevision);
    }

    @Test void rejectsStaleVersionsAndEveryOutOfRangeFieldWithoutMutation() {
        var c = new PlayerProgress.Character();assertEquals("", CombatPresets.save(c, 1, 0, preset()));
        assertFalse(CombatPresets.save(c, 1, 0, CombatPreset.EMPTY).isEmpty());
        for (int slot : new int[]{0, 7, Integer.MAX_VALUE}) assertFalse(CombatPresets.save(c, slot, 1, preset()).isEmpty());
        for (CombatPreset bad : new CombatPreset[]{new CombatPreset(null,0,0,0,0), new CombatPreset("../bad",0,0,0,0),
                new CombatPreset("test:heart",5,0,0,0), new CombatPreset("test:heart",0,6,0,0),
                new CombatPreset("test:heart",0,0,6,0), new CombatPreset("test:heart",0,0,0,6),
                new CombatPreset("test:heart",-1,0,0,0), new CombatPreset("test:heart",0,-1,0,0),
                new CombatPreset("test:heart",0,0,-1,0), new CombatPreset("test:heart",0,0,0,-1)})
            assertFalse(CombatPresets.save(c, 1, 1, bad).isEmpty());
        assertEquals(Map.of(1,preset()), c.combatPresets);assertEquals(1, c.combatPresetRevision);
    }

    @Test void persistsOwnershipSanitizesMalformedDataAndClearsDeletedHeartReferences() {
        var p = new PlayerProgress();var rules = new RpgRules();var a = UUID.randomUUID();var b = UUID.randomUUID();
        var c = p.character(a,rules);assertEquals("", CombatPresets.save(c,6,0,preset()));
        c.combatPresets.put(7,preset());c.combatPresets.put(2,new CombatPreset("test:heart",99,0,0,0));
        c.presetPageSequence = 8;c.presetPage = 5;
        var loaded = PlayerProgress.load(p.save(new net.minecraft.nbt.CompoundTag()));
        var own = loaded.character(a,rules);assertEquals(Map.of(6,preset()),own.combatPresets);
        assertTrue(loaded.character(b,rules).combatPresets.isEmpty());assertEquals(8,own.presetPageSequence);assertEquals(5,own.presetPage);
        loaded.removeSkillBindings("test:heart");assertTrue(own.combatPresets.isEmpty());assertEquals(2,own.combatPresetRevision);
    }
}
