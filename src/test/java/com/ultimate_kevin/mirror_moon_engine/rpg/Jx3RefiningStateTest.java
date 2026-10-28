package com.ultimate_kevin.mirror_moon_engine.rpg;

import com.ultimate_kevin.mirror_moon_engine.rpg.model.*;
import org.junit.jupiter.api.Test;
import static com.ultimate_kevin.mirror_moon_engine.rpg.model.Jx3EquipmentSlot.*;
import static org.junit.jupiter.api.Assertions.*;

class Jx3RefiningStateTest {
    @Test void originalInitialVigorIsGrantedOnceAndAnEmptySavedPoolCannotRefillOnReload()throws Exception{
        var rules=Jx3RefiningRules.bundled();assertEquals(3000,rules.initialVigor());var state=new Jx3RefiningState();
        assertTrue(state.initializeVigor(rules.initialVigor()));assertEquals(3000,state.vigor);state.vigor=0;
        var loaded=SkillCodec.GSON.fromJson(SkillCodec.GSON.toJson(state),Jx3RefiningState.class);loaded.sanitize();
        assertFalse(loaded.initializeVigor(3000));assertEquals(0,loaded.vigor);assertTrue(loaded.vigorInitialized);
    }
    @Test void weaponProgressIsSharedWhileTheTwoRingsRemainIndependent() throws Exception {
        var state = new Jx3RefiningState(); var rules = Jx3RefiningRules.bundled();
        assertTrue(state.replace(rules, BIG_SWORD, 0, new Jx3RefiningRules.Progress(5, 43900)));
        assertEquals(state.progress(BIG_SWORD), state.progress(MELEE_WEAPON));
        assertTrue(state.replace(rules, LEFT_RING, 1, new Jx3RefiningRules.Progress(7, 43900)));
        assertEquals(7, state.progress(LEFT_RING).level()); assertEquals(0, state.progress(RIGHT_RING).level());
        assertThrows(IllegalArgumentException.class, () -> state.progress(ARROW));
    }
    @Test void savedProgressRetainsItsQualityAndRejectsStaleOrExhaustedRevisions() throws Exception {
        var rules = Jx3RefiningRules.bundled(); var state = new Jx3RefiningState();
        assertTrue(state.replace(rules, CHEST, 0, new Jx3RefiningRules.Progress(4, 27800)));
        state = SkillCodec.GSON.fromJson(SkillCodec.GSON.toJson(state), Jx3RefiningState.class);
        assertEquals(new Jx3RefiningRules.Progress(4, 27800), state.progress(CHEST));
        assertEquals(0, rules.effectiveLevel(CHEST, state.progress(CHEST)));
        assertFalse(state.replace(rules, CHEST, 0, new Jx3RefiningRules.Progress(5, 43900)));
        assertEquals(1, state.revision);
        state.revision = Long.MAX_VALUE;
        assertFalse(state.replace(rules, CHEST, Long.MAX_VALUE, new Jx3RefiningRules.Progress(5, 43900)));
    }
    @Test void malformedEntriesAreRemovedWithoutDiscardingOtherProgress() {
        var state = SkillCodec.GSON.fromJson("{\"revision\":-1,\"slots\":{\"0\":{\"level\":5,\"quality\":43900},\"3\":{\"level\":9,\"quality\":43900},\"4\":null,\"20\":{\"level\":1,\"quality\":1}}}", Jx3RefiningState.class);
        state.sanitize(); assertEquals(1, state.slots.size()); assertEquals(5, state.progress(MELEE_WEAPON).level()); assertEquals(0, state.revision);
        state.slots = null; state.sanitize(); assertTrue(state.slots.isEmpty());
    }
    @Test void materialLimitCountsUnitsAndExpandsAtTheOriginalSlotThresholds() throws Exception {
        var rules = Jx3RefiningRules.bundled();
        assertEquals(16, rules.maximumMaterialCount(MELEE_WEAPON, new Jx3RefiningRules.Progress(4, 43900)));
        assertEquals(128, rules.maximumMaterialCount(BIG_SWORD, new Jx3RefiningRules.Progress(5, 43900)));
        assertEquals(16, rules.maximumMaterialCount(LEFT_RING, new Jx3RefiningRules.Progress(5, 43900)));
        assertEquals(128, rules.maximumMaterialCount(LEFT_RING, new Jx3RefiningRules.Progress(6, 43900)));
        assertEquals(16, rules.maximumMaterialCount(CHEST, new Jx3RefiningRules.Progress(6, 43900)));
        assertEquals(16, rules.maximumMaterialCount(MELEE_WEAPON, new Jx3RefiningRules.Progress(6, 27800)));
    }
}
