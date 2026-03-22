package com.ultimate_kevin.mirror_moon_engine.skill.model;

import com.mojang.serialization.JsonOps;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class RoleDefinitionCodecTest {

    @Test
    void roundTripsRoleDefinitionWithVariantsAndTreeNodes() {
        RoleDefinition definition = new RoleDefinition(
                "mm:swordsman",
                "Swordsman",
                "Frontline melee role",
                List.of(new RoleResourceDefinition("mana", "Mana", 100, 100)),
                List.of("mm:fire_slash"),
                List.of(new RoleSkillVariant(
                        "mm:fire_slash",
                        "Flame Slash",
                        12,
                        SkillTargetMode.TARGETED
                )),
                List.of(new SkillTreeNode(
                        "node/fire_slash",
                        "mm:fire_slash",
                        120,
                        240,
                        List.of()
                ))
        );

        RoleDefinition decoded = RoleDefinition.CODEC.parse(
                        JsonOps.INSTANCE,
                        RoleDefinition.CODEC.encodeStart(JsonOps.INSTANCE, definition)
                                .getOrThrow(false, ignored -> { })
                )
                .getOrThrow(false, ignored -> { });

        assertEquals(definition, decoded);
        assertEquals("node/fire_slash", decoded.skillTreeNodes().get(0).id());
    }

    @Test
    void playerCharacterStateTracksUnlockedNodesAndSlots() {
        PlayerCharacterState state = PlayerCharacterState.empty("mm:swordsman")
                .withUnlockedNode("node/fire_slash")
                .withEquippedSkill(1, "mm:fire_slash");

        assertTrue(state.isNodeUnlocked("node/fire_slash"));
        assertEquals("mm:fire_slash", state.getEquippedSkill(1).orElseThrow());
        assertTrue(state.getEquippedSkill(9).isEmpty());
    }
}
