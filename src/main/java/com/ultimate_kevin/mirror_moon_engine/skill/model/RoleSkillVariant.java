package com.ultimate_kevin.mirror_moon_engine.skill.model;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

public record RoleSkillVariant(
        String skillId,
        String displayName,
        int cooldownOverrideTicks,
        SkillTargetMode targetModeOverride
) {
    public static final Codec<RoleSkillVariant> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Codec.STRING.fieldOf("skill_id").forGetter(RoleSkillVariant::skillId),
            Codec.STRING.optionalFieldOf("display_name", "").forGetter(RoleSkillVariant::displayName),
            Codec.INT.optionalFieldOf("cooldown_override_ticks", 0).forGetter(RoleSkillVariant::cooldownOverrideTicks),
            SkillTargetMode.CODEC.optionalFieldOf("target_mode_override", SkillTargetMode.TARGETED).forGetter(RoleSkillVariant::targetModeOverride)
    ).apply(instance, RoleSkillVariant::new));

    public RoleSkillVariant {
        cooldownOverrideTicks = Math.max(0, cooldownOverrideTicks);
    }
}
