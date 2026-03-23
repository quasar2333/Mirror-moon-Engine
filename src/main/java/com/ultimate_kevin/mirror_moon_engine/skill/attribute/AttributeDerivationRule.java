package com.ultimate_kevin.mirror_moon_engine.skill.attribute;

/**
 * 属性派生规则 — 定义一级属性如何影响二级属性
 * 例：strength(力量) → attackPower(攻击力), ratio=1.5, flatBonus=0
 * 计算：targetValue += sourceValue * ratio + flatBonus
 *
 * @param sourceAttribute 来源一级属性名 (如 "strength")
 * @param targetAttribute 目标二级属性名 (如 "attackPower")
 * @param ratio 转换系数
 * @param flatBonus 固定加成
 */
public record AttributeDerivationRule(
        String sourceAttribute,
        String targetAttribute,
        float ratio,
        float flatBonus
) {
    /** 计算派生值 */
    public float compute(float sourceValue) {
        return sourceValue * ratio + flatBonus;
    }
}
