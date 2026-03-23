package com.ultimate_kevin.mirror_moon_engine.skill.model;

/**
 * 成长曲线 — 定义属性值如何随等级变化
 * 支持 LINEAR（线性）、PIECEWISE_LINEAR（分段线性）、POLYNOMIAL（多项式）
 */
public sealed interface GrowthCurve {

    /** 根据等级计算属性值 */
    float evaluate(int level);

    // ——— 具体实现 ———

    /**
     * 线性成长：value = base + perLevel * level
     */
    record Linear(float base, float perLevel) implements GrowthCurve {
        @Override
        public float evaluate(int level) {
            return base + perLevel * level;
        }
    }

    /**
     * 分段线性：根据等级范围使用不同的斜率
     * segments: [(maxLevel, perLevel), ...]
     * 例：[(10, 5.0f), (20, 3.0f), (Integer.MAX_VALUE, 1.0f)]
     * 表示1-10级每级+5，11-20级每级+3，21+级每级+1
     */
    record PiecewiseLinear(float base, Segment[] segments) implements GrowthCurve {
        public record Segment(int maxLevel, float perLevel) {}

        @Override
        public float evaluate(int level) {
            float value = base;
            int remaining = level;
            int prevMax = 0;

            for (Segment seg : segments) {
                int levelsInSegment = Math.min(remaining, seg.maxLevel - prevMax);
                if (levelsInSegment <= 0) break;
                value += levelsInSegment * seg.perLevel;
                remaining -= levelsInSegment;
                prevMax = seg.maxLevel;
                if (remaining <= 0) break;
            }
            return value;
        }
    }

    /**
     * 多项式成长：value = a * level^2 + b * level + c
     */
    record Polynomial(float a, float b, float c) implements GrowthCurve {
        @Override
        public float evaluate(int level) {
            return a * level * level + b * level + c;
        }
    }
}
