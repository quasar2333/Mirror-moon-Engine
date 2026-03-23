package com.ultimate_kevin.mirror_moon_engine.skill.runtime;

import com.ultimate_kevin.mirror_moon_engine.skill.model.SkillCastMode;
import com.ultimate_kevin.mirror_moon_engine.skill.model.SkillTemplate;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * 施法状态机 — 管理读条和通道类技能的生命周期
 *
 * 状态转换：
 * - 瞬发：IDLE → COMPLETE（立即结算）
 * - 读条：IDLE → CASTING → COMPLETE / INTERRUPTED
 * - 通道：IDLE → CHANNELING → COMPLETE / INTERRUPTED
 */
public class CastStateMachine {

    private static final Logger LOGGER = LoggerFactory.getLogger("MirrorMoon");

    private CastState state = CastState.IDLE;
    private String skillId = "";
    private String skillName = "";

    // 读条参数
    private int castTimeTicks = 0;
    private int castElapsed = 0;

    // 通道参数
    private int channelDurationTicks = 0;
    private int channelTickInterval = 0;
    private int channelElapsed = 0;
    private int channelEffectCount = 0;

    // 通道每次 tick 的回调
    private Runnable onChannelTick;
    // 施法完成的回调
    private Runnable onComplete;

    /** 是否处于空闲状态 */
    public boolean isIdle() {
        return state == CastState.IDLE;
    }

    /** 是否处于活跃施法中 */
    public boolean isCasting() {
        return state == CastState.CASTING || state == CastState.CHANNELING;
    }

    public CastState getState() { return state; }
    public String getSkillId() { return skillId; }

    /**
     * 开始施法
     * @param template 技能模板
     * @param channelCallback 通道每次 tick 的回调
     * @param completeCallback 施法完成的回调
     * @return true 表示成功进入施法状态
     */
    public boolean beginCast(SkillTemplate template, Runnable channelCallback, Runnable completeCallback) {
        if (!isIdle() || template == null) return false;

        this.skillId = template.id();
        this.skillName = template.name();
        this.onChannelTick = channelCallback;
        this.onComplete = completeCallback;

        if (template.castMode() == SkillCastMode.CAST_BAR) {
            // 正读条
            this.castTimeTicks = template.castTimeTicks();
            this.castElapsed = 0;
            this.state = CastState.CASTING;
            LOGGER.debug("[MirrorMoon] 开始读条: skill={}, duration={}", skillId, castTimeTicks);
            return true;
        } else if (template.castMode() == SkillCastMode.CHANNEL) {
            // 通道
            this.channelDurationTicks = template.channelDurationTicks();
            this.channelTickInterval = Math.max(1, template.channelTickInterval());
            this.channelElapsed = 0;
            this.channelEffectCount = 0;
            this.state = CastState.CHANNELING;
            LOGGER.debug("[MirrorMoon] 开始通道: skill={}, duration={}, interval={}",
                    skillId, channelDurationTicks, channelTickInterval);
            return true;
        } else {
            // 瞬发 — 直接完成
            this.state = CastState.COMPLETE;
            if (completeCallback != null) completeCallback.run();
            reset();
            return true;
        }
    }

    /**
     * 每 tick 调用 — 推进状态机
     */
    public void tick() {
        switch (state) {
            case CASTING -> tickCasting();
            case CHANNELING -> tickChanneling();
            default -> {}
        }
    }

    private void tickCasting() {
        castElapsed++;
        if (castElapsed >= castTimeTicks) {
            state = CastState.COMPLETE;
            LOGGER.debug("[MirrorMoon] 读条完成: skill={}", skillId);
            if (onComplete != null) onComplete.run();
            reset();
        }
    }

    private void tickChanneling() {
        channelElapsed++;

        // 检查周期结算
        if (channelElapsed % channelTickInterval == 0) {
            channelEffectCount++;
            LOGGER.debug("[MirrorMoon] 通道 tick: skill={}, count={}", skillId, channelEffectCount);
            if (onChannelTick != null) onChannelTick.run();
        }

        // 通道完成
        if (channelElapsed >= channelDurationTicks) {
            state = CastState.COMPLETE;
            LOGGER.debug("[MirrorMoon] 通道完成: skill={}, totalTicks={}", skillId, channelEffectCount);
            reset();
        }
    }

    /**
     * 中断施法
     * @param reason 中断原因（如 "MOVE", "STUN", "SILENCE"）
     */
    public void interrupt(String reason) {
        if (!isCasting()) return;
        state = CastState.INTERRUPTED;
        LOGGER.debug("[MirrorMoon] 施法中断: skill={}, reason={}", skillId, reason);
        reset();
    }

    /** 获取当前读条/通道进度数据 */
    public CastBarData getCastBarData() {
        if (!isCasting()) return CastBarData.EMPTY;

        return new CastBarData(
                skillId, skillName, state,
                state == CastState.CASTING ? castElapsed : channelElapsed,
                state == CastState.CASTING ? castTimeTicks : channelDurationTicks,
                channelElapsed, channelDurationTicks
        );
    }

    /** 重置内部状态 */
    private void reset() {
        // 不重置 state（让外部读取最终状态后再 markIdle）
        castTimeTicks = 0;
        castElapsed = 0;
        channelDurationTicks = 0;
        channelTickInterval = 0;
        channelElapsed = 0;
        channelEffectCount = 0;
        onChannelTick = null;
        onComplete = null;
        // 延迟 1 tick 后回到 IDLE
        state = CastState.IDLE;
    }
}
