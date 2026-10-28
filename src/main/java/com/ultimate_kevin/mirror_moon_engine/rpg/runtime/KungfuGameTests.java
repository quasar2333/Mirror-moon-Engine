package com.ultimate_kevin.mirror_moon_engine.rpg.runtime;

import com.ultimate_kevin.mirror_moon_engine.rpg.model.*;
import com.ultimate_kevin.mirror_moon_engine.rpg.network.RpgNetwork;
import net.minecraft.gametest.framework.*;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.gametest.*;
import java.util.*;
import static com.ultimate_kevin.mirror_moon_engine.rpg.model.SkillDefinition.*;

/** Heart regressions use an isolated library/world, preserving the real256-skill limit. */
@GameTestHolder("mirror_moon_kungfu")
@PrefixGameTestTemplate(false)
public final class KungfuGameTests {
    @GameTest(template="test_arena",timeoutTicks=55,batch="kungfu_activation")
    public static void heartDefaultPagesAreAuthoritativeAndKeepExistingBindings(GameTestHelper h){
        var f=kungfuFixture(h,50600);var p=f.player;var r=f.runtime;var c=r.character(p);var other=player(h,false,"heart-pages-other");
        c.loadout.set(0,f.member.id);c.loadout.set(16,f.legacy.id);var slots=List.copyOf(c.loadout);
        h.runAtTickTime(1,()->{
            h.assertTrue(r.bindKungfuPage(p,new RpgNetwork.BindKungfuPage(f.a.id,0,5,r.library.revision(f.a.id))),"Valid default page rejected");
            h.assertTrue(activate(f,f.a,""),"Binding interfered with separate activation cadence");
            h.assertTrue(r.bindKungfuPage(other,new RpgNetwork.BindKungfuPage(f.a.id,0,2,r.library.revision(f.a.id))),"Second player cannot bind own page");
        });
        h.runAtTickTime(5,()->h.assertTrue(!r.bindKungfuPage(p,new RpgNetwork.BindKungfuPage(f.a.id,0,1,r.library.revision(f.a.id))),"Stale binding changed page"));
        h.runAtTickTime(9,()->h.assertTrue(!r.bindKungfuPage(p,new RpgNetwork.BindKungfuPage(f.a.id,5,6,r.library.revision(f.a.id))),"Invalid page accepted"));
        h.runAtTickTime(13,()->h.assertTrue(!r.bindKungfuPage(p,new RpgNetwork.BindKungfuPage(f.member.id,0,1,r.library.revision(f.member.id))),"Ordinary skill acquired a heart binding"));
        h.runAtTickTime(17,()->h.assertTrue(!r.bindKungfuPage(p,new RpgNetwork.BindKungfuPage(f.a.id,5,1,r.library.revision(f.a.id)-1)),"Stale definition changed page"));
        h.runAtTickTime(21,()->{
            h.assertTrue(KungfuBarBindings.page(c,f.a.id)==5,"Rejected request mutated previous preference");
            h.assertTrue(r.bindKungfuPage(p,new RpgNetwork.BindKungfuPage(f.a.id,5,0,r.library.revision(f.a.id))),"Unbind rejected");
            c.skillRanks.put(f.b.id,0);
        });
        h.runAtTickTime(25,()->h.assertTrue(!r.bindKungfuPage(p,new RpgNetwork.BindKungfuPage(f.b.id,0,2,r.library.revision(f.b.id))),"Unlearned heart bound a page"));
        h.runAtTickTime(29,()->{
            c.skillRanks.put(f.b.id,1);
            h.assertTrue(r.bindKungfuPage(p,new RpgNetwork.BindKungfuPage(f.b.id,0,2,r.library.revision(f.b.id))),"Learned other heart cannot bind page");
        });
        h.runAtTickTime(33,()->{
            var data=p.server.overworld().getDataStorage().computeIfAbsent(PlayerProgress::load,PlayerProgress::new,PlayerProgress.KEY);
            var saved=PlayerProgress.load(data.save(new net.minecraft.nbt.CompoundTag()));
            h.assertTrue(saved.character(p.getUUID(),r.rules).kungfuBarPages.equals(Map.of(f.b.id,2))&&saved.character(other.getUUID(),r.rules).kungfuBarPages.equals(Map.of(f.a.id,2)),"PerUUID page persistence/isolation failed");
            h.assertTrue(c.loadout.equals(slots)&&c.activeKungfu.equals(f.a.id)&&c.cultivation==123&&c.copper==456,"Default page changed loadout/current heart/wallet");
            other.discard();done(h,p);
        });
    }
    private record KungfuFixture(ServerPlayer player,RpgServer runtime,SkillDefinition a,SkillDefinition b,SkillDefinition member,SkillDefinition legacy) {}
    private static KungfuFixture kungfuFixture(GameTestHelper h,int base){
        var p=player(h);var r=RpgServer.get(p.server);var hearts=new ArrayList<SkillDefinition>();
        for(int i=0;i<2;i++){var s=new SkillDefinition();s.id="mirror_moon_engine:test_heart_"+(base+i);s.name="心法"+(base+i);s.kungfu.mountId=base+i;s.ui.mountKungfuId=base+i;s.ui.schoolId=1;s.effects.clear();s.participatesInGcd=false;s.targetMode=TargetMode.SELF;s.cooldownTicks=40;hearts.add(s);}
        var member=skill("heart_member_"+base,EffectType.HEAL);member.targetMode=TargetMode.SELF;member.effects.get(0).recipient=Recipient.CASTER;member.effects.get(0).amount=2;member.durationTicks=1;member.kungfu.required=hearts.get(0).id;member.cooldownTicks=100;
        var legacy=SkillCodec.copy(member);legacy.id="mirror_moon_engine:test_heart_legacy_"+base;legacy.kungfu.required="";legacy.ui.mountKungfuId=base+1;legacy.ui.schoolId=1;
        try{for(var s:List.of(hearts.get(0),hearts.get(1),member,legacy))r.library.publish(s,r.library.revision(s.id));}catch(Exception ex){throw new RuntimeException(ex);}
        var c=r.character(p);c.activeKungfu="";c.cultivation=123;c.copper=456;c.loadout=Jx3ActionBarSlots.empty();r.trainingReset(p);p.setHealth(10);
        return new KungfuFixture(p,r,hearts.get(0),hearts.get(1),member,legacy);
    }
    private static boolean activate(KungfuFixture f,SkillDefinition s,String expected){return f.runtime.activateKungfu(f.player,new RpgNetwork.ActivateKungfu(s.id,expected,f.runtime.library.revision(s.id)));}
    @GameTest(template="test_arena",timeoutTicks=80,batch="kungfu_activation")
    public static void heartActivationGatesActualMemberCastAndPreservesLegacySkills(GameTestHelper h){
        var f=kungfuFixture(h,50100);var p=f.player;var r=f.runtime;
        h.runAtTickTime(1,()->{h.assertTrue(activate(f,f.a,""),"Learned heart did not activate");r.equip(p,new RpgNetwork.Equip(0,f.member.id));r.equip(p,new RpgNetwork.Equip(1,f.a.id));h.assertTrue(r.character(p).loadout.get(1).isEmpty(),"Heart equipped as a timeline attack");});
        h.runAtTickTime(7,()->r.cast(p,new RpgNetwork.Cast(0,-1,0,0,0)));
        h.runAtTickTime(11,()->{h.assertTrue(p.getHealth()==12,"Active-heart member did not heal through actual runtime");h.assertTrue(activate(f,f.b,f.a.id),"Second learned heart did not activate");});
        h.runAtTickTime(17,()->r.cast(p,new RpgNetwork.Cast(0,-1,0,0,0)));
        h.runAtTickTime(23,()->{h.assertTrue(p.getHealth()==12,"Inactive heart member still executed");h.assertTrue(r.character(p).clock.recovery().get(f.member.id).size()==1,"Heart switch reset actual member cooldown");r.equip(p,new RpgNetwork.Equip(0,f.legacy.id));r.cast(p,new RpgNetwork.Cast(0,-1,0,0,0));});
        h.runAtTickTime(28,()->{h.assertTrue(p.getHealth()==14&&r.character(p).cultivation==123&&r.character(p).copper==456,"Legacy UI grouping changed gameplay or activation charged a wallet");done(h,p);});
    }
    @GameTest(template="test_arena",timeoutTicks=65,batch="kungfu_activation")
    public static void heartActivationRejectsUnlearnedStaleForeignAndNonHeartIntent(GameTestHelper h){
        var f=kungfuFixture(h,50200);var c=f.runtime.character(f.player);c.skillRanks.put(f.a.id,0);
        h.runAtTickTime(1,()->h.assertTrue(!activate(f,f.a,""),"Unlearned heart activated"));
        h.runAtTickTime(7,()->{c.skillRanks.put(f.a.id,1);h.assertTrue(!f.runtime.activateKungfu(f.player,new RpgNetwork.ActivateKungfu(f.a.id,"",f.runtime.library.revision(f.a.id)-1)),"Stale heart definition accepted");});
        h.runAtTickTime(13,()->h.assertTrue(!activate(f,f.a,f.b.id),"Stale expected current heart accepted"));
        h.runAtTickTime(19,()->h.assertTrue(!activate(f,f.member,""),"Ordinary skill became a heart"));
        h.runAtTickTime(25,()->h.assertTrue(!f.runtime.activateKungfu(f.player,new RpgNetwork.ActivateKungfu("mirror_moon_engine:absent_heart","",1)),"Missing definition accepted"));
        h.runAtTickTime(31,()->{h.assertTrue(c.activeKungfu.isEmpty()&&c.cultivation==123&&c.copper==456&&c.loadout.stream().allMatch(String::isEmpty),"Rejected request mutated progress");h.assertTrue(activate(f,f.a,""),"Valid request after rejected intents failed");done(h,f.player);});
    }
    @GameTest(template="test_arena",timeoutTicks=65,batch="kungfu_activation")
    public static void heartActivationPreservesOwnCooldownAndBothGlobalClocks(GameTestHelper h){
        var f=kungfuFixture(h,50300);var c=f.runtime.character(f.player);
        h.runAtTickTime(1,()->h.assertTrue(activate(f,f.a,""),"First heart failed"));
        h.runAtTickTime(7,()->h.assertTrue(activate(f,f.b,f.a.id),"Second heart failed"));
        h.runAtTickTime(13,()->h.assertTrue(!activate(f,f.a,f.b.id)&&c.activeKungfu.equals(f.b.id),"Reactivation bypassed heart cooldown"));
        h.runAtTickTime(46,()->{h.assertTrue(activate(f,f.a,f.b.id),"Elapsed heart cooldown never became usable");h.assertTrue(c.clock.normalReady()==0&&c.clock.movementReady()==0,"Heart spent a combat or movement global clock");done(h,f.player);});
    }
    @GameTest(template="test_arena",timeoutTicks=80,batch="kungfu_activation")
    public static void heartActivationRejectsCombatCastingAndSpectatorWithoutInterruptingCast(GameTestHelper h){
        var f=kungfuFixture(h,50400);var p=f.player;var r=f.runtime;
        var cast=SkillCodec.copy(f.legacy);cast.id="mirror_moon_engine:test_heart_cast_50400";cast.castMode=CastMode.CAST;cast.castTicks=35;cast.allowMovement=true;
        try{r.library.publish(cast,r.library.revision(cast.id));}catch(Exception ex){throw new RuntimeException(ex);}
        r.equip(p,new RpgNetwork.Equip(0,cast.id));
        h.runAtTickTime(1,()->r.cast(p,new RpgNetwork.Cast(0,-1,0,0,0)));
        h.runAtTickTime(7,()->h.assertTrue(r.casting(p)&&!activate(f,f.a,"")&&r.casting(p),"Heart activation interrupted/bypassed the current cast"));
        // Forge FakePlayer does not run ServerPlayer's spawn-protection timer.
        h.runAtTickTime(43,()->{p.invulnerableTime=0;boolean hurt=p.hurt(p.damageSources().genericKill(),1);h.assertTrue(hurt,"Native damage fixture did not hurt the player");h.assertTrue(r.inCombat(p)&&!activate(f,f.a,""),"Heart activation bypassed combat");});
        h.runAtTickTime(49,()->{r.trainingReset(p);p.setGameMode(net.minecraft.world.level.GameType.SPECTATOR);h.assertTrue(!activate(f,f.a,""),"Spectator activated a heart");});
        h.runAtTickTime(55,()->{p.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);h.assertTrue(activate(f,f.a,""),"Available actor cannot activate after conditions clear");done(h,p);});
    }
    @GameTest(template="test_arena",timeoutTicks=45,batch="kungfu_activation")
    public static void heartActivationNbtOwnershipAndDeletedDefinitionRemainConsistent(GameTestHelper h){
        var f=kungfuFixture(h,50500);var p=f.player;var r=f.runtime;var other=player(h,false,"heart-other");
        h.runAtTickTime(1,()->h.assertTrue(activate(f,f.a,""),"Heart activation failed"));
        h.runAtTickTime(8,()->{var data=p.server.overworld().getDataStorage().computeIfAbsent(PlayerProgress::load,PlayerProgress::new,PlayerProgress.KEY);var restored=PlayerProgress.load(data.save(new net.minecraft.nbt.CompoundTag()));h.assertTrue(restored.character(p.getUUID(),r.rules).activeKungfu.equals(f.a.id)&&restored.character(other.getUUID(),r.rules).activeKungfu.isEmpty(),"Active heart did not persist per UUID");h.assertTrue(restored.character(p.getUUID(),r.rules).clock.recovery().containsKey(f.a.id),"Persisted heart cooldown disappeared");
            var duplicate=SkillCodec.copy(f.a);duplicate.id="mirror_moon_engine:test_heart_duplicate_50500";boolean rejected=false;try{r.library.publish(duplicate,0);}catch(IllegalArgumentException expected){rejected=true;}catch(Exception ex){throw new RuntimeException(ex);}h.assertTrue(rejected,"Ambiguous native heart binding was published");
            try{r.library.delete(f.a.id,r.library.revision(f.a.id));}catch(Exception ex){throw new RuntimeException(ex);}h.assertTrue(r.character(p).activeKungfu.isEmpty()&&!SkillLearning.active(r.character(p),f.member),"Deleted heart still authorizes its members");r.logout(other);other.discard();done(h,p);
        });
    }
    private static ServerPlayer player(GameTestHelper h) {
        return player(h,false);
    }
    private static ServerPlayer player(GameTestHelper h,boolean admin) {
        return player(h,admin,"rpg-test");
    }
    private static ServerPlayer player(GameTestHelper h,boolean admin,String name) {
        // Vanilla's mock login lacks a Netty pipeline under Forge. A Forge FakePlayer avoids a fabricated login channel.
        var p=new net.minecraftforge.common.util.FakePlayer(h.getLevel(),new com.mojang.authlib.GameProfile(UUID.randomUUID(),name)) {
            @Override public boolean isInvulnerableTo(net.minecraft.world.damagesource.DamageSource source){return false;}
            @Override public boolean canHarmPlayer(net.minecraft.world.entity.player.Player other){return true;}
            @Override public boolean hasPermissions(int level){return admin;}
        };
        var pos=h.absoluteVec(new Vec3(2.5,1,2.5));h.getLevel().addNewPlayer(p);
        p.moveTo(pos.x,pos.y,pos.z,0,0);p.setNoGravity(true);p.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);p.setHealth(p.getMaxHealth());
        RpgServer.get(p.server).trainingReset(p);return p;
    }
    private static SkillDefinition skill(String id,EffectType type) {
        var s=new SkillDefinition();s.id="mirror_moon_engine:test_"+id;s.name="Server test";s.targetMode=TargetMode.ENEMY;s.range=16;s.cooldownTicks=40;s.gcdGroup=GcdGroup.NONE;s.requireFacing=false;
        s.effects.get(0).type=type;s.effects.get(0).amount=10;s.effects.get(0).coefficient=0;s.effects.get(0).canCrit=false;
        s.costs.clear();s.costs.put("mana",10.0);return s;
    }
    private static void done(GameTestHelper h,ServerPlayer p){RpgServer.get(p.server).logout(p);p.discard();h.succeed();}
}
