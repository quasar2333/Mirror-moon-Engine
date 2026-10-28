package com.ultimate_kevin.mirror_moon_engine.rpg;

import com.ultimate_kevin.mirror_moon_engine.rpg.model.*;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class HudLayoutMigrationTest {
    @Test void olderHeadTopPreferencesRetainInstalledAppearanceAndResetIndependently() {
        for(String json:new String[]{"{}","{\"headTop\":null}"}){
            var layout=HudLayoutMigration.read(json);
            assertEquals(24,layout.headTop.size);assertEquals(1,layout.headTop.border);
            assertEquals(62,layout.headTop.width);assertEquals(6,layout.headTop.height);assertEquals(1,layout.headTop.barBorder);
        }
        var layout=HudLayoutMigration.read("{\"headTop\":{\"size\":32,\"border\":4,\"width\":200,\"height\":40,\"barBorder\":2},\"targetLine\":false}");
        var restored=HudLayoutMigration.read(SkillCodec.GSON.toJson(layout));
        assertEquals(32,restored.headTop.size);assertEquals(4,restored.headTop.border);
        assertEquals(200,restored.headTop.width);assertFalse(restored.targetLine);
        var previous=layout.headTop;layout.reset();
        assertNotSame(previous,layout.headTop);assertEquals(24,layout.headTop.size);assertEquals(32,previous.size);
    }

    @Test void invalidHeadTopPreferencesAreRejectedBeforeRendering() {
        for(String value:new String[]{"\"size\":19","\"size\":33","\"border\":-1","\"border\":5",
                "\"height\":4","\"height\":41","\"width\":49","\"width\":201","\"barBorder\":0","\"barBorder\":3",
                "\"color\":-1","\"color\":16777216","\"preset\":null","\"preset\":\"unknown\""})
            assertThrows(IllegalArgumentException.class,()->HudLayoutMigration.read("{\"headTop\":{"+value+"}}"),value);
    }

    @Test void formerDefaultsGrowWithoutMovingSavedWindowsOrChangingTheirCapacities() {
        var layout = HudLayoutMigration.read("{\"uiScale\":0.8,\"backpackX\":0.32,\"backpackWidth\":1028,\"bankX\":0.27}");
        assertEquals(1, layout.uiScale); assertEquals(2, layout.uiScaleVersion);
        assertEquals(.32, layout.backpackX); assertEquals(1028, layout.backpackWidth); assertEquals(.27, layout.bankX);
        assertEquals(1, HudLayoutMigration.read("{}").uiScale);
        assertEquals(1, HudLayoutMigration.read("{\"uiScale\":0.75,\"uiScaleVersion\":1}").uiScale);
    }

    @Test void explicitNonDefaultAndNewSavedScalesSurviveRoundTrip() {
        assertEquals(1.2, HudLayoutMigration.read("{\"uiScale\":1.2}").uiScale);
        var current = HudLayoutMigration.read("{\"uiScale\":0.8,\"uiScaleVersion\":1}");
        assertEquals(.8, current.uiScale);
        assertEquals(.8, HudLayoutMigration.read(SkillCodec.GSON.toJson(current)).uiScale);
        assertEquals(2, current.uiScaleVersion);
        assertEquals(.75, HudLayoutMigration.read("{\"uiScale\":0.75,\"uiScaleVersion\":2}").uiScale);
        current.reset();
        assertEquals(1, current.uiScale);
        assertEquals(2, current.uiScaleVersion);
        assertThrows(IllegalArgumentException.class, () -> HudLayoutMigration.read("{\"uiScaleVersion\":3}"));
    }
}
