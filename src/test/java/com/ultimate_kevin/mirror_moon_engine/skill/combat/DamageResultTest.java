package com.ultimate_kevin.mirror_moon_engine.skill.combat;

import org.junit.jupiter.api.*;

import static org.junit.jupiter.api.Assertions.*;

/**
 * DamageResult 单元测试 — 验证不可变性和边界
 */
class DamageResultTest {

    @Test
    @DisplayName("ZERO 常量")
    void zeroConstant() {
        assertEquals(0f, DamageResult.ZERO.finalDamage(), 0.01f);
        assertFalse(DamageResult.ZERO.wasCritical());
        assertEquals("NONE", DamageResult.ZERO.damageType());
    }

    @Test
    @DisplayName("负值自动钳制为 0")
    void negativesClamped() {
        DamageResult result = new DamageResult(-5f, -10f, -3f, -8f, -1f, false, "TEST");
        assertEquals(0f, result.rawDamage(), 0.01f);
        assertEquals(0f, result.scalingDamage(), 0.01f);
        assertEquals(0f, result.finalDamage(), 0.01f);
    }

    @Test
    @DisplayName("null damageType 默认为 NONE")
    void nullType() {
        DamageResult result = new DamageResult(10f, 10f, 10f, 10f, 10f, true, null);
        assertEquals("NONE", result.damageType());
    }
}
