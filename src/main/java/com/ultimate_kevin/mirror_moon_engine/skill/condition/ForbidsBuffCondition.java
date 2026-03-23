package com.ultimate_kevin.mirror_moon_engine.skill.condition;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

/**
 * 条件：目标身上不得存在指定 Buff
 */
public record ForbidsBuffCondition(String buffId) implements SkillCondition {

    public static final SkillConditionType<ForbidsBuffCondition> TYPE =
            SkillConditionType.register("forbids_buff", CODEC());

    private static Codec<ForbidsBuffCondition> CODEC() {
        return RecordCodecBuilder.create(instance -> instance.group(
                Codec.STRING.fieldOf("buff_id").forGetter(ForbidsBuffCondition::buffId)
        ).apply(instance, ForbidsBuffCondition::new));
    }

    @Override
    public ConditionResult test(SkillConditionContext ctx) {
        if (!ctx.casterBuffs().hasBuff(buffId)) {
            return ConditionResult.OK;
        }
        return ConditionResult.fail("FORBIDS_BUFF", "不能拥有状态: " + buffId);
    }

    @Override
    public SkillConditionType<?> type() { return TYPE; }

    public static void init() {}
}
