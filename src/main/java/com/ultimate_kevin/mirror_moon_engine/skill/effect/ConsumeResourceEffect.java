package com.ultimate_kevin.mirror_moon_engine.skill.effect;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.ultimate_kevin.mirror_moon_engine.skill.attribute.CombatAttributes;
import com.ultimate_kevin.mirror_moon_engine.skill.player.ISkillPlayerDataHolder;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * 消耗资源效果模块 — 消耗施法者或目标的指定资源
 */
public record ConsumeResourceEffect(
        String resourceId,
        float value,
        boolean isPercent
) implements SkillEffect {

    private static final Logger LOGGER = LoggerFactory.getLogger("MirrorMoon");

    public static final SkillEffectType<ConsumeResourceEffect> TYPE =
            SkillEffectType.register("consume_resource", CODEC());

    private static Codec<ConsumeResourceEffect> CODEC() {
        return RecordCodecBuilder.create(instance -> instance.group(
                Codec.STRING.fieldOf("resource_id").forGetter(ConsumeResourceEffect::resourceId),
                Codec.FLOAT.optionalFieldOf("value", 0f).forGetter(ConsumeResourceEffect::value),
                Codec.BOOL.optionalFieldOf("is_percent", false).forGetter(ConsumeResourceEffect::isPercent)
        ).apply(instance, ConsumeResourceEffect::new));
    }

    @Override
    public SkillEffectType<?> type() { return TYPE; }

    @Override
    public void execute(SkillEffectContext context) {
        if (value <= 0) return;

        CombatAttributes attrs = ISkillPlayerDataHolder.getOrCreate(context.caster()).getCombatAttributes();

        if ("mana".equals(resourceId)) {
            float consumeAmount = isPercent ? attrs.getMaxMana() * value / 100f : value;
            float newMana = Math.max(0, attrs.getCurrentMana() - consumeAmount);
            attrs.setCurrentMana(newMana);
            LOGGER.debug("[MirrorMoon] ConsumeResourceEffect: resource=mana, amount={}", consumeAmount);
        } else {
            LOGGER.debug("[MirrorMoon] ConsumeResourceEffect: 未知资源类型 {}", resourceId);
        }
    }

    public static void init() {}
}
