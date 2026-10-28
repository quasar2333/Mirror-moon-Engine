package com.ultimate_kevin.mirror_moon_engine.rpg.client;

import java.nio.charset.Charset;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class Jx3LayoutTest {
    @Test void originalBackpackSearchKeepsItsParentOffsetsHeightAndExplicitVerticalAlignment()throws Exception{
        String root=System.getenv("JX3_MATERIAL_RESOURCES");org.junit.jupiter.api.Assumptions.assumeTrue(root!=null,"Original layout unavailable");
        var layout=Jx3Layout.read(java.nio.file.Files.readAllBytes(java.nio.file.Path.of(root,"UI/Config/Default/BigBagPanel.ini")));
        assertEquals(new Jx3Layout.Rect(84,8,118,18),layout.rectangle("Edit_Search",0,0));
        assertEquals(10,layout.number("Edit_Search","MaxLen",0));assertEquals(1,layout.number("Edit_Search","ContentVAlign",0));
        assertEquals(18,layout.number("Edit_Search","CaretFontScheme",0));
    }
    private static Jx3Layout read(String text) {return Jx3Layout.read(text.getBytes(Charset.forName("GB18030")));}
    @Test void originalSiblingAnchorsFollowRuntimePanelSizeAndCarryChildLabels() {
        var layout=read("[R]\n._WndType=WndFrame\n[Bg]\n._Parent=R\nTop=33\nWidth=770\nHeight=467\n[Ornament]\n._Parent=R\nWidth=145\nHeight=74\nAnchorDst=../Bg\nAnchorArgs=BOTTOMRIGHT,BOTTOMRIGHT,0,0\n[Text]\n._Parent=Ornament\nLeft=5\nTop=7\n");
        assertEquals(new Jx3Layout.Rect(625,426,145,74),layout.rectangle("Ornament",0,0));
        assertEquals(new Jx3Layout.Rect(630,433,0,0),layout.rectangle("Text",0,0));
        assertEquals(355,layout.withNumbers(java.util.Map.of("Bg",java.util.Map.of("Width",500))).rectangle("Ornament",0,0).x());
        assertThrows(IllegalArgumentException.class,()->read("[R]\n._WndType=WndFrame\n[A]\nAnchorDst=../B\nAnchorArgs=CENTER,CENTER,0,0\n[B]\nAnchorDst=../A\nAnchorArgs=CENTER,CENTER,0,0\n"));
    }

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
