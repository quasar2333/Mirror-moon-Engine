package com.ultimate_kevin.mirror_moon_engine.rpg;

import com.ultimate_kevin.mirror_moon_engine.rpg.model.*;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class SkillTooltipTextTest {
    @Test void displaysRankAdjustedCooldownAndConfiguredResourceNamesInsteadOfInternalMaps() {
        var skill = new SkillDefinition(); skill.name = "试验招式"; skill.castTicks = 20; skill.cooldownTicks = 40;
        skill.growth.maxRank = 5; skill.growth.cooldownReductionPerRank = .2;
        skill.costs.clear(); skill.costs.put("mana", 5d); skill.costs.put("chi", 2.5);
        var rules = new RpgRules(); rules.resources.put("chi", new RpgRules.Resource("真气", 10, 10, 0));
        var lines = SkillTooltipText.basic(skill, 3, rules.resources);
        assertEquals("试验招式 · 3重", lines.get(0));
        assertTrue(lines.contains("运功 1秒  调息 1.2秒"));
        assertTrue(lines.contains("消耗 内力 5、真气 2.5"));
        assertFalse(lines.stream().anyMatch(line -> line.contains("mana") || line.contains("{")));
        assertEquals(40, skill.cooldownTicks);
    }

    @Test void preservesAuthoredDescriptionAndShowsTheFirstRankForUnlearnedSkillsWithoutZeroCosts() {
        var skill = new SkillDefinition(); skill.name = "未学招式"; skill.description = "第一行\n第二行";
        skill.costs.clear(); skill.costs.put("mana", 0d);
        var lines = SkillTooltipText.basic(skill, 0, new RpgRules().resources);
        assertEquals("未学招式 · 未学会", lines.get(0));
        assertEquals(skill.description, lines.get(1));
        assertFalse(lines.stream().anyMatch(line -> line.startsWith("消耗 ")));
    }
}
