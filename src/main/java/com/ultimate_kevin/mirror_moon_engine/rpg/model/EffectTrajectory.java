package com.ultimate_kevin.mirror_moon_engine.rpg.model;

import net.minecraft.world.phys.Vec3;

/** Shared between the server's swept collider and the client mesh; seconds, blocks and degrees. */
public final class EffectTrajectory {
    private EffectTrajectory() {}
    public static double scale(SkillDefinition.Visual v,double ticks,double life){
        return v.scale+(v.endScale-v.scale)*Math.max(0,Math.min(1,ticks/Math.max(1,life)));
    }
    public static Vec3 position(SkillDefinition.Visual v,Vec3 origin,Vec3 aim,float yaw,double ticks) {
        double time=Math.max(0,ticks)/20, distance=Math.min(v.length,v.speed*time);
        Vec3 direction=Vec3.directionFromRotation(0,yaw);
        return switch(v.trajectory) {
            case SEEK -> origin.add(aim.subtract(origin).normalize().scale(Math.min(aim.distanceTo(origin),distance)));
            case ARC -> origin.add(direction.scale(distance)).add(0,Math.sin(Math.PI*distance/v.length)*v.arcHeight,0);
            case ORBIT -> origin.add(Math.cos(time*v.speed/v.length)*v.length,0,Math.sin(time*v.speed/v.length)*v.length);
            case RETURN -> origin.add(direction.scale(Math.max(0,v.length-Math.abs(v.length-v.speed*time))));
            case FORWARD -> origin.add(direction.scale(distance));
            case STATIC -> origin;
        };
    }
}
