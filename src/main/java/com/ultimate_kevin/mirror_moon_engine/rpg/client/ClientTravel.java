package com.ultimate_kevin.mirror_moon_engine.rpg.client;

import com.google.gson.JsonObject;
import com.ultimate_kevin.mirror_moon_engine.mod.Mod;
import com.ultimate_kevin.mirror_moon_engine.rpg.model.*;
import com.ultimate_kevin.mirror_moon_engine.rpg.model.SkillDefinition.*;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import java.util.HashMap;
import java.util.Map;

/** Bounded prediction of server-authored paths; stopping/collision remains authoritative. */
public final class ClientTravel {
    private static final class Path {
        final Entity caster,actor;final Vec3 origin,end;final Movement movement;final long start,token;final boolean noGravity,groundFollow;
        Vec3 point,correction=Vec3.ZERO;double groundOffset;float yaw;long lastTick;
        Path(Entity caster,Entity actor,Vec3 origin,Vec3 end,Movement movement,long start,long token,boolean noGravity,boolean groundFollow){
            this.caster=caster;this.actor=actor;this.origin=origin;this.end=end;this.movement=movement;this.start=start;this.token=token;this.noGravity=noGravity;this.groundFollow=groundFollow;
            point=origin;lastTick=start;yaw=GlideMotion.yaw(end.subtract(origin),actor.getYRot());
        }
    }
    private static final Map<Integer,Path> paths=new HashMap<>();
    private ClientTravel() {}
    private static Vec3 vector(JsonObject data,String field){var v=data.getAsJsonObject(field);return new Vec3(v.get("x").getAsDouble(),v.get("y").getAsDouble(),v.get("z").getAsDouble());}
    public static void start(JsonObject data){
        var mc=Minecraft.getInstance();if(mc.level==null)return;
        int id=data.get("caster").getAsInt();var caster=mc.level.getEntity(id);var actor=mc.level.getEntity(data.has("carrier")?data.get("carrier").getAsInt():id);if(actor==null||caster==null)return;
        var movement=SkillCodec.GSON.fromJson(data.get("movement"),Movement.class);
        if(movement==null||movement.ticks<1||movement.ticks>MovementTrajectory.MAX_TRAVEL_TICKS||paths.size()>=128&&!paths.containsKey(id))return;
        var prior=paths.remove(id);if(prior!=null)restore(prior);
        var path=new Path(caster,actor,vector(data,"origin"),vector(data,"end"),movement,mc.level.getGameTime(),data.get("token").getAsLong(),data.get("noGravity").getAsBoolean(),data.has("groundFollow")&&data.get("groundFollow").getAsBoolean());
        paths.put(id,path);actor.setNoGravity(true);actor.setDeltaMovement(Vec3.ZERO);
    }
    private static Path find(Entity entity){if(entity==null)return null;var own=paths.get(entity.getId());if(own!=null)return own;for(var p:paths.values())if(p.actor==entity)return p;return null;}
    public static boolean active(Entity entity){return find(entity)!=null;}
    public static boolean ownsFacing(Entity entity){var p=find(entity);return p!=null&&p.movement.faceTravel;}
    public static boolean gliding(Entity entity){var p=find(entity);return p!=null&&p.movement.mode==TravelMode.GLIDE;}
    public static void update(JsonObject data){
        var path=paths.get(data.get("caster").getAsInt());if(path==null||path.token!=data.get("token").getAsLong()||path.movement.mode!=TravelMode.GLIDE)return;
        Vec3 point=vector(data,"point");path.correction=point.subtract(path.point);
        if(path.correction.lengthSqr()>16){path.point=point;path.correction=Vec3.ZERO;}
        if(path.caster!=Minecraft.getInstance().player)path.yaw=data.get("yaw").getAsFloat();
    }
    public static void stop(JsonObject data){
        var path=paths.get(data.get("caster").getAsInt());if(path==null||path.token!=data.get("token").getAsLong())return;
        paths.remove(path.caster.getId());Vec3 point=vector(data,"point");
        if(path.actor!=Minecraft.getInstance().player)path.actor.lerpTo(point.x,point.y,point.z,path.actor.getYRot(),path.actor.getXRot(),0,false);
        move(path,point);restore(path);
    }
    private static void restore(Path path){path.actor.setNoGravity(path.noGravity);path.actor.setDeltaMovement(Vec3.ZERO);path.actor.fallDistance=0;path.caster.fallDistance=0;}
    private static void move(Path path,Vec3 point){path.actor.setPos(point.x,point.y,point.z);path.actor.setDeltaMovement(Vec3.ZERO);path.actor.fallDistance=0;for(var passenger:path.actor.getPassengers()){path.actor.positionRider(passenger);passenger.fallDistance=0;}}
    public static void tick(){
        var mc=Minecraft.getInstance();if(mc.level==null){clear();return;}
        paths.values().removeIf(path->{
            if(path.actor.isRemoved()||path.actor.level()!=mc.level||!path.actor.isAlive()||path.caster.isRemoved()||path.caster.getRootVehicle()!=path.actor){restore(path);return true;}
            long tick=mc.level.getGameTime(),age=tick-path.start;if(age>path.movement.ticks+20){restore(path);return true;}
            boolean glide=path.movement.mode==TravelMode.GLIDE;
            Vec3 base;
            if(glide){
                if(path.caster==mc.player)path.yaw=GlideMotion.steer(path.yaw,Mod.isCameraActive(mc)?Mod.yaw:mc.player.getYRot(),path.movement.turnRate);
                int steps=(int)Math.max(0,Math.min(5,tick-path.lastTick));path.lastTick=tick;
                Vec3 adjust=path.correction.scale(.2);path.correction=path.correction.subtract(adjust);
                base=path.point.add(GlideMotion.velocity(path.yaw,path.movement).scale(steps)).add(adjust);
            }else base=MovementTrajectory.position(path.movement,path.origin,path.end,age);
            var points=glide?java.util.List.of(base):MovementTrajectory.samples(path.movement,path.origin,path.end,path.lastTick-path.start,age);path.lastTick=tick;
            var sweep=MovementSweep.path(path.actor,points,glide?0:path.groundOffset,glide?0:path.movement.stepHeight,path.groundFollow);Vec3 position=sweep.point(),delta=position.subtract(path.point);
            if(!glide)path.groundOffset=position.y-base.y;
            path.point=position;move(path,position);if(path.groundFollow)path.actor.setOnGround(sweep.grounded());
            if(path.movement.faceTravel){path.yaw=glide?path.yaw:GlideMotion.yaw(delta,path.yaw);if(path.caster instanceof LivingEntity living)TravelFacing.apply(living,path.yaw);if(path.actor instanceof LivingEntity living&&path.actor!=path.caster)TravelFacing.apply(living,path.yaw);}
            return false;
        });
    }
    public static void clear(){paths.values().forEach(ClientTravel::restore);paths.clear();}
}
