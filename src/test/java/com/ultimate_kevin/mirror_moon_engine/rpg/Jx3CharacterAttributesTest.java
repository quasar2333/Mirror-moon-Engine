package com.ultimate_kevin.mirror_moon_engine.rpg;

import com.ultimate_kevin.mirror_moon_engine.rpg.model.*;
import org.junit.jupiter.api.Test;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;

class Jx3CharacterAttributesTest {
    @Test void oldLayoutsKeepPositionsAndGainAttributeDefaultsWhileAnExplicitEmptySelectionSurvives() {
        var old=HudLayoutMigration.read("{\"characterX\":0.41,\"characterY\":0.22,\"uiScale\":1.2,\"uiScaleVersion\":2}");
        assertEquals(.41,old.characterX);assertEquals(.22,old.characterY);assertEquals(1.2,old.uiScale);
        assertEquals(Jx3CharacterAttributes.DEFAULT_SELECTION,old.characterAttributes);
        old.characterAttributes.clear();var restored=HudLayoutMigration.read(SkillCodec.GSON.toJson(old));
        assertTrue(restored.characterAttributes.isEmpty());assertTrue(Jx3CharacterAttributes.selected(restored.characterAttributes).isEmpty());
        assertEquals(.41,restored.characterX);restored.reset();assertEquals(Jx3CharacterAttributes.DEFAULT_SELECTION,restored.characterAttributes);
    }
    @Test void selectedAttributesFollowOriginalPrimaryOrderRatherThanOrderOfClicks() {
        var selection=new LinkedHashSet<>(List.of("SPUNK","VITALITY","SPIRIT","STRENGTH","AGILITY"));
        assertEquals(List.of("VITALITY","SPIRIT","STRENGTH","AGILITY","SPUNK"),Jx3CharacterAttributes.selected(selection).stream().map(Jx3CharacterAttributes.Row::key).toList());
        assertThrows(IllegalArgumentException.class,()->Jx3CharacterAttributes.validate(Set.of("UNKNOWN_FUTURE_ROW")));
        selection.add(null);assertThrows(IllegalArgumentException.class,()->Jx3CharacterAttributes.validate(selection));
    }
    @Test void rowsShowActualTypedDefenseAndTherapyWithoutChangingCombatStatsOrInventingHastePercent() {
        var stats=new CombatStats();stats.constitution=1616;stats.intellect=340;stats.spell=14;stats.healingPower=25;stats.physicalDefense=131;stats.magicDefense=79;stats.haste=200;
        var rules=new RpgRules();var before=SkillCodec.GSON.toJson(stats);
        assertEquals("209.0",Jx3CharacterAttributes.Row.THERAPY.format(Jx3CharacterAttributes.Row.THERAPY.value(stats,rules,0)));
        assertEquals(139,Jx3CharacterAttributes.Row.PHYSICAL_DEFENSE.value(stats,rules,8));
        assertEquals(87,Jx3CharacterAttributes.Row.MAGIC_DEFENSE.value(stats,rules,8));
        assertEquals("200",Jx3CharacterAttributes.Row.HASTE.format(stats.haste));
        assertEquals(before,SkillCodec.GSON.toJson(stats));
    }
    @Test void sourceGroupsAndCheckboxStatesRemainDistinct() {
        assertEquals(List.of("MSG_BASIS","MSG_ATTACK_GROUP","MSG_SURVIVE","MSG_OTHER"),Jx3CharacterAttributes.details().stream().filter(Jx3CharacterAttributes.Line::heading).map(line->line.group().caption).toList());
        assertEquals(23,Jx3CharacterAttributes.details().stream().filter(line->!line.heading()).count());
        assertEquals(0,Jx3CharacterAttributes.checkboxFrame(true,false));assertEquals(1,Jx3CharacterAttributes.checkboxFrame(true,true));
        assertEquals(4,Jx3CharacterAttributes.checkboxFrame(false,false));assertEquals(5,Jx3CharacterAttributes.checkboxFrame(false,true));
    }
}
