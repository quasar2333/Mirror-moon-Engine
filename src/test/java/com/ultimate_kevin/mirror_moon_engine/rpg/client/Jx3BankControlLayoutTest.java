package com.ultimate_kevin.mirror_moon_engine.rpg.client;

import java.nio.charset.StandardCharsets;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class Jx3BankControlLayoutTest {
    private static Jx3Layout source() {
        var ini=new StringBuilder("[BigBankPanel]\n._WndType=WndFrame\nWidth=750\nHeight=884\n");
        for(String name:new String[]{"Btn_CU","Btn_Stack","Btn_Close","Text_Title","Image_Bg_Title","Image_HBg","Image_TextureR"})
            ini.append('[').append(name).append("]\n._Parent=BigBankPanel\nWidth=72\nHeight=28\n");
        ini.append("[Wnd_Selector]\n._Parent=BigBankPanel\nLeft=584\nTop=79\nWidth=180\nHeight=30\n")
                .append("[Image_Line]\n._Parent=BigBankPanel\nWidth=699\nHeight=31\nStretchAnchorArgs=true,-82,true,-3\n")
                .append("[Image_Line_1]\n._Parent=BigBankPanel\nWidth=699\nHeight=31\nStretchAnchorArgs=true,-251,true,-2\n")
                .append("[Handle_CU]\n._Parent=Btn_CU\nLeft=0\nTop=0\n")
                .append("[Text_CU]\n._Parent=Handle_CU\nWidth=72\nHeight=28\nFontScheme=18\nHAlign=1\nVAlign=1\n");
        return Jx3Layout.read(ini.toString().getBytes(StandardCharsets.UTF_8));
    }

    @Test void runtimeFooterUsesLuaPositionsAndKeepsTheOriginalTextBox() {
        var resized=Jx3BankControlLayout.resized(source(),594,625);
        var first=resized.rectangle("Btn_CU",0,0);var stack=resized.rectangle("Btn_Stack",0,0);
        assertEquals(62,first.x());assertEquals(585,first.y());assertEquals(76,stack.x()-first.x());
        var text=Jx3ControlLayout.plainText(resized,"Btn_CU","Text_CU",1,1).text().half().offset(first.x()*.5,first.y()*.5);
        assertEquals(new Jx3ControlLayout.Box(31,292.5,36,14),text);
        assertEquals(295.5f,Jx3TextLine.origin((float)text.y(),(float)text.height(),7.5f,1));
    }

    @Test void selectorAndCloseKeepTheirDifferentOnePixelOffsets() {
        var resized=Jx3BankControlLayout.resized(source(),841,760);
        var selector=resized.rectangle("Wnd_Selector",0,0);var close=resized.rectangle("Btn_Close",0,0);
        assertEquals(662,selector.x());assertEquals(79,selector.y());
        assertEquals(802,close.x());assertEquals(1,close.y());
        assertEquals(584,source().rectangle("Wnd_Selector",0,0).x());
    }

    @Test void titleAndFilterSeparatorsKeepOriginalOddSizesAcrossResize() {
        var resized=Jx3BankControlLayout.resized(source(),840,761);
        assertEquals(33,resized.number("Text_Title","Height",0));assertEquals(840,resized.number("Text_Title","Width",0));
        assertEquals(728,resized.number("Image_HBg","Height",0));assertEquals(668,resized.number("Image_TextureR","Left",0));
        assertEquals(758,resized.number("Image_Line","Width",0));assertEquals(30,resized.number("Image_Line","Height",0));
        assertEquals(589,resized.number("Image_Line_1","Width",0));assertEquals(31,resized.number("Image_Line_1","Height",0));
    }

    @Test void checkboxFontsUseEachStateAndNegativeValuesRetainTheTextScheme() {
        var layout=Jx3Layout.read(("[Root]\n._WndType=WndFrame\n"
                +"[Check]\n._Parent=Root\n._WndType=WndCheckBox\nUncheckFont=18\nCheckFont=71\nMouseOverFont=-1\nMouseDownFont=196\nDisableFont=161\n"
                +"[Text]\n._Parent=Check\nFontScheme=329\n").getBytes(StandardCharsets.UTF_8));
        assertEquals(18,Jx3ControlLayout.fontScheme(layout,"Check","Text","normal"));
        assertEquals(71,Jx3ControlLayout.fontScheme(layout,"Check","Text","checked"));
        assertEquals(329,Jx3ControlLayout.fontScheme(layout,"Check","Text","checked_hover"));
        assertEquals(196,Jx3ControlLayout.fontScheme(layout,"Check","Text","pressed"));
        assertEquals(161,Jx3ControlLayout.fontScheme(layout,"Check","Text","disabled"));
        assertEquals(329,layout.number("Text","FontScheme",0));
    }
}
