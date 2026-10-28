package com.ultimate_kevin.mirror_moon_engine.rpg;

import com.ultimate_kevin.mirror_moon_engine.rpg.model.Jx3SkillCooldown;
import com.ultimate_kevin.mirror_moon_engine.rpg.model.SkillDefinition;
import com.ultimate_kevin.mirror_moon_engine.rpg.runtime.SkillClock;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class Jx3SkillCooldownTest {
    @Test void availableChargeRecoversWithoutBlockingIconOrShowingCountdown() {
        var view=Jx3SkillCooldown.resolve(3,2,120,200,0,30,20);
        assertTrue(view.charged());assertEquals(2,view.charges());assertFalse(view.exhausted());
        assertEquals(.5,view.recoveryProgress());assertEquals(1,view.maskProgress());assertEquals(0,view.countdownTicks());
    }
    @Test void sharedCooldownAndChargeRecoveryRemainIndependent() {
        var view=Jx3SkillCooldown.resolve(3,1,190,200,20,40,10);
        assertEquals(.1,view.recoveryProgress(),1e-8);assertEquals(.75,view.maskProgress());
        assertEquals(0,view.countdownTicks());assertFalse(view.exhausted());
    }
    @Test void exhaustedChargeUsesActualRankAdjustedRecoveryInterval() {
        var view=Jx3SkillCooldown.resolve(3,0,60,100,10,30,10);
        assertTrue(view.exhausted());assertEquals(.5,view.recoveryProgress());
        assertEquals(.5,view.maskProgress());assertEquals(50,view.countdownTicks());
    }
    @Test void sequentialServerRecoveryDoesNotBecomeParallelOrPredictExtraCharges() {
        var skill=new SkillDefinition();skill.charges=3;skill.cooldownTicks=100;skill.participatesInGcd=false;
        var clock=new SkillClock();clock.commit(skill,0,0);clock.commit(skill,10,0);clock.commit(skill,20,0);
        for(int tick:new int[]{20,100,200,300}) {
            var view=Jx3SkillCooldown.resolve(skill.charges,clock.charges(skill,tick),clock.recoveryRemaining(skill,tick),100,0,0,0);
            assertEquals(tick/100,view.charges());assertEquals(tick==300?1:tick==20?.2:0,view.recoveryProgress(),1e-8);
        }
        assertEquals(0,Jx3SkillCooldown.resolve(3,0,5,100,0,0,20).charges());
    }
    @Test void fullAndSingleChargeSlotsDoNotKeepStaleRechargePresentation() {
        var full=Jx3SkillCooldown.resolve(3,3,0,100,0,30,0);
        assertEquals(1,full.recoveryProgress());assertEquals(1,full.maskProgress());
        assertFalse(Jx3SkillCooldown.resolve(1,1,0,100,0,30,0).charged());
    }
}
