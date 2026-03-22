package com.ultimate_kevin.mirror_moon_engine.skill.player;

import com.ultimate_kevin.mirror_moon_engine.skill.model.PlayerCharacterState;

public final class SkillDemoDataBootstrap {

    public static final String DEMO_CHARACTER_ID = "demo_character";
    public static final String DEMO_ROLE_ID = "mm:demo_role";
    public static final String DEMO_SKILL_ID = "mm:fire_slash";
    public static final int DEMO_SLOT_INDEX = 0;

    private SkillDemoDataBootstrap() {
    }

    public static void seedIfMissing(SkillPlayerData data) {
        if (data == null || data.hasActiveCharacter()) {
            return;
        }

        data.setCharacterState(
                DEMO_CHARACTER_ID,
                PlayerCharacterState.empty(DEMO_ROLE_ID).withEquippedSkill(DEMO_SLOT_INDEX, DEMO_SKILL_ID)
        );
        data.selectCharacter(DEMO_CHARACTER_ID);
        data.unlockSkill(DEMO_SKILL_ID);
        data.setEquippedSkill(DEMO_SLOT_INDEX, DEMO_SKILL_ID);
    }
}
