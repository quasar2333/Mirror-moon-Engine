package com.ultimate_kevin.mirror_moon_engine.skill.runtime;

import com.ultimate_kevin.mirror_moon_engine.skill.effect.DamageEffect;
import com.ultimate_kevin.mirror_moon_engine.skill.effect.SkillEffectType;
import com.ultimate_kevin.mirror_moon_engine.skill.model.SkillCastMode;
import com.ultimate_kevin.mirror_moon_engine.skill.model.SkillGcdPolicy;
import com.ultimate_kevin.mirror_moon_engine.skill.model.SkillTargetMode;
import com.ultimate_kevin.mirror_moon_engine.skill.model.SkillTemplate;
import com.ultimate_kevin.mirror_moon_engine.skill.player.SkillDemoDataBootstrap;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 技能模板注册表 — 存储所有可用的技能模板
 */
public final class SkillTemplateRegistry {

    private static final Map<String, SkillTemplate> TEMPLATES = new LinkedHashMap<>();

    static {
        SkillEffectType.bootstrap();
        registerDefaults();
    }

    private SkillTemplateRegistry() {
    }

    public static SkillTemplate get(String skillId) {
        return TEMPLATES.get(skillId);
    }

    public static Map<String, SkillTemplate> all() {
        return Map.copyOf(TEMPLATES);
    }

    private static void registerDefaults() {
        // 「斩焰」— 近战物理技能，消耗 15 蓝量，造成 5 点物理伤害
        register(new SkillTemplate(
                SkillDemoDataBootstrap.DEMO_SKILL_ID,
                "斩焰",
                SkillCastMode.INSTANT,
                SkillTargetMode.TARGETED,
                SkillGcdPolicy.NORMAL_GCD,
                40,    // cooldownTicks
                5.0,   // range
                1,     // charges
                Map.of("mana", 15),
                List.of(new DamageEffect(
                        DamageEffect.DamageCategory.PHYSICAL,
                        5.0f,  // baseValue
                        0.0f,  // attackCoeff（Phase 2 接入）
                        0.0f   // spellCoeff（Phase 2 接入）
                ))
        ));
    }

    private static void register(SkillTemplate template) {
        if (template == null || template.id() == null || template.id().isBlank()) {
            return;
        }
        TEMPLATES.put(template.id(), template);
    }
}
