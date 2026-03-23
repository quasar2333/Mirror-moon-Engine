package com.ultimate_kevin.mirror_moon_engine.skill.model;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.ultimate_kevin.mirror_moon_engine.skill.condition.SkillCondition;
import com.ultimate_kevin.mirror_moon_engine.skill.effect.SkillEffect;

import java.util.List;
import java.util.Map;

/**
 * 技能模板 — 定义一个技能的完整静态数据（含条件模块、读条/通道/充能参数）
 */
public record SkillTemplate(
        String id,
        String name,
        SkillCastMode castMode,
        SkillTargetMode targetMode,
        SkillGcdPolicy gcdPolicy,
        int cooldownTicks,
        double range,
        int charges,
        Map<String, Integer> resourceCosts,
        List<SkillCondition> conditions,
        List<SkillEffect> effects,
        int castTimeTicks,
        int channelTickInterval,
        int channelDurationTicks,
        int maxCharges
) {
    public static final Codec<SkillTemplate> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Codec.STRING.fieldOf("id").forGetter(SkillTemplate::id),
            Codec.STRING.fieldOf("name").forGetter(SkillTemplate::name),
            SkillCastMode.CODEC.fieldOf("cast_mode").forGetter(SkillTemplate::castMode),
            SkillTargetMode.CODEC.fieldOf("target_mode").forGetter(SkillTemplate::targetMode),
            SkillGcdPolicy.CODEC.fieldOf("gcd_policy").forGetter(SkillTemplate::gcdPolicy),
            Codec.INT.optionalFieldOf("cooldown_ticks", 0).forGetter(SkillTemplate::cooldownTicks),
            Codec.DOUBLE.optionalFieldOf("range", 5.0).forGetter(SkillTemplate::range),
            Codec.INT.optionalFieldOf("charges", 1).forGetter(SkillTemplate::charges),
            Codec.unboundedMap(Codec.STRING, Codec.INT)
                    .optionalFieldOf("resource_costs", Map.of()).forGetter(SkillTemplate::resourceCosts),
            SkillCondition.CODEC.listOf()
                    .optionalFieldOf("conditions", List.of()).forGetter(SkillTemplate::conditions),
            SkillEffect.CODEC.listOf()
                    .optionalFieldOf("effects", List.of()).forGetter(SkillTemplate::effects),
            Codec.INT.optionalFieldOf("cast_time_ticks", 0).forGetter(SkillTemplate::castTimeTicks),
            Codec.INT.optionalFieldOf("channel_tick_interval", 20).forGetter(SkillTemplate::channelTickInterval),
            Codec.INT.optionalFieldOf("channel_duration_ticks", 0).forGetter(SkillTemplate::channelDurationTicks),
            Codec.INT.optionalFieldOf("max_charges", 1).forGetter(SkillTemplate::maxCharges)
    ).apply(instance, SkillTemplate::new));

    public SkillTemplate {
        cooldownTicks = Math.max(0, cooldownTicks);
        range = Math.max(0, range);
        charges = Math.max(1, charges);
        resourceCosts = Map.copyOf(resourceCosts);
        conditions = List.copyOf(conditions);
        effects = List.copyOf(effects);
        castTimeTicks = Math.max(0, castTimeTicks);
        channelTickInterval = Math.max(1, channelTickInterval);
        channelDurationTicks = Math.max(0, channelDurationTicks);
        maxCharges = Math.max(1, maxCharges);
    }

    /** 获取蓝量消耗 */
    public int manaCost() {
        return resourceCosts.getOrDefault("mana", 0);
    }

    /** 是否需要目标 */
    public boolean requiresTarget() {
        return targetMode == SkillTargetMode.TARGETED;
    }

    /** 是否为读条类技能 */
    public boolean isCastBar() {
        return castMode == SkillCastMode.CAST_BAR && castTimeTicks > 0;
    }

    /** 是否为通道类技能 */
    public boolean isChannel() {
        return castMode == SkillCastMode.CHANNEL && channelDurationTicks > 0;
    }

    /** 是否支持多充能 */
    public boolean hasMultipleCharges() {
        return maxCharges > 1;
    }
}
