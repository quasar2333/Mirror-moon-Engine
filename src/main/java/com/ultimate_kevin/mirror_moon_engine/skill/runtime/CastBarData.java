package com.ultimate_kevin.mirror_moon_engine.skill.runtime;

/**
 * 读条/通道进度数据 — 用于客户端 HUD 显示
 */
public record CastBarData(
        String skillId,
        String skillName,
        CastState state,
        int elapsedTicks,
        int totalTicks,
        int channelTicksElapsed,
        int channelTotalTicks
) {
    public static final CastBarData EMPTY = new CastBarData("", "", CastState.IDLE, 0, 0, 0, 0);

    /** 读条进度百分比 [0, 1] */
    public float progress() {
        if (totalTicks <= 0) return 0f;
        return Math.min(1f, (float) elapsedTicks / totalTicks);
    }

    /** 是否处于活跃施法中 */
    public boolean isActive() {
        return state == CastState.CASTING || state == CastState.CHANNELING;
    }

    /** 是否为通道类 */
    public boolean isChanneling() {
        return state == CastState.CHANNELING;
    }
}
