package com.ultimate_kevin.mirror_moon_engine.rpg.client;

import com.ultimate_kevin.mirror_moon_engine.rpg.model.*;
import com.ultimate_kevin.mirror_moon_engine.mod.Mod;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.LivingEntity;
import net.minecraftforge.registries.ForgeRegistries;
import java.util.*;

/** UI assistant sends ordinary authored-skill intents. The existing server owns every cast decision. */
public final class Jx3SkillAssistant {
    private static boolean enabled;
    private static String profile="";
    private static Jx3AssistantFlow flow;
    private static long startedAt,attemptedTick=Long.MIN_VALUE;
    private Jx3SkillAssistant(){}

    public static boolean enabled(){return enabled;}
    public static long elapsedMillis(){return Math.max(0,(System.nanoTime()-startedAt)/1000000);}
    static void submitted(){if(enabled&&RpgClient.state.has("tick"))attemptedTick=RpgClient.state.get("tick").getAsLong();}
    public static void stop(){enabled=false;flow=null;profile="";attemptedTick=Long.MIN_VALUE;}
    public static void toggle(){
        if(enabled){stop();return;}
        var mc=Minecraft.getInstance();
        if(!RpgClient.ready||!RpgClient.connected()||mc.player==null||!mc.player.isAlive()||mc.player.isSpectator())return;
        profile=Jx3SkillAssistantPanel.profile();
        var settings=PlayerCastSettings.get().assistant;boolean custom=settings.customized(Jx3SkillAssistantPanel.owner());
        var equipped=new ArrayList<SkillDefinition>();
        if(RpgClient.state.has("slots"))for(int i=0;i<RpgClient.state.getAsJsonArray("slots").size();i++){
            var s=RpgClient.slot(i);if(s!=null)equipped.add(s);
        }
        flow=new Jx3AssistantFlow(custom?settings.queue(profile):Jx3AssistantFlow.defaults(equipped),custom);
        startedAt=System.nanoTime();attemptedTick=Long.MIN_VALUE;enabled=true;
    }

    public static void tick(){
        if(!enabled)return;
        var mc=Minecraft.getInstance();
        if(!RpgClient.ready||!RpgClient.connected()||mc.player==null||mc.level==null||!mc.player.isAlive()||mc.player.isSpectator()
                ||!profile.equals(Jx3SkillAssistantPanel.profile())){stop();return;}
        // The source has a 146ms startup gate and requires combat. Waiting for a fresh server
        // snapshot avoids replaying stale charges while an ordinary Cast packet is in flight.
        if(elapsedMillis()<=146||!mc.isWindowActive()||mc.isPaused()||RpgClient.aimingSlot>=0||ClientTravel.active(mc.player)
                ||!RpgClient.state.has("combat")||!RpgClient.state.get("combat").getAsBoolean()
                ||RpgClient.state.has("cast")&&RpgClient.state.getAsJsonObject("cast").size()>0)return;
        long tick=RpgClient.state.get("tick").getAsLong();if(tick==attemptedTick)return;
        var next=flow.next(id->slot(id)>=0);
        if(next.isPresent()){
            int slot=slot(next.get());if(slot<0)return;
            attemptedTick=tick;RpgClient.castSlot(slot);
        }
    }

