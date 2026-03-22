package com.ultimate_kevin.mirror_moon_engine.skill.runtime;

import com.ultimate_kevin.mirror_moon_engine.skill.model.SkillCastMode;
import com.ultimate_kevin.mirror_moon_engine.skill.model.SkillGcdPolicy;
import com.ultimate_kevin.mirror_moon_engine.skill.model.SkillTargetMode;
import com.ultimate_kevin.mirror_moon_engine.skill.model.SkillTemplate;
import com.ultimate_kevin.mirror_moon_engine.skill.player.SkillDemoDataBootstrap;

import java.util.LinkedHashMap;
import java.util.Map;

public final class SkillTemplateRegistry {

    private static final Map<String, SkillTemplate> TEMPLATES = new LinkedHashMap<>();

    static {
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
        register(new SkillTemplate(
                SkillDemoDataBootstrap.DEMO_SKILL_ID,
                "Demo Fire Slash",
                SkillCastMode.INSTANT,
                SkillTargetMode.TARGETED,
                SkillGcdPolicy.NORMAL_GCD,
                40
        ));
    }

    private static void register(SkillTemplate template) {
        if (template == null || template.id() == null || template.id().isBlank()) {
            return;
        }
        TEMPLATES.put(template.id(), template);
    }
}
