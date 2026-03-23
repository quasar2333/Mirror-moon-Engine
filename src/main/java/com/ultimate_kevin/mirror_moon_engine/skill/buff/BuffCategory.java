package com.ultimate_kevin.mirror_moon_engine.skill.buff;

/**
 * Buff 分类 — 决定显示方式和驱散规则
 */
public enum BuffCategory {
    /** 正面增益 — HUD 绿框 */
    BUFF,
    /** 负面减益 — HUD 红框 */
    DEBUFF,
    /** 隐藏 — 不在 HUD 显示，用于内部标记 */
    HIDDEN,
    /** 系统级 — 不在 HUD 显示，不可驱散 */
    SYSTEM
}
