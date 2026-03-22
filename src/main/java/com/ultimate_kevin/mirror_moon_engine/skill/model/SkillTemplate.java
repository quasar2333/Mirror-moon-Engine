package com.ultimate_kevin.mirror_moon_engine.skill.model;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

public record SkillTemplate(
        String id,
        String name,
        SkillCastMode castMode,
        SkillTargetMode targetMode,
        SkillGcdPolicy gcdPolicy,
        int cooldownTicks
) {
    public static final Codec<SkillTemplate> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Codec.STRING.fieldOf("id").forGetter(SkillTemplate::id),
            Codec.STRING.fieldOf("name").forGetter(SkillTemplate::name),
            SkillCastMode.CODEC.fieldOf("cast_mode").forGetter(SkillTemplate::castMode),
            SkillTargetMode.CODEC.fieldOf("target_mode").forGetter(SkillTemplate::targetMode),
            SkillGcdPolicy.CODEC.fieldOf("gcd_policy").forGetter(SkillTemplate::gcdPolicy),
            Codec.INT.optionalFieldOf("cooldown_ticks", 0).forGetter(SkillTemplate::cooldownTicks)
    ).apply(instance, SkillTemplate::new));

    public SkillTemplate {
        cooldownTicks = Math.max(0, cooldownTicks);
    }
}
