package com.ultimate_kevin.mirror_moon_engine.rpg.model;

import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;

/** Keep previous/current torso and head on the same angle branch across -180/180. */
public final class TravelFacing {
    private TravelFacing(){}
    public static void apply(LivingEntity actor,float target){
        float yaw=actor.getYRot()+Mth.wrapDegrees(target-actor.getYRot());
        actor.setYRot(yaw);actor.yRotO=yaw-Mth.wrapDegrees(yaw-actor.yRotO);
        actor.setYBodyRot(yaw);actor.setYHeadRot(yaw);
        actor.yBodyRotO=actor.yRotO;actor.yHeadRotO=actor.yRotO;
    }
}
