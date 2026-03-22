package com.ultimate_kevin.mirror_moon_engine.skill.model;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

public record RoleResourceDefinition(
        String id,
        String name,
        int maxValue,
        int initialValue
) {
    public static final Codec<RoleResourceDefinition> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Codec.STRING.fieldOf("id").forGetter(RoleResourceDefinition::id),
            Codec.STRING.fieldOf("name").forGetter(RoleResourceDefinition::name),
            Codec.INT.fieldOf("max_value").forGetter(RoleResourceDefinition::maxValue),
            Codec.INT.optionalFieldOf("initial_value", 0).forGetter(RoleResourceDefinition::initialValue)
    ).apply(instance, RoleResourceDefinition::new));

    public RoleResourceDefinition {
        maxValue = Math.max(0, maxValue);
        initialValue = Math.max(0, Math.min(initialValue, maxValue));
    }
}
