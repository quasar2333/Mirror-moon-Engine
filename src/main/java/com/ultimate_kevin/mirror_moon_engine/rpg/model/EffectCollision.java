package com.ultimate_kevin.mirror_moon_engine.rpg.model;

import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** A swept volume also intersects when growth encloses either endpoint of the segment. */
public final class EffectCollision {
    private EffectCollision(){}
    public static boolean intersects(AABB target,Vec3 from,Vec3 to,double horizontal,double vertical){
        var expanded=target.inflate(horizontal,vertical,horizontal);
        return expanded.contains(from)||expanded.contains(to)||expanded.clip(from,to).isPresent();
    }
}
