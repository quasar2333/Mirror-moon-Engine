package com.ultimate_kevin.mirror_moon_engine.rpg.client;

import java.nio.charset.StandardCharsets;
import java.util.List;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class Jx3ControlLayoutTest {
    private static Jx3Layout original() {
        return Jx3Layout.read(("[BigBagPanel]\n._WndType=WndFrame\nWidth=594\nHeight=624\n"
                +"[CheckBox_FilterMain]\n._Parent=BigBagPanel\nWidth=54\nHeight=29\nImageRelX=-1\nImageRelY=11\nImageWidth=50\nImageHeight=19\nStretchAnchorDst=,Text_FilterMain\nStretchAnchorArgs=true,20,true,11\n"
                +"[Handle_FilterMain]\n._Parent=CheckBox_FilterMain\nLeft=0\nTop=0\n"
                +"[Text_FilterMain]\n._Parent=Handle_FilterMain\nLeft=7\nTop=6\nWidth=50\nHeight=30\nAutoSize=1\nFontScheme=18\nHAlign=1\nVAlign=1\n"
                +"[Btn_CU]\n._Parent=BigBagPanel\nWidth=44\nHeight=28\n"
                +"[Handle_CU]\n._Parent=Btn_CU\nWidth=44\nHeight=28\n"
                +"[Text_CU]\n._Parent=Handle_CU\nWidth=44\nHeight=28\nFontScheme=18\nHAlign=1\nVAlign=1\n"
                +"[Wnd_Selector]\n._Parent=BigBagPanel\nWidth=180\nHeight=30\n"
                +"[Btn_Selector]\n._Parent=Wnd_Selector\nLeft=137\nTop=-1\nWidth=20\nHeight=20\nImageRelY=4\n"
                +"[Handle_SelectorBG]\n._Parent=Btn_Selector\nLeft=-135\nTop=-1\n"
                +"[Text_SelectorTitle]\n._Parent=Handle_SelectorBG\nLeft=1\nTop=4\nWidth=137\nHeight=24\nFontScheme=329\n")
                .getBytes(StandardCharsets.UTF_8));
    }

    @Test void categoryUsesActualTextExtentAndOriginalStretchMarginsWithoutChangingItsImage() {
        var c=Jx3ControlLayout.plainText(original(),"CheckBox_FilterMain","Text_FilterMain",30.5,15);
        assertEquals(new Jx3ControlLayout.Box(0,0,50.5,26),c.bounds());
        assertEquals(new Jx3ControlLayout.Box(7,6,30.5,15),c.text());
        assertEquals(new Jx3ControlLayout.Box(-1,11,50,19),c.image());
        assertEquals(18,c.fontScheme());
    }

    @Test void fixedFooterTextKeepsItsAuthoredBoxAndSourcePixelCenter() {
        var c=Jx3ControlLayout.plainText(original(),"Btn_CU","Text_CU",30,15);
        assertEquals(new Jx3ControlLayout.Box(0,0,44,28),c.text());
        assertEquals(3.5f,Jx3TextLine.origin(0,22,15,1));
        assertEquals(3f,Jx3TextLine.origin(0,14,7.5,1));
    }

    @Test void horizontalFlowRetainsFractionalWidthsAndWrapsOnlyBeyondTheAvailableWidth() {
        var flow=Jx3ControlLayout.horizontal(20.5,List.of(new Jx3ControlLayout.Box(0,0,10.25,8),
                new Jx3ControlLayout.Box(0,0,10.25,12),new Jx3ControlLayout.Box(0,0,3,9)));
        assertEquals(List.of(new Jx3ControlLayout.Box(0,0,10.25,8),new Jx3ControlLayout.Box(10.25,0,10.25,12),
                new Jx3ControlLayout.Box(0,12,3,9)),flow.items());
        assertEquals(20.5,flow.width());assertEquals(21,flow.height());
    }

    @Test void firstOversizedItemDoesNotCreateAnEmptyRowButZeroWidthItemsStillCount() {
        var single=Jx3ControlLayout.horizontal(10,List.of(new Jx3ControlLayout.Box(0,0,11,7)));
        assertEquals(0,single.items().get(0).y());assertEquals(7,single.height());
        var afterZero=Jx3ControlLayout.horizontal(10,List.of(new Jx3ControlLayout.Box(0,0,0,5),new Jx3ControlLayout.Box(0,0,11,7)));
        assertEquals(5,afterZero.items().get(1).y());assertEquals(12,afterZero.height());
    }

    @Test void selectorRetainsItsNestedOffsetsAndOddWidthThroughHalfCanvasConversion() {
        var text=Jx3ControlLayout.within(original(),"Text_SelectorTitle","Wnd_Selector").half();
        assertEquals(new Jx3ControlLayout.Box(1.5,1,68.5,12),text);
        var arrow=Jx3ControlLayout.within(original(),"Btn_Selector","Wnd_Selector");
        assertEquals(new Jx3ControlLayout.Box(68.5,1.5,10,10),
                Jx3ControlLayout.image(original(),"Btn_Selector").offset(arrow.x(),arrow.y()).half());
    }

    @Test void stateFontOverridesDoNotChangeSourceOrAnotherControl() {
        var source=original();var disabled=source.withFontScheme("Text_FilterMain",110);
        assertEquals(18,source.number("Text_FilterMain","FontScheme",0));
        assertEquals(110,disabled.number("Text_FilterMain","FontScheme",0));
        assertEquals(18,disabled.number("Text_CU","FontScheme",0));
        assertThrows(IllegalArgumentException.class,()->source.withFontScheme("missing",18));
        assertThrows(IllegalArgumentException.class,()->source.withFontScheme("Text_CU",-1));
    }
}
