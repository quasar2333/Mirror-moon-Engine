package com.ultimate_kevin.mirror_moon_engine.skill.runtime;

import com.ultimate_kevin.mirror_moon_engine.skill.model.*;
import com.ultimate_kevin.mirror_moon_engine.skill.player.SkillPlayerData;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

/**
 * SkillCaster 运行时测试 — 仅测试 SkillPlayerData 级别的逻辑
 * 注：完整 SkillCaster.tryCast 需要 ServerPlayerEntity，此处只测纯数据流
 */
class SkillCasterRuntimeTest {

    @Test
    void markCastSetsGcdAndCooldown() {
        SkillPlayerData data = new SkillPlayerData();
        data.selectCharacter("demo_character");
        data.unlockSkill("mm:fire_slash");

        data.markCast("mm:fire_slash", 100L, SkillGcdPolicy.NORMAL_GCD, 60);

        assertEquals(20, data.getGlobalCooldownRemaining(100L));
        assertEquals(60, data.getSkillState("mm:fire_slash").cooldownRemainingTicks(100L));
    }

    @Test
    void ignoreGcdDoesNotBlockGcd() {
        SkillPlayerData data = new SkillPlayerData();
        data.selectCharacter("demo_character");
        data.unlockSkill("mm:starter");
        data.unlockSkill("mm:blink");

        // 先施放正常技能触发 GCD
        data.markCast("mm:starter", 100L, SkillGcdPolicy.NORMAL_GCD, 40);
        assertFalse(data.isGlobalCooldownReady(110L)); // GCD 中

        // IGNORE_GCD 技能不受 GCD 阻塞
        assertTrue(SkillGcdPolicy.IGNORE_GCD.blocksDuringGcd() == false);
    }

    @Test
    void runtimeSnapshotIncludesCharacterSlotsCooldownsAndUnlockedSkills() {
        SkillPlayerData data = new SkillPlayerData();
        data.setCharacterState("demo_character",
                PlayerCharacterState.empty("mm:demo_role").withEquippedSkill(0, "mm:fire_slash"));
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

    @Test
    void skillTemplateNewConstructorWithConditions() {
        SkillTemplate template = new SkillTemplate(
                "mm:test", "Test",
                SkillCastMode.INSTANT, SkillTargetMode.TARGETED,
                SkillGcdPolicy.NORMAL_GCD,
                40, 5.0, 1,
                Map.of("mana", 10),
                List.of(), // conditions
                List.of(), // effects
                0, 20, 0, 1 // castTimeTicks, channelTickInterval, channelDurationTicks, maxCharges
        );

        assertEquals("mm:test", template.id());
        assertEquals(10, template.manaCost());
        assertTrue(template.requiresTarget());
        assertEquals(0, template.conditions().size());
    }
}
