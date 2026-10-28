package com.ultimate_kevin.mirror_moon_engine.rpg.runtime;

import com.ultimate_kevin.mirror_moon_engine.rpg.model.*;
import com.ultimate_kevin.mirror_moon_engine.rpg.network.RpgNetwork;
import net.minecraft.gametest.framework.*;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.gametest.*;
import java.util.*;

/** Real controllers for each native-fee entry, in batches separate from temporary heart fixtures. */
@GameTestHolder("mirror_moon_kungfu")
@PrefixGameTestTemplate(false)
public final class TalentFeeGameTests {
    private record Fixture(ServerPlayer p,RpgServer r,SkillDefinition heart,List<SkillDefinition> skills,List<String> created){
        PlayerProgress.Character character(){return r.character(p);}
        SkillDefinition skill(int index){return skills.get(index);}
        TalentRecommendation request(long cost){
            var ids=List.of(skill(1).id,skill(5).id,skill(3).id,skill(2).id);var versions=new LinkedHashMap<String,Integer>();versions.put(heart.id,r.library.revision(heart.id));ids.forEach(id->versions.put(id,r.library.revision(id)));
            return new TalentRecommendation(UUID.randomUUID(),heart.id,character().talentPlan,TalentRecommendation.fingerprint(character().talents),cost,ids,versions,true);
        }
    }
    private static Fixture fixture(GameTestHelper h,String suffix)throws Exception{
        var p=new net.minecraftforge.common.util.FakePlayer(h.getLevel(),new com.mojang.authlib.GameProfile(UUID.randomUUID(),"talent-fee-"+suffix)){
            @Override public boolean isInvulnerableTo(net.minecraft.world.damagesource.DamageSource source){return false;}
        };
        h.getLevel().addNewPlayer(p);var at=h.absoluteVec(new net.minecraft.world.phys.Vec3(2.5,1,2.5));p.moveTo(at.x,at.y,at.z,0,0);p.setNoGravity(true);p.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
        var r=RpgServer.get(p.server);var created=new ArrayList<String>();String prefix="mirror_moon_engine:test_fee_"+suffix+"/";
        var heart=r.library.all().stream().filter(s->s.kungfu.heart()&&s.ui.schoolId==1&&s.kungfu.mountId==10026).findFirst().orElse(null);
        if(heart==null){heart=new SkillDefinition();heart.id=prefix+"heart";heart.ui.schoolId=1;heart.ui.mountKungfuId=10026;heart.kungfu.mountId=10026;heart.effects.clear();heart.costs.clear();heart.targetMode=SkillDefinition.TargetMode.SELF;heart.participatesInGcd=false;r.library.publish(heart,r.library.revision(heart.id));created.add(heart.id);}
        int[] originals={24896,30654,6781,15001,5666,44401};var skills=new ArrayList<SkillDefinition>();
        for(int index=0;index<6;index++){
            var s=new SkillDefinition();s.id=prefix+index;s.ui.schoolId=1;s.ui.mountKungfuId=10026;s.ui.originalSkillId=originals[index];s.kungfu.required=heart.id;
            s.growth.talentGroup="test_fee_"+suffix+"/"+(index<2?"regular":"mixed");s.growth.talentChoices=index<2?1:3;s.ui.talentKind=index<2?SkillUi.TalentKind.REGULAR:SkillUi.TalentKind.MIXED;s.growth.initiallyLearned=false;s.growth.learnCost=3;
            s.costs.clear();s.durationTicks=1;s.cooldownTicks=100;s.participatesInGcd=false;s.targetMode=SkillDefinition.TargetMode.SELF;
            var effect=s.effects.get(0);effect.type=SkillDefinition.EffectType.HEAL;effect.recipient=SkillDefinition.Recipient.CASTER;effect.amount=2;effect.coefficient=0;effect.canCrit=false;
            r.library.publish(s,r.library.revision(s.id));created.add(s.id);skills.add(s);
        }
        var c=r.character(p);c.activeKungfu=heart.id;c.stats.level=130;c.cultivation=1000;c.talentPlan=1;c.heartTalentPlans.clear();c.talentPlans.clear();c.talents.clear();c.loadout=Jx3ActionBarSlots.empty();c.itemShortcuts.clear();
        for(int index:new int[]{0,2,3,4})c.skillRanks.put(skills.get(index).id,1);c.skillRanks.put(heart.id,1);
        c.talents.put(skills.get(0).growth.talentKey(),skills.get(0).id);for(int index=0;index<3;index++)c.talents.put(skills.get(2).growth.talentKey()+"#"+index,skills.get(index+2).id);
        c.loadout.set(0,skills.get(0).id);c.loadout.set(1,skills.get(4).id);c.loadout.set(127,skills.get(0).id);r.trainingReset(p);p.setHealth(10);
        return new Fixture(p,r,heart,skills,created);
    }
    private static String state(Fixture f){var c=f.character();return SkillCodec.GSON.toJson(List.of(c.cultivation,c.activeKungfu,c.talentPlan,c.talents,c.skillRanks,c.talentPlans,c.heartTalentPlans,c.loadout));}
    private static void done(GameTestHelper h,Fixture f){
        f.r.logout(f.p);f.p.discard();try{for(String id:f.created)f.r.library.delete(id,f.r.library.revision(id));}catch(Exception error){throw new IllegalStateException(error);}h.succeed();
    }
    @GameTest(template="test_arena",timeoutTicks=85,batch="talent_fees_core")
    public static void singleMixedAndLegacyPlanControllersShareNativeFeesAndPersistActualSelections(GameTestHelper h)throws Exception{
        var f=fixture(h,"core");var c=f.character();String pool=f.skill(2).growth.talentKey();
        h.runAtTickTime(1,()->{h.assertTrue(f.r.learn(f.p,f.skill(1).id,false),"Native single learning failed");h.assertTrue(c.cultivation==697&&c.skillRanks.get(f.skill(1).id)==1&&c.talents.containsValue(f.skill(1).id),"Single learning did not charge3+300 atomically");});
        h.runAtTickTime(7,()->{h.assertTrue(f.r.learn(f.p,f.skill(0).id,true),"Known single switch failed");h.assertTrue(c.cultivation==397,"Known single switch did not charge300");});
        h.runAtTickTime(13,()->{c.cultivation=299;String before=state(f);h.assertTrue(!f.r.learn(f.p,f.skill(1).id,true),"Native single fee bypassed insufficient wallet");h.assertTrue(before.equals(state(f)),"Rejected single learning changed progress");});
        h.runAtTickTime(19,()->{c.cultivation=1000;h.assertTrue(f.r.mixedTalents(f.p,new RpgNetwork.MixedTalents(pool,List.of(f.skill(2).id,f.skill(3).id,f.skill(4).id),List.of(f.skill(5).id,f.skill(3).id,f.skill(2).id))),"Native mixed switch failed");h.assertTrue(c.cultivation==697&&c.skillRanks.get(f.skill(5).id)==1,"Mixed change did not charge3+300");});
        h.runAtTickTime(25,()->{h.assertTrue(f.r.mixedTalents(f.p,new RpgNetwork.MixedTalents(pool,List.of(f.skill(2).id,f.skill(3).id,f.skill(5).id),List.of(f.skill(2).id,f.skill(3).id,f.skill(5).id))),"Retained mixed reorder failed");h.assertTrue(c.cultivation==697,"Retained mixed choices were charged twice");});
        h.runAtTickTime(31,()->h.assertTrue(f.r.talentPlan(f.p,2,true),"Compatible plan copy failed"));
        h.runAtTickTime(37,()->h.assertTrue(f.r.learn(f.p,f.skill(1).id,true)&&c.cultivation==397,"Native single changed through legacy flow without fee"));
        h.runAtTickTime(43,()->{h.assertTrue(f.r.talentPlan(f.p,1,false),"Compatible plan restore failed");h.assertTrue(c.cultivation==97&&c.talentPlan==1&&c.talents.containsValue(f.skill(0).id),"Legacy packet15 bypassed native300 restore fee");});
        h.runAtTickTime(49,()->f.r.cast(f.p,new RpgNetwork.Cast(0,-1,0,0,0)));
        h.runAtTickTime(61,()->{
            h.assertTrue(f.p.getHealth()==12&&c.clock.recovery().containsKey(f.skill(0).id),"Restored talent did not execute the existing custom cast/cooldown");
            var data=f.p.server.overworld().getDataStorage().computeIfAbsent(PlayerProgress::load,PlayerProgress::new,PlayerProgress.KEY);var saved=PlayerProgress.load(data.save(new net.minecraft.nbt.CompoundTag())).character(f.p.getUUID(),f.r.rules);
            h.assertTrue(saved.cultivation==97&&saved.heartTalentPlans.get(f.heart.id).current==1&&saved.talents.equals(c.talents)&&saved.skillRanks.equals(c.skillRanks),"Native fees/learning/heart plan failed real SavedData roundtrip");done(h,f);
        });
    }
    @GameTest(template="test_arena",timeoutTicks=45,batch="talent_fees_recommend")
    public static void recommendationRequiresAggregateNativeAndLearningQuoteBeforeAnyMutation(GameTestHelper h)throws Exception{
        var f=fixture(h,"recommend");var c=f.character();
        h.runAtTickTime(1,()->{String before=state(f);h.assertTrue(!f.r.recommendTalents(f.p,f.request(6)),"Recommendation accepted a learning-only quote");h.assertTrue(before.equals(state(f)),"Rejected price partially learned or changed choices");});
        h.runAtTickTime(7,()->{c.cultivation=605;String before=state(f);h.assertTrue(!f.r.recommendTalents(f.p,f.request(606)),"Aggregate606 fee bypassed wallet605");h.assertTrue(before.equals(state(f)),"Insufficient aggregate price changed progress");});
        h.runAtTickTime(13,()->{c.cultivation=1000;h.assertTrue(f.r.recommendTalents(f.p,f.request(606)),"Native recommendation606 was rejected");h.assertTrue(c.cultivation==394&&c.loadout.get(0).equals(f.skill(1).id)&&c.loadout.get(127).equals(f.skill(1).id)&&c.loadout.get(1).equals(f.skill(5).id),"Native recommendation fee/shortcut replacement differs");});
        h.runAtTickTime(21,()->{h.assertTrue(f.r.recommendTalents(f.p,f.request(0)),"Unchanged recommendation was rejected");h.assertTrue(c.cultivation==394,"Unchanged native recommendation charged again");done(h,f);});
    }
    @GameTest(template="test_arena",timeoutTicks=45,batch="talent_fees_guards")
    public static void everyTalentEntryRejectsCombatBeforeSavingOrSpending(GameTestHelper h)throws Exception{
        var f=fixture(h,"guards");var c=f.character();f.p.invulnerableTime=0;
        h.assertTrue(f.p.hurt(f.p.damageSources().genericKill(),1)&&f.r.inCombat(f.p),"Real damage did not enter the authoritative combat state");
        String before=state(f);String pool=f.skill(2).growth.talentKey();
        h.runAtTickTime(1,()->h.assertTrue(!f.r.learn(f.p,f.skill(1).id,false),"Single talent learning bypassed combat"));
        h.runAtTickTime(7,()->h.assertTrue(!f.r.mixedTalents(f.p,new RpgNetwork.MixedTalents(pool,List.of(f.skill(2).id,f.skill(3).id,f.skill(4).id),List.of(f.skill(2).id,f.skill(3).id,f.skill(5).id))),"Mixed selection bypassed combat"));
        h.runAtTickTime(13,()->h.assertTrue(!f.r.recommendTalents(f.p,f.request(606)),"Recommendation bypassed combat"));
        h.runAtTickTime(19,()->h.assertTrue(!f.r.talentPlan(f.p,2,true),"Legacy save bypassed combat"));
        h.runAtTickTime(25,()->{h.assertTrue(before.equals(state(f)),"Rejected combat operations changed wallet, learning, bindings or saved plans");done(h,f);});
    }
}
