package com.ultimate_kevin.mirror_moon_engine.skill.buff;

import org.junit.jupiter.api.*;

import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

/**
 * BuffDefinition 单元测试 — 验证数据校验和辅助方法
 */
class BuffDefinitionTest {

    @Test
    @DisplayName("compact 构造器——最小值钳制")
    void compactConstructor() {
        BuffDefinition def = new BuffDefinition(
                "test:def", "测试", BuffCategory.BUFF,
                -10, -5, BuffStackRule.REFRESH_DURATION, -1,
                Set.of("a"), null, -1, List.of()
        );

        assertEquals(1, def.durationTicks());   // max(1, -10)
        assertEquals(1, def.maxStacks());        // max(1, -5)
        assertEquals(0, def.tickInterval());     // max(0, -1)
        assertEquals(0, def.priority());         // max(0, -1)
        assertEquals("", def.exclusionGroup());  // null → ""
    }

    @Test
    @DisplayName("hasTick 判定")
    void hasTickCheck() {
        BuffDefinition withTick = new BuffDefinition(
                "t:a", "", BuffCategory.BUFF, 100, 1,
                BuffStackRule.REFRESH_DURATION, 20, Set.of(), "", 0, List.of()
        );
        BuffDefinition noTick = new BuffDefinition(
                "t:b", "", BuffCategory.BUFF, 100, 1,
                BuffStackRule.REFRESH_DURATION, 0, Set.of(), "", 0, List.of()
        );

        assertTrue(withTick.hasTick());
        assertFalse(noTick.hasTick());
    }

    @Test
    @DisplayName("HUD 可见性")
    void hudVisibility() {
        BuffDefinition buff = new BuffDefinition(
                "t:a", "", BuffCategory.BUFF, 100, 1,
                BuffStackRule.REFRESH_DURATION, 0, Set.of(), "", 0, List.of()
        );
        BuffDefinition debuff = new BuffDefinition(
                "t:b", "", BuffCategory.DEBUFF, 100, 1,
                BuffStackRule.REFRESH_DURATION, 0, Set.of(), "", 0, List.of()
        );
        BuffDefinition hidden = new BuffDefinition(
                "t:c", "", BuffCategory.HIDDEN, 100, 1,
                BuffStackRule.REFRESH_DURATION, 0, Set.of(), "", 0, List.of()
        );
        BuffDefinition system = new BuffDefinition(
                "t:d", "", BuffCategory.SYSTEM, 100, 1,
                BuffStackRule.REFRESH_DURATION, 0, Set.of(), "", 0, List.of()
        );

        assertTrue(buff.isVisibleOnHud());
        assertTrue(debuff.isVisibleOnHud());
        assertFalse(hidden.isVisibleOnHud());
        assertFalse(system.isVisibleOnHud());
    }

    @Test
    @DisplayName("互斥组判定")
    void exclusionGroup() {
        BuffDefinition withGroup = new BuffDefinition(
                "t:a", "", BuffCategory.BUFF, 100, 1,
                BuffStackRule.REFRESH_DURATION, 0, Set.of(), "fire_group", 0, List.of()
        );
        BuffDefinition noGroup = new BuffDefinition(
                "t:b", "", BuffCategory.BUFF, 100, 1,
                BuffStackRule.REFRESH_DURATION, 0, Set.of(), "", 0, List.of()
        );

        assertTrue(withGroup.hasExclusionGroup());
        assertFalse(noGroup.hasExclusionGroup());
    }

    @Test
    @DisplayName("dispelTags 不可变")
    void immutableTags() {
        BuffDefinition def = new BuffDefinition(
                "t:a", "", BuffCategory.BUFF, 100, 1,
                BuffStackRule.REFRESH_DURATION, 0, Set.of("a", "b"), "", 0, List.of()
        );

        assertThrows(UnsupportedOperationException.class, () ->
                def.dispelTags().add("c"));
    }
}
