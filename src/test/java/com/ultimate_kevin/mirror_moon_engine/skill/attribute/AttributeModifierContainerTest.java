package com.ultimate_kevin.mirror_moon_engine.skill.attribute;

import org.junit.jupiter.api.*;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

/**
 * AttributeModifierContainer 单元测试 — 验证三层修改器运算
 */
class AttributeModifierContainerTest {

    private AttributeModifierContainer container;

    @BeforeEach
    void setUp() {
        container = new AttributeModifierContainer();
    }

    @Test
    @DisplayName("无修改器 — 返回基础值")
    void noModifiers() {
        float result = container.computeFinalValue("attackPower", 10f);
        assertEquals(10f, result, 0.01f);
    }

    @Test
    @DisplayName("ADD_FLAT — 加法叠加")
    void addFlat() {
        container.addModifier(new AttributeModifier(
                UUID.randomUUID(), "test", "attackPower", ModifierOperation.ADD_FLAT, 5f
        ));
        container.addModifier(new AttributeModifier(
                UUID.randomUUID(), "test", "attackPower", ModifierOperation.ADD_FLAT, 3f
        ));

        float result = container.computeFinalValue("attackPower", 10f);
        // (10 + 5 + 3) * 1 * 1 = 18
        assertEquals(18f, result, 0.01f);
    }

    @Test
    @DisplayName("ADD_PERCENT — 百分比增加")
    void addPercent() {
        container.addModifier(new AttributeModifier(
                UUID.randomUUID(), "test", "attackPower", ModifierOperation.ADD_PERCENT, 0.1f
        ));
        container.addModifier(new AttributeModifier(
                UUID.randomUUID(), "test", "attackPower", ModifierOperation.ADD_PERCENT, 0.2f
        ));

        float result = container.computeFinalValue("attackPower", 10f);
        // 10 * (1 + 0.1 + 0.2) = 10 * 1.3 = 13
        assertEquals(13f, result, 0.01f);
    }

    @Test
    @DisplayName("MULTIPLY — 乘法叠加")
    void multiply() {
        container.addModifier(new AttributeModifier(
                UUID.randomUUID(), "test", "attackPower", ModifierOperation.MULTIPLY, 1.5f
        ));
        container.addModifier(new AttributeModifier(
                UUID.randomUUID(), "test", "attackPower", ModifierOperation.MULTIPLY, 2.0f
        ));

        float result = container.computeFinalValue("attackPower", 10f);
        // 10 * 1 * 1.5 * 2.0 = 30
        assertEquals(30f, result, 0.01f);
    }

    @Test
    @DisplayName("三层混合 — flat → percent → multiply")
    void mixedOperations() {
        container.addModifier(AttributeModifier.fromBuff("str", "attackPower", ModifierOperation.ADD_FLAT, 5f));
        container.addModifier(AttributeModifier.fromBuff("str", "attackPower", ModifierOperation.ADD_PERCENT, 0.1f));
        container.addModifier(AttributeModifier.fromBuff("str", "attackPower", ModifierOperation.MULTIPLY, 2.0f));

        float result = container.computeFinalValue("attackPower", 10f);
        // (10 + 5) * (1 + 0.1) * 2.0 = 15 * 1.1 * 2 = 33
        assertEquals(33f, result, 0.01f);
    }

    @Test
    @DisplayName("Phase 2 计划中的示例：(10+5)*(1+0.1) = 16.5")
    void planExample() {
        container.addModifier(AttributeModifier.fromBuff("mm:strength_aura", "attackPower", ModifierOperation.ADD_FLAT, 5f));
        container.addModifier(AttributeModifier.fromBuff("mm:strength_aura", "attackPower", ModifierOperation.ADD_PERCENT, 0.1f));

        float result = container.computeFinalValue("attackPower", 10f);
        assertEquals(16.5f, result, 0.01f);
    }

    @Test
    @DisplayName("removeBySource — 移除指定来源")
    void removeBySource() {
        container.addModifier(AttributeModifier.fromBuff("buffA", "attackPower", ModifierOperation.ADD_FLAT, 10f));
        container.addModifier(AttributeModifier.fromBuff("buffB", "attackPower", ModifierOperation.ADD_FLAT, 5f));

        container.removeBySource("buff:buffA");

        float result = container.computeFinalValue("attackPower", 10f);
        // 只剩 buffB: (10 + 5) = 15
        assertEquals(15f, result, 0.01f);
    }

    @Test
    @DisplayName("removeById — 移除指定 ID")
    void removeById() {
        UUID id = UUID.randomUUID();
        container.addModifier(new AttributeModifier(id, "test", "attackPower", ModifierOperation.ADD_FLAT, 100f));
        container.addModifier(AttributeModifier.fromBuff("other", "attackPower", ModifierOperation.ADD_FLAT, 5f));

        container.removeById(id);

        float result = container.computeFinalValue("attackPower", 10f);
        assertEquals(15f, result, 0.01f); // 只剩 5
    }

    @Test
    @DisplayName("clear — 清空所有修改器")
    void clearAll() {
        container.addModifier(AttributeModifier.fromBuff("a", "attackPower", ModifierOperation.ADD_FLAT, 100f));
        container.addModifier(AttributeModifier.fromBuff("b", "spellPower", ModifierOperation.ADD_FLAT, 50f));

        container.clear();

        assertEquals(10f, container.computeFinalValue("attackPower", 10f), 0.01f);
        assertEquals(20f, container.computeFinalValue("spellPower", 20f), 0.01f);
    }

    @Test
    @DisplayName("结果不能为负数")
    void resultNotNegative() {
        container.addModifier(new AttributeModifier(
                UUID.randomUUID(), "test", "attackPower", ModifierOperation.ADD_FLAT, -100f
        ));

        float result = container.computeFinalValue("attackPower", 10f);
        assertEquals(0f, result, 0.01f); // max(0, -90) = 0
    }

    @Test
    @DisplayName("不同属性互不干扰")
    void differentAttributes() {
        container.addModifier(AttributeModifier.fromBuff("a", "attackPower", ModifierOperation.ADD_FLAT, 10f));
        container.addModifier(AttributeModifier.fromBuff("a", "spellPower", ModifierOperation.ADD_FLAT, 20f));

        assertEquals(20f, container.computeFinalValue("attackPower", 10f), 0.01f);
        assertEquals(25f, container.computeFinalValue("spellPower", 5f), 0.01f);
    }
}
