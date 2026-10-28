package com.ultimate_kevin.mirror_moon_engine.rpg;

import com.ultimate_kevin.mirror_moon_engine.rpg.model.*;
import org.junit.jupiter.api.Test;
import java.util.List;
import static org.junit.jupiter.api.Assertions.*;

class Jx3SkillGuideCatalogTest {
    private static Jx3SkillGuideCatalog source() {
        var catalog = new Jx3SkillGuideCatalog(); catalog.clientVersion = "1.5.0.9976";
        for (int id : List.of(367, 301, 306, 5827)) catalog.skills.put(id, new Jx3SkillGuideCatalog.Skill("招式" + id, 648, 1));
        int[][] ranges = {{276, 1, 10}, {55, 11, 14}, {326, 33, 33}, {345, 100, 130}};
        for (var range : ranges) catalog.lessons.add(new Jx3SkillGuideCatalog.Lesson(range[0], 10026,
                range[1], range[2], "PVE奇穴推荐", "技能循环", List.of(367, 367, 301, 306),
                "<text>text=\"四象轮回\" font=164</text><text>text=\"说明\" font=162</text>",
                "奇穴推荐", List.of(List.of(37, 2, 5827)), "", List.of()));
        catalog.recommendations.add(new Jx3SkillGuideCatalog.Recommendations(1, 10026, "PVP奇穴推荐",
                List.of(new Jx3SkillGuideCatalog.Choice("团战奇穴", List.of(List.of(37, 2, 5827))))));
        catalog.validate(); return catalog;
    }

    @Test void catalogJsonRetainsRecordOrderAndExplicitSkillReferences() {
        var source = source();
        var loaded = SkillCodec.GSON.fromJson(SkillCodec.GSON.toJson(source), Jx3SkillGuideCatalog.class);
        loaded.validate(); assertEquals(source.lessons, loaded.lessons); assertEquals(source.skills, loaded.skills);
    }

    @Test void heartAndLevelUseTheNativeInclusiveFiltersWithoutSubstitutingAnotherHeart() throws Exception {
        var source = source();
        assertEquals(276, source.forHeart(10026, 10).get(0).id());
        assertEquals(55, source.forHeart(10026, 11).get(0).id());
        assertEquals(326, source.forHeart(10026, 33).get(0).id());
        assertEquals(345, source.forHeart(10026, 130).get(0).id());
        assertTrue(source.forHeart(10026, 131).isEmpty()); assertTrue(source.forHeart(0, 130).isEmpty());
    }

    @Test void repeatedComboSkillsAndColoredDescriptionMarkupArePreserved() {
        var source = source(); var lesson = source.lessons.get(0);
        assertEquals(List.of(367, 367, 301, 306), lesson.skills());
        assertTrue(lesson.skillDescription().contains("font=164"));
        assertTrue(lesson.skillDescription().contains("font=162"));
        assertEquals(List.of(37, 2, 5827), lesson.talents().get(0));
    }

    @Test void pvpRecommendationsAppearAtTheOriginalLevelGate() {
        var source = source();
        assertTrue(source.recommendationsForHeart(10026, 94).isEmpty());
        assertFalse(source.recommendationsForHeart(10026, 95).isEmpty());
    }

    @Test void unknownGuideLinksCannotBeUsedAsServerSkills() {
        var skill = new SkillDefinition(); assertEquals(0, skill.ui.originalSkillId);
        skill.ui.originalSkillId = -1; assertFalse(skill.ui.valid());
        skill.ui.originalSkillId = 1000000; assertFalse(skill.ui.valid());
        skill.ui.originalSkillId = 367; assertTrue(skill.ui.valid());
        assertEquals("", skill.growth.talentGroup);
    }
}
