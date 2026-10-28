package com.ultimate_kevin.mirror_moon_engine.rpg.client;

import org.junit.jupiter.api.Test;
import java.util.List;
import static org.junit.jupiter.api.Assertions.*;

class Jx3TextColumnsTest {
    private static Jx3TextFlow.Flow pair() {
        return new Jx3TextFlow.Flow(List.of(new Jx3TextLine.Fitted("甲乙丙",22.5),
                new Jx3TextLine.Fitted("丁戊己",22.5)),8,1,false);
    }

    @Test void defaultColumnsReadFromTheRightAndAlignTheWholeBlock() {
        assertEquals(19,Jx3TextColumns.x(10.25f,40,pair(),0,false,0));
        assertEquals(10,Jx3TextColumns.x(10.25f,40,pair(),0,false,1));
        assertEquals(30.5,Jx3TextColumns.x(10.25f,40,pair(),1,false,0));
        assertEquals(42,Jx3TextColumns.x(10.25f,40,pair(),2,false,0));
    }

    @Test void sourceLeftToRightBranchRetainsItsOneColumnOffset() {
        assertEquals(18,Jx3TextColumns.x(10.25f,40,pair(),0,true,0));
        assertEquals(27,Jx3TextColumns.x(10.25f,40,pair(),0,true,1));
        assertThrows(IllegalArgumentException.class,()->Jx3TextColumns.x(0,40,pair(),0,false,2));
    }

    @Test void heightFitsGlyphsWhileWidthLimitsTheNumberOfColumns() {
        var columns=flow("甲乙丙丁戊己庚辛壬癸",16,23,false,true);
        assertEquals(List.of("甲乙丙","丁戊…"),columns.rows().stream().map(Jx3TextLine.Fitted::text).toList());
        assertEquals(16,columns.height());
        assertTrue(columns.truncated());
    }

    @Test void showAllAllowsAdditionalColumnsAndExplicitLfKeepsAnEmptyColumn() {
        var columns=flow("甲乙\n\n丙丁",8,23,true,false);
        assertEquals(List.of("甲乙","","丙丁"),columns.rows().stream().map(Jx3TextLine.Fitted::text).toList());
        assertEquals(24,columns.height());
        assertFalse(columns.truncated());
    }

    private static Jx3TextFlow.Flow flow(String value,double width,double height,boolean showAll,boolean dots) {
        return Jx3TextColumns.flow(value,width,height,8,0,showAll,dots,
                (text,limit)->text.substring(0,Math.min(text.length(),(int)(height/7.5))),text->text.length()*7.5);
    }
}
