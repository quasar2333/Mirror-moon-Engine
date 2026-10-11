package com.ultimate_kevin.mirror_moon_engine.rpg;

import com.ultimate_kevin.mirror_moon_engine.rpg.model.*;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class CombatStateTest {
    @Test void quietWindowExpiresAtExactlyTwentySeconds(){var c=new CombatState();assertFalse(c.active(0));c.damage(10);assertEquals(400,c.remaining(10));assertTrue(c.active(409));assertFalse(c.active(410));assertEquals(0,c.remaining(500));}
    @Test void EverySuccessfulDamageRestartsTheWholeWindow(){var c=new CombatState();c.damage(10);c.damage(409);assertEquals(400,c.remaining(409));assertTrue(c.active(808));assertFalse(c.active(809));}
    @Test void restoreDoesNotRestartTheTimer(){var c=new CombatState();c.damage(50);var next=new CombatState();next.restore(c.snapshot());assertEquals(100,next.remaining(350));assertFalse(next.active(450));next.clear();assertFalse(next.active(0));}
    @Test void customBindingsAndMountedVariantsAreCombatBlocked(){var p=new LightfootRules();p.stages.set(0,"test:rise");p.mountedStages.set(0,"test:mounted_rise");p.branches.get(0).skill="test:branch";p.branches.get(0).mountedSkill="test:mounted_branch";for(String id:new String[]{"test:rise","test:mounted_rise","test:branch","test:mounted_branch",p.sprint,p.glide,p.mountedGlide})assertTrue(p.containsSkill(id),id);assertFalse(p.containsSkill("mirror_moon_engine:charge"));}
    @Test void savedCharactersKeepTheCombatDeadline(){var p=new com.ultimate_kevin.mirror_moon_engine.rpg.runtime.PlayerProgress();var id=java.util.UUID.randomUUID();p.character(id,new RpgRules()).combatUntil=450;var copy=com.ultimate_kevin.mirror_moon_engine.rpg.runtime.PlayerProgress.load(p.save(new net.minecraft.nbt.CompoundTag()));assertEquals(450,copy.character(id,new RpgRules()).combatUntil);}
}
