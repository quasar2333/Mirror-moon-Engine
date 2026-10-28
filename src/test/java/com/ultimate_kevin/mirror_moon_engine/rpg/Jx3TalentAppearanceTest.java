package com.ultimate_kevin.mirror_moon_engine.rpg;

import com.ultimate_kevin.mirror_moon_engine.rpg.model.*;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class Jx3TalentAppearanceTest {
    @Test void nativeColorFramesSkipTheUnrelatedThirdFrameAndHideNeutral() {
        assertArrayEquals(new int[]{-1,1,2,4,5},java.util.stream.IntStream.rangeClosed(0,4).map(Jx3TalentAppearance::frame).toArray());
        assertEquals(-1,Jx3TalentAppearance.frame(5));
    }

    @Test void emptyRegularSlotsFollowCoreWhileSelectedSlotsKeepTheirOwnColor() {
        var skill=new SkillDefinition();skill.ui.talentKind=SkillUi.TalentKind.REGULAR;skill.ui.talentColor=4;
        assertEquals(2,Jx3TalentAppearance.displayedColor(skill,2,false));
        assertEquals(4,Jx3TalentAppearance.displayedColor(skill,2,true));
        for(var kind:new SkillUi.TalentKind[]{SkillUi.TalentKind.CORE,SkillUi.TalentKind.MIXED,SkillUi.TalentKind.LEGACY}){
            skill.ui.talentKind=kind;
            assertEquals(0,Jx3TalentAppearance.displayedColor(skill,2,false));
            assertEquals(4,Jx3TalentAppearance.displayedColor(skill,2,true));
        }
    }

    @Test void onlyNonNeutralRegularCandidatesIndicateACoreMismatch() {
        var skill=new SkillDefinition();skill.ui.talentKind=SkillUi.TalentKind.REGULAR;skill.ui.talentColor=3;
        assertFalse(Jx3TalentAppearance.matchingCore(skill,2));
        assertTrue(Jx3TalentAppearance.matchingCore(skill,3));
        skill.ui.talentColor=0;assertTrue(Jx3TalentAppearance.matchingCore(skill,2));
        skill.ui.talentKind=SkillUi.TalentKind.MIXED;skill.ui.talentColor=4;assertTrue(Jx3TalentAppearance.matchingCore(skill,2));
    }

    @Test void optionalPresentationColorPreservesOldDefinitionsAndRejectsUnknownColors() {
        var old=SkillCodec.GSON.fromJson("{\"name\":\"旧招式\"}",SkillDefinition.class);
        assertEquals(0,old.ui.talentColor);assertTrue(old.ui.valid());
        old.ui.talentColor=4;assertEquals(4,SkillCodec.copy(old).ui.talentColor);
        old.ui.talentColor=5;assertFalse(old.ui.valid());
        old.ui.talentColor=-1;assertFalse(old.ui.valid());
    }
}
