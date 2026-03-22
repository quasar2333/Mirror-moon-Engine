package com.ultimate_kevin.mirror_moon_engine.skill.model;

import com.mojang.serialization.Codec;

public enum SkillCastMode {
    INSTANT("INSTANT"),
    CAST_BAR("CAST_BAR"),
    CHANNEL("CHANNEL");

    public static final Codec<SkillCastMode> CODEC = SkillEnumCodecs.byName(values(), SkillCastMode::serializedName);

    private final String serializedName;

    SkillCastMode(String serializedName) {
        this.serializedName = serializedName;
    }

    public String serializedName() {
        return serializedName;
    }
}
