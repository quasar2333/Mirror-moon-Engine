package com.ultimate_kevin.mirror_moon_engine.skill.attribute;

import org.junit.jupiter.api.*;

import static org.junit.jupiter.api.Assertions.*;

/**
 * CombatAttributes 单元测试 — 验证属性操作和蓝量系统
 */
class CombatAttributesTest {

    private CombatAttributes attrs;

    @BeforeEach
    void setUp() {
        attrs = new CombatAttributes();
    }

    @Test
    @DisplayName("默认值正确")
    void defaultValues() {
        assertEquals(10f, attrs.getAttackPower(), 0.01f);
        assertEquals(10f, attrs.getSpellPower(), 0.01f);
        assertEquals(0f, attrs.getDefense(), 0.01f);
        assertEquals(0.1f, attrs.getCriticalRate(), 0.01f);
        assertEquals(0.5f, attrs.getCriticalDamage(), 0.01f);
        assertEquals(0f, attrs.getCriticalDamageResist(), 0.01f);
        assertEquals(100f, attrs.getMaxMana(), 0.01f);
        assertEquals(100f, attrs.getCurrentMana(), 0.01f);
        assertEquals(2f, attrs.getManaRegen(), 0.01f);
    }

    @Test
    @DisplayName("蓝量消耗 — 成功")
    void consumeManaSuccess() {
        assertTrue(attrs.consumeMana(30));
        assertEquals(70f, attrs.getCurrentMana(), 0.01f);
    }

    @Test
    @DisplayName("蓝量消耗 — 不足")
    void consumeManaFail() {
        assertFalse(attrs.consumeMana(200));
        assertEquals(100f, attrs.getCurrentMana(), 0.01f); // 未变
    }

    @Test
    @DisplayName("蓝量恢复 — tickManaRegen")
    void manaRegen() {
        attrs.consumeMana(50); // 剩 50
        assertEquals(50f, attrs.getCurrentMana(), 0.01f);

        // 20 tick = 1 秒，恢复 2.0
        for (int i = 0; i < 20; i++) attrs.tickManaRegen();
        assertEquals(52f, attrs.getCurrentMana(), 0.1f);
    }

    @Test
    @DisplayName("蓝量恢复不超过上限")
    void manaRegenCapped() {
        attrs.setCurrentMana(99f);
        for (int i = 0; i < 40; i++) attrs.tickManaRegen();
        assertEquals(100f, attrs.getCurrentMana(), 0.01f); // 不超过 maxMana
    }

    @Test
    @DisplayName("暴击率范围钳制 0~1")
    void critRateClamped() {
        attrs.setCriticalRate(-0.5f);
        assertEquals(0f, attrs.getCriticalRate(), 0.01f);

        attrs.setCriticalRate(2.0f);
        assertEquals(1.0f, attrs.getCriticalRate(), 0.01f);
    }

    @Test
    @DisplayName("base 值与当前值独立")
    void baseValueIndependent() {
        attrs.setBaseAttackPower(20f);
        assertEquals(20f, attrs.getBaseAttackPower(), 0.01f);
        assertEquals(20f, attrs.getAttackPower(), 0.01f); // setBase 同时设置当前值

        attrs.setAttackPower(50f); // 只改当前值
        assertEquals(50f, attrs.getAttackPower(), 0.01f);
        assertEquals(20f, attrs.getBaseAttackPower(), 0.01f); // base 不变
    }

    @Test
    @DisplayName("copyFrom — 完整复制")
    void copyFrom() {
        attrs.setAttackPower(99f);
        attrs.setSpellPower(88f);
        attrs.setCriticalRate(0.5f);
        attrs.consumeMana(30);

        CombatAttributes copy = new CombatAttributes();
        copy.copyFrom(attrs);

        assertEquals(99f, copy.getAttackPower(), 0.01f);
        assertEquals(88f, copy.getSpellPower(), 0.01f);
        assertEquals(0.5f, copy.getCriticalRate(), 0.01f);
        assertEquals(70f, copy.getCurrentMana(), 0.01f);
    }
}
