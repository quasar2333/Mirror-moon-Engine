package com.ultimate_kevin.mirror_moon_engine.skill.attribute;

import org.junit.jupiter.api.*;

import static org.junit.jupiter.api.Assertions.*;

/**
 * HasteEngine 单元测试 — 验证加速阈值段和 GCD/DOT interval 计算
 */
class HasteEngineTest {

    private final HasteEngine engine = new HasteEngine();

    @Test
    @DisplayName("加速值0 — 无减少")
    void noHaste() {
        assertEquals(0, engine.getGcdReduction(0));
        assertEquals(30, engine.computeActualGcd(30, 0));
    }

    @Test
    @DisplayName("加速值250 — 减少1 tick")
    void haste250() {
        assertEquals(1, engine.getGcdReduction(250));
        assertEquals(29, engine.computeActualGcd(30, 250));
    }

    @Test
    @DisplayName("加速值500 — 减少2 tick")
    void haste500() {
        assertEquals(2, engine.getGcdReduction(500));
    }

    @Test
    @DisplayName("加速值1400 — 减少4 tick")
    void haste1400() {
        assertEquals(4, engine.getGcdReduction(1400));
        assertEquals(26, engine.computeActualGcd(30, 1400));
    }

    @Test
    @DisplayName("GCD 不低于最小值")
    void gcdMinimum() {
        // base=20, reduction=4 → 20-4=16, 但最低为20
        assertEquals(20, engine.computeActualGcd(20, 1400));
    }

    @Test
    @DisplayName("DOT interval 受加速影响")
    void dotInterval() {
        assertEquals(38, engine.computeActualDotInterval(40, 500)); // 40-2=38
    }

    @Test
    @DisplayName("DOT interval 不低于10")
    void dotIntervalMinimum() {
        assertEquals(10, engine.computeActualDotInterval(12, 1400)); // 12-4=8, clamp to 10
    }
}
