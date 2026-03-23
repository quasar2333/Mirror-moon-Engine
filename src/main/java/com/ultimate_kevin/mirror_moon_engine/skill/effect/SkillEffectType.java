package com.ultimate_kevin.mirror_moon_engine.skill.effect;

import com.mojang.serialization.Codec;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * 效果类型注册表 — 用于多态 Codec 分发
 * 每种效果（damage, heal, ...）在此注册唯一的 type 字符串和对应的 Codec
 */
public record SkillEffectType<T extends SkillEffect>(String id, Codec<T> codec) {

    private static final Map<String, SkillEffectType<?>> REGISTRY = new LinkedHashMap<>();

    /** 多态分发 Codec：根据 JSON 中 "type" 字段选择对应的子 Codec */
    @SuppressWarnings("unchecked")
    public static final Codec<SkillEffect> DISPATCH_CODEC = Codec.STRING.fieldOf("type").codec()
            .dispatch("type",
                    effect -> effect.type().id(),
                    id -> {
                        SkillEffectType<?> type = REGISTRY.get(id);
                        if (type == null) {
                            throw new IllegalArgumentException("Unknown effect type: " + id);
                        }
                        return (Codec<? extends SkillEffect>) type.codec();
                    }
            );

    /** 注册一个效果类型 */
    public static <T extends SkillEffect> SkillEffectType<T> register(String id, Codec<T> codec) {
        SkillEffectType<T> type = new SkillEffectType<>(id, codec);
        REGISTRY.put(id, type);
        return type;
    }

    /** 触发内置效果类型的类加载 */
    public static void bootstrap() {
        DamageEffect.init();
        HealEffect.init();
        ShieldEffect.init();
        ApplyBuffEffect.init();
        RemoveBuffEffect.init();
        GrantResourceEffect.init();
        ConsumeResourceEffect.init();
    }
}
