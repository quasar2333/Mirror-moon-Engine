package com.ultimate_kevin.mirror_moon_engine.skill.condition;

import com.ultimate_kevin.mirror_moon_engine.skill.attribute.CombatAttributes;
import com.ultimate_kevin.mirror_moon_engine.skill.buff.BuffContainer;
import com.ultimate_kevin.mirror_moon_engine.skill.player.SkillPlayerData;
import com.ultimate_kevin.mirror_moon_engine.skill.targeting.TargetSnapshot;
import net.minecraft.server.network.ServerPlayerEntity;

/**
 * 条件判定上下文 — 传递施法者状态、目标信息等给条件模块
 */
public record SkillConditionContext(
        ServerPlayerEntity caster,
        SkillPlayerData playerData,
        CombatAttributes casterAttrs,
        BuffContainer casterBuffs,
        TargetSnapshot targetSnapshot,
        long currentTick
) {
    public static SkillConditionContext create(ServerPlayerEntity caster, SkillPlayerData data, TargetSnapshot snapshot, long tick) {
        return new SkillConditionContext(
                caster, data, data.getCombatAttributes(),
                data.getBuffContainer(), snapshot, tick
        );
    }
}
