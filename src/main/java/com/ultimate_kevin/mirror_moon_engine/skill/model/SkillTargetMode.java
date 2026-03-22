package com.ultimate_kevin.mirror_moon_engine.skill.model;

import com.mojang.serialization.Codec;

public enum SkillTargetMode {
    TARGETED("TARGETED"),
    DIRECTIONAL("DIRECTIONAL"),
    SELF("SELF"),
    GROUND("GROUND");

    public static final Codec<SkillTargetMode> CODEC = SkillEnumCodecs.byName(values(), SkillTargetMode::serializedName);

    private final String serializedName;

    SkillTargetMode(String serializedName) {
        this.serializedName = serializedName;
    }

    public String serializedName() {
        return serializedName;
    }
}