    private static int slot(String id){
        var mc=Minecraft.getInstance();var original=RpgClient.LIBRARY.get(id);
        if(original==null||original.kungfu.heart()||!SkillBookScreen.active(original))return -1;
        var learning=SkillBookScreen.learning(original);
        if(learning.has("castFailure")&&!learning.get("castFailure").getAsString().isEmpty())return -1;
        var skill=ClientSkillRecipes.effective(original,SkillBookScreen.rank(original));
        if(mc.player.isPassenger())skill=RpgClient.rules.lightfoot.mountedCast(skill);
        for(var v:RpgClient.state.getAsJsonArray("buffs")){
            String type=v.getAsJsonObject().get("type").getAsString();
            if(Set.of("STUN","KNOCKDOWN","SILENCE","DISARM").contains(type))return -1;
        }
        if(skill.mountPolicy==SkillDefinition.MountPolicy.ON_FOOT&&mc.player.isPassenger()
                ||skill.mountPolicy==SkillDefinition.MountPolicy.MOUNTED&&!mc.player.isPassenger())return -1;
        LivingEntity target=Mod.lockOnTarget instanceof LivingEntity living?living:null;
        if(skill.targetMode==SkillDefinition.TargetMode.ALLY&&target==null)target=mc.player;
        if(skill.targetMode==SkillDefinition.TargetMode.ENEMY||skill.targetMode==SkillDefinition.TargetMode.ALLY){
            if(target==null||!target.isAlive()||target.isRemoved()||target.level()!=mc.level||target.isSpectator()
                    ||mc.player.distanceToSqr(target)>skill.range*skill.range||!mc.player.hasLineOfSight(target))return -1;
            if(skill.targetMode==SkillDefinition.TargetMode.ENEMY&&(target==mc.player||!RpgClient.rules.friendlyFire&&mc.player.isAlliedTo(target)
                    ||RpgClient.protectedMount(target)||target instanceof net.minecraft.world.entity.TamableAnimal pet&&mc.player.getUUID().equals(pet.getOwnerUUID())))return -1;
            if(skill.targetMode==SkillDefinition.TargetMode.ALLY&&target!=mc.player&&!mc.player.isAlliedTo(target)&&!(target instanceof net.minecraft.world.entity.player.Player))return -1;
        }
        double distance=target!=null&&(skill.targetMode==SkillDefinition.TargetMode.ENEMY||skill.targetMode==SkillDefinition.TargetMode.ALLY)?mc.player.distanceTo(target):0;
        if(skill.targetMode==SkillDefinition.TargetMode.GROUND){
            if(mc.screen!=null&&!PlayerCastSettings.quickGroundCast(id))return -1;
            if(PlayerCastSettings.quickGroundCast(id)&&target!=null&&target.isAlive())distance=mc.player.distanceTo(target);
            else {var hit=RpgClient.groundHit();if(hit==null||hit.getType()!=net.minecraft.world.phys.HitResult.Type.BLOCK)return -1;distance=mc.player.position().distanceTo(hit.getLocation());}
            if(distance>skill.range)return -1;
        }
        final double castDistance=distance;
        var context=new SkillRequirements.Context(){
            public int buffStacks(String key){for(var v:RpgClient.state.getAsJsonArray("buffs")){var b=v.getAsJsonObject();if(b.get("key").getAsString().equals(key))return b.get("stacks").getAsInt();}return 0;}
            public double resource(String key){var r=RpgClient.state.getAsJsonObject("resources");return r.has(key)?r.get(key).getAsDouble():0;}
            public double healthRatio(){return mc.player.getHealth()/Math.max(.001,mc.player.getMaxHealth());}
            public int level(){return RpgClient.state.getAsJsonObject("stats").get("level").getAsInt();}
            public int rank(String key){var s=RpgClient.LIBRARY.get(key);return s==null?0:SkillBookScreen.rank(s);}
            public boolean tag(String key){return RpgClient.state.has("tags")?RpgClient.state.getAsJsonArray("tags").asList().stream().anyMatch(v->v.getAsString().equals(key)):mc.player.getTags().contains(key);}
            public String heldItem(){return Objects.toString(ForgeRegistries.ITEMS.getKey(mc.player.getMainHandItem().getItem()),"");}
            public double distance(){return castDistance;}
        };
        if(!skill.requiresBuff.isEmpty()&&context.buffStacks(skill.requiresBuff)==0||!skill.forbidsBuff.isEmpty()&&context.buffStacks(skill.forbidsBuff)>0
                ||!skill.castRequirements.matches(context)||skill.costs.entrySet().stream().anyMatch(c->context.resource(c.getKey())<c.getValue()))return -1;
        var slots=RpgClient.state.getAsJsonArray("slots");
        for(int i=0;i<slots.size();i++){
            var value=slots.get(i).getAsJsonObject();
            if(!value.has("item")&&value.get("id").getAsString().equals(id)&&value.get("charges").getAsInt()>0&&value.get("gcd").getAsLong()<=0)return i;
        }
        return -1;
    }
}
