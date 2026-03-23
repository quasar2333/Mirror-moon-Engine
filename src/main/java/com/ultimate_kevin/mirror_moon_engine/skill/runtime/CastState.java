package com.ultimate_kevin.mirror_moon_engine.skill.runtime;

/**
 * 施法状态枚举
 */
public enum CastState {
    /** 空闲 — 可接受新施法请求 */
    IDLE,
    /** 正读条中 — 完成后结算效果 */
    CASTING,
    /** 通道中 — 每隔 tickInterval 结算一次效果 */
    CHANNELING,
    /** 完成 — 效果已结算 */
    COMPLETE,
    /** 被中断 — 施法被打断 */
    INTERRUPTED
}
