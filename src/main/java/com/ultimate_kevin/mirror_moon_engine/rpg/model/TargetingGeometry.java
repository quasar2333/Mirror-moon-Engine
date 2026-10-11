package com.ultimate_kevin.mirror_moon_engine.rpg.model;

import net.minecraft.world.phys.Vec3;

/** Area rotation is independent of facing and cosmetic effect rotation. */
public final class TargetingGeometry {
    private TargetingGeometry() {}
    public static boolean inCone(float facing,double offset,Vec3 delta,double opening) {
        if(delta.horizontalDistanceSqr()<1e-8)return true;
        var forward=Vec3.directionFromRotation(0,(float)(facing+offset));
        return (delta.x*forward.x+delta.z*forward.z)/Math.sqrt(delta.horizontalDistanceSqr())>=Math.cos(Math.toRadians(opening/2))-1e-10;
    }
}
