package com.ultimate_kevin.mirror_moon_engine.rpg.runtime;

import com.ultimate_kevin.mirror_moon_engine.rpg.model.*;
import com.ultimate_kevin.mirror_moon_engine.rpg.network.RpgNetwork;
import net.minecraft.gametest.framework.*;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.gametest.*;
import java.util.*;

/** Authoritative plan/heart controllers, real skill clocks and SavedData integration. */
@GameTestHolder("mirror_moon_kungfu")
@PrefixGameTestTemplate(false)
public final class HeartTalentPlanGameTests {
    private static ServerPlayer player(GameTestHelper h,String name){
        var p=new net.minecraftforge.common.util.FakePlayer(h.getLevel(),new com.mojang.authlib.GameProfile(UUID.randomUUID(),name));
        h.getLevel().addNewPlayer(p);var pos=h.absoluteVec(new net.minecraft.world.phys.Vec3(2.5,1,2.5));p.moveTo(pos.x,pos.y,pos.z,0,0);p.setNoGravity(true);
        p.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);return p;
    }
    private static Map<String,SkillDefinition> library(RpgServer r){var map=new LinkedHashMap<String,SkillDefinition>();r.library.all().forEach(s->map.put(s.id,s));return map;}
    @GameTest(template="test_arena",timeoutTicks=55,batch="kungfu_activation")
    public static void originalFeeCommitCastsThroughExistingBackendAndPersistsPerHeartPerUuid(GameTestHelper h)throws Exception{
        var p=player(h,"heart-plans");var other=player(h,"heart-plans-other");var r=RpgServer.get(p.server);var created=new ArrayList<String>();
        var hearts=new ArrayList<SkillDefinition>();
        for(int mount:List.of(10026,10062)){
            var heart=r.library.all().stream().filter(s->s.kungfu.heart()&&s.kungfu.mountId==mount&&s.ui.schoolId==1).findFirst().orElse(null);
            if(heart==null){heart=new SkillDefinition();heart.id="mirror_moon_engine:test_heart_plan_"+mount;heart.name="Plan regression heart";
                heart.kungfu.mountId=mount;heart.ui.schoolId=1;heart.ui.mountKungfuId=mount;heart.targetMode=SkillDefinition.TargetMode.SELF;
                heart.effects.clear();heart.costs.clear();heart.participatesInGcd=false;r.library.publish(heart,r.library.revision(heart.id));created.add(heart.id);}
            hearts.add(heart);
        }
        var skills=new ArrayList<SkillDefinition>();
        for(int i=0;i<2;i++){
            var s=new SkillDefinition();s.id="mirror_moon_engine:test_heart_plan_talent_"+i;s.name="Plan regression talent"+i;
            s.ui.schoolId=1;s.ui.mountKungfuId=10026;s.ui.originalSkillId=i==0?24896:30654;s.kungfu.required=hearts.get(0).id;
            s.growth.talentGroup="heart_plan_regression";s.targetMode=SkillDefinition.TargetMode.SELF;s.participatesInGcd=false;s.cooldownTicks=100;s.durationTicks=1;s.costs.clear();
            var effect=s.effects.get(0);effect.type=SkillDefinition.EffectType.HEAL;effect.recipient=SkillDefinition.Recipient.CASTER;effect.amount=2;effect.coefficient=0;effect.canCrit=false;
            r.library.publish(s,r.library.revision(s.id));created.add(s.id);skills.add(s);
        }
        var c=r.character(p);c.activeKungfu=hearts.get(0).id;c.stats.level=130;c.cultivation=1000;c.talentPlan=1;c.heartTalentPlans.clear();c.talentPlans.clear();c.talents.clear();
        c.talents.put("heart_plan_regression",skills.get(0).id);c.talentPlans.put(2,new LinkedHashMap<>(Map.of("heart_plan_regression",skills.get(1).id)));
        c.loadout=Jx3ActionBarSlots.empty();c.loadout.set(0,skills.get(0).id);c.itemShortcuts.clear();r.trainingReset(p);p.setHealth(10);
        var rules=Jx3TalentRules.bundled();var quote=TalentPlanChanges.quote(c,c.activeKungfu,2,library(r),r.library::revision,rules);
        h.assertTrue(quote.valid()&&quote.cost()==300,"Original point fee was not quoted from the real library");
        var request=new TalentPlanChange(UUID.randomUUID(),c.activeKungfu,1,2,TalentRecommendation.fingerprint(c.talents),TalentRecommendation.fingerprint(quote.selections()),quote.cost(),quote.revisions(),true);
        h.runAtTickTime(1,()->r.cast(p,new RpgNetwork.Cast(0,-1,0,0,0)));
        h.runAtTickTime(8,()->{
            h.assertTrue(p.getHealth()==12,"Old selected custom skill did not execute");
            h.assertTrue(r.enableTalentPlan(p,request),"Authoritative plan controller rejected the original quoted change");
            h.assertTrue(c.cultivation==700&&c.talentPlan==2&&c.loadout.get(0).equals(skills.get(1).id),"Original fee/plan/binding commit differs");
            h.assertTrue(c.clock.recovery().containsKey(skills.get(0).id),"Plan change reset the old custom skill cooldown");
        });
        h.runAtTickTime(15,()->r.cast(p,new RpgNetwork.Cast(0,-1,0,0,0)));
        h.runAtTickTime(23,()->{
            h.assertTrue(p.getHealth()==14&&c.clock.recovery().containsKey(skills.get(1).id),"Replaced skill did not use the existing cast/cooldown runtime");
            h.assertTrue(r.activateKungfu(p,new RpgNetwork.ActivateKungfu(hearts.get(1).id,c.activeKungfu,r.library.revision(hearts.get(1).id))),"Heart B activation controller rejected the switch");
        });
        h.runAtTickTime(31,()->{
            var b=TalentPlanChanges.quote(c,c.activeKungfu,5,library(r),r.library::revision,rules);h.assertTrue(b.valid(),b.failure());
            var change=new TalentPlanChange(UUID.randomUUID(),c.activeKungfu,c.talentPlan,5,TalentRecommendation.fingerprint(c.talents),TalentRecommendation.fingerprint(b.selections()),b.cost(),b.revisions(),false);
            h.assertTrue(r.enableTalentPlan(p,change),"Heart B could not enable its own empty plan5");
        });
        h.runAtTickTime(40,()->{
            h.assertTrue(r.activateKungfu(p,new RpgNetwork.ActivateKungfu(hearts.get(0).id,c.activeKungfu,r.library.revision(hearts.get(0).id))),"Heart A activation controller rejected the return");
            h.assertTrue(c.talentPlan==2&&c.talents.get("heart_plan_regression").equals(skills.get(1).id),"Heart A lost its current plan");
        });
        h.runAtTickTime(48,()->{
            var data=p.server.overworld().getDataStorage().computeIfAbsent(PlayerProgress::load,PlayerProgress::new,PlayerProgress.KEY);
            var saved=PlayerProgress.load(data.save(new net.minecraft.nbt.CompoundTag()));var restored=saved.character(p.getUUID(),r.rules);
            h.assertTrue(restored.heartTalentPlans.get(hearts.get(0).id).current==2&&restored.heartTalentPlans.get(hearts.get(1).id).current==5
                    &&restored.cultivation==700&&restored.talentPlans.containsKey(2),"Real SavedData omitted per-heart or legacy plan data");
            h.assertTrue(saved.character(other.getUUID(),r.rules).heartTalentPlans.isEmpty(),"Another UUID received the plan book");
            r.logout(p);r.logout(other);p.discard();other.discard();
            try{for(String id:created)r.library.delete(id,r.library.revision(id));}catch(Exception error){throw new IllegalStateException(error);}h.succeed();
        });
    }
}
