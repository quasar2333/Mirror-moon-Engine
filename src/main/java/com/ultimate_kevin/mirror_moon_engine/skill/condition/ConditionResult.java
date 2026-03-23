package com.ultimate_kevin.mirror_moon_engine.skill.condition;

/**
 * 条件判定结果
 */
public record ConditionResult(
        boolean passed,
        String failureCode,
        String failureMessage
) {
    public static final ConditionResult OK = new ConditionResult(true, "", "");

    public static ConditionResult fail(String code, String message) {
        return new ConditionResult(false, code, message);
    }
}
