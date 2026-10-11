package com.ultimate_kevin.mirror_moon_engine.rpg;

import com.ultimate_kevin.mirror_moon_engine.rpg.model.*;
import com.ultimate_kevin.mirror_moon_engine.rpg.runtime.*;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class SkillRulesTest {
    @Test void allShippedExamplesAreValidAndHaveDistinctIds() throws Exception {
        var ids=new java.util.HashSet<String>();
        try(var files=java.nio.file.Files.walk(java.nio.file.Path.of("src/main/resources/data/mirror_moon_engine/rpg/skills"))) {
            for(var file:files.filter(java.nio.file.Files::isRegularFile).toList()) assertTrue(ids.add(SkillCodec.decode(java.nio.file.Files.readString(file)).id));
        }
        assertEquals(90,ids.size());
    }
    @Test void chargeRecoveryIsSequentialAndDoesNotResetOnRepeatedPolling() {
        var s=new SkillDefinition(); s.charges=2; s.cooldownTicks=100; s.gcdGroup=SkillDefinition.GcdGroup.NONE;
        var clock=new SkillClock();
        clock.commit(s,10,0); clock.commit(s,20,0);
        assertEquals(0,clock.charges(s,30));
        assertEquals(1,clock.charges(s,110));
        assertEquals(100,clock.recoveryRemaining(s,110));
        assertEquals(1,clock.charges(s,209));
        assertEquals(2,clock.charges(s,210));
    }
    @Test void movementAndAttackUseIndependentActorClocksWithHaste() {
        var normal=new SkillDefinition(); var move=new SkillDefinition(); move.id="mirror_moon_engine:move";
        move.gcdGroup=SkillDefinition.GcdGroup.MOVEMENT;
        var r=new RpgRules();var actor=new CombatStats();actor.haste=700;var c=new SkillClock();
        assertEquals(24,r.gcd(actor));c.commit(normal,0,r.gcd(actor));
        assertTrue(c.gcdReady(move.cooldownGroup(),0));c.commit(move,4,r.gcd(actor));
        assertFalse(c.gcdReady(normal.cooldownGroup(),23));assertTrue(c.gcdReady(normal.cooldownGroup(),24));
        assertFalse(c.gcdReady(move.cooldownGroup(),27));assertTrue(c.gcdReady(move.cooldownGroup(),28));
    }
    @Test void actorGcdHasFourDurationsAndCapsAtOnePointTwoSeconds() {
        var rules=new RpgRules();var actor=new CombatStats();
        double[] haste={0,99,100,199,200,399,400,700,1000000};int[] ticks={30,30,28,28,26,26,24,24,24};
        for(int i=0;i<haste.length;i++){actor.haste=haste[i];assertEquals(ticks[i],rules.gcd(actor));}
        actor.gcdTicks=40;assertEquals(34,rules.gcd(actor));
    }
    @Test void offGcdStillUsesChargesAndDoesNotRefreshEitherClock() {
        var clock=new SkillClock();var attack=new SkillDefinition();attack.cooldownTicks=0;
        var dash=new SkillDefinition();dash.id="test:dash";dash.effects.get(0).type=SkillDefinition.EffectType.DASH;dash.cooldownTicks=0;
        clock.commit(attack,10,30);clock.commit(dash,12,30);var before=clock.snapshot();
        var free=new SkillDefinition();free.id="test:free";free.participatesInGcd=false;free.cooldownTicks=100;
        assertEquals(SkillDefinition.GcdGroup.MOVEMENT,dash.cooldownGroup());clock.commit(free,14,30);
        assertEquals(before.normalReady(),clock.snapshot().normalReady());assertEquals(before.movementReady(),clock.snapshot().movementReady());
        assertEquals(0,clock.charges(free,15));assertThrows(IllegalStateException.class,()->clock.commit(free,16,30));
    }
    @Test void legacySkillGcdTimeIsDiscardedAndOptOutSurvivesRoundTrip() {
        var skill=SkillCodec.decode("{\"id\":\"test:legacy\",\"gcdTicks\":3,\"gcdGroup\":\"NONE\"}");
        assertFalse(skill.participatesInGcd);assertEquals(SkillDefinition.GcdGroup.NONE,skill.cooldownGroup());
        assertFalse(SkillCodec.encode(skill).contains("gcdTicks"));assertFalse(SkillCodec.copy(skill).participatesInGcd);
        skill.participatesInGcd=true;assertEquals(SkillDefinition.GcdGroup.NORMAL,skill.cooldownGroup());
    }
    @Test void oldActorGetsDefaultGcdWithoutChangingSavedClock() {
        var actor=SkillCodec.GSON.fromJson("{\"haste\":200,\"level\":7}",CombatStats.class);
        assertEquals(30,actor.gcdTicks);assertEquals(26,new RpgRules().gcd(actor));
        var clock=new SkillClock();clock.restore(new SkillClock.Snapshot(java.util.Map.of("test:skill",java.util.List.of(200L)),180,190));
        var roundTrip=SkillCodec.GSON.fromJson(SkillCodec.GSON.toJson(clock.snapshot()),SkillClock.Snapshot.class);
        var restored=new SkillClock();restored.restore(roundTrip);assertEquals(clock.snapshot(),restored.snapshot());
    }
    @Test void hasteHasFourExactBreakpoints() {
        var r=new RpgRules();
        assertEquals(0,r.hasteTier(99)); assertEquals(1,r.hasteTier(100));
        assertEquals(1,r.hasteTier(199)); assertEquals(2,r.hasteTier(200));
        assertEquals(3,r.hasteTier(400)); assertEquals(4,r.hasteTier(700));
    }
    @Test void fixedDamageDoesNotCritAndDoesNotAffectPlayers() {
        var fx=new SkillDefinition.Effect(); fx.damageKind=SkillDefinition.DamageKind.FIXED;
        var attacker=new CombatStats(); attacker.fixedAttack=10; attacker.critChance=1;
        var rules=new RpgRules();
        var mob=CombatMath.damage(fx,attacker,new CombatStats(),rules,false,false,0);
        assertFalse(mob.critical()); assertEquals(11,mob.amount(),1e-8);
        assertEquals(0,CombatMath.damage(fx,attacker,new CombatStats(),rules,true,false,0).amount());
    }
    @Test void fixedAdditionIsNotMultipliedByCriticalDamage() {
        var fx=new SkillDefinition.Effect(); fx.amount=10; fx.coefficient=0; fx.fixedCoefficient=1;
        var a=new CombatStats(); a.fixedAttack=3; a.critChance=1; a.critMultiplier=2;
        assertEquals(23,CombatMath.damage(fx,a,new CombatStats(),new RpgRules(),false,false,0).amount());
    }
    @Test void tenacityDoesNotReduceKnockdown() {
        assertEquals(50,CombatMath.controlDuration(SkillDefinition.EffectType.STUN,100,.5));
        assertEquals(100,CombatMath.controlDuration(SkillDefinition.EffectType.KNOCKDOWN,100,.5));
    }
    @Test void invalidNumbersEnumsAndNestingAreRejected() {
        var s=new SkillDefinition(); s.range=Double.NaN;
        assertFalse(SkillCodec.validate(s).isEmpty());
        assertThrows(IllegalArgumentException.class,()->SkillCodec.decode("{\"castMode\":\"UNKNOWN\"}"));
        assertThrows(IllegalArgumentException.class,()->SkillCodec.decode("[".repeat(30)+"]".repeat(30)));
        assertThrows(IllegalArgumentException.class,()->SkillCodec.decode("{\"id\":\"mirror_moon_engine:../escape\"}"));
    }
    @Test void editingCopyDoesNotChangePublishedDefinition() {
        var s=new SkillDefinition(); var copy=SkillCodec.copy(s); copy.effects.get(0).amount=999;
        assertEquals(6,s.effects.get(0).amount);
    }
}
