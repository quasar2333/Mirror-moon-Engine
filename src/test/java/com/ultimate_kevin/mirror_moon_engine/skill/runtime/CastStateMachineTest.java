package com.ultimate_kevin.mirror_moon_engine.skill.runtime;

import com.ultimate_kevin.mirror_moon_engine.skill.model.*;
import org.junit.jupiter.api.*;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

/**
 * CastStateMachine 单元测试 — 验证读条/通道/瞬发/中断
 */
class CastStateMachineTest {

    @Test
    @DisplayName("瞬发技能——立即完成")
    void instantCast() {
        CastStateMachine sm = new CastStateMachine();
        SkillTemplate instant = makeTemplate(SkillCastMode.INSTANT, 0, 0, 0);

        boolean[] completed = {false};
        sm.beginCast(instant, null, () -> completed[0] = true);

        assertTrue(completed[0]);
        assertTrue(sm.isIdle());
    }

    @Test
    @DisplayName("读条技能——到达时间后完成")
    void castBar() {
        CastStateMachine sm = new CastStateMachine();
        SkillTemplate castSkill = makeTemplate(SkillCastMode.CAST_BAR, 10, 0, 0);

        boolean[] completed = {false};
        sm.beginCast(castSkill, null, () -> completed[0] = true);

        assertFalse(completed[0]);
        assertTrue(sm.isCasting());
        assertEquals(CastState.CASTING, sm.getState());

        // Tick 9 次 — 未完成
        for (int i = 0; i < 9; i++) sm.tick();
        assertFalse(completed[0]);

        // 第 10 次 tick — 完成
        sm.tick();
        assertTrue(completed[0]);
        assertTrue(sm.isIdle());
    }

    @Test
    @DisplayName("通道技能——每间隔触发一次效果")
    void channel() {
        CastStateMachine sm = new CastStateMachine();
        SkillTemplate channelSkill = makeTemplate(SkillCastMode.CHANNEL, 0, 5, 20);

        int[] effectCount = {0};
        sm.beginCast(channelSkill, () -> effectCount[0]++, null);

        assertTrue(sm.isCasting());
        assertEquals(CastState.CHANNELING, sm.getState());

        // Tick 20 次
        for (int i = 0; i < 20; i++) sm.tick();

        // 20 / 5 = 4 次效果
        assertEquals(4, effectCount[0]);
        assertTrue(sm.isIdle());
    }

    @Test
    @DisplayName("中断读条")
    void interruptCasting() {
        CastStateMachine sm = new CastStateMachine();
        SkillTemplate castSkill = makeTemplate(SkillCastMode.CAST_BAR, 40, 0, 0);

        boolean[] completed = {false};
        sm.beginCast(castSkill, null, () -> completed[0] = true);

        // Tick 几次后中断
        for (int i = 0; i < 5; i++) sm.tick();
        sm.interrupt("STUN");

        assertFalse(completed[0]);
        assertTrue(sm.isIdle());
    }

    @Test
    @DisplayName("CastBarData 进度计算")
    void castBarProgress() {
        CastStateMachine sm = new CastStateMachine();
        SkillTemplate castSkill = makeTemplate(SkillCastMode.CAST_BAR, 20, 0, 0);

        sm.beginCast(castSkill, null, () -> {});

        for (int i = 0; i < 10; i++) sm.tick();
        CastBarData data = sm.getCastBarData();

        assertEquals(0.5f, data.progress(), 0.01f);
        assertTrue(data.isActive());
    }

    @Test
    @DisplayName("空闲状态下不能中断")
    void cannotInterruptIdle() {
        CastStateMachine sm = new CastStateMachine();
        sm.interrupt("TEST"); // 不应抛异常
        assertTrue(sm.isIdle());
    }

    // ——— 辅助方法 ———

    private SkillTemplate makeTemplate(SkillCastMode mode, int castTime, int channelInterval, int channelDuration) {
        return new SkillTemplate(
                "mm:test", "Test", mode,
                SkillTargetMode.SELF, SkillGcdPolicy.NORMAL_GCD,
                0, 0, 1, Map.of(), List.of(), List.of(),
                castTime, Math.max(1, channelInterval), channelDuration, 1
        );
    }
}
