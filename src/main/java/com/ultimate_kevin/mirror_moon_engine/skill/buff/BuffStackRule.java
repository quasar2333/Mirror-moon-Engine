package com.ultimate_kevin.mirror_moon_engine.skill.buff;

import com.mojang.serialization.Codec;

/**
 * Buff 堆叠规则 — 当同一 Buff 重复施加时的处理策略
 */
public enum BuffStackRule {
    /** 刷新持续时间，不增加层数 */
    REFRESH_DURATION("REFRESH_DURATION"),
    /** 增加层数（不超过 maxStacks），同时刷新持续时间 */
    ADD_STACK("ADD_STACK"),
    /** 完全替换已有实例 */
    REPLACE("REPLACE"),
    /** 已存在时忽略新施加 */
    IGNORE("IGNORE"),
    /** 延长持续时间，不增加层数 */
    EXTEND_DURATION("EXTEND_DURATION");

    private final String serializedName;

    BuffStackRule(String serializedName) {
        this.serializedName = serializedName;
    }

    public String serializedName() {
        return serializedName;
    }

    public static final Codec<BuffStackRule> CODEC = Codec.STRING.comapFlatMap(
            name -> {
                for (BuffStackRule v : values()) {
                    if (v.serializedName.equals(name)) {
                        return com.mojang.serialization.DataResult.success(v);
                    }
                }
                return com.mojang.serialization.DataResult.error(() -> "Unknown buff stack rule: " + name);
            },
            BuffStackRule::serializedName
    );
}
