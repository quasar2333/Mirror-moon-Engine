package com.ultimate_kevin.mirror_moon_engine.rpg;

import com.ultimate_kevin.mirror_moon_engine.rpg.model.*;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class Jx3FeedbackSettingsTest {
    @Test void searchAcceptsImeSpacesFullWidthLatinAndMixedCaseWithoutChangingChinese() {
        assertEquals("book",Jx3BagSearch.normalize("　ＢＯＯＫ  "));
        assertEquals("背包",Jx3BagSearch.normalize(" 背包　"));
        assertEquals("",Jx3BagSearch.normalize("　 \t"));
    }
    @Test void mapOpacityAnd180DegreesPersistWithOldLayoutPositionsAndSafeDefaults() {
        var old=HudLayoutMigration.read("{\"backpackX\":0.32}");
        assertEquals(255,old.mapOpacity);assertEquals(.32,old.backpackX);
        old.mapOpacity=64;old.targetFacingAngle=180;old.targetLine=false;
        var saved=HudLayoutMigration.read(SkillCodec.GSON.toJson(old));
        assertEquals(64,saved.mapOpacity);assertEquals(180,saved.targetFacingAngle);assertFalse(saved.targetLine);
        saved.reset();assertEquals(255,saved.mapOpacity);assertEquals(60,saved.targetFacingAngle);
        for(int opacity:new int[]{-1,256}){saved.mapOpacity=opacity;assertThrows(IllegalArgumentException.class,saved::validate);}
    }
    @Test void allOriginalFacingAnglesPersistWithoutChangingHollowOrOpacity() {
        for (int angle : new int[]{30,60,90,135,180}) {
            var layout=new HudLayout();layout.targetFacingAngle=angle;layout.targetFacingHollow=true;layout.targetFacingAlpha=96;
            var restored=HudLayoutMigration.read(SkillCodec.GSON.toJson(layout));
            assertEquals(angle,restored.targetFacingAngle);assertTrue(restored.targetFacingHollow);assertEquals(96,restored.targetFacingAlpha);
        }
        var invalid=new HudLayout();invalid.targetFacingAngle=120;
        assertThrows(IllegalArgumentException.class,invalid::validate);
    }
}
