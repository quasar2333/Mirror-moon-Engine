package com.ultimate_kevin.mirror_moon_engine.button;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CustomButtonSkillModeTest {

    @Test
    void skillButtonsUseSkillRuntimeStateInsteadOfCommandCooldown() {
        CustomButton button = new CustomButton();
        button.skillId = "mm:fire_slash";
        button.command = "/say should_not_run";
        button.setSkillUnlocked(true);
        button.setSkillGcdReady(true);
        button.setSkillOnCooldown(true);
        button.setSkillCooldownProgress(0.5f);
        button.setSkillCooldownSeconds(1.5f);

        assertTrue(button.isSkillButton());
        assertTrue(button.isOnCooldown());
        assertEquals(0.5f, button.getCooldownProgress());
        assertEquals(1.5f, button.getRemainingCooldownSeconds());
        assertNull(button.getExecutableCommand());
    }
}
