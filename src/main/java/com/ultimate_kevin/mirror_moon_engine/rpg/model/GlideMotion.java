package com.ultimate_kevin.mirror_moon_engine.rpg.model;

import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

/** Shared fixed-tick steering. The camera can orbit freely while the actor follows the path. */
public final class GlideMotion {
    private GlideMotion(){}
    public static float steer(float current,float target,double degreesPerSecond){return current+Mth.clamp(Mth.wrapDegrees(target-current),(float)-degreesPerSecond/20,(float)degreesPerSecond/20);}
    public static Vec3 velocity(float yaw,SkillDefinition.Movement movement){return Vec3.directionFromRotation(0,yaw).scale(movement.speed/20).add(0,-movement.sinkSpeed/20,0);}
    public static float yaw(Vec3 delta,float fallback){return delta.horizontalDistanceSqr()<1e-10?fallback:(float)Math.toDegrees(Math.atan2(-delta.x,delta.z));}
}
