package com.ultimate_kevin.mirror_moon_engine.skill.condition;

import com.mojang.serialization.Codec;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * 技能条件接口 — 可组合的释放条件判定
 */
public interface SkillCondition {

    /** 判定条件是否满足 */
    ConditionResult test(SkillConditionContext ctx);

    /** 返回此条件的类型标识 */
    SkillConditionType<?> type();

    /** 多态序列化 Codec */
    Codec<SkillCondition> CODEC = SkillConditionType.DISPATCH_CODEC;
}
