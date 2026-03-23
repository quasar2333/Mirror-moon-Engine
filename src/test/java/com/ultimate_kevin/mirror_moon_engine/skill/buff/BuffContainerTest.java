package com.ultimate_kevin.mirror_moon_engine.skill.buff;

import org.junit.jupiter.api.*;

import java.util.List;
import java.util.Set;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

/**
 * BuffContainer 单元测试 — 验证堆叠规则、互斥组、驱散、过期
 */
class BuffContainerTest {

    private BuffContainer container;
    private final UUID SOURCE = UUID.randomUUID();

    // 测试用 Buff 定义
    private BuffDefinition burning;     // ADD_STACK, max 3
    private BuffDefinition strength;    // REFRESH_DURATION, max 1
    private BuffDefinition shield;      // REPLACE, max 1
    private BuffDefinition poison;      // EXTEND_DURATION
    private BuffDefinition immuneBuff;  // IGNORE
    private BuffDefinition systemBuff;  // SYSTEM 类型 — 不可驱散

    @BeforeEach
    void setUp() {
        container = new BuffContainer();

        burning = new BuffDefinition(
                "mm:burning", "燃烧", BuffCategory.DEBUFF,
                120, 3, BuffStackRule.ADD_STACK, 40,
                Set.of("magic", "debuff"), "", 0, List.of()
        );

        strength = new BuffDefinition(
                "mm:strength", "力量", BuffCategory.BUFF,
                200, 1, BuffStackRule.REFRESH_DURATION, 0,
                Set.of("magic", "buff"), "", 0, List.of()
        );

        shield = new BuffDefinition(
                "mm:shield", "护盾", BuffCategory.BUFF,
                160, 1, BuffStackRule.REPLACE, 0,
                Set.of("magic"), "", 0, List.of()
        );

        poison = new BuffDefinition(
                "mm:poison", "毒素", BuffCategory.DEBUFF,
                100, 1, BuffStackRule.EXTEND_DURATION, 20,
                Set.of("debuff"), "", 0, List.of()
        );

        immuneBuff = new BuffDefinition(
                "mm:immune", "免疫", BuffCategory.BUFF,
                60, 1, BuffStackRule.IGNORE, 0,
                Set.of(), "", 0, List.of()
        );

        systemBuff = new BuffDefinition(
                "mm:system_mark", "系统标记", BuffCategory.SYSTEM,
                1000, 1, BuffStackRule.REFRESH_DURATION, 0,
                Set.of("system"), "", 0, List.of()
        );
    }

    // ========================
    // 添加 Buff
    // ========================

    @Test
    @DisplayName("添加新 Buff — 成功")
    void addNewBuff() {
        boolean result = container.addBuff(burning, SOURCE);
        assertTrue(result);
        assertTrue(container.hasBuff("mm:burning"));
        assertEquals(1, container.getBuffCount());
    }

    @Test
    @DisplayName("添加 null 定义 — 失败")
    void addNullDef() {
        assertFalse(container.addBuff(null, SOURCE));
        assertEquals(0, container.getBuffCount());
    }

    // ========================
    // 堆叠规则
    // ========================

    @Test
    @DisplayName("ADD_STACK — 层数递增，不超过上限")
    void stackRule_AddStack() {
        container.addBuff(burning, SOURCE); // 1层
        container.addBuff(burning, SOURCE); // 2层
        container.addBuff(burning, SOURCE); // 3层 (max)
        container.addBuff(burning, SOURCE); // 仍为3层

        BuffInstance instance = container.getBuff("mm:burning");
        assertNotNull(instance);
        assertEquals(3, instance.getCurrentStacks());
    }

    @Test
    @DisplayName("REFRESH_DURATION — 刷新持续时间")
    void stackRule_RefreshDuration() {
        container.addBuff(strength, SOURCE);
        BuffInstance instance = container.getBuff("mm:strength");

        // 模拟消耗 50 tick
        for (int i = 0; i < 50; i++) instance.tick();
        assertEquals(150, instance.getRemainingTicks());

        // 重新施加
        container.addBuff(strength, SOURCE);
        instance = container.getBuff("mm:strength");
        assertEquals(200, instance.getRemainingTicks()); // 刷新回 200
    }

