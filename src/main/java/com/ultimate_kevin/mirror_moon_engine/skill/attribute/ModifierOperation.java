package com.ultimate_kevin.mirror_moon_engine.skill.attribute;

/**
 * 属性修改器操作类型
 */
public enum ModifierOperation {
    /** 加法叠加（基础值 + value） */
    ADD_FLAT,
    /** 百分比增加（基础值 * (1 + value)） */
    ADD_PERCENT,
    /** 乘法叠加（最终值 *= value） */
    MULTIPLY
}
