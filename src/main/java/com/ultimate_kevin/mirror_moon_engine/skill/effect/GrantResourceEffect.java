package com.ultimate_kevin.mirror_moon_engine.skill.effect;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.ultimate_kevin.mirror_moon_engine.skill.attribute.CombatAttributes;
import com.ultimate_kevin.mirror_moon_engine.skill.player.ISkillPlayerDataHolder;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * 恢复资源效果模块 — 给施法者或目标恢复指定资源
 */
public record GrantResourceEffect(
        String resourceId,
        float value,
        boolean isPercent
) implements SkillEffect {

    private static final Logger LOGGER = LoggerFactory.getLogger("MirrorMoon");

    public static final SkillEffectType<GrantResourceEffect> TYPE =
            SkillEffectType.register("grant_resource", CODEC());

    private static Codec<GrantResourceEffect> CODEC() {
        return RecordCodecBuilder.create(instance -> instance.group(
                Codec.STRING.fieldOf("resource_id").forGetter(GrantResourceEffect::resourceId),
                Codec.FLOAT.optionalFieldOf("value", 0f).forGetter(GrantResourceEffect::value),
                Codec.BOOL.optionalFieldOf("is_percent", false).forGetter(GrantResourceEffect::isPercent)
        ).apply(instance, GrantResourceEffect::new));
    }

    @Override
    public SkillEffectType<?> type() { return TYPE; }

    @Override
    public void execute(SkillEffectContext context) {
        if (value <= 0) return;

        CombatAttributes attrs = ISkillPlayerDataHolder.getOrCreate(context.caster()).getCombatAttributes();

        if ("mana".equals(resourceId)) {
            float grantAmount = isPercent ? attrs.getMaxMana() * value / 100f : value;
            float newMana = Math.min(attrs.getMaxMana(), attrs.getCurrentMana() + grantAmount);
            attrs.setCurrentMana(newMana);
            LOGGER.debug("[MirrorMoon] GrantResourceEffect: resource=mana, amount={}", grantAmount);
        } else {
            LOGGER.debug("[MirrorMoon] GrantResourceEffect: 未知资源类型 {}", resourceId);
        }
    }

    public static void init() {}
}
