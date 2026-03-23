package com.ultimate_kevin.mirror_moon_engine.skill.attribute;

import java.util.UUID;

/**
 * 属性修改器 — 由 Buff、装备或系统效果施加的属性变更
 *
 * 计算顺序：
 * 1. base + sum(ADD_FLAT)
 * 2. result * (1 + sum(ADD_PERCENT))
 * 3. result * product(MULTIPLY)
 */
public record AttributeModifier(
        UUID id,
        String source,
        String attribute,
        ModifierOperation operation,
        float value
) {
    public AttributeModifier {
        id = id == null ? UUID.randomUUID() : id;
        source = source == null ? "" : source;
        attribute = attribute == null ? "" : attribute;
        operation = operation == null ? ModifierOperation.ADD_FLAT : operation;
    }

    /** 创建 Buff 来源的修改器 */
    public static AttributeModifier fromBuff(String buffId, String attribute, ModifierOperation op, float value) {
        return new AttributeModifier(UUID.randomUUID(), "buff:" + buffId, attribute, op, value);
    }
}
