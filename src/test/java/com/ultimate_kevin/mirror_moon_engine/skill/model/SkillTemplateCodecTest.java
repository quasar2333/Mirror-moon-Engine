package com.ultimate_kevin.mirror_moon_engine.skill.model;

import com.google.gson.JsonParser;
import com.mojang.serialization.JsonOps;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class SkillTemplateCodecTest {

    @Test
    void decodesMinimalTemplateWithCastAndTargetContracts() {
        var json = JsonParser.parseString("""
                {
                  "id": "mm:fire_slash",
                  "name": "Fire Slash",
                  "cast_mode": "INSTANT",
                  "target_mode": "TARGETED",
                  "gcd_policy": "NORMAL_GCD",
                  "cooldown_ticks": 40
                }
                """);

        SkillTemplate template = SkillTemplate.CODEC.parse(JsonOps.INSTANCE, json)
                .getOrThrow(false, ignored -> { });

        assertEquals("mm:fire_slash", template.id());
        assertEquals("Fire Slash", template.name());
        assertEquals(SkillCastMode.INSTANT, template.castMode());
        assertEquals(SkillTargetMode.TARGETED, template.targetMode());
        assertEquals(SkillGcdPolicy.NORMAL_GCD, template.gcdPolicy());
        assertEquals(40, template.cooldownTicks());
    }
}
