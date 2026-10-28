package com.ultimate_kevin.mirror_moon_engine.rpg.client;

import java.util.List;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class Jx3PopupCheckTest {
    @Test void uncheckedRowsKeepTheSameOriginalTextColumnAsCheckedRows() {
        var unchecked=List.of(Jx3PopupMenu.Entry.check("A",false,true,()->{}));
        var checked=List.of(Jx3PopupMenu.Entry.check("A",true,true,()->{}));
        assertEquals(24,Jx3PopupMenu.checkColumnSourceWidth(unchecked,false,20,20));
        assertEquals(Jx3PopupMenu.checkColumnSourceWidth(checked,false,20,20),Jx3PopupMenu.checkColumnSourceWidth(unchecked,false,20,20));
    }

    @Test void multiChecksRetainTheirSourceKindAndReserveTheWidestIndicator() {
        var row=Jx3PopupMenu.Entry.multiCheck("B",false,true,()->{});
        assertEquals(Jx3PopupMenu.CheckStyle.MULTI,row.checkStyle());
        assertFalse(row.checked());
        assertEquals(30,Jx3PopupMenu.checkColumnSourceWidth(List.of(row),false,20,26));
        assertEquals(30,Jx3PopupMenu.checkColumnSourceWidth(List.of(row,Jx3PopupMenu.Entry.check("C",false,true,()->{})),false,20,26));
    }

    @Test void plainItemsReserveNothingAndDynamicChecksReserveBeforeSelection() {
        var rows=List.of(Jx3PopupMenu.Entry.item("A",true,()->{}));
        assertEquals(0,Jx3PopupMenu.checkColumnSourceWidth(rows,false,20,20));
        assertEquals(24,Jx3PopupMenu.checkColumnSourceWidth(rows,true,20,20));
        var legacy=new Jx3PopupMenu.Entry("legacy",true,true,null,false,List.of(),null);
        assertEquals(Jx3PopupMenu.CheckStyle.CHECK,legacy.checkStyle());
    }
}
