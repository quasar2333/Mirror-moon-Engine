package com.ultimate_kevin.mirror_moon_engine.rpg.client;

import java.nio.charset.Charset;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class Jx3BackpackTextLayoutTest {
    private static Jx3Layout original() {
        return Jx3Layout.read(("[BigBagPanel]\n._WndType=WndFrame\nWidth=410\nHeight=410\n"
                + "[Handle_Total]\n._Parent=BigBagPanel\n"
                + "[Text_Title]\n._Parent=Handle_Total\nWidth=410\nHeight=33\nHAlign=1\nVAlign=1\n"
                + "[Handle_Money]\n._Parent=Handle_Total\nLeft=175\nTop=227\n"
                + "[Handle_M]\n._Parent=Handle_Money\nLeft=1\nTop=-8\nWidth=265\nHeight=22\n"
                + "[Image_Coin]\n._Parent=Handle_Money\nLeft=248\nTop=15\nWidth=20\nHeight=20\n"
                + "[Text_Coin]\n._Parent=Handle_Money\nLeft=181\nTop=13\nWidth=63\nHeight=22\nHAlign=2\nVAlign=1\n")
                .getBytes(Charset.forName("GB18030")));
    }

    @Test void resizedTitleKeepsOriginalOddHeightAndAlignment() {
        var resized=Jx3BackpackTextLayout.resized(original(),594,624);
        assertEquals(new Jx3Layout.Rect(0,0,594,33),resized.rectangle("Text_Title",0,0));
        assertEquals(1,resized.number("Text_Title","HAlign",0));
        assertEquals(1,resized.number("Text_Title","VAlign",0));
    }

    @Test void moneyChildrenKeepOriginalOffsetsAndRightMarginAfterResize() {
        var small=Jx3BackpackTextLayout.resized(original(),594,624);
        var large=Jx3BackpackTextLayout.resized(original(),1000,900);
        assertEquals(new Jx3Layout.Rect(484,597,63,22),small.rectangle("Text_Coin",0,0));
        assertEquals(new Jx3Layout.Rect(551,599,20,20),small.rectangle("Image_Coin",0,0));
        assertEquals(23,1000-large.rectangle("Image_Coin",0,0).x()-20);
        assertEquals(276,large.rectangle("Text_Coin",0,0).y()-small.rectangle("Text_Coin",0,0).y());
        assertEquals(576,small.rectangle("Handle_M",0,0).y());
    }

    @Test void resizingDoesNotChangeOriginalOrAnotherWindow() {
        var source=original();
        var first=Jx3BackpackTextLayout.resized(source,594,624);
        Jx3BackpackTextLayout.resized(source,1000,900);
        assertEquals(410,source.number("Text_Title","Width",0));
        assertEquals(175,source.number("Handle_Money","Left",0));
        assertEquals(594,first.number("Text_Title","Width",0));
    }

    @Test void resizedOriginalPanelsKeepOddHeightsAndSeparateSubFilterWidth() {
        var extra="[Image_Bg_Title]\n._Parent=Handle_Total\nWidth=770\nHeight=33\n"
                +"[Image_HBg]\n._Parent=Handle_Total\nTop=33\nWidth=770\nHeight=476\n"
                +"[Image_TextureR]\n._Parent=Handle_Total\nLeft=245\nWidth=172\nHeight=33\n"
                +"[Image_HBg_Ornament]\n._Parent=Handle_Total\nWidth=145\nHeight=74\nAnchorDst=../Image_HBg\nAnchorArgs=BOTTOMRIGHT,BOTTOMRIGHT,0,0\n"
                +"[Image_Line]\n._Parent=Handle_Total\nLeft=63\nTop=46\nWidth=699\nHeight=31\nStretchAnchorArgs=true,-82,true,-3\n"
                +"[Image_Line_1]\n._Parent=Handle_Total\nLeft=63\nTop=76\nWidth=699\nHeight=31\nStretchAnchorArgs=true,-82,true,-2\n";
        // Same money/title parent tree as the original fixture, with the actual source image fields.
        String base="[BigBagPanel]\n._WndType=WndFrame\nWidth=410\nHeight=410\n[Handle_Total]\n._Parent=BigBagPanel\n"
                +"[Text_Title]\n._Parent=Handle_Total\nWidth=410\nHeight=33\n[Handle_Money]\n._Parent=Handle_Total\n"
                +"[Handle_M]\n._Parent=Handle_Money\nWidth=265\nHeight=22\n";
        var source=Jx3Layout.read((base+extra).getBytes(Charset.forName("GB18030")));
        var resized=Jx3BackpackTextLayout.resized(source,594,624);
        assertEquals(new Jx3Layout.Rect(0,0,594,33),resized.rectangle("Image_Bg_Title",0,0));
        assertEquals(new Jx3Layout.Rect(0,33,594,591),resized.rectangle("Image_HBg",0,0));
        assertEquals(new Jx3Layout.Rect(449,550,145,74),resized.rectangle("Image_HBg_Ornament",0,0));
        assertEquals(new Jx3Layout.Rect(63,46,512,30),resized.rectangle("Image_Line",0,0));
        assertEquals(new Jx3Layout.Rect(63,76,344,31),resized.rectangle("Image_Line_1",0,0));
        assertEquals(33,source.number("Image_Bg_Title","Height",0));
    }
}
