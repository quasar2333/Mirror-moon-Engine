package com.ultimate_kevin.mirror_moon_engine.skill.player;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SkillDemoDataBootstrapTest {

    @Test
    void seedsMinimalCharacterRoleSkillAndSlotWhenDataIsEmpty() {
        SkillPlayerData data = new SkillPlayerData();

        SkillDemoDataBootstrap.seedIfMissing(data);

        assertEquals(SkillDemoDataBootstrap.DEMO_CHARACTER_ID, data.getActiveCharacterId());
        assertEquals(SkillDemoDataBootstrap.DEMO_ROLE_ID, data.getActiveCharacterState().selectedRoleId());
        assertTrue(data.isSkillUnlocked(SkillDemoDataBootstrap.DEMO_SKILL_ID));
        assertEquals(SkillDemoDataBootstrap.DEMO_SKILL_ID, data.getActiveCharacterState().equippedSkills().get(SkillDemoDataBootstrap.DEMO_SLOT_INDEX));
    }
}
