package com.ultimate_kevin.mirror_moon_engine.skill.model;

import com.mojang.serialization.Codec;

public enum SkillGcdPolicy {
    NORMAL_GCD("NORMAL_GCD", true, 20),
    NO_SELF_CD_BUT_GCD("NO_SELF_CD_BUT_GCD", true, 20),
    IGNORE_GCD("IGNORE_GCD", false, 0),
    LIGHTFOOT_GCD("LIGHTFOOT_GCD", true, 20),
    CUSTOM_GCD_POOL("CUSTOM_GCD_POOL", true, 20);

    public static final Codec<SkillGcdPolicy> CODEC = SkillEnumCodecs.byName(values(), SkillGcdPolicy::serializedName);

    private final String serializedName;
    private final boolean blocksDuringGcd;
    private final int defaultGcdTicks;

    SkillGcdPolicy(String serializedName, boolean blocksDuringGcd, int defaultGcdTicks) {
        this.serializedName = serializedName;
        this.blocksDuringGcd = blocksDuringGcd;
        this.defaultGcdTicks = defaultGcdTicks;
    }

    public String serializedName() {
        return serializedName;
    }

    public boolean blocksDuringGcd() {
        return blocksDuringGcd;
    }

    public int defaultGcdTicks() {
        return defaultGcdTicks;
    }
}
