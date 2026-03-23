package com.ultimate_kevin.mirror_moon_engine.skill.condition;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

/**
 * 条件：目标身上需要存在指定 Buff
 */
public record RequiresBuffCondition(String buffId) implements SkillCondition {

    public static final SkillConditionType<RequiresBuffCondition> TYPE =
            SkillConditionType.register("requires_buff", CODEC());

    private static Codec<RequiresBuffCondition> CODEC() {
        return RecordCodecBuilder.create(instance -> instance.group(
                Codec.STRING.fieldOf("buff_id").forGetter(RequiresBuffCondition::buffId)
        ).apply(instance, RequiresBuffCondition::new));
    }

    @Override
    public ConditionResult test(SkillConditionContext ctx) {
        if (ctx.casterBuffs().hasBuff(buffId)) {
            return ConditionResult.OK;
        }
        return ConditionResult.fail("REQUIRES_BUFF", "需要状态: " + buffId);
    }

    @Override
    public SkillConditionType<?> type() { return TYPE; }

    public static void init() {}
}
