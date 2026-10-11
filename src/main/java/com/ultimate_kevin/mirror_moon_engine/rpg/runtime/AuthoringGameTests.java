package com.ultimate_kevin.mirror_moon_engine.rpg.runtime;

import com.google.gson.*;
import com.ultimate_kevin.mirror_moon_engine.rpg.model.*;
import com.ultimate_kevin.mirror_moon_engine.rpg.network.RpgNetwork;
import net.minecraft.gametest.framework.*;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.gametest.*;
import java.nio.file.*;
import java.util.*;
import static com.ultimate_kevin.mirror_moon_engine.rpg.model.SkillDefinition.*;

/** Runs the actual editable recipe documents on vanilla entities, not a mock interpreter. */
@GameTestHolder("mirror_moon_engine")
@PrefixGameTestTemplate(false)
public final class AuthoringGameTests {
    private static final Map<UUID,List<String>> damageHistory=new HashMap<>();
    private static boolean tracing;
    @GameTestGenerator public static Collection<TestFunction> recipes() throws Exception {
        if(!tracing){tracing=true;net.minecraftforge.common.MinecraftForge.EVENT_BUS.addListener((net.minecraftforge.event.entity.living.LivingHurtEvent event)->{
            var history=damageHistory.get(event.getEntity().getUUID());if(history==null)return;
            var source=event.getSource().getEntity();history.add(event.getAmount()+" "+event.getSource().getMsgId()+" from "+(source==null?"world":source.getName().getString()+" at "+source.position())+" victim="+event.getEntity().position()+" eyeBlock="+event.getEntity().level().getBlockState(net.minecraft.core.BlockPos.containing(event.getEntity().getEyePosition())));
        });}
        var list=JsonParser.parseString(Files.readString(Path.of("../examples/acceptance/cases.json"))).getAsJsonArray();
        var tests=new ArrayList<TestFunction>();
        String[] range=System.getProperty("mirrorMoon.recipeRange","1:100").split(":");int first=Integer.parseInt(range[0]),last=Integer.parseInt(range[1]);
        if(first<1||last>100||first>last)throw new IllegalArgumentException("Invalid recipe test range");
        for(var item:list){var data=item.getAsJsonObject();int n=data.get("number").getAsInt();if(n<first||n>last)continue;
            tests.add(new TestFunction("authoring_"+((n-1)/10),"authoring_r"+String.format(Locale.ROOT,"%03d",n),"mirror_moon_engine:test_arena",160,0,true,h->run(h,data)));
        }
        return tests;
    }
    private static ServerPlayer player(GameTestHelper h,String label,double x,double z,String team){
        var p=new net.minecraftforge.common.util.FakePlayer(h.getLevel(),new com.mojang.authlib.GameProfile(UUID.randomUUID(),label)){
            @Override public boolean isInvulnerableTo(net.minecraft.world.damagesource.DamageSource source){return false;}
            @Override public boolean canHarmPlayer(net.minecraft.world.entity.player.Player other){return true;}
        };
        // Forge's stock fake connection intentionally discards teleports. Mirror the
        // authoritative position update while still avoiding a fabricated Netty login.
        p.connection=new net.minecraft.server.network.ServerGamePacketListenerImpl(p.server,new net.minecraft.network.Connection(net.minecraft.network.protocol.PacketFlow.SERVERBOUND),p){
            @Override public void teleport(double x,double y,double z,float yaw,float pitch){p.moveTo(x,y,z,yaw,pitch);}
            @Override public void send(net.minecraft.network.protocol.Packet<?> packet){}
            @Override public void send(net.minecraft.network.protocol.Packet<?> packet,net.minecraft.network.PacketSendListener listener){}
        };
        h.getLevel().addNewPlayer(p);var pos=h.absoluteVec(new Vec3(x,2,z));p.moveTo(pos.x,pos.y,pos.z,0,0);p.setNoGravity(true);
        var board=p.getScoreboard();if(board.getPlayerTeam(team)==null)board.addPlayerTeam(team);board.addPlayerToTeam(p.getScoreboardName(),board.getPlayerTeam(team));
        RpgServer.get(p.server).trainingReset(p);return p;
    }
    private static LivingEntity dummy(GameTestHelper h,double x,double z){
        var e=h.spawnWithNoFreeWill(EntityType.COW,new Vec3(x,2,z));e.getAttribute(Attributes.KNOCKBACK_RESISTANCE).setBaseValue(1);e.getAttribute(Attributes.MAX_HEALTH).setBaseValue(100);e.setHealth(100);e.setNoGravity(true);return e;
    }
    private static void run(GameTestHelper h,JsonObject data){
        // Terrain generated above a placed arena can shed gravel after the air reset.
        // Keep that unrelated falling terrain outside the fixture's test volume.
        for(int x=0;x<18;x++)for(int z=0;z<18;z++)h.setBlock(x,16,z,Blocks.BARRIER);
        for(var falling:h.getLevel().getEntitiesOfClass(net.minecraft.world.entity.item.FallingBlockEntity.class,new net.minecraft.world.phys.AABB(h.absolutePos(new net.minecraft.core.BlockPos(0,0,0)),h.absolutePos(new net.minecraft.core.BlockPos(18,16,18)))))falling.discard();
        // Structure placement can retain air-space blocks from an earlier batch.
        // Reset the actors' body volume explicitly before adding any intentional walls.
        for(int x=0;x<18;x++)for(int y=1;y<16;y++)for(int z=0;z<18;z++)h.setBlock(x,y,z,Blocks.AIR);
        int n=data.get("number").getAsInt();String team="case"+UUID.randomUUID().toString().substring(0,10);
        h.getLevel().getGameRules().getRule(GameRules.RULE_DOMOBSPAWNING).set(false,h.getLevel().getServer());
        h.getLevel().getGameRules().getRule(GameRules.RULE_NATURAL_REGENERATION).set(false,h.getLevel().getServer());
        var p=player(h,"case"+n,2.5,2.5,team);var ally=player(h,"ally"+n,4.5,2.5,team);var weak=player(h,"weak"+n,2.5,4.5,team);
        p.setHealth(10);ally.setHealth(16);weak.setHealth(4);
        var target=dummy(h,2.5,6.5);var side=dummy(h,5.5,6.5);var far=dummy(h,2.5,10.5);
        var entities=new LinkedHashMap<String,LivingEntity>();entities.put("caster",p);entities.put("ally",ally);entities.put("weak",weak);entities.put("target",target);entities.put("side",side);entities.put("far",far);
        if(flag(data,"behind"))entities.put("behind",dummy(h,2.5,.5));
        for(var entity:entities.values())h.assertTrue(!h.getLevel().getBlockCollisions(entity,entity.getBoundingBox()).iterator().hasNext(),"Fixture actor spawned inside a block: "+entity.position());
        if(flag(data,"wall"))for(int y=2;y<=4;y++)for(int x=1;x<=3;x++)h.setBlock(x,y,4,Blocks.STONE);
        if(data.has("targetInitialHealth"))target.setHealth(data.get("targetInitialHealth").getAsFloat());
        if(data.has("initialTargetTags"))for(var tag:data.getAsJsonArray("initialTargetTags"))target.addTag(tag.getAsString());
        for(var entry:entities.entrySet()){entry.getValue().addTag("acceptance_"+entry.getKey()+"_"+n);damageHistory.put(entry.getValue().getUUID(),new ArrayList<>());}
        var runtime=RpgServer.get(p.server);runtime.character(p).resources.put("energy",2.0);
        var stats=new CombatStats();stats.critChance=flag(data,"critical")?1:0;runtime.setStats(p,stats);
        final SkillDefinition skill;
        try(var stream=AuthoringGameTests.class.getResourceAsStream("/assets/mirror_moon_engine/workshop/recipes/r"+String.format(Locale.ROOT,"%03d",n)+".json")){
            if(stream==null)throw new IllegalStateException("Missing recipe "+n);skill=SkillCodec.decode(new String(stream.readAllBytes(),java.nio.charset.StandardCharsets.UTF_8));
            runtime.library.publish(skill,runtime.library.revision(skill.id));runtime.equip(p,new RpgNetwork.Equip(0,skill.id));
        }catch(Exception e){throw new RuntimeException(e);}
        Vec3 casterStart=p.position(),targetStart=target.position();
        h.runAfterDelay(2,()->{
            if(flag(data,"targetCasting")){
                var charge=new SkillDefinition();charge.id="mirror_moon_engine:acceptance_charge";charge.castMode=CastMode.CAST;charge.castTicks=50;charge.gcdGroup=GcdGroup.NONE;charge.effects.get(0).amount=2;
                h.assertTrue(runtime.castNpc((Mob)target,charge,p),"Fixture target failed to begin casting");
            }
            var recipient=skill.targetMode==TargetMode.ALLY?weak:target;
            int locked=skill.targetMode==TargetMode.ENEMY||skill.targetMode==TargetMode.ALLY||skill.effects.stream().anyMatch(f->f.selection.policy==TargetPolicy.LOCKED)?recipient.getId():-1;
            runtime.cast(p,new RpgNetwork.Cast(0,locked,recipient.getX(),recipient.getY(),recipient.getZ()));
        });
        if(data.has("earlyTargetHealth"))h.runAfterDelay(4,()->close(h,target.getHealth(),data.get("earlyTargetHealth").getAsDouble(),"Premature damage"));
        h.runAfterDelay(data.get("wait").getAsInt()+2,()->{
            var expected=data.getAsJsonObject("expected");
            for(var entry:entities.entrySet())if(expected.has(entry.getKey()+"Health"))close(h,entry.getValue().getHealth(),expected.get(entry.getKey()+"Health").getAsDouble(),data.get("name").getAsString()+" "+entry.getKey()+" damage="+damageHistory.get(entry.getValue().getUUID()));
            if(expected.has("energy"))close(h,runtime.character(p).resources.get("energy"),expected.get("energy").getAsDouble(),"Energy");
            if(expected.has("blocksAttack"))h.assertTrue(runtime.blocksAttack(target)==expected.get("blocksAttack").getAsBoolean(),"Control/attack state differs");
            if(expected.has("mitigateTarget"))close(h,runtime.mitigate(target,20),expected.get("mitigateTarget").getAsDouble(),"Target mitigation");
            if(expected.has("secondMitigateTarget"))close(h,runtime.mitigate(target,20),expected.get("secondMitigateTarget").getAsDouble(),"Second target mitigation");
            if(expected.has("mitigateCaster"))close(h,runtime.mitigate(p,20),expected.get("mitigateCaster").getAsDouble(),"Caster mitigation");
            if(expected.has("reduceHealingTarget"))close(h,runtime.reduceHealing(target,10),expected.get("reduceHealingTarget").getAsDouble(),"Healing reduction");
            if(expected.has("interruptStopped"))h.assertTrue(!runtime.casting(target)&&p.getHealth()==10,"Interrupted target cast was not stopped");
            double casterMove=p.position().distanceTo(casterStart),targetMove=target.position().distanceTo(targetStart);
            if(expected.has("casterMoveMin"))h.assertTrue(casterMove>=expected.get("casterMoveMin").getAsDouble(),"Caster did not move enough: "+casterMove);
            if(expected.has("casterMoveMax"))h.assertTrue(casterMove<=expected.get("casterMoveMax").getAsDouble(),"Caster crossed stop distance: "+casterMove);
            if(expected.has("targetMoveMin"))h.assertTrue(targetMove>=expected.get("targetMoveMin").getAsDouble(),"Knockback did not move target: "+targetMove);
            for(String label:List.of("target","caster"))if(expected.has(label+"Tags"))for(var tag:expected.getAsJsonArray(label+"Tags"))h.assertTrue(entities.get(label).getTags().contains(tag.getAsString()),"Missing "+label+" tag "+tag);
            for(var entity:entities.values()){damageHistory.remove(entity.getUUID());if(entity instanceof ServerPlayer player)runtime.logout(player);entity.discard();}
            p.getScoreboard().removePlayerTeam(p.getScoreboard().getPlayerTeam(team));h.succeed();
        });
    }
    private static boolean flag(JsonObject data,String key){return data.has(key)&&data.get(key).getAsBoolean();}
    private static void close(GameTestHelper h,double actual,double expected,String label){h.assertTrue(Math.abs(actual-expected)<.05,label+": expected "+expected+", actual "+actual);}
}
