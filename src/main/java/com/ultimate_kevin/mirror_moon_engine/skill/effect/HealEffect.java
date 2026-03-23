package com.ultimate_kevin.mirror_moon_engine.skill.effect;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.ultimate_kevin.mirror_moon_engine.skill.attribute.CombatAttributes;
import com.ultimate_kevin.mirror_moon_engine.skill.player.ISkillPlayerDataHolder;
import net.minecraft.server.network.ServerPlayerEntity;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.concurrent.ThreadLocalRandom;

/**
 * 治疗效果模块 — 恢复目标或自身的生命值
 * 支持法强系数、会心治疗（复用暴击机制）
 */
public record HealEffect(
        float baseValue,
        float spellCoeff,
        boolean healSelf
) implements SkillEffect {

    private static final Logger LOGGER = LoggerFactory.getLogger("MirrorMoon");

    public static final SkillEffectType<HealEffect> TYPE = SkillEffectType.register("heal", CODEC());

    private static Codec<HealEffect> CODEC() {
        return RecordCodecBuilder.create(instance -> instance.group(
                Codec.FLOAT.optionalFieldOf("base_value", 0f).forGetter(HealEffect::baseValue),
                Codec.FLOAT.optionalFieldOf("spell_coeff", 0f).forGetter(HealEffect::spellCoeff),
                Codec.BOOL.optionalFieldOf("heal_self", false).forGetter(HealEffect::healSelf)
        ).apply(instance, HealEffect::new));
    }

    @Override
    public SkillEffectType<?> type() { return TYPE; }

    @Override
    public void execute(SkillEffectContext context) {
        // 确定治疗目标
        net.minecraft.entity.LivingEntity healTarget;
        if (healSelf) {
            healTarget = context.caster();
        } else {
            healTarget = context.hasTarget() ? context.target() : context.caster();
        }

        if (healTarget == null || !healTarget.isAlive()) {
            LOGGER.debug("[MirrorMoon] HealEffect 跳过：无治疗目标");
            return;
        }

        // 获取施法者属性计算治疗量
        CombatAttributes casterAttrs = ISkillPlayerDataHolder.getOrCreate(context.caster()).getCombatAttributes();
        float healAmount = baseValue + spellCoeff * casterAttrs.getSpellPower();

        if (healAmount <= 0) return;

        // 会心治疗（复用暴击率 + 暴击伤害倍率）
        boolean wasCrit = ThreadLocalRandom.current().nextFloat() < casterAttrs.getCriticalRate();
        if (wasCrit) {
            healAmount *= (1.0f + casterAttrs.getCriticalDamage());
        }

        // 执行治疗
        healTarget.heal(healAmount);

        LOGGER.debug("[MirrorMoon] HealEffect: target={}, heal={}, crit={}", 
                healTarget.getName().getString(), healAmount, wasCrit);
    }

    public static void init() {}
}
