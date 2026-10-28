package com.ultimate_kevin.mirror_moon_engine.rpg;

import com.ultimate_kevin.mirror_moon_engine.rpg.model.*;
import org.junit.jupiter.api.Test;
import java.util.List;
import static org.junit.jupiter.api.Assertions.*;

class Jx3BankLayoutTest {
    @Test void bankUsesRuntimeLimitsInsteadOfTheIniEditorSize(){
        assertEquals(new Jx3BankLayout.Rect(10,20,297,312),Jx3BankLayout.place(960,600,440,410,false,10,20));
        assertEquals(288,Jx3BankLayout.place(960,600,575,624,true,0,0).width());
        assertEquals(562,Jx3BankLayout.place(960,600,9999,624,false,0,0).width());
    }
    @Test void resizeAndDraggingKeepBothEdgesInsideTheActualViewport(){
        assertEquals(new Jx3BankLayout.Rect(0,0,240,200),Jx3BankLayout.place(240,200,594,624,false,500,400));
        assertEquals(new Jx3BankLayout.Rect(540,220,420,380),Jx3BankLayout.place(960,600,840,760,false,5000,5000));
        assertThrows(IllegalArgumentException.class,()->Jx3BankLayout.place(0,600,594,624,false,0,0));
    }
    @Test void overlapIncludesPartlyCoveredSlotsAndExcludesSharedEdges(){
        var rect=new Jx3BankLayout.Rect(100,50,297,312);
        assertTrue(rect.intersects(90,60,20,20));assertFalse(rect.intersects(80,60,20,20));
        assertTrue(rect.contains(100,50));assertFalse(rect.contains(397,100));
    }
    @Test void oldLayoutsAcquireIndependentDefaultsAndSavedBankStateRoundTrips(){
        var old=SkillCodec.GSON.fromJson("{\"backpackX\":0.7}",HudLayout.class);old.validate();
        assertEquals(594,old.bankWidth);assertEquals(624,old.bankHeight);assertFalse(old.bankPositioned);
        old.bankX=.2;old.bankY=.6;old.bankWidth=840;old.bankHeight=760;old.bankPositioned=true;old.bankCompact=true;
        old.bankOpen=List.of(true,false,true,false,true,true);
        var restored=SkillCodec.GSON.fromJson(SkillCodec.GSON.toJson(old),HudLayout.class);restored.validate();
        assertEquals(.2,restored.bankX);assertEquals(.6,restored.bankY);assertEquals(840,restored.bankWidth);
        assertEquals(760,restored.bankHeight);assertTrue(restored.bankCompact);assertEquals(old.bankOpen,restored.bankOpen);
        assertEquals(.7,restored.backpackX);restored.reset();assertFalse(restored.bankPositioned);assertEquals(6,restored.bankOpen.stream().filter(Boolean::booleanValue).count());
    }
    @Test void invalidSavedWindowValuesDoNotReplaceExistingSettings(){
        var layout=new HudLayout();layout.bankX=Double.NaN;assertThrows(IllegalArgumentException.class,layout::validate);
        layout.bankX=.1;layout.bankWidth=574;assertThrows(IllegalArgumentException.class,layout::validate);
        layout.bankWidth=594;layout.bankOpen=List.of(true);assertThrows(IllegalArgumentException.class,layout::validate);
    }
}
