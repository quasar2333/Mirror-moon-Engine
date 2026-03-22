package com.ultimate_kevin.mirror_moon_engine.skill.runtime;

import com.ultimate_kevin.mirror_moon_engine.skill.model.PlayerCharacterState;
import com.ultimate_kevin.mirror_moon_engine.skill.model.SkillCastMode;
import com.ultimate_kevin.mirror_moon_engine.skill.model.SkillGcdPolicy;
import com.ultimate_kevin.mirror_moon_engine.skill.model.SkillTargetMode;
import com.ultimate_kevin.mirror_moon_engine.skill.model.SkillTemplate;
import com.ultimate_kevin.mirror_moon_engine.skill.player.SkillPlayerData;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SkillCasterRuntimeTest {

    @Test
    void castUsesSkillTemplateCooldownAndNormalGcd() {
        SkillPlayerData data = new SkillPlayerData();
        data.selectCharacter("demo_character");
        data.unlockSkill("mm:fire_slash");

        SkillTemplate template = new SkillTemplate(
                "mm:fire_slash",
                "Fire Slash",
                SkillCastMode.INSTANT,
                SkillTargetMode.TARGETED,
                SkillGcdPolicy.NORMAL_GCD,
                60
        );

        SkillCaster.CastAttemptResult result = SkillCaster.tryCast(data, template, 100L);

        assertEquals(SkillCaster.CastAttemptResult.SUCCESS, result);
        assertEquals(20, data.getGlobalCooldownRemaining(100L));
        assertEquals(60, data.getSkillState("mm:fire_slash").cooldownRemainingTicks(100L));
    }

    @Test
    void ignoreGcdSkillsCanCastDuringExistingGlobalCooldown() {
        SkillPlayerData data = new SkillPlayerData();
        data.selectCharacter("demo_character");
        data.unlockSkill("mm:starter");
        data.unlockSkill("mm:blink");

        SkillTemplate normalTemplate = new SkillTemplate(
                "mm:starter",
                "Starter",
                SkillCastMode.INSTANT,
                SkillTargetMode.TARGETED,
                SkillGcdPolicy.NORMAL_GCD,
                40
        );
        SkillTemplate ignoreGcdTemplate = new SkillTemplate(
                "mm:blink",
                "Blink",
                SkillCastMode.INSTANT,
                SkillTargetMode.SELF,
                SkillGcdPolicy.IGNORE_GCD,
                5
        );

        assertEquals(SkillCaster.CastAttemptResult.SUCCESS, SkillCaster.tryCast(data, normalTemplate, 100L));

        SkillCaster.CastAttemptResult result = SkillCaster.tryCast(data, ignoreGcdTemplate, 110L);

        assertEquals(SkillCaster.CastAttemptResult.SUCCESS, result);
        assertEquals(10, data.getGlobalCooldownRemaining(110L));
        assertEquals(5, data.getSkillState("mm:blink").cooldownRemainingTicks(110L));
    }

    @Test
    void runtimeSnapshotIncludesCharacterSlotsCooldownsAndUnlockedSkills() {
        SkillPlayerData data = new SkillPlayerData();
        data.setCharacterState("demo_character", PlayerCharacterState.empty("mm:demo_role").withEquippedSkill(0, "mm:fire_slash"));
        data.selectCharacter("demo_character");
        data.unlockSkill("mm:fire_slash");
        data.markCast("mm:fire_slash", 200L, SkillGcdPolicy.NORMAL_GCD, 40);

        SkillRuntimeSnapshot snapshot = data.createRuntimeSnapshot(210L);

        assertEquals("demo_character", snapshot.activeCharacterId());
        assertTrue(snapshot.unlockedSkills().contains("mm:fire_slash"));
        assertEquals("mm:fire_slash", snapshot.equippedSkillSlots().get(0));
        assertEquals(10, snapshot.gcdRemainingTicks());
        assertEquals(30, snapshot.skillCooldowns().get("mm:fire_slash").remainingTicks());
        assertEquals(40, snapshot.skillCooldowns().get("mm:fire_slash").totalTicks());
    }
}
