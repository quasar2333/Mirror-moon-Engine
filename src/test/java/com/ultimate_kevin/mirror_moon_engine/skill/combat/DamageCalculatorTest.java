package com.ultimate_kevin.mirror_moon_engine.skill.combat;

import com.ultimate_kevin.mirror_moon_engine.skill.attribute.CombatAttributes;
import org.junit.jupiter.api.*;

import static org.junit.jupiter.api.Assertions.*;

/**
 * DamageCalculator 单元测试 — 验证分层伤害公式
 */
class DamageCalculatorTest {

    private CombatAttributes casterAttrs;
    private CombatAttributes targetAttrs;

    @BeforeEach
    void setUp() {
        casterAttrs = new CombatAttributes();
        targetAttrs = new CombatAttributes();
    }

    // ========================
    // Scaling 通道
    // ========================

    @Test
    @DisplayName("Scaling — 纯 baseValue（无系数）")
    void scalingBaseOnly() {
        // 100% 暴击率 → 确保走暴击逻辑以方便断言
        casterAttrs.setCriticalRate(0f); // 0 暴击率
        DamageResult result = DamageCalculator.calculateScaling(
                10f, 0f, 0f, casterAttrs, null, "PHYSICAL"
        );

        assertEquals(10f, result.rawDamage(), 0.01f);
        assertEquals(10f, result.scalingDamage(), 0.01f);
        assertFalse(result.wasCritical());
        assertEquals(10f, result.finalDamage(), 0.01f); // 无防御无暴击
    }

    @Test
    @DisplayName("Scaling — 攻击力系数")
    void scalingWithAttackCoeff() {
        casterAttrs.setAttackPower(20f);
        casterAttrs.setCriticalRate(0f);

        DamageResult result = DamageCalculator.calculateScaling(
                5f, 1.5f, 0f, casterAttrs, null, "PHYSICAL"
        );

        // scaling = 5 + 1.5 * 20 = 35
        assertEquals(5f, result.rawDamage(), 0.01f);
        assertEquals(35f, result.scalingDamage(), 0.01f);
        assertEquals(35f, result.finalDamage(), 0.01f);
    }

    @Test
    @DisplayName("Scaling — 法强系数")
    void scalingWithSpellCoeff() {
        casterAttrs.setSpellPower(30f);
        casterAttrs.setCriticalRate(0f);

        DamageResult result = DamageCalculator.calculateScaling(
                0f, 0f, 2.0f, casterAttrs, null, "SPELL"
        );

        // scaling = 0 + 0 + 2.0 * 30 = 60
        assertEquals(60f, result.scalingDamage(), 0.01f);
        assertEquals(60f, result.finalDamage(), 0.01f);
    }

    @Test
    @DisplayName("Scaling — 混合系数")
    void scalingMixedCoeffs() {
        casterAttrs.setAttackPower(10f);
        casterAttrs.setSpellPower(20f);
        casterAttrs.setCriticalRate(0f);

        DamageResult result = DamageCalculator.calculateScaling(
                5f, 0.5f, 0.8f, casterAttrs, null, "SPELL"
        );

        // scaling = 5 + 0.5*10 + 0.8*20 = 5 + 5 + 16 = 26
        assertEquals(26f, result.scalingDamage(), 0.01f);
    }

    // ========================
    // 暴击
    // ========================

    @Test
    @DisplayName("100% 暴击率 — 确定暴击")
    void guaranteedCritical() {
        casterAttrs.setAttackPower(10f);
        casterAttrs.setCriticalRate(1.0f);    // 100%
        casterAttrs.setCriticalDamage(0.5f);  // 50% 额外

        DamageResult result = DamageCalculator.calculateScaling(
                10f, 1.0f, 0f, casterAttrs, null, "PHYSICAL"
        );

        // scaling = 10 + 1.0 * 10 = 20
        // crit = 20 * (1 + 0.5) = 30
        assertTrue(result.wasCritical());
        assertEquals(20f, result.scalingDamage(), 0.01f);
        assertEquals(30f, result.criticalDamage(), 0.01f);
        assertEquals(30f, result.finalDamage(), 0.01f);
    }

