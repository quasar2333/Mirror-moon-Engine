package com.ultimate_kevin.mirror_moon_engine.skill.attribute;

import org.junit.jupiter.api.*;

import static org.junit.jupiter.api.Assertions.*;

/**
 * AttributeDerivationEngine 单元测试 — 验证一级→二级属性派生
 */
class AttributeDerivationEngineTest {

    @Test
    @DisplayName("默认规则——力量派生攻击力")
    void strengthDerivesAttackPower() {
        PrimaryAttributes primary = new PrimaryAttributes();
        primary.setStrength(20.0f);

        AttributeModifierContainer mods = new AttributeModifierContainer();
        CombatAttributes attrs = new CombatAttributes();

        AttributeDerivationEngine engine = new AttributeDerivationEngine();
        engine.derive(primary, mods, attrs);

        // strength=20, ratio=1.5 → attackPower=30
        assertEquals(30.0f, attrs.getAttackPower(), 0.01f);
    }

    @Test
    @DisplayName("默认规则——体质派生生命值")
    void constitutionDerivesMaxHealth() {
        PrimaryAttributes primary = new PrimaryAttributes();
        primary.setConstitution(50.0f);

        AttributeDerivationEngine engine = new AttributeDerivationEngine();
        CombatAttributes attrs = new CombatAttributes();
        engine.derive(primary, null, attrs);

        // constitution=50, ratio=10 → maxHealth=500
        assertEquals(500.0f, attrs.getMaxHealth(), 0.01f);
    }

    @Test
    @DisplayName("暴击率范围限制 [0, 1]")
    void criticalRateClamped() {
        PrimaryAttributes primary = new PrimaryAttributes();
        primary.setAgility(1000.0f); // 极高敏捷

        AttributeDerivationEngine engine = new AttributeDerivationEngine();
        CombatAttributes attrs = new CombatAttributes();
        engine.derive(primary, null, attrs);

        assertTrue(attrs.getCriticalRate() <= 1.0f);
    }

    @Test
    @DisplayName("null 参数安全处理")
    void nullSafety() {
        AttributeDerivationEngine engine = new AttributeDerivationEngine();
        // 不应抛异常
        engine.derive(null, null, null);
        engine.derive(new PrimaryAttributes(), null, null);
    }
}
