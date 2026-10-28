package com.ultimate_kevin.mirror_moon_engine.rpg;

import com.ultimate_kevin.mirror_moon_engine.rpg.model.*;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
import static com.ultimate_kevin.mirror_moon_engine.rpg.model.HudLayout.Part.*;

class Jx3ActionBarGeometryTest {
    @Test void originalRowCapsKeepBothRowsCenteredOnTheirSharedParent() {
        assertEquals(370,Jx3ActionBarGeometry.width(16));
        assertEquals(186,Jx3ActionBarGeometry.width(8));
        assertEquals(56.5,Jx3ActionBarGeometry.primaryX(457,16));
        assertEquals(29,Jx3ActionBarGeometry.primaryY(58));
        assertEquals(1.5,Jx3ActionBarGeometry.objectX(0));
        for(int width:new int[]{480,720,960})for(int height:new int[]{270,405,540})
            for(double scale:new double[]{.5,1,1.25,1.75}) {
                float fitted=(float)Math.min(scale,width/457d);
                int mw=(int)Math.ceil(457*fitted),mh=(int)Math.ceil(58*fitted);
                var at=Jx3ActionBarGeometry.MAIN.position(width,height,mw,mh,0,fitted*.5);
                var main=new HudLayout.Rect(at.x(),at.y(),mw,mh,fitted);
                var second=Jx3ActionBarGeometry.secondary(main,16,scale,width,height);
                double firstTop=main.y()+29*main.scale();
                assertTrue(second.y()+second.height()<=firstTop+1,"Secondary overlaps primary: "+second);
                assertTrue(second.x()>=0&&second.x()+second.width()<=width);
                assertTrue(second.y()>=0&&second.y()+second.height()<=height);
                if(second.width()<width-30)
                    assertEquals(main.x()+mw*.5+13*fitted,second.x()+second.width()*.5,1);
            }
    }

    @Test void movingParentMovesAttachedRowByTheSameDistance() {
        var before=Jx3ActionBarGeometry.secondary(new HudLayout.Rect(100,200,457,58,1),16,1,960,540);
        var after=Jx3ActionBarGeometry.secondary(new HudLayout.Rect(160,170,457,58,1),16,1,960,540);
        assertEquals(60,after.x()-before.x());assertEquals(-30,after.y()-before.y());
        var small=Jx3ActionBarGeometry.secondary(new HudLayout.Rect(0,0,229,29,.5f),16,1.75,320,180);
        assertTrue(small.y()+small.height()<=15);
    }

    @Test void defaultsUseOriginalAnchorsButSavedDetachedPlacementsStayDetached() {
        var defaults=HudLayoutMigration.read("{}");
        for(var part:new HudLayout.Part[]{PRIMARY,SECONDARY,CUSTOM1,CUSTOM2})assertTrue(defaults.parts.get(part).originalAnchor);
        var saved=HudLayoutMigration.read("{\"jx3LayoutVersion\":6,\"parts\":{\"PRIMARY\":{\"x\":0.23,\"y\":0.47},\"SECONDARY\":{\"x\":0.71,\"y\":0.12}}}");
        var roundTrip=HudLayoutMigration.read(SkillCodec.GSON.toJson(saved));
        assertFalse(roundTrip.parts.get(PRIMARY).originalAnchor);assertFalse(roundTrip.parts.get(SECONDARY).originalAnchor);
        assertEquals(.23,roundTrip.parts.get(PRIMARY).x);assertEquals(.12,roundTrip.parts.get(SECONDARY).y);
        roundTrip.reset();assertTrue(roundTrip.parts.get(SECONDARY).originalAnchor);
    }

    @Test void backgroundPreferencesRoundTripIndependentlyAndResetToHidden() {
        assertTrue(HudLayoutMigration.read("{}").actionBarBackground.isEmpty());
        assertTrue(HudLayoutMigration.read("{\"actionBarBackground\":null}").actionBarBackground.isEmpty());
        var layout=HudLayoutMigration.read("{\"actionBarBackground\":[\"SECONDARY\",\"CUSTOM2\"]}");
        var restored=HudLayoutMigration.read(SkillCodec.GSON.toJson(layout));
        assertEquals(java.util.Set.of(SECONDARY,CUSTOM2),restored.actionBarBackground);
        restored.reset();assertTrue(restored.actionBarBackground.isEmpty());
        assertThrows(IllegalArgumentException.class,()->HudLayoutMigration.read("{\"actionBarBackground\":[\"PLAYER\"]}"));
    }
}
