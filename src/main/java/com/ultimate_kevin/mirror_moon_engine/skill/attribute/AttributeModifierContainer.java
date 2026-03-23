package com.ultimate_kevin.mirror_moon_engine.skill.attribute;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 属性修改器容器 — 管理所有活跃的属性修改器并重算最终属性
 */
public class AttributeModifierContainer {

    private static final Logger LOGGER = LoggerFactory.getLogger("MirrorMoon");

    /** 属性名 → 修改器列表 */
    private final Map<String, List<AttributeModifier>> modifiers = new ConcurrentHashMap<>();
    private volatile boolean dirty = true;

    /** 添加修改器 */
    public void addModifier(AttributeModifier modifier) {
        modifiers.computeIfAbsent(modifier.attribute(), k -> new ArrayList<>()).add(modifier);
        dirty = true;
        LOGGER.debug("[MirrorMoon] 属性修改器添加: attr={}, op={}, val={}, source={}",
                modifier.attribute(), modifier.operation(), modifier.value(), modifier.source());
    }

    /** 移除指定来源的所有修改器 */
    public void removeBySource(String source) {
        modifiers.values().forEach(list -> list.removeIf(m -> m.source().equals(source)));
        modifiers.entrySet().removeIf(e -> e.getValue().isEmpty());
        dirty = true;
    }

    /** 移除指定 ID 的修改器 */
    public void removeById(UUID id) {
        modifiers.values().forEach(list -> list.removeIf(m -> m.id().equals(id)));
        modifiers.entrySet().removeIf(e -> e.getValue().isEmpty());
        dirty = true;
    }

    /** 清空所有修改器 */
    public void clear() {
        modifiers.clear();
        dirty = true;
    }

    public boolean isDirty() { return dirty; }
    public void clearDirty() { dirty = false; }

    /**
     * 计算指定属性的最终值
     * 顺序：base + flat → * (1 + percent) → * multiply
     */
    public float computeFinalValue(String attribute, float baseValue) {
        List<AttributeModifier> mods = modifiers.get(attribute);
        if (mods == null || mods.isEmpty()) return baseValue;

        float flatSum = 0f;
        float percentSum = 0f;
        float multiplyProduct = 1f;

        for (AttributeModifier mod : mods) {
            switch (mod.operation()) {
                case ADD_FLAT -> flatSum += mod.value();
                case ADD_PERCENT -> percentSum += mod.value();
                case MULTIPLY -> multiplyProduct *= mod.value();
            }
        }

        float result = (baseValue + flatSum) * (1f + percentSum) * multiplyProduct;
        return Math.max(0, result);
    }

    /**
     * 将所有修改器应用到 CombatAttributes
     */
    public void applyTo(CombatAttributes attrs) {
        if (!dirty) return;

        // 重算所有受修改器影响的属性
        attrs.setAttackPower(computeFinalValue("attackPower", attrs.getBaseAttackPower()));
        attrs.setSpellPower(computeFinalValue("spellPower", attrs.getBaseSpellPower()));
        attrs.setDefense(computeFinalValue("defense", attrs.getBaseDefense()));
        attrs.setCriticalRate(computeFinalValue("criticalRate", attrs.getBaseCriticalRate()));
        attrs.setCriticalDamage(computeFinalValue("criticalDamage", attrs.getBaseCriticalDamage()));

        dirty = false;
    }

    /** 复制 */
    public void copyFrom(AttributeModifierContainer other) {
        modifiers.clear();
        for (Map.Entry<String, List<AttributeModifier>> entry : other.modifiers.entrySet()) {
            modifiers.put(entry.getKey(), new ArrayList<>(entry.getValue()));
        }
        dirty = true;
    }
}
