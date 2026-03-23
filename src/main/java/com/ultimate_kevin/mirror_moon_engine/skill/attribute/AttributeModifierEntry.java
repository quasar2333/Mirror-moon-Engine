package com.ultimate_kevin.mirror_moon_engine.skill.attribute;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

/**
 * 属性修改器条目 — 定义 Buff 携带的单个属性修改（用于 BuffDefinition 的 modifiers 字段）
 * 例：{ attribute: "attackPower", operation: "ADD_FLAT", value: 5.0 }
 */
public record AttributeModifierEntry(
        String attribute,
        ModifierOperation operation,
        float value
) {
    public static final Codec<AttributeModifierEntry> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Codec.STRING.fieldOf("attribute").forGetter(AttributeModifierEntry::attribute),
            Codec.STRING.optionalFieldOf("operation", "ADD_FLAT").xmap(
                    s -> {
                        try { return ModifierOperation.valueOf(s); }
                        catch (Exception e) { return ModifierOperation.ADD_FLAT; }
                    },
                    Enum::name
            ).forGetter(AttributeModifierEntry::operation),
            Codec.FLOAT.fieldOf("value").forGetter(AttributeModifierEntry::value)
    ).apply(instance, AttributeModifierEntry::new));
}
