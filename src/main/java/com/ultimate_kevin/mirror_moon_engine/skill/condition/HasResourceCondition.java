package com.ultimate_kevin.mirror_moon_engine.skill.condition;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

/**
 * 条件：检查资源是否充足
 */
public record HasResourceCondition(String resourceId, float minValue) implements SkillCondition {

    public static final SkillConditionType<HasResourceCondition> TYPE =
            SkillConditionType.register("has_resource", CODEC());

    private static Codec<HasResourceCondition> CODEC() {
        return RecordCodecBuilder.create(instance -> instance.group(
                Codec.STRING.fieldOf("resource_id").forGetter(HasResourceCondition::resourceId),
                Codec.FLOAT.optionalFieldOf("min_value", 0f).forGetter(HasResourceCondition::minValue)
        ).apply(instance, HasResourceCondition::new));
    }

    @Override
    public ConditionResult test(SkillConditionContext ctx) {
        if ("mana".equals(resourceId)) {
            if (ctx.casterAttrs().getCurrentMana() >= minValue) {
                return ConditionResult.OK;
            }
            return ConditionResult.fail("INSUFFICIENT_RESOURCE", "蓝量不足");
        }
        return ConditionResult.fail("UNKNOWN_RESOURCE", "未知资源: " + resourceId);
    }

    @Override
    public SkillConditionType<?> type() { return TYPE; }

    public static void init() {}
}
