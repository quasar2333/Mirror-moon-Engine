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

/** Real Forge server tests exercise packets' handlers, vanilla entities, events and world storage. */
@GameTestHolder("mirror_moon_engine")
@PrefixGameTestTemplate(false)
public final class RpgGameTests {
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
        p.moveTo(pos.x,pos.y,pos.z,0,0);p.setNoGravity(true);p.setHealth(p.getMaxHealth());
        RpgServer.get(p.server).trainingReset(p);return p;
    }
    private static LivingEntity dummy(GameTestHelper h,double x,double z) {
        var target=h.spawnWithNoFreeWill(EntityType.COW,new Vec3(x,1,z));
        target.getAttribute(Attributes.MAX_HEALTH).setBaseValue(100);target.setHealth(100);target.setNoGravity(true);return target;
    }
    private static SkillDefinition skill(String id,EffectType type) {
        var s=new SkillDefinition();s.id="mirror_moon_engine:test_"+id;s.name="Server test";s.targetMode=TargetMode.ENEMY;s.range=16;s.cooldownTicks=40;s.gcdGroup=GcdGroup.NONE;s.requireFacing=false;
        s.effects.get(0).type=type;s.effects.get(0).amount=10;s.effects.get(0).coefficient=0;s.effects.get(0).canCrit=false;
        s.costs.clear();s.costs.put("mana",10.0);return s;
    }
    private static void equip(ServerPlayer p,SkillDefinition s) {
        var r=RpgServer.get(p.server);
        try{r.library.publish(s,r.library.revision(s.id));}catch(Exception ex){throw new RuntimeException(ex);}
        r.equip(p,new RpgNetwork.Equip(0,s.id));
    }
    private static void cast(ServerPlayer p,LivingEntity target){RpgServer.get(p.server).cast(p,new RpgNetwork.Cast(0,target==null?-1:target.getId(),0,0,0));}
    private static void done(GameTestHelper h,ServerPlayer p){RpgServer.get(p.server).logout(p);p.discard();h.succeed();}

    @GameTest(template="test_arena",timeoutTicks=50)
    public static void partyRosterKeepsDistantOfflineMembersAndRejectsOutsiders(GameTestHelper h) {
        String suffix=UUID.randomUUID().toString().substring(0,6);
        var viewer=player(h,false,"pv_"+suffix);var member=player(h,false,"pm_"+suffix);
        var outsider=player(h,false,"po_"+suffix);var r=RpgServer.get(viewer.server);
        var board=viewer.getScoreboard();var team=board.addPlayerTeam("party_"+suffix);
        board.addPlayerToTeam(viewer.getScoreboardName(),team);board.addPlayerToTeam(member.getScoreboardName(),team);
        board.addPlayerToTeam("offline_"+suffix,team);board.addPlayerToTeam(UUID.randomUUID().toString(),team);
        member.setPos(viewer.getX()+1000,viewer.getY(),viewer.getZ());member.setHealth(7);
        r.setRole(member,"实际职业","SHIELD");
        var snapshot=com.ultimate_kevin.mirror_moon_engine.rpg.model.SkillCodec.GSON.toJsonTree(r.partySnapshot(viewer)).getAsJsonObject();
        var members=snapshot.getAsJsonArray("members");h.assertTrue(members.size()==3,"Roster lost distant/offline players or included a mob/outsider");
        var distant=members.asList().stream().map(com.google.gson.JsonElement::getAsJsonObject)
                .filter(v->v.get("uuid").getAsString().equals(member.getUUID().toString())).findFirst().orElseThrow();
        h.assertTrue(distant.get("online").getAsBoolean()&&distant.get("health").getAsFloat()==7,"Roster did not use real remote health");
        h.assertTrue(distant.get("role").getAsString().equals("实际职业")&&distant.get("roleIcon").getAsString().equals("SHIELD"),"Role metadata was fabricated");
        h.assertTrue(distant.get("distance").getAsDouble()>999&&distant.get("entity").getAsInt()==member.getId(),"Remote identity or distance was stale");
        h.assertTrue(members.asList().stream().map(com.google.gson.JsonElement::getAsJsonObject).anyMatch(v->!v.get("online").getAsBoolean()&&v.get("entity").getAsInt()==-1),"Offline member retained a selectable entity");
        board.removePlayerFromTeam(member.getScoreboardName(),team);
        var after=com.ultimate_kevin.mirror_moon_engine.rpg.model.SkillCodec.GSON.toJsonTree(r.partySnapshot(viewer)).getAsJsonObject().getAsJsonArray("members");
        h.assertTrue(after.size()==2,"Leaving a team did not remove its roster entry");
        board.removePlayerTeam(team);r.logout(member);member.discard();r.logout(outsider);outsider.discard();done(h,viewer);
    }

    @GameTest(template="test_arena",timeoutTicks=50)
    public static void partyRosterNeverInventsASoloTeamAndReportsOtherDimensions(GameTestHelper h) {
        String suffix=UUID.randomUUID().toString().substring(0,6);var viewer=player(h,false,"pd_"+suffix);
        var r=RpgServer.get(viewer.server);
        var solo=com.ultimate_kevin.mirror_moon_engine.rpg.model.SkillCodec.GSON.toJsonTree(r.partySnapshot(viewer)).getAsJsonObject();
        h.assertTrue(solo.getAsJsonArray("members").isEmpty(),"Solo player was given an invented party");
        var nether=viewer.server.getLevel(net.minecraft.world.level.Level.NETHER);
        var remote=new net.minecraftforge.common.util.FakePlayer(nether,new com.mojang.authlib.GameProfile(UUID.randomUUID(),"pn_"+suffix));
        nether.addNewPlayer(remote);remote.setNoGravity(true);remote.moveTo(0,128,0);r.trainingReset(remote);
        var board=viewer.getScoreboard();var team=board.addPlayerTeam("dim_"+suffix);
        board.addPlayerToTeam(viewer.getScoreboardName(),team);board.addPlayerToTeam(remote.getScoreboardName(),team);
        var members=com.ultimate_kevin.mirror_moon_engine.rpg.model.SkillCodec.GSON.toJsonTree(r.partySnapshot(viewer)).getAsJsonObject().getAsJsonArray("members");
        var entry=members.asList().stream().map(com.google.gson.JsonElement::getAsJsonObject).filter(v->v.get("uuid").getAsString().equals(remote.getUUID().toString())).findFirst().orElseThrow();
        h.assertTrue(entry.get("online").getAsBoolean()&&!entry.get("sameDimension").getAsBoolean()&&!entry.has("distance"),"Different dimension produced a false usable distance");
        h.assertTrue(entry.get("dimension").getAsString().equals("minecraft:the_nether"),"Remote dimension was incorrect");
        board.removePlayerTeam(team);r.logout(remote);remote.discard();done(h,viewer);
    }

    @GameTest(template="test_arena",timeoutTicks=50)
    public static void invalidIntentNeverSpends(GameTestHelper h) {
        var p=player(h);var target=dummy(h,10.5,2.5);var s=skill("rejected",EffectType.DAMAGE);s.range=3;equip(p,s);
        var r=RpgServer.get(p.server);double before=r.character(p).resources.get("mana");cast(p,target);
        h.assertTrue(target.getHealth()==100,"Out of range target took damage");
        h.assertTrue(r.character(p).resources.get("mana")==before,"Rejected cast spent resources");
        h.assertTrue(r.character(p).clock.recovery().isEmpty(),"Rejected cast spent a charge");done(h,p);
    }
    @GameTest(template="test_arena",timeoutTicks=50)
    public static void acceptedHitSpendsExactlyOnce(GameTestHelper h) {
        var p=player(h);var target=dummy(h,5.5,2.5);var bystander=dummy(h,6.5,2.5);equip(p,skill("hit",EffectType.DAMAGE));
        var r=RpgServer.get(p.server);cast(p,target);cast(p,target);
        h.assertTrue(target.getHealth()<100,"Accepted cast did not hurt the target");
        h.assertTrue(bystander.getHealth()==100,"Single-target cast hurt a bystander");
        h.assertTrue(r.character(p).resources.get("mana")==90,"Repeated request spent resources twice");
        h.assertTrue(r.character(p).clock.recovery().values().stream().mapToInt(List::size).sum()==1,"Charge not recorded once");done(h,p);
    }
    @GameTest(template="test_arena",timeoutTicks=50)
    public static void solidWallRejectsTarget(GameTestHelper h) {
        var p=player(h);var target=dummy(h,6.5,2.5);equip(p,skill("wall",EffectType.DAMAGE));
        for(int y=1;y<4;y++)h.setBlock(4,y,2,Blocks.STONE);
        cast(p,target);h.assertTrue(target.getHealth()==100,"Skill passed through a wall");h.assertTrue(RpgServer.get(p.server).character(p).resources.get("mana")==100,"Blocked skill spent resources");done(h,p);
    }
    @GameTest(template="test_arena",timeoutTicks=60)
    public static void movementInterruptsBeforeHit(GameTestHelper h) {
        var p=player(h);var target=dummy(h,5.5,2.5);var s=skill("moving",EffectType.DAMAGE);s.castMode=CastMode.CAST;s.castTicks=12;s.allowMovement=false;s.stationaryGraceTicks=0;equip(p,s);cast(p,target);
        p.setPos(p.getX()+1,p.getY(),p.getZ());
        h.runAfterDelay(16,()->{h.assertTrue(target.getHealth()==100,"Interrupted cast still hit");done(h,p);});
    }
    @GameTest(template="test_arena",timeoutTicks=60)
    public static void shieldAbsorbsVanillaDamage(GameTestHelper h) {
        var p=player(h);var target=dummy(h,5.5,2.5);var s=skill("shield",EffectType.SHIELD);s.targetMode=TargetMode.ALLY;s.effects.get(0).duration=100;s.effects.get(0).amount=8;equip(p,s);cast(p,target);
        float before=target.getHealth();target.hurt(target.damageSources().generic(),5);
        h.assertTrue(target.getHealth()==before,"Shield did not intercept vanilla LivingHurtEvent");
        target.invulnerableTime=0;target.hurt(target.damageSources().generic(),5);
        h.assertTrue(target.getHealth()==before-2,"Remaining shield amount was not consumed: "+target.getHealth());done(h,p);
    }
    @GameTest(template="test_arena",timeoutTicks=60)
    public static void dotIncludesFinalPulse(GameTestHelper h) {
        var p=player(h);var target=dummy(h,5.5,2.5);var s=skill("dot",EffectType.DOT);var fx=s.effects.get(0);fx.duration=8;fx.interval=4;fx.amount=5;fx.damageKind=DamageKind.SPELL;equip(p,s);cast(p,target);
        h.runAfterDelay(12,()->{h.assertTrue(Math.abs(target.getHealth()-90)<.01,"DOT should tick at 4 and 8, including expiry");done(h,p);});
    }
    @GameTest(template="test_arena",timeoutTicks=60)
    public static void controlImmunityPreventsKnockback(GameTestHelper h) {
        var p=player(h);var protectedTarget=dummy(h,5.5,2.5);var exposedTarget=dummy(h,5.5,5.5);
        var immunity=skill("immunity",EffectType.CONTROL_IMMUNITY);immunity.targetMode=TargetMode.ALLY;immunity.effects.get(0).duration=60;
        equip(p,immunity);cast(p,protectedTarget);
        h.runAfterDelay(3,()->{
            var push=skill("push_immune",EffectType.KNOCKBACK);push.effects.get(0).amount=2;equip(p,push);
            Vec3 before=protectedTarget.getDeltaMovement();cast(p,protectedTarget);
            h.assertTrue(protectedTarget.getDeltaMovement().distanceToSqr(before)<1e-8,"Immune target was knocked back");
        });
        h.runAfterDelay(6,()->{
            var push=skill("push_exposed",EffectType.KNOCKBACK);push.effects.get(0).amount=2;equip(p,push);cast(p,exposedTarget);
            h.assertTrue(exposedTarget.getDeltaMovement().horizontalDistanceSqr()>1,"Unprotected target was not knocked back");done(h,p);
        });
    }
    @GameTest(template="test_arena",timeoutTicks=60)
    public static void cancelledCastCannotFireLater(GameTestHelper h) {
        var p=player(h);var target=dummy(h,5.5,2.5);var s=skill("cancel",EffectType.DAMAGE);s.castMode=CastMode.CAST;s.castTicks=10;equip(p,s);cast(p,target);
        RpgServer.get(p.server).cancel(p,"test cancel");
        h.runAfterDelay(14,()->{h.assertTrue(target.getHealth()==100,"Cancelled cast fired");done(h,p);});
    }
    @GameTest(template="test_arena",timeoutTicks=50)
    public static void transitionClearsControlButKeepsCooldown(GameTestHelper h) {
        var p=player(h);var r=RpgServer.get(p.server);var s=skill("transition",EffectType.STUN);
        s.targetMode=TargetMode.SELF;s.effects.get(0).duration=100;equip(p,s);cast(p,null);
        h.assertTrue(r.blocksAttack(p),"Fixture did not apply control");
        r.transition(p);
        h.assertTrue(!r.blocksAttack(p),"Old control anchor survived world/entity transition");
        h.assertTrue(r.character(p).resources.get("mana")==90,"Transition refilled resources");
        var clock=new SkillClock();clock.restore(r.character(p).clock);
        h.assertTrue(clock.charges(s,r.now())==0,"Transition reset skill cooldown");done(h,p);
    }
    @GameTest(template="test_arena",timeoutTicks=50)
    public static void stalePublicationDoesNotOverwrite(GameTestHelper h) {
        var p=player(h);var r=RpgServer.get(p.server);var s=skill("revision",EffectType.HEAL);equip(p,s);int revision=r.library.revision(s.id);
        boolean rejected=false;s.name="Should not overwrite";
        try{r.library.publish(s,revision-1);}catch(IllegalArgumentException expected){rejected=true;}catch(Exception e){throw new RuntimeException(e);}
        h.assertTrue(rejected,"Stale revision was accepted");h.assertTrue(!r.library.get(s.id).name.equals(s.name),"Stale write mutated live library");
        try{r.library.load();}catch(Exception ex){throw new RuntimeException(ex);}
        h.assertTrue(r.library.get(s.id)!=null,"Published skill did not survive disk reload");done(h,p);
    }
    @GameTest(template="test_arena",timeoutTicks=50)
    public static void hostileClientCannotPublish(GameTestHelper h) {
        var p=player(h);var r=RpgServer.get(p.server);var s=skill("unauthorized",EffectType.DAMAGE);
        r.publish(p,new RpgNetwork.Publish(r.library.revision(s.id),SkillCodec.encode(s)));
        h.assertTrue(r.library.get(s.id)==null,"Non-operator published a skill");
        var ground=skill("ground",EffectType.DAMAGE);ground.targetMode=TargetMode.GROUND;equip(p,ground);
        r.cast(p,new RpgNetwork.Cast(0,-1,Double.NaN,0,0));h.assertTrue(r.character(p).resources.get("mana")==100,"NaN ground target spent mana");done(h,p);
    }
    @GameTest(template="test_arena",timeoutTicks=60)
    public static void deletionClearsBindingsAndStopsPendingDamage(GameTestHelper h) {
        var p=player(h,true);var other=player(h);var r=RpgServer.get(p.server);var s=skill("delete_pending",EffectType.DAMAGE);
        s.castMode=CastMode.CAST;s.castTicks=12;var target=dummy(h,5.5,2.5);equip(p,s);r.equip(other,new RpgNetwork.Equip(1,s.id));
        r.npcs.configure((net.minecraft.world.entity.Mob)target,List.of(s.id));cast(p,target);
        r.deleteSkill(p,new RpgNetwork.DeleteSkill(s.id,r.library.revision(s.id)));
        h.assertTrue(r.library.get(s.id)==null,"Operator deletion did not remove the skill");
        h.assertTrue(r.character(p).loadout.get(0).isEmpty()&&r.character(other).loadout.get(1).isEmpty(),"Deleted skill remained equipped");
        h.assertTrue(r.npcs.skills((net.minecraft.world.entity.Mob)target).isEmpty(),"NPC kept the deleted skill");
        try{var disk=new SkillLibrary(p.server.getWorldPath(net.minecraft.world.level.storage.LevelResource.ROOT).resolve("mirror_moon_engine/skills"));disk.load();h.assertTrue(disk.get(s.id)==null,"Fresh library resurrected the deleted skill");}catch(Exception ex){throw new RuntimeException(ex);}
        h.runAfterDelay(16,()->{h.assertTrue(target.getHealth()==100,"Deleted cast fired delayed damage");RpgServer.get(other.server).logout(other);other.discard();done(h,p);});
    }
    @GameTest(template="test_arena",timeoutTicks=50)
    public static void hostileClientCannotDelete(GameTestHelper h) {
        var p=player(h);var s=skill("delete_denied",EffectType.DAMAGE);equip(p,s);var r=RpgServer.get(p.server);
        r.deleteSkill(p,new RpgNetwork.DeleteSkill(s.id,r.library.revision(s.id)));
        h.assertTrue(r.library.get(s.id)!=null&&r.character(p).loadout.get(0).equals(s.id),"Non-operator deleted a skill");done(h,p);
    }
    @GameTest(template="test_arena",timeoutTicks=60)
    public static void chargeAndLoadoutSurviveCharacterSave(GameTestHelper h) {
        var p=player(h);var target=dummy(h,5.5,2.5);var s=skill("save",EffectType.DAMAGE);equip(p,s);cast(p,target);
        var r=RpgServer.get(p.server);var data=new PlayerProgress();var c=data.character(p.getUUID(),r.rules);var original=r.character(p);
        c.loadout=new ArrayList<>(original.loadout);c.resources=new LinkedHashMap<>(original.resources);c.clock=original.clock;c.stats=original.stats;
        var restored=PlayerProgress.load(data.save(new net.minecraft.nbt.CompoundTag())).character(p.getUUID(),r.rules);
        var clock=new SkillClock();clock.restore(restored.clock);
        h.assertTrue(restored.loadout.get(0).equals(s.id),"Loadout was not persisted");h.assertTrue(restored.resources.get("mana")==90,"Resources were not persisted");
        h.assertTrue(clock.charges(s,r.now())==0,"Cooldown reset on reload");done(h,p);
    }
    @GameTest(template="test_arena",timeoutTicks=80)
    public static void comboRequiresAndConsumesState(GameTestHelper h) {
        var p=player(h);var target=dummy(h,5.5,2.5);var r=RpgServer.get(p.server);
        var finish=skill("combo_finish",EffectType.DAMAGE);finish.requiresBuff="test_intent";finish.consumeRequiredBuff=true;equip(p,finish);cast(p,target);
        h.assertTrue(target.getHealth()==100,"Combo prerequisite was ignored");
        h.runAfterDelay(3,()->{
            var opener=skill("combo_open",EffectType.BUFF);opener.targetMode=TargetMode.SELF;opener.effects.get(0).key="test_intent";opener.effects.get(0).duration=100;equip(p,opener);cast(p,null);
        });
        h.runAfterDelay(6,()->{equip(p,finish);cast(p,target);h.assertTrue(target.getHealth()<100,"Combo failed with prerequisite");});
        h.runAfterDelay(9,()->{
            var next=skill("combo_again",EffectType.DAMAGE);next.requiresBuff="test_intent";equip(p,next);float before=target.getHealth();cast(p,target);
            h.assertTrue(target.getHealth()==before,"Consumed combo state could be reused");done(h,p);
        });
    }
    @GameTest(template="test_arena",timeoutTicks=80)
    public static void assignedNpcCastsAndRetainsLoadout(GameTestHelper h){
        var p=player(h);var victim=dummy(h,2.5,5.5);var mob=(Mob)dummy(h,5.5,2.5);var r=RpgServer.get(p.server);var s=skill("npc_cast",EffectType.DAMAGE);s.castMode=CastMode.CAST;s.castTicks=12;s.cooldownTicks=10000;
        equip(p,s);mob.setTarget(victim);r.npcs.configure(mob,List.of(s.id));
        h.assertTrue(r.npcs.skills(mob).equals(List.of(s.id)),"NPC loadout missing from persistent NBT");
        h.runAfterDelay(6,()->h.assertTrue(r.casting(mob),"NPC did not enter a server cast"));
        h.runAfterDelay(24,()->{h.assertTrue(victim.getHealth()<victim.getMaxHealth(),"NPC ability did not damage target");h.assertTrue(!r.castNpc(mob,s,victim),"NPC ignored spent charge");r.npcs.configure(mob,List.of());mob.discard();done(h,p);});
    }
    @GameTest(template="test_arena",timeoutTicks=60)
    public static void playerInterruptStopsNpcBeforeDamage(GameTestHelper h){
        var p=player(h);var mob=(Mob)dummy(h,5.5,2.5);var r=RpgServer.get(p.server);var s=skill("npc_interrupt",EffectType.DAMAGE);s.castMode=CastMode.CAST;s.castTicks=12;r.initializeNpc(mob);
        h.assertTrue(r.castNpc(mob,s,p),"NPC cast was rejected");h.assertTrue(r.casting(mob),"NPC cast not visible");
        var interrupt=skill("npc_counter",EffectType.INTERRUPT);equip(p,interrupt);cast(p,mob);h.assertTrue(!r.casting(mob),"Player interrupt left NPC cast active");
        h.runAfterDelay(18,()->{h.assertTrue(p.getHealth()==p.getMaxHealth(),"Interrupted NPC dealt delayed damage");mob.discard();done(h,p);});
    }
    @GameTest(template="test_arena",timeoutTicks=50)
    public static void npcAssignmentRequiresPermission(GameTestHelper h){
        var p=player(h);var mob=(Mob)dummy(h,5.5,2.5);var r=RpgServer.get(p.server);var s=skill("npc_permission",EffectType.DAMAGE);equip(p,s);
        r.npcs.request(p,mob.getId(),s.id,false);h.assertTrue(r.npcs.skills(mob).isEmpty(),"Non-operator assigned NPC abilities");mob.discard();done(h,p);
    }
    @GameTest(template="test_arena",timeoutTicks=50)
    public static void legacyCharacterExpandsWithoutLosingFirstBar(GameTestHelper h){
        var id=UUID.randomUUID();var c=new PlayerProgress.Character();c.initialized=true;c.resources.put("mana",42d);c.loadout=new ArrayList<>(List.of("custom:a","custom:b","","","","","",""));var tag=new net.minecraft.nbt.CompoundTag();tag.putString(id.toString(),SkillCodec.GSON.toJson(c));
        var restored=PlayerProgress.load(tag).character(id,new RpgRules());h.assertTrue(restored.loadout.size()==16,"Legacy slots not expanded");h.assertTrue(restored.loadout.get(0).equals("custom:a")&&restored.loadout.get(1).equals("custom:b"),"Legacy skills changed");h.assertTrue(restored.resources.get("mana")==42,"Legacy resources changed");
        h.assertTrue(restored.loadout.get(12).endsWith(":interrupt"),"Counter ability missing from new second bar");restored.loadout.set(12,"");var data=new PlayerProgress();var copy=data.character(id,new RpgRules());copy.loadout=restored.loadout;var second=PlayerProgress.load(data.save(new net.minecraft.nbt.CompoundTag())).character(id,new RpgRules());h.assertTrue(second.loadout.get(12).isEmpty(),"Intentionally cleared slot refilled on reload");h.succeed();
    }
    @GameTest(template="test_arena",timeoutTicks=50)
    public static void boneColliderHitsOnlyOverlappingEntity(GameTestHelper h){
        var p=player(h);var near=dummy(h,5.5,2.5);var outside=dummy(h,7.5,2.5);var r=RpgServer.get(p.server);var s=skill("bone",EffectType.DAMAGE);s.targetMode=TargetMode.SELF;s.shape=Shape.BONE;
        try{var model=com.ultimate_kevin.mirror_moon_engine.rpg.asset.AssetBundle.create("hit fixture","{\"minecraft:geometry\":[{\"description\":{\"texture_width\":4,\"texture_height\":4},\"bones\":[{\"name\":\"body\",\"pivot\":[0,0,0]}]}]}","{\"animations\":{\"pose\":{\"animation_length\":1}}}",fixturePng());model.save(p.server.getWorldPath(net.minecraft.world.level.storage.LevelResource.ROOT).resolve("mirror_moon_engine/assets"));s.motion.asset=model.id();s.motion.animation="pose";}catch(Exception ex){throw new RuntimeException(ex);}
        s.hitbox.bone="body";s.hitbox.x=3;s.hitbox.y=.5;s.hitbox.width=1.2;s.hitbox.height=2;s.hitbox.depth=1;equip(p,s);cast(p,null);
        h.assertTrue(near.getHealth()<100,"Bone collider did not hit overlap");h.assertTrue(outside.getHealth()==100,"Bone collider hit entity outside oriented volume");done(h,p);
    }

    @GameTest(template="test_arena",timeoutTicks=50)
    public static void skillBarSwapIsAtomicAndBoundsChecked(GameTestHelper h){
        var p=player(h);var r=RpgServer.get(p.server);var slots=r.character(p).loadout;slots.set(0,"custom:left");slots.set(15,"custom:right");r.swap(p,0,15);h.assertTrue(slots.get(0).equals("custom:right")&&slots.get(15).equals("custom:left"),"Swap lost one of the skills");r.swap(p,-1,0);r.swap(p,0,16);h.assertTrue(slots.get(0).equals("custom:right"),"Invalid swap changed equipped skill");done(h,p);
    }
    private static byte[] fixturePng()throws Exception{var out=new java.io.ByteArrayOutputStream();javax.imageio.ImageIO.write(new java.awt.image.BufferedImage(4,4,2),"png",out);return out.toByteArray();}

    @GameTest(template="test_arena",timeoutTicks=80)
    public static void projectileContactDrivesThunderHealingAndCommand(GameTestHelper h){
        var p=player(h);var target=dummy(h,2.5,8.5);p.setHealth(4);
        var s=skill("flight_chain",EffectType.PROJECTILE);s.targetMode=TargetMode.DIRECTION;s.durationTicks=8;s.visual.speed=10;s.visual.length=12;s.visual.width=.4;s.visual.lifeTicks=40;s.visual.trajectory=Trajectory.FORWARD;s.effects.get(0).amount=7;
        var thunder=new Effect();thunder.type=EffectType.DAMAGE;thunder.trigger=Trigger.ON_HIT;thunder.source=0;thunder.at=2;thunder.amount=5;thunder.coefficient=0;thunder.canCrit=false;thunder.visual=VisualShape.LIGHTNING;
        var heal=new Effect();heal.type=EffectType.HEAL;heal.trigger=Trigger.ON_HIT;heal.source=0;heal.recipient=Recipient.CASTER;heal.at=1;heal.amount=8;heal.coefficient=0;heal.canCrit=false;
        var command=new Effect();command.type=EffectType.COMMAND;command.trigger=Trigger.ON_HIT;command.source=0;command.command="tag {target} add form_hit_verified";
        s.effects.add(thunder);s.effects.add(heal);s.effects.add(command);equip(p,s);cast(p,null);
        h.runAfterDelay(3,()->h.assertTrue(target.getHealth()==100&&p.getHealth()==4,"Flight applied damage or healing before contact"));
        h.runAfterDelay(30,()->{h.assertTrue(Math.abs(target.getHealth()-88)<.1,"Contact should deal 7 followed by 5 thunder damage: "+target.getHealth());h.assertTrue(p.getHealth()==12,"Contact did not heal caster exactly once: "+p.getHealth());h.assertTrue(target.getTags().contains("form_hit_verified"),"Hit command did not target the contacted entity");done(h,p);});
    }
    @GameTest(template="test_arena",timeoutTicks=80)
    public static void missedProjectileDoesNotTriggerCasterHealing(GameTestHelper h){
        var p=player(h);p.setHealth(4);var target=dummy(h,8.5,2.5);var s=skill("flight_miss",EffectType.PROJECTILE);s.targetMode=TargetMode.DIRECTION;s.durationTicks=8;s.visual.width=.2;s.visual.speed=12;s.visual.length=10;s.visual.lifeTicks=25;s.visual.trajectory=Trajectory.FORWARD;
        var heal=new Effect();heal.type=EffectType.HEAL;heal.trigger=Trigger.ON_HIT;heal.source=0;heal.recipient=Recipient.CASTER;heal.amount=8;heal.coefficient=0;s.effects.add(heal);equip(p,s);cast(p,null);
        h.runAfterDelay(35,()->{h.assertTrue(target.getHealth()==100,"Off-path target was hit");h.assertTrue(p.getHealth()==4,"Missed flight incorrectly triggered healing");done(h,p);});
    }
    @GameTest(template="test_arena",timeoutTicks=80)
    public static void projectileStopsAtWallBeforeTarget(GameTestHelper h){
        var p=player(h);var target=dummy(h,2.5,8.5);for(int y=1;y<4;y++)h.setBlock(2,y,5,Blocks.STONE);
        var s=skill("flight_wall",EffectType.PROJECTILE);s.targetMode=TargetMode.DIRECTION;s.durationTicks=8;s.visual.width=.3;s.visual.speed=12;s.visual.length=12;s.visual.lifeTicks=30;s.visual.trajectory=Trajectory.FORWARD;equip(p,s);cast(p,null);
        h.runAfterDelay(35,()->{h.assertTrue(target.getHealth()==100,"Projectile passed through stone wall");done(h,p);});
    }
    @GameTest(template="test_arena",timeoutTicks=50)
    public static void endTriggerSurvivesTimelineAndAppliesOnce(GameTestHelper h){
        var p=player(h);var s=skill("end_event",EffectType.RESOURCE);s.targetMode=TargetMode.SELF;s.durationTicks=8;s.effects.get(0).trigger=Trigger.ON_END;s.effects.get(0).at=3;s.effects.get(0).recipient=Recipient.CASTER;s.effects.get(0).key="energy";s.effects.get(0).amount=3;
        equip(p,s);var r=RpgServer.get(p.server);r.character(p).resources.put("energy",0.0);cast(p,null);
        h.runAfterDelay(5,()->h.assertTrue(r.character(p).resources.get("energy")==0,"End effect fired during timeline"));
        h.runAfterDelay(16,()->{h.assertTrue(r.character(p).resources.get("energy")==3,"End event was lost or repeated");done(h,p);});
    }
    @GameTest(template="test_arena",timeoutTicks=80)
    public static void growingProjectileChangesItsSweptCollision(GameTestHelper h){
        var p=player(h);var target=dummy(h,4.5,8.5);var s=skill("growing_flight",EffectType.PROJECTILE);s.targetMode=TargetMode.DIRECTION;s.durationTicks=8;
        s.visual.trajectory=Trajectory.FORWARD;s.visual.width=1;s.visual.scale=.2;s.visual.endScale=8;s.visual.speed=10;s.visual.length=12;s.visual.lifeTicks=40;equip(p,s);cast(p,null);
        h.runAfterDelay(3,()->h.assertTrue(target.getHealth()==100,"Small initial collider hit an off-path target"));
        h.runAfterDelay(30,()->{h.assertTrue(target.getHealth()<100,"Growing collider did not reach the off-path target");done(h,p);});
    }
    @GameTest(template="test_arena",timeoutTicks=50)
    public static void explicitEventAreaSelectsAroundTheLockedTarget(GameTestHelper h){
        var p=player(h);var target=dummy(h,6.5,2.5);var near=dummy(h,6.5,4.5);var far=dummy(h,6.5,6.5);var s=skill("event_area",EffectType.DAMAGE);s.shape=Shape.SINGLE;s.effects.get(0).area=2.5;equip(p,s);cast(p,target);
        h.assertTrue(target.getHealth()<100&&near.getHealth()<100,"Event area failed to include nearby recipients");h.assertTrue(far.getHealth()==100,"Event area exceeded its configured radius");done(h,p);
    }
    @GameTest(template="test_arena",timeoutTicks=50)
    public static void healthBranchesRemainMutuallyExclusiveAfterHealing(GameTestHelper h){
        var p=player(h);p.setHealth(4);var s=skill("health_branch",EffectType.HEAL);s.targetMode=TargetMode.SELF;var low=s.effects.get(0);low.recipient=Recipient.CASTER;low.amount=12;low.condition.subject=ConditionSubject.CASTER;low.condition.healthMax=.3;low.condition.branch="health";
        var high=SkillCodec.GSON.fromJson(SkillCodec.GSON.toJson(low),Effect.class);high.amount=3;high.condition.healthMin=.3;high.condition.healthMax=1;s.effects.add(high);equip(p,s);cast(p,null);
        h.assertTrue(p.getHealth()==16,"Healing switched into the opposite branch during the same cast");done(h,p);
    }
    @GameTest(template="test_arena",timeoutTicks=50)
    public static void repeatedHitEventsRetainTheirRelativeDelays(GameTestHelper h){
        var p=player(h);var target=dummy(h,5.5,2.5);var s=skill("hit_repeat",EffectType.DAMAGE);var pulse=new Effect();pulse.type=EffectType.DAMAGE;pulse.amount=2;pulse.coefficient=0;pulse.canCrit=false;pulse.trigger=Trigger.ON_HIT;pulse.source=0;pulse.at=1;pulse.interval=2;pulse.repeatFor=6;s.effects.add(pulse);equip(p,s);cast(p,target);
        h.runAfterDelay(10,()->{h.assertTrue(target.getHealth()==84,"Hit event did not apply three delayed pulses: "+target.getHealth());done(h,p);});
    }
    @GameTest(template="test_arena",timeoutTicks=50)
    public static void criticalHitCanDriveAnIndependentReaction(GameTestHelper h){
        var p=player(h);p.setHealth(4);var target=dummy(h,5.5,2.5);var s=skill("critical_reaction",EffectType.DAMAGE);s.effects.get(0).canCrit=true;var heal=new Effect();heal.type=EffectType.HEAL;heal.amount=2;heal.coefficient=0;heal.canCrit=false;heal.trigger=Trigger.ON_CRIT;heal.source=0;heal.recipient=Recipient.CASTER;s.effects.add(heal);
        var r=RpgServer.get(p.server);var stats=new CombatStats();stats.critChance=1;r.setStats(p,stats);equip(p,s);cast(p,target);
        h.runAfterDelay(3,()->{h.assertTrue(p.getHealth()==6,"Guaranteed critical hit did not trigger healing");done(h,p);});
    }
    @GameTest(template="test_arena",timeoutTicks=50)
    public static void nearestEnemyQueryCanRunWithoutALockedTarget(GameTestHelper h){
        var p=player(h);var near=dummy(h,3.5,2.5);var far=dummy(h,6.5,2.5);var s=skill("nearest_query",EffectType.DAMAGE);s.targetMode=TargetMode.SELF;s.effects.get(0).selection.policy=TargetPolicy.NEAREST_ENEMY;s.effects.get(0).selection.radius=8;equip(p,s);
        h.runAfterDelay(2,()->{cast(p,null);h.assertTrue(near.getHealth()==90&&far.getHealth()==100,"Nearest enemy query selected the wrong recipient: "+near.getHealth()+" / "+far.getHealth());done(h,p);});
    }
    @GameTest(template="test_arena",timeoutTicks=50)
    public static void lowestHealthAllyQueryUsesHealthRatio(GameTestHelper h){
        var p=player(h);var near=player(h);var weak=player(h);near.setPos(p.getX()+2,p.getY(),p.getZ());weak.setPos(p.getX(),p.getY(),p.getZ()+3);near.setHealth(16);weak.setHealth(4);
        var s=skill("triage_query",EffectType.HEAL);s.targetMode=TargetMode.SELF;s.effects.get(0).amount=5;s.effects.get(0).selection.policy=TargetPolicy.LOWEST_HEALTH_ALLY;s.effects.get(0).selection.radius=8;equip(p,s);
        h.runAfterDelay(2,()->{cast(p,null);h.assertTrue(weak.getHealth()==9&&near.getHealth()==16&&p.getHealth()==20,"Triage selected the caster or the nearest ally: "+weak.getHealth()+" / "+near.getHealth());RpgServer.get(p.server).logout(near);near.discard();RpgServer.get(p.server).logout(weak);weak.discard();done(h,p);});
    }
    @GameTest(template="test_arena",timeoutTicks=50)
    public static void nestedModuleListenersDoNotReactToTheParentHit(GameTestHelper h){
        var p=player(h);p.setHealth(4);var target=dummy(h,5.5,2.5);var s=skill("nested_scope",EffectType.DAMAGE);var module=skill("nested_child",EffectType.DAMAGE);module.effects.get(0).amount=5;
        var heal=new Effect();heal.type=EffectType.HEAL;heal.recipient=Recipient.CASTER;heal.amount=1;heal.coefficient=0;heal.canCrit=false;heal.trigger=Trigger.ON_HIT;module.effects.add(heal);SkillComposer.append(s,module,Trigger.ON_HIT,0);equip(p,s);h.runAfterDelay(2,()->cast(p,target));
        h.runAfterDelay(7,()->{h.assertTrue(p.getHealth()==5,"Nested listener reacted to both parent and module hits: "+p.getHealth());done(h,p);});
    }
    @GameTest(template="test_arena",timeoutTicks=50)
    public static void hitCommandsCanFeedLaterTagConditions(GameTestHelper h){
        var p=player(h);var target=dummy(h,5.5,2.5);var s=skill("tag_gate",EffectType.DAMAGE);var mark=new Effect();mark.type=EffectType.COMMAND;mark.command="tag {target} add marked";mark.trigger=Trigger.ON_HIT;mark.source=0;
        var extra=new Effect();extra.type=EffectType.DAMAGE;extra.amount=3;extra.coefficient=0;extra.canCrit=false;extra.trigger=Trigger.ON_HIT;extra.source=0;extra.at=1;extra.condition.entityTag="marked";s.effects.add(mark);s.effects.add(extra);equip(p,s);cast(p,target);
        h.runAfterDelay(5,()->{h.assertTrue(target.getTags().contains("marked")&&target.getHealth()==87,"Tag command and condition could not compose");done(h,p);});
    }
    @GameTest(template="test_arena",timeoutTicks=50)
    public static void impossibleConditionsSkipEffectsAndReactions(GameTestHelper h){
        var p=player(h);var target=dummy(h,5.5,2.5);var s=skill("no_chance",EffectType.DAMAGE);s.effects.get(0).condition.chance=0;var heal=new Effect();heal.type=EffectType.HEAL;heal.recipient=Recipient.CASTER;heal.trigger=Trigger.ON_HIT;heal.source=0;s.effects.add(heal);p.setHealth(4);equip(p,s);cast(p,target);
        h.runAfterDelay(3,()->{h.assertTrue(target.getHealth()==100&&p.getHealth()==4,"Failed condition still applied an effect or reaction");done(h,p);});
    }

    @GameTest(template="test_arena",timeoutTicks=80)
    public static void projectileCasterConditionsAreSampledOnceAtLaunch(GameTestHelper h){
        var p=player(h);p.setHealth(4);var target=dummy(h,2.5,8.5);var s=skill("launch_condition",EffectType.PROJECTILE);s.targetMode=TargetMode.DIRECTION;s.durationTicks=8;s.visual.width=.3;s.visual.length=12;s.visual.speed=8;s.visual.lifeTicks=40;s.visual.trajectory=Trajectory.FORWARD;s.effects.get(0).condition.subject=ConditionSubject.CASTER;s.effects.get(0).condition.healthMax=.3;
        equip(p,s);cast(p,null);h.runAfterDelay(2,()->p.setHealth(18));
        h.runAfterDelay(30,()->{h.assertTrue(target.getHealth()==90,"Caster condition was evaluated again at contact");done(h,p);});
    }


    private static SkillRequirements stacks(String key,int count,boolean consume){var r=new SkillRequirements();var g=new SkillRequirements.Group();var predicate=new SkillRequirements.Predicate();predicate.key=key;predicate.minimum=count;predicate.maximum=32;predicate.consume=consume;g.predicates.add(predicate);r.groups.add(g);return r;}
    @GameTest(template="test_arena",timeoutTicks=70)
    public static void stackedCastRequirementsConsumeExactlyRequestedLayers(GameTestHelper h){
        var p=player(h);var target=dummy(h,5.5,2.5);var r=RpgServer.get(p.server);var finish=skill("stacked_finish",EffectType.DAMAGE);finish.castRequirements=stacks("power",3,true);equip(p,finish);cast(p,target);
        h.assertTrue(target.getHealth()==100&&r.character(p).resources.get("mana")==100,"Failed requirement committed the cast");
        h.runAfterDelay(3,()->{var opener=skill("stacked_open",EffectType.BUFF);opener.costs.clear();opener.targetMode=TargetMode.SELF;var fx=opener.effects.get(0);fx.key="power";fx.maxStacks=5;fx.duration=100;fx.interval=2;fx.repeatFor=8;equip(p,opener);cast(p,null);});
        h.runAfterDelay(13,()->{h.assertTrue(r.requirementContext(p,0).buffStacks("power")==4,"Buff did not accumulate four layers");equip(p,finish);cast(p,target);h.assertTrue(target.getHealth()<100,"Stacked gate rejected the valid cast");h.assertTrue(r.requirementContext(p,0).buffStacks("power")==1,"Gate consumed the wrong number of layers");done(h,p);});
    }
    @GameTest(template="test_arena",timeoutTicks=50)
    public static void expiredStateCannotAuthorizeCasting(GameTestHelper h){var p=player(h);var target=dummy(h,5.5,2.5);var r=RpgServer.get(p.server);var opener=skill("expiry_open",EffectType.BUFF);opener.costs.clear();opener.targetMode=TargetMode.SELF;opener.effects.get(0).key="short";opener.effects.get(0).duration=2;equip(p,opener);cast(p,null);
        h.runAfterDelay(5,()->{var finish=skill("expiry_finish",EffectType.DAMAGE);finish.castRequirements=stacks("short",1,false);equip(p,finish);cast(p,target);h.assertTrue(target.getHealth()==100,"Expired state authorized damage");h.assertTrue(r.character(p).resources.get("mana")==100,"Rejected expired gate spent resources");done(h,p);});}
    @GameTest(template="test_arena",timeoutTicks=70)
    public static void learningRankCostsMasteryAndDamageAreAuthoritative(GameTestHelper h){var p=player(h);var target=dummy(h,5.5,2.5);var r=RpgServer.get(p.server);var s=skill("ranked",EffectType.DAMAGE);s.cooldownTicks=0;s.growth.initiallyLearned=false;s.growth.minimumLevel=5;s.growth.maxRank=3;s.growth.learnCost=4;s.growth.rankCost=7;s.growth.masteryPerRank=1;s.growth.damagePerRank=.5;equip(p,s);r.character(p).loadout.set(0,s.id);cast(p,target);h.assertTrue(target.getHealth()==100,"Unlearned equipped ID cast successfully");h.assertTrue(!r.learn(p,s.id,false),"Level gate ignored");
        h.runAfterDelay(6,()->{r.character(p).stats.level=5;r.grantProgress(p,0,20);h.assertTrue(r.learn(p,s.id,false),"Valid learning failed");h.assertTrue(r.character(p).cultivation==16,"Learning cost incorrect");equip(p,s);cast(p,target);h.assertTrue(r.character(p).mastery.get(s.id)==1,"Accepted cast did not grant mastery");});
        h.runAfterDelay(12,()->{h.assertTrue(r.learn(p,s.id,false),"Rank increase failed after mastery");h.assertTrue(r.skillRank(p,s.id)==2&&r.character(p).cultivation==9,"Rank cost or level wrong");float before=target.getHealth();target.invulnerableTime=0;cast(p,target);h.assertTrue(before-target.getHealth()>10,"Rank increase did not affect real damage");done(h,p);});}
    @GameTest(template="test_arena",timeoutTicks=70)
    public static void talentChoiceDisablesOtherKnownAlternatives(GameTestHelper h){var p=player(h);var target=dummy(h,5.5,2.5);var r=RpgServer.get(p.server);var a=skill("talent_a",EffectType.DAMAGE);var b=skill("talent_b",EffectType.DAMAGE);a.growth.initiallyLearned=b.growth.initiallyLearned=false;a.growth.talentGroup=b.growth.talentGroup="choice";equip(p,a);equip(p,b);h.assertTrue(r.learn(p,a.id,false),"First talent learning failed");
        h.runAfterDelay(6,()->{h.assertTrue(r.learn(p,b.id,false),"Second talent learning failed");r.character(p).loadout.set(0,a.id);cast(p,target);h.assertTrue(target.getHealth()==100,"Inactive talent was cast");h.assertTrue(r.character(p).resources.get("mana")==100,"Inactive talent spent resources");});
        h.runAfterDelay(12,()->{h.assertTrue(r.learn(p,a.id,true),"Known talent switch failed");cast(p,target);h.assertTrue(target.getHealth()<100,"Selected talent did not cast");done(h,p);});}
    @GameTest(template="test_arena",timeoutTicks=80)
    public static void talentPlansRestoreAtomicallyAndRejectStaleChoices(GameTestHelper h){var p=player(h);var r=RpgServer.get(p.server);var a=skill("plan_a",EffectType.DAMAGE);var b=skill("plan_b",EffectType.DAMAGE);a.growth.talentGroup=b.growth.talentGroup="choice";equip(p,a);equip(p,b);h.assertTrue(r.learn(p,a.id,true),"Talent selection failed");
        h.runAfterDelay(6,()->h.assertTrue(r.talentPlan(p,1,true),"Plan save failed"));h.runAfterDelay(12,()->r.learn(p,b.id,true));h.runAfterDelay(18,()->h.assertTrue(r.talentPlan(p,2,true),"Second plan save failed"));
        h.runAfterDelay(24,()->{h.assertTrue(r.talentPlan(p,1,false),"Plan restoration failed");h.assertTrue(r.character(p).talents.get("choice").equals(a.id),"Wrong alternative restored");});
        h.runAfterDelay(30,()->{r.character(p).talentPlans.put(3,Map.of("choice",b.id,"missing","test:missing"));h.assertTrue(!r.talentPlan(p,3,false),"Stale plan accepted");h.assertTrue(r.character(p).talents.get("choice").equals(a.id),"Rejected plan partially changed the loadout");done(h,p);});}
    @GameTest(template="test_arena",timeoutTicks=50)
    public static void inventoryOrganizationConservesNbtAndLockedSlots(GameTestHelper h){var p=player(h);var r=RpgServer.get(p.server);var inv=p.getInventory();inv.clearContent();inv.setItem(0,new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.TORCH,3));inv.setItem(9,new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.DIAMOND,10));inv.setItem(10,new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.DIAMOND,20));inv.setItem(12,new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.DIAMOND,10));var named=new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.DIAMOND,7);named.setHoverName(net.minecraft.network.chat.Component.literal("Keep NBT"));inv.setItem(16,named);r.character(p).lockedInventory.add(9);r.inventory(p,"sort",-1);
        int diamonds=0,namedCount=0;for(int i=9;i<36;i++){var item=inv.getItem(i);if(item.is(net.minecraft.world.item.Items.DIAMOND)){diamonds+=item.getCount();if(item.hasCustomHoverName())namedCount+=item.getCount();}}
        h.assertTrue(diamonds==47&&namedCount==7,"Sorting lost items or merged different NBT");h.assertTrue(inv.getItem(9).getCount()==10,"Sorting moved a locked slot");h.assertTrue(inv.getItem(0).getCount()==3,"Sorting changed hotbar items");done(h,p);}
    @GameTest(template="test_arena",timeoutTicks=50)
    public static void inventoryOrganizationRejectsCarriedStackAndInvalidLocks(GameTestHelper h){var p=player(h);var r=RpgServer.get(p.server);p.getInventory().setItem(11,new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.DIAMOND,10));p.inventoryMenu.setCarried(new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.APPLE,4));InventoryOrganizer.request(r,p,"sort",-1);h.assertTrue(p.getInventory().getItem(11).getCount()==10&&p.inventoryMenu.getCarried().getCount()==4,"Sorting with carried items mutated inventory");p.inventoryMenu.setCarried(net.minecraft.world.item.ItemStack.EMPTY);InventoryOrganizer.request(r,p,"lock",-1);InventoryOrganizer.request(r,p,"lock",36);h.assertTrue(r.character(p).lockedInventory.isEmpty(),"Out-of-range lock accepted");done(h,p);}
    @GameTest(template="test_arena",timeoutTicks=50)
    public static void originalQuantitySplitConservesCountAndNbt(GameTestHelper h){
        var p=player(h);var r=RpgServer.get(p.server);var original=new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.DIAMOND,36);
        original.setHoverName(net.minecraft.network.chat.Component.literal("保留物品说明"));original.getOrCreateTag().putInt("original_data",42);
        p.getInventory().setItem(11,original);InventoryOrganizer.request(r,p,"split:7",11);
        h.assertTrue(original.getCount()==29&&p.inventoryMenu.getCarried().getCount()==7,"Requested quantity was not conserved");
        h.assertTrue(net.minecraft.world.item.ItemStack.isSameItemSameTags(original,p.inventoryMenu.getCarried()),"Split changed item NBT/name");
        p.inventoryMenu.getCarried().getOrCreateTag().putInt("original_data",99);
        h.assertTrue(original.getTag().getInt("original_data")==42,"Split shared mutable NBT between the stacks");
        p.inventoryMenu.setCarried(net.minecraft.world.item.ItemStack.EMPTY);done(h,p);
    }
    @GameTest(template="test_arena",timeoutTicks=50)
    public static void originalBagRightClickSwapsActualEquipmentAndPreservesNbt(GameTestHelper h){
        var p=player(h);var r=RpgServer.get(p.server);p.getInventory().clearContent();
        var armor=new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.IRON_CHESTPLATE);armor.getOrCreateTag().putInt("source",7);
        var worn=new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.DIAMOND_CHESTPLATE);worn.getOrCreateTag().putInt("worn",8);
        p.getInventory().setItem(9,armor);p.setItemSlot(net.minecraft.world.entity.EquipmentSlot.CHEST,worn);InventoryOrganizer.request(r,p,"use",9);
        h.assertTrue(p.getItemBySlot(net.minecraft.world.entity.EquipmentSlot.CHEST)==armor&&p.getInventory().getItem(9)==worn,"Right click copied/lost equipment or swapped wrong destination");
        h.assertTrue(armor.getTag().getInt("source")==7&&worn.getTag().getInt("worn")==8,"Right click changed equipment NBT");
        var sword=new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.IRON_SWORD);var sticks=new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.STICK,3);
        p.getInventory().setItem(10,sword);p.setItemSlot(net.minecraft.world.entity.EquipmentSlot.MAINHAND,sticks);InventoryOrganizer.request(r,p,"use",10);
        h.assertTrue(p.getMainHandItem()==sword&&p.getInventory().getItem(10)==sticks&&sticks.getCount()==3,"Weapon equip lost original held stack");
        var shield=new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.SHIELD);p.getInventory().setItem(11,shield);InventoryOrganizer.request(r,p,"use",11);
        h.assertTrue(p.getOffhandItem()==shield&&p.getInventory().getItem(11).isEmpty(),"Shield was not equipped in actual offhand");done(h,p);
    }
    @GameTest(template="test_arena",timeoutTicks=50)
    public static void originalBagRightClickRejectsBindingCarriedAndInvalidRequests(GameTestHelper h){
        var p=player(h);p.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);var r=RpgServer.get(p.server);p.getInventory().clearContent();
        var source=new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.IRON_LEGGINGS);var worn=new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.DIAMOND_LEGGINGS);
        worn.enchant(net.minecraft.world.item.enchantment.Enchantments.BINDING_CURSE,1);p.getInventory().setItem(9,source);p.setItemSlot(net.minecraft.world.entity.EquipmentSlot.LEGS,worn);
        InventoryOrganizer.request(r,p,"use",9);h.assertTrue(p.getItemBySlot(net.minecraft.world.entity.EquipmentSlot.LEGS)==worn&&p.getInventory().getItem(9)==source,"Right click bypassed binding curse");
        p.inventoryMenu.setCarried(new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.APPLE,4));InventoryOrganizer.request(r,p,"use",9);
        h.assertTrue(p.inventoryMenu.getCarried().getCount()==4&&p.getInventory().getItem(9)==source,"Right click replaced carried/source items");p.inventoryMenu.setCarried(net.minecraft.world.item.ItemStack.EMPTY);
        var malformed=new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.IRON_SWORD,2);p.getInventory().setItem(10,malformed);
        InventoryOrganizer.request(r,p,"use",10);InventoryOrganizer.request(r,p,"use",-1);InventoryOrganizer.request(r,p,"use",36);
        h.assertTrue(p.getMainHandItem().isEmpty()&&p.getInventory().getItem(10)==malformed&&malformed.getCount()==2,"Invalid use discarded or duplicated a malformed stack");done(h,p);
    }
    @GameTest(template="test_arena",timeoutTicks=50)
    public static void originalQuantitySplitRejectsStaleInvalidAndCarriedRequests(GameTestHelper h){
        var p=player(h);var r=RpgServer.get(p.server);p.getInventory().setItem(11,new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.DIAMOND,10));
        for(String action:java.util.List.of("split:0","split:-1","split:10","split:999999","split:1234567","split:bad"))InventoryOrganizer.request(r,p,action,11);
        InventoryOrganizer.request(r,p,"split:3",-1);InventoryOrganizer.request(r,p,"split:3",36);
        h.assertTrue(p.getInventory().getItem(11).getCount()==10&&p.inventoryMenu.getCarried().isEmpty(),"Rejected quantity altered real inventory");
        p.inventoryMenu.setCarried(new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.APPLE,4));InventoryOrganizer.request(r,p,"split:3",11);
        h.assertTrue(p.getInventory().getItem(11).getCount()==10&&p.inventoryMenu.getCarried().getCount()==4,"Split replaced a carried item");
        p.inventoryMenu.setCarried(net.minecraft.world.item.ItemStack.EMPTY);done(h,p);
    }
    @GameTest(template="test_arena",timeoutTicks=50)
    public static void eventConditionsConsumeStateAndSkipLaterUnqualifiedEvents(GameTestHelper h){var p=player(h);var target=dummy(h,5.5,2.5);var r=RpgServer.get(p.server);var s=skill("event_payment",EffectType.BUFF);s.effects.get(0).recipient=Recipient.CASTER;s.effects.get(0).key="payment";s.effects.get(0).duration=100;
        for(int i=0;i<2;i++){var fx=new Effect();fx.type=EffectType.DAMAGE;fx.amount=10;fx.coefficient=0;fx.canCrit=false;fx.condition.subject=ConditionSubject.CASTER;fx.condition.requirements=stacks("payment",1,true);s.effects.add(fx);}equip(p,s);cast(p,target);h.assertTrue(target.getHealth()==90,"Conditional event ran more than once");h.assertTrue(r.requirementContext(p,0).buffStacks("payment")==0,"Event cost not consumed");done(h,p);}
    @GameTest(template="test_arena",timeoutTicks=30)
    public static void talentTiersRemainIndependentAndCurrencyIsBounded(GameTestHelper h){var p=player(h);var r=RpgServer.get(p.server);var a=skill("tier_one",EffectType.DAMAGE);var b=skill("tier_two",EffectType.DAMAGE);a.growth.talentGroup=b.growth.talentGroup="routine";b.growth.talentTier=2;equip(p,a);equip(p,b);h.assertTrue(r.learn(p,a.id,true),"Tier one selection failed");r.grantCurrency(p,Long.MAX_VALUE);h.assertTrue(r.character(p).copper==1000000000000L,"Currency upper bound ignored");r.grantCurrency(p,Long.MIN_VALUE);h.assertTrue(r.character(p).copper==0,"Negative balance allowed");
        h.runAfterDelay(6,()->{h.assertTrue(r.learn(p,b.id,true),"Tier two selection failed");h.assertTrue(SkillLearning.active(r.character(p),a)&&SkillLearning.active(r.character(p),b),"One tier disabled a different tier");done(h,p);});}

    @GameTest(template="test_arena",timeoutTicks=30)
    public static void changedTalentTierCanBeReselectedAndSavedWithoutOrphanedChoices(GameTestHelper h){var p=player(h);var r=RpgServer.get(p.server);var s=skill("changed_tier",EffectType.DAMAGE);s.growth.talentGroup="routine";equip(p,s);h.assertTrue(r.learn(p,s.id,true),"Initial selection failed");
        h.runAfterDelay(6,()->{s.growth.talentTier=2;equip(p,s);h.assertTrue(r.learn(p,s.id,true),"Reselection after republish failed");h.assertTrue(!r.character(p).talents.containsKey("routine"),"Old tier selection remained");});
        h.runAfterDelay(12,()->{r.character(p).talents.put("removed","test:removed");h.assertTrue(r.talentPlan(p,2,true),"Revised preset save failed");h.assertTrue(r.character(p).talentPlans.get(2).equals(Map.of("routine:2",s.id)),"Saved preset contained orphaned or missing choices");});
        h.runAfterDelay(18,()->{h.assertTrue(r.talentPlan(p,2,false),"Revised preset could not load");done(h,p);});}

}
