package com.ultimate_kevin.mirror_moon_engine.rpg.client;

import java.nio.charset.StandardCharsets;
import java.util.List;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class Jx3BankGroupLayoutTest {
    private static Jx3Layout source() {
        return Jx3Layout.read(("[Root]\n._WndType=WndFrame\n"
                +"[WndScroll_Bag]\n._Parent=Root\nLeft=63\nTop=112\n"
                +"[Handle_Bag]\n._Parent=WndScroll_Bag\nRowSpacing=5\n"
                +"[Handle_Normal_Mod]\n._Parent=Handle_Bag\n"
                +"[Handle_Bag_Content]\n._Parent=Handle_Normal_Mod\nLeft=10\nTop=30\nRowSpacing=0\n"
                +"[Handle_Mode]\n._Parent=Handle_Bag_Content\nWidth=45\nHeight=45\n"
                +"[Handle_Compact_Mod]\n._Parent=Handle_Bag\nWidth=45\nHeight=40\n"
                +"[Image_BgBag]\n._Parent=Handle_Normal_Mod\nWidth=718\nHeight=166\n"
                +"[Handle_ImgBg]\n._Parent=Handle_Normal_Mod\nLeft=-6\nTop=0\n"
                +"[Image_Bg1]\n._Parent=Handle_ImgBg\nLeft=6\nTop=0\nWidth=718\nHeight=24\n"
                +"[Text_Bag]\n._Parent=Handle_Normal_Mod\nLeft=10\nTop=0\nWidth=81\nHeight=25\n"
                +"[Image_Check1]\n._Parent=Handle_Normal_Mod\nLeft=695\nTop=0\nWidth=20\nHeight=20\n").getBytes(StandardCharsets.UTF_8));
    }

    @Test void bankAddsThirtyFiveRatherThanTheBackpackPaddingAndHasNoTrailingGap() {
        var flow=Jx3BankGroupLayout.arrange(source(),594,false,List.of(60,32),List.of(true,true));
        assertEquals(11,flow.content().columns());assertEquals(305,flow.groups().get(0).bodyHeight());
        assertEquals(310,flow.groups().get(1).y());assertEquals(480,flow.content().height());
        var first=flow.content().cells().stream().filter(c->c.bag()==1&&c.index()==0).findFirst().orElseThrow();
        assertEquals(10,first.x());assertEquals(340,first.y());
    }

    @Test void collapsedBankGroupsKeepThirtyFivePixelsAndOnlyTheFivePixelIntergroupGap() {
        var flow=Jx3BankGroupLayout.arrange(source(),594,false,List.of(60,0,32),List.of(false,true,true));
        assertEquals(35,flow.groups().get(0).bodyHeight());assertEquals(40,flow.groups().get(1).y());
        assertEquals(210,flow.content().height());assertTrue(flow.content().cells().stream().allMatch(c->c.bag()==2));
        assertEquals(70,flow.content().cells().get(0).y());
    }

    @Test void compactRowsUseFortyPixelHandlesAndFivePixelRowSpacing() {
        var flow=Jx3BankGroupLayout.arrange(source(),594,true,List.of(60,32),List.of(true,false));
        assertEquals(60,flow.content().cells().size());assertEquals(45,flow.content().cells().get(11).y());
        assertEquals(265,flow.content().height());assertTrue(flow.groups().isEmpty());
    }

    @Test void sourceWidthNinetyFivePixelExclusionPreservesTheThirteenthColumn() {
        var flow=Jx3BankGroupLayout.arrange(source(),680,false,List.of(60),List.of(true));
        assertEquals(13,flow.content().columns());assertEquals(550,flow.content().cells().get(12).x());
        assertEquals(30,flow.content().cells().get(12).y());assertEquals(75,flow.content().cells().get(13).y());
    }

    @Test void childOffsetsAndOddCaptionHeightStayFractionalInTheHalfSizeCanvas() {
        var parts=Jx3BankGroupLayout.parts(source(),594,new Jx3BankGroupLayout.Group(0,0,305));
        assertEquals(new Jx3ControlLayout.Box(0,0,256,152.5),parts.background().half());
        assertEquals(new Jx3ControlLayout.Box(0,0,256,12),parts.header().half());
        assertEquals(new Jx3ControlLayout.Box(5,0,40.5,12.5),parts.caption().half());
        assertEquals(-3,parts.headerHit().half().x());
        assertEquals(276,parts.arrow().half().x()+31.5);assertEquals(10,parts.arrow().half().height());
    }

    @Test void compactCounterUsesNativeRightBottomTextExtentsInsteadOfTheOldSeventeenPixelOffset() {
        var icon=new Jx3ControlLayout.Box(4,40,22,22);
        var text=Jx3BankGroupLayout.counter(icon,11.25,8.5);
        assertEquals(new Jx3ControlLayout.Box(14.75,53.5,11.25,8.5),text);
        assertTrue(text.y()+text.height()<63,"Counter must not overlap the next46px source bag position");
    }

    @Test void longCounterKeepsTheOriginalFullTextAndRightEdgeWithoutShrinkingItsFont() {
        var icon=new Jx3ControlLayout.Box(4,63,22,22);
        var text=Jx3BankGroupLayout.counter(icon,28.25,8.5);
        assertEquals(26,text.x()+text.width());assertEquals(85,text.y()+text.height());
        assertEquals(28.25,text.width());assertEquals(8.5,text.height());
    }
}