    @Test
    @DisplayName("0% 暴击率 — 确定不暴击")
    void noCritical() {
        casterAttrs.setCriticalRate(0f);

        DamageResult result = DamageCalculator.calculateScaling(
                20f, 0f, 0f, casterAttrs, null, "PHYSICAL"
        );

        assertFalse(result.wasCritical());
        assertEquals(20f, result.finalDamage(), 0.01f);
    }

    @Test
    @DisplayName("暴击 — 目标有爆伤抵抗")
    void critWithResist() {
        casterAttrs.setAttackPower(10f);
        casterAttrs.setCriticalRate(1.0f);
        casterAttrs.setCriticalDamage(0.8f); // 80% 额外

        targetAttrs.setCriticalDamageResist(0.3f); // 30% 抵抗

        DamageResult result = DamageCalculator.calculateScaling(
                10f, 1.0f, 0f, casterAttrs, targetAttrs, "PHYSICAL"
        );

        // scaling = 10 + 10 = 20
        // effectiveCritDamage = 0.8 - 0.3 = 0.5
        // crit = 20 * (1 + 0.5) = 30
        assertTrue(result.wasCritical());
        assertEquals(30f, result.criticalDamage(), 0.01f);
    }

    // ========================
    // 防御减免
    // ========================

    @Test
    @DisplayName("防御减免 — defense/(defense+100)")
    void defenseReduction() {
        casterAttrs.setAttackPower(10f);
        casterAttrs.setCriticalRate(0f);
        targetAttrs.setDefense(100f); // 100 / (100 + 100) = 50% 减免

        DamageResult result = DamageCalculator.calculateScaling(
                0f, 1.0f, 0f, casterAttrs, targetAttrs, "PHYSICAL"
        );

        // scaling = 10
        // mitigated = 10 * (1 - 0.5) = 5
        assertEquals(10f, result.scalingDamage(), 0.01f);
        assertEquals(5f, result.finalDamage(), 0.01f);
    }

    @Test
    @DisplayName("防御减免 — 上限 75%")
    void defenseReductionCap() {
        casterAttrs.setAttackPower(100f);
        casterAttrs.setCriticalRate(0f);
        targetAttrs.setDefense(10000f); // 极高防御 → 应被钳制到 75%

        DamageResult result = DamageCalculator.calculateScaling(
                0f, 1.0f, 0f, casterAttrs, targetAttrs, "PHYSICAL"
        );

        // scaling = 100
        // mitigated = 100 * (1 - 0.75) = 25
        assertEquals(25f, result.finalDamage(), 0.01f);
    }

    // ========================
    // Fixed 通道
    // ========================

    @Test
    @DisplayName("Fixed — 固定伤害（不暴击）")
    void fixedDamage() {
        DamageResult result = DamageCalculator.calculateFixed(50f, null, "FIXED");

        assertEquals(50f, result.finalDamage(), 0.01f);
        assertFalse(result.wasCritical());
    }

    @Test
    @DisplayName("Fixed — 受防御减免")
    void fixedWithDefense() {
        targetAttrs.setDefense(100f); // 50% 减免

        DamageResult result = DamageCalculator.calculateFixed(40f, targetAttrs, "FIXED");

        assertEquals(20f, result.finalDamage(), 0.01f);
        assertFalse(result.wasCritical());
    }

    @Test
    @DisplayName("Fixed — 0 或负值返回 ZERO")
    void fixedZero() {
        DamageResult result = DamageCalculator.calculateFixed(0f, null, "FIXED");
        assertEquals(DamageResult.ZERO, result);

        result = DamageCalculator.calculateFixed(-5f, null, "FIXED");
        assertEquals(DamageResult.ZERO, result);
    }

    // ========================
    // 边界
    // ========================

    @Test
    @DisplayName("scalingDamage <= 0 返回 ZERO")
    void scalingZeroReturnsZero() {
        casterAttrs.setCriticalRate(0f);
        DamageResult result = DamageCalculator.calculateScaling(
                0f, 0f, 0f, casterAttrs, null, "PHYSICAL"
        );
        assertEquals(DamageResult.ZERO, result);
    }
}
