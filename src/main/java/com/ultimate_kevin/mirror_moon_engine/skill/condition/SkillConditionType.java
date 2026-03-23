package com.ultimate_kevin.mirror_moon_engine.skill.condition;

import com.mojang.serialization.Codec;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * 条件类型注册表 — 用于多态 Codec 分发
 */
public record SkillConditionType<T extends SkillCondition>(String id, Codec<T> codec) {

    private static final Map<String, SkillConditionType<?>> REGISTRY = new LinkedHashMap<>();

    @SuppressWarnings("unchecked")
    public static final Codec<SkillCondition> DISPATCH_CODEC = Codec.STRING.fieldOf("type").codec()
            .dispatch("type",
                    condition -> condition.type().id(),
                    id -> {
                        SkillConditionType<?> type = REGISTRY.get(id);
                        if (type == null) {
                            throw new IllegalArgumentException("Unknown condition type: " + id);
                        }
                        return (Codec<? extends SkillCondition>) type.codec();
                    }
            );

    public static <T extends SkillCondition> SkillConditionType<T> register(String id, Codec<T> codec) {
        SkillConditionType<T> type = new SkillConditionType<>(id, codec);
        REGISTRY.put(id, type);
        return type;
    }

    /** 触发内置条件类型的类加载 */
    public static void bootstrap() {
        RequiresBuffCondition.init();
        ForbidsBuffCondition.init();
        HasResourceCondition.init();
    }
}