    @Test
    @DisplayName("REPLACE — 全新替换")
    void stackRule_Replace() {
        container.addBuff(shield, SOURCE);
        BuffInstance first = container.getBuff("mm:shield");
        for (int i = 0; i < 80; i++) first.tick();
        assertEquals(80, first.getRemainingTicks());

        UUID newSource = UUID.randomUUID();
        container.addBuff(shield, newSource);
        BuffInstance replaced = container.getBuff("mm:shield");
        assertEquals(160, replaced.getRemainingTicks()); // 全新实例
        assertEquals(newSource, replaced.getSourceId());
    }

    @Test
    @DisplayName("EXTEND_DURATION — 延长持续时间")
    void stackRule_ExtendDuration() {
        container.addBuff(poison, SOURCE);
        BuffInstance instance = container.getBuff("mm:poison");
        assertEquals(100, instance.getRemainingTicks());

        container.addBuff(poison, SOURCE);
        instance = container.getBuff("mm:poison");
        assertEquals(200, instance.getRemainingTicks()); // 100 + 100
    }

    @Test
    @DisplayName("IGNORE — 忽略重复施加")
    void stackRule_Ignore() {
        assertTrue(container.addBuff(immuneBuff, SOURCE));
        assertFalse(container.addBuff(immuneBuff, SOURCE)); // 应返回 false
        assertEquals(1, container.getBuffCount());
    }

    // ========================
    // 驱散
    // ========================

    @Test
    @DisplayName("按标签驱散 — 匹配 debuff 标签")
    void dispelByTag() {
        container.addBuff(burning, SOURCE);
        container.addBuff(poison, SOURCE);
        container.addBuff(strength, SOURCE);

        int removed = container.dispelByTags(Set.of("debuff"), 10);
        assertEquals(2, removed); // burning + poison
        assertFalse(container.hasBuff("mm:burning"));
        assertFalse(container.hasBuff("mm:poison"));
        assertTrue(container.hasBuff("mm:strength")); // 不受影响
    }

    @Test
    @DisplayName("系统级 Buff 不可驱散")
    void systemBuffNotDispelled() {
        container.addBuff(systemBuff, SOURCE);
        container.addBuff(burning, SOURCE);

        int removed = container.dispelByTags(Set.of("system", "debuff"), 10);
        assertEquals(1, removed); // 只移除 burning
        assertTrue(container.hasBuff("mm:system_mark")); // 系统级保留
    }

    @Test
    @DisplayName("驱散数量限制")
    void dispelLimit() {
        container.addBuff(burning, SOURCE);
        container.addBuff(poison, SOURCE);

        int removed = container.dispelByTags(Set.of("debuff"), 1);
        assertEquals(1, removed); // 只移除1个
        assertEquals(1, container.getBuffCount());
    }

    // ========================
    // 过期移除
    // ========================

    @Test
    @DisplayName("过期 Buff 自动移除")
    void removeExpired() {
        BuffDefinition shortBuff = new BuffDefinition(
                "mm:short", "短暂", BuffCategory.BUFF,
                5, 1, BuffStackRule.REFRESH_DURATION, 0,
                Set.of(), "", 0, List.of()
        );
        container.addBuff(shortBuff, SOURCE);
        assertTrue(container.hasBuff("mm:short"));

        // tick 5次
        BuffInstance instance = container.getBuff("mm:short");
        for (int i = 0; i < 5; i++) instance.tick();
        assertTrue(instance.isExpired());

        container.removeExpired();
        assertFalse(container.hasBuff("mm:short"));
    }

    // ========================
    // 精确移除
    // ========================

    @Test
    @DisplayName("按 ID 精确移除")
    void removeById() {
        container.addBuff(burning, SOURCE);
        container.addBuff(strength, SOURCE);

        BuffInstance removed = container.removeBuff("mm:burning");
        assertNotNull(removed);
        assertFalse(container.hasBuff("mm:burning"));
        assertTrue(container.hasBuff("mm:strength"));
    }

    // ========================
    // Dirty 标记
    // ========================

    @Test
    @DisplayName("添加 Buff 后 dirty 标记为 true")
    void dirtyFlagOnAdd() {
        container.clearDirty();
        assertFalse(container.isDirty());

        container.addBuff(burning, SOURCE);
        assertTrue(container.isDirty());

        container.clearDirty();
        assertFalse(container.isDirty());
    }

    // ========================
    // 清空
    // ========================

    @Test
    @DisplayName("clear 清空所有 Buff")
    void clearAll() {
        container.addBuff(burning, SOURCE);
        container.addBuff(strength, SOURCE);
        container.addBuff(shield, SOURCE);

        container.clear();
        assertEquals(0, container.getBuffCount());
        assertTrue(container.isDirty());
    }
}
