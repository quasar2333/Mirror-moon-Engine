package com.ultimate_kevin.mirror_moon_engine.skill.attribute;

import java.util.ArrayList;
import java.util.List;

/**
 * 属性派生引擎 — 根据一级属性和派生规则计算二级属性的基础值
 * 流程：先汇总一级属性（含 Buff 修改器），再根据规则派生二级属性基础值
 */
public final class AttributeDerivationEngine {

    private final List<AttributeDerivationRule> rules;

    public AttributeDerivationEngine() {
        this.rules = new ArrayList<>();
        registerDefaultRules();
    }

    public AttributeDerivationEngine(List<AttributeDerivationRule> customRules) {
        this.rules = new ArrayList<>(customRules);
    }

    /** 注册默认派生规则（规格书 4.32.4） */
    private void registerDefaultRules() {
        // 体质 → 生命值 (ratio=10: 每点体质+10生命)
        rules.add(new AttributeDerivationRule("constitution", "maxHealth", 10.0f, 0));
        // 力量 → 攻击力 (ratio=1.5)
        rules.add(new AttributeDerivationRule("strength", "attackPower", 1.5f, 0));
        // 敏捷 → 暴击率 (ratio=0.15% = 0.0015 per point)
        rules.add(new AttributeDerivationRule("agility", "criticalRate", 0.0015f, 0));
        // 智力 → 法术强度 (ratio=1.5)
        rules.add(new AttributeDerivationRule("intellect", "spellPower", 1.5f, 0));
        // 精神 → 暴击率 (ratio=0.001 per point)
        rules.add(new AttributeDerivationRule("spirit", "criticalRate", 0.001f, 0));
    }

    /**
     * 执行完整派生计算
     * 1. 读取一级属性值（含修改器加成）
     * 2. 按规则计算二级属性基础值
     * 3. 写入 CombatAttributes 的基础值
     *
     * @param primary   一级属性
     * @param modifiers 属性修改器容器（用于计算一级属性经修改器后的有效值）
     * @param attrs     目标战斗属性容器
     */
    public void derive(PrimaryAttributes primary, AttributeModifierContainer modifiers, CombatAttributes attrs) {
        if (primary == null || attrs == null) return;

        // 汇总各二级属性的派生贡献
        float derivedAttackPower = 0;
        float derivedSpellPower = 0;
        float derivedCriticalRate = 0;
        float derivedMaxHealth = 0;

        for (AttributeDerivationRule rule : rules) {
            // 获取一级属性的有效值（基础值 + 修改器）
            float rawValue = primary.get(rule.sourceAttribute());
            float effectiveValue = modifiers != null
                    ? modifiers.computeFinalValue(rule.sourceAttribute(), rawValue)
                    : rawValue;

            float derived = rule.compute(effectiveValue);

            switch (rule.targetAttribute()) {
                case "attackPower" -> derivedAttackPower += derived;
                case "spellPower" -> derivedSpellPower += derived;
                case "criticalRate" -> derivedCriticalRate += derived;
                case "maxHealth" -> derivedMaxHealth += derived;
            }
        }

        // 写入基础值
        attrs.setBaseAttackPower(derivedAttackPower);
        attrs.setBaseSpellPower(derivedSpellPower);
        attrs.setMaxHealth(Math.max(1, derivedMaxHealth));
        // 暴击率范围限制 [0, 1]
        attrs.setCriticalRate(Math.max(0, Math.min(1.0f, derivedCriticalRate)));
    }

    public List<AttributeDerivationRule> getRules() {
        return List.copyOf(rules);
    }
}
