package com.ultimate_kevin.mirror_moon_engine.rpg.client;

import java.nio.charset.Charset;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class Jx3LayoutTest {
    private static Jx3Layout read(String text) {return Jx3Layout.read(text.getBytes(Charset.forName("GB18030")));}

    @Test void childrenUseOriginalParentOffsetsWithoutAddingDesignTimeRootPosition() {
        var layout=read("[Player]\n._WndType=WndFrame\nLeft=301\nTop=700\nWidth=398\nHeight=119\n[Handle]\n._Parent=Player\nLeft=12\nTop=6\n[血条]\n._Parent=Handle\nLeft=104\nTop=45\nWidth=210\nHeight=14\n");
        assertEquals(new Jx3Layout.Rect(116,51,210,14),layout.rectangle("血条",0,0));
        assertEquals(398,layout.width());
    }

    @Test void cyclesAndUnboundedNumbersCannotReachRendering() {
        assertThrows(IllegalArgumentException.class,()->read("[R]\n._WndType=WndFrame\n[A]\n._Parent=B\n[B]\n._Parent=A\n"));
        assertThrows(IllegalArgumentException.class,()->read("[R]\n._WndType=WndFrame\n[A]\nLeft=2147483647\n"));
    }

    @Test void absentSizesUseActualAtlasDimensions() {
        var layout=read("[R]\n._WndType=WndFrame\n[Image]\n._Parent=R\nLeft=4\n");
        assertEquals(new Jx3Layout.Rect(4,0,124,73),layout.rectangle("Image",124,73));
    }

    @Test void repeatedTemplateKeepsItsOwnOffsetsAndRejectsUnrelatedParent() {
        var layout=read("[R]\n._WndType=WndFrame\n[Row]\n._Parent=R\nLeft=400\nTop=110\n[Template]\n._Parent=Row\nLeft=34\nTop=5\n[Icon]\n._Parent=Template\nLeft=18\nTop=4\nWidth=46\nHeight=46\n[Other]\n._Parent=R\n");
        assertEquals(new Jx3Layout.Rect(18,4,46,46),layout.within("Icon","Template",0,0));
        assertEquals(new Jx3Layout.Rect(52,9,46,46),layout.within("Icon","Row",0,0));
        assertThrows(IllegalArgumentException.class,()->layout.within("Icon","Other",0,0));
    }
}
