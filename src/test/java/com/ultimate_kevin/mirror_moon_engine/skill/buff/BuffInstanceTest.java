package com.ultimate_kevin.mirror_moon_engine.skill.buff;

import org.junit.jupiter.api.*;

import java.util.List;
import java.util.Set;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

/**
 * BuffInstance 单元测试 — 验证 tick 计数、周期结算、层数操作
 */
class BuffInstanceTest {

    @Test
    @DisplayName("初始状态正确")
    void initialState() {
        BuffDefinition def = new BuffDefinition(
                "test:buff", "测试", BuffCategory.BUFF,
                100, 3, BuffStackRule.ADD_STACK, 20,
                Set.of(), "", 0, List.of()
        );
        BuffInstance instance = new BuffInstance(def, UUID.randomUUID());

        assertEquals("test:buff", instance.getBuffId());
        assertEquals(100, instance.getRemainingTicks());
        assertEquals(1, instance.getCurrentStacks());
        assertFalse(instance.isExpired());
        assertEquals(5.0f, instance.getRemainingSeconds(), 0.01f);
    }

    @Test
    @DisplayName("tick 递减剩余时间")
    void tickDecrementsRemaining() {
        BuffDefinition def = new BuffDefinition(
                "test:buff", "测试", BuffCategory.BUFF,
                10, 1, BuffStackRule.REFRESH_DURATION, 0,
                Set.of(), "", 0, List.of()
        );
        BuffInstance instance = new BuffInstance(def, UUID.randomUUID());

        for (int i = 0; i < 10; i++) {
            assertFalse(instance.isExpired());
            instance.tick();
        }
        assertTrue(instance.isExpired());
        assertEquals(0, instance.getRemainingTicks());
    }

    @Test
    @DisplayName("周期结算间隔正确触发")
    void periodicTickInterval() {
        BuffDefinition def = new BuffDefinition(
                "test:dot", "DOT", BuffCategory.DEBUFF,
                100, 1, BuffStackRule.REFRESH_DURATION, 5, // 每5tick结算
                Set.of(), "", 0, List.of()
        );
        BuffInstance instance = new BuffInstance(def, UUID.randomUUID());

        int tickCount = 0;
        for (int i = 0; i < 20; i++) {
            boolean shouldTick = instance.tick();
            if (shouldTick) tickCount++;
        }
        assertEquals(4, tickCount); // 20 / 5 = 4 次结算
    }

    @Test
    @DisplayName("无周期结算时不触发")
    void noPeriodicTick() {
        BuffDefinition def = new BuffDefinition(
                "test:buff", "普通", BuffCategory.BUFF,
                100, 1, BuffStackRule.REFRESH_DURATION, 0, // tickInterval=0
                Set.of(), "", 0, List.of()
        );
        BuffInstance instance = new BuffInstance(def, UUID.randomUUID());

        for (int i = 0; i < 50; i++) {
            assertFalse(instance.tick());
        }
    }

    @Test
    @DisplayName("addStack 不超过最大层数")
    void addStackCapped() {
        BuffDefinition def = new BuffDefinition(
                "test:stack", "叠层", BuffCategory.BUFF,
                100, 3, BuffStackRule.ADD_STACK, 0,
                Set.of(), "", 0, List.of()
        );
        BuffInstance instance = new BuffInstance(def, UUID.randomUUID());

        assertTrue(instance.addStack());  // 2
        assertTrue(instance.addStack());  // 3
        assertFalse(instance.addStack()); // capped at 3
        assertEquals(3, instance.getCurrentStacks());
    }

    @Test
    @DisplayName("removeStack 减少层数")
    void removeStack() {
        BuffDefinition def = new BuffDefinition(
                "test:stack", "叠层", BuffCategory.BUFF,
                100, 5, BuffStackRule.ADD_STACK, 0,
                Set.of(), "", 0, List.of()
        );
        BuffInstance instance = new BuffInstance(def, UUID.randomUUID());
        instance.setStacks(4);
        assertEquals(4, instance.getCurrentStacks());

        int remaining = instance.removeStack(2);
        assertEquals(2, remaining);
        assertEquals(2, instance.getCurrentStacks());
    }

    @Test
    @DisplayName("refreshDuration 重置到定义值")
    void refreshDuration() {
        BuffDefinition def = new BuffDefinition(
                "test:refresh", "刷新", BuffCategory.BUFF,
                200, 1, BuffStackRule.REFRESH_DURATION, 0,
                Set.of(), "", 0, List.of()
        );
        BuffInstance instance = new BuffInstance(def, UUID.randomUUID());

        for (int i = 0; i < 100; i++) instance.tick();
        assertEquals(100, instance.getRemainingTicks());

        instance.refreshDuration();
        assertEquals(200, instance.getRemainingTicks());
    }

    @Test
    @DisplayName("extendDuration 延长时间")
    void extendDuration() {
        BuffDefinition def = new BuffDefinition(
                "test:extend", "延长", BuffCategory.BUFF,
                100, 1, BuffStackRule.EXTEND_DURATION, 0,
                Set.of(), "", 0, List.of()
        );
        BuffInstance instance = new BuffInstance(def, UUID.randomUUID());
        instance.extendDuration(50);
        assertEquals(150, instance.getRemainingTicks());
    }
}

