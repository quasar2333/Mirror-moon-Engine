package com.ultimate_kevin.mirror_moon_engine.skill.attribute;

/**
 * 加速阈值段 — 定义一个加速档位
 *
 * @param threshold    进入此段所需最低加速值
 * @param gcdReduction 此段减少的 GCD tick 数（累计）
 */
public record HasteThreshold(
        int threshold,
        int gcdReduction
) {}
