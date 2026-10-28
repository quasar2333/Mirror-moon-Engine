package com.ultimate_kevin.mirror_moon_engine.rpg;

import com.google.gson.JsonParser;
import com.ultimate_kevin.mirror_moon_engine.rpg.model.*;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class Jx3BuffSettingsTest {
    @Test void olderLayoutsGetDefaultsWithoutMovingSavedWindows(){
        var old=SkillCodec.GSON.toJsonTree(new HudLayout()).getAsJsonObject();old.remove("buffs");
        old.getAsJsonObject("parts").getAsJsonObject("BUFFS").addProperty("x",.41);
        var loaded=HudLayoutMigration.read(old.toString());
        assertEquals(.41,loaded.parts.get(HudLayout.Part.BUFFS).x);
        assertEquals(40,loaded.buffs.get(HudLayout.Part.BUFFS).size);
        assertEquals(35,loaded.buffs.get(HudLayout.Part.TARGET_DEBUFFS).size);
        assertTrue(loaded.buffs.simplifyTargetDebuffs);
    }
    @Test void settingsRoundTripIndependentlyAndRejectOutOfRangeSizes(){
        var layout=new HudLayout();var own=layout.buffs.get(HudLayout.Part.BUFFS);own.size=64;own.lines=4;own.showTime=false;own.rightToLeft=true;
        var loaded=HudLayoutMigration.read(SkillCodec.GSON.toJson(layout));
        assertEquals(64,loaded.buffs.get(HudLayout.Part.BUFFS).size);assertFalse(loaded.buffs.get(HudLayout.Part.BUFFS).showTime);
        assertEquals(35,loaded.buffs.get(HudLayout.Part.TARGET_BUFFS).size);
        loaded.buffs.get(HudLayout.Part.BUFFS).size=65;assertThrows(IllegalArgumentException.class,loaded::validate);
    }
    @Test void rightToLeftRowsStartAtRightEdgeAndWrapWithoutLosingSlots(){
        var settings=new Jx3BuffSettings().get(HudLayout.Part.BUFFS);settings.lines=3;settings.rightToLeft=true;
        int columns=Jx3BuffDisplay.columns(1000,settings);assertEquals(6,columns);
        assertEquals(105,Jx3BuffDisplay.x(0,settings,columns));assertEquals(0,Jx3BuffDisplay.x(5,settings,columns));
        assertEquals(105,Jx3BuffDisplay.x(6,settings,columns));assertEquals(30,Jx3BuffDisplay.y(6,settings,columns));
        assertEquals(109,Jx3BuffDisplay.height(17,settings,columns,19));
        settings.showTime=false;assertEquals(21,Jx3BuffDisplay.rowHeight(settings));
    }
    @Test void targetSimplificationKeepsNpcSourcesPlayerTargetsAndUnknownOldServerSources(){
        var status=JsonParser.parseString("{type:'SLOW',source:'other',sourcePlayer:true}").getAsJsonObject();
        assertTrue(Jx3BuffDisplay.simplifiedAway(status,true,true,"self"));
        assertFalse(Jx3BuffDisplay.simplifiedAway(status,false,true,"self"));
        assertFalse(Jx3BuffDisplay.simplifiedAway(status,true,false,"self"));
        status.addProperty("source","self");assertFalse(Jx3BuffDisplay.simplifiedAway(status,true,true,"self"));
        status.addProperty("source","other");status.addProperty("sourcePlayer",false);assertFalse(Jx3BuffDisplay.simplifiedAway(status,true,true,"self"));
        status.remove("sourcePlayer");assertFalse(Jx3BuffDisplay.simplifiedAway(status,true,true,"self"));
    }
}
