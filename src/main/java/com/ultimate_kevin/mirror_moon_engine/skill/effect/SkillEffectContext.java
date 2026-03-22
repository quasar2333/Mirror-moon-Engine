package com.ultimate_kevin.mirror_moon_engine.skill.effect;

import net.minecraft.entity.LivingEntity;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import org.jetbrains.annotations.Nullable;

/**
 * 效果执行上下文 — 传递施法者、目标、世界等信息给效果模块
 */
public record SkillEffectContext(
        ServerPlayerEntity caster,
        @Nullable LivingEntity target,
        ServerWorld world,
        String skillId
) {
    /** 是否有有效目标 */
    public boolean hasTarget() {
        return target != null && target.isAlive();
    }

    /** 施法者与目标之间的距离（无目标返回 -1） */
    public double distanceToTarget() {
        if (!hasTarget()) return -1;
        return caster.distanceTo(target);
    }
}
