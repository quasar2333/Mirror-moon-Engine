package com.ultimate_kevin.mirror_moon_engine.skill.attribute;

import java.util.List;

/**
 * 加速引擎 — 根据加速值查找阈值段，计算实际 GCD 和 DOT/HOT interval
 * 规格书 4.34：加速值通过阈值分段减少固定量 GCD tick
 *
 * 默认阈值段：
 * - 0~249:   减0 tick
 * - 250~499: 减1 tick
 * - 500~874: 减2 tick
 * - 875~1399: 减3 tick
 * - 1400+:   减4 tick
 */
public final class HasteEngine {

    /** 最小 GCD 下限（防止加速值过高导致 GCD 消失） */
    public static final int MIN_GCD_TICKS = 20;

    /** 默认阈值段 */
    private static final List<HasteThreshold> DEFAULT_THRESHOLDS = List.of(
            new HasteThreshold(0, 0),
            new HasteThreshold(250, 1),
            new HasteThreshold(500, 2),
            new HasteThreshold(875, 3),
            new HasteThreshold(1400, 4)
    );

    private final List<HasteThreshold> thresholds;

    public HasteEngine() {
        this(DEFAULT_THRESHOLDS);
    }

    public HasteEngine(List<HasteThreshold> thresholds) {
        this.thresholds = List.copyOf(thresholds);
    }

    /**
     * 查找当前加速值所在的阈值段
     * @param hasteValue 当前加速值
     * @return 当前段的 GCD 减少量
     */
    public int getGcdReduction(int hasteValue) {
        int reduction = 0;
        for (HasteThreshold t : thresholds) {
            if (hasteValue >= t.threshold()) {
                reduction = t.gcdReduction();
            } else {
                break;
            }
        }
        return reduction;
    }

    /**
     * 计算加速后的实际 GCD
     * @param baseGcd   基础 GCD tick 数
     * @param hasteValue 当前加速值
     * @return 实际 GCD（最低为 MIN_GCD_TICKS）
     */
    public int computeActualGcd(int baseGcd, int hasteValue) {
        int reduction = getGcdReduction(hasteValue);
        return Math.max(MIN_GCD_TICKS, baseGcd - reduction);
    }

    /**
     * 计算加速后的 DOT/HOT interval
     * 仅当效果标记 affectedByHaste=true 时使用
     * @param baseInterval 基础 tick 间隔
     * @param hasteValue   当前加速值
     * @return 实际间隔（最低为 10 tick）
     */
    public int computeActualDotInterval(int baseInterval, int hasteValue) {
        int reduction = getGcdReduction(hasteValue);
        return Math.max(10, baseInterval - reduction);
    }

    public List<HasteThreshold> getThresholds() {
        return thresholds;
    }
}
