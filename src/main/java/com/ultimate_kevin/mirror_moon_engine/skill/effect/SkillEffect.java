package com.ultimate_kevin.mirror_moon_engine.skill.effect;

import com.mojang.serialization.Codec;

/**
 * 技能效果模块接口
 * 每个效果模块描述一种施法后产生的游戏效果（如伤害、治疗等）
 */
public interface SkillEffect {

    /** 多态序列化 Codec，通过 "type" 字段区分子类型 */
    Codec<SkillEffect> CODEC = SkillEffectType.DISPATCH_CODEC;

    /** 返回此效果的类型标识 */
    SkillEffectType<?> type();

    /**
     * 执行此效果
     * @param context 效果执行上下文（包含施法者、目标等信息）
     */
    void execute(SkillEffectContext context);
}
