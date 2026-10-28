package com.ultimate_kevin.mirror_moon_engine.rpg.client;

import java.nio.charset.StandardCharsets;
import java.util.List;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class Jx3BackpackGroupLayoutTest {
    private static Jx3Layout source(){
        String text="[Root]\n._WndType=WndFrame\n[Handle_Bag_Normal]\n._Parent=Root\nLeft=63\nTop=112\nRowSpacing=5\n"
                +"[Handle_Bag_Compact]\n._Parent=Root\nLeft=63\nTop=112\n[Handle_Mode]\nWidth=45\nHeight=45\n";
        for(int i=1;i<=2;i++)text+="[Handle_Bag"+i+"]\n._Parent=Handle_Bag_Normal\n"
                +"[Handle_Bag_Content"+i+"]\n._Parent=Handle_Bag"+i+"\nLeft=10\nTop=30\n"
                +"[Image_BgB"+i+"]\n._Parent=Handle_Bag"+i+"\n"
                +"[Image_Bg"+i+"_1]\n._Parent=Handle_Bag"+i+"\nWidth=120\nHeight=24\n"
                +"[Text_Bag"+i+"]\n._Parent=Handle_Bag"+i+"\nLeft=10\nWidth=81\nHeight=25\n"
                +"[Handle_ImgBg"+i+"]\n._Parent=Handle_Bag"+i+"\nLeft=-6\n"
                +"[Image_Check"+i+"]\n._Parent=Handle_Bag"+i+"\nWidth=20\nHeight=20\n";
        return Jx3Layout.read(text.getBytes(StandardCharsets.UTF_8));
    }

    @Test void normalBackpackUsesFortyThreePaddingFiveGapAndNoTrailingGap(){
        var f=Jx3BackpackGroupLayout.arrange(source(),594,false,List.of(60,32),List.of(true,true));
        assertEquals(11,f.content().columns());assertEquals(313,f.groups().get(0).bodyHeight());
        assertEquals(318,f.groups().get(1).y());assertEquals(496,f.content().height());
    }
    @Test void collapsedBackpackUsesFortyAndSkipsZeroCapacityGroups(){
        var f=Jx3BackpackGroupLayout.arrange(source(),594,false,List.of(60,0),List.of(false,true));
        assertEquals(40,f.content().height());assertEquals(1,f.groups().size());assertTrue(f.content().cells().isEmpty());
    }
    @Test void compactBackpackKeepsFortyFivePixelRowsWithoutBankCompactForty(){
        var f=Jx3BackpackGroupLayout.arrange(source(),594,true,List.of(60,32),List.of(true,true));
        assertEquals(405,f.content().height());assertEquals(45,f.content().cells().get(11).y());assertTrue(f.groups().isEmpty());
    }
    @Test void originalWidthRestoresThirteenthNormalColumn(){
        var f=Jx3BackpackGroupLayout.arrange(source(),680,false,List.of(60),List.of(true));
        assertEquals(13,f.content().columns());assertEquals(550,f.content().cells().get(12).x());
    }
    @Test void sourceCaptionHeaderAndRuntimeArrowPositionRemainFractional(){
        var p=Jx3BackpackGroupLayout.parts(source(),594,new Jx3BackpackGroupLayout.Group(0,0,313));
        assertEquals(new Jx3ControlLayout.Box(5,0,40.5,12.5),p.caption().half());
        assertEquals(new Jx3ControlLayout.Box(0,0,60,12),p.header().half());
        assertEquals(new Jx3ControlLayout.Box(-3,0,256,12.5),p.headerHit().half());
        assertEquals(244.5,p.arrow().half().x());assertEquals(1.5,p.arrow().half().y());
    }
    @Test void originalViewportUsesSixtyPixelBottomAndCompactTwoPixelExtraWidth(){
        assertEquals(new Jx3ControlLayout.Box(31.5,56,256,226),Jx3BackpackGroupLayout.viewport(source(),594,624,false).half());
        assertEquals(257,Jx3BackpackGroupLayout.viewport(source(),594,624,true).half().width());
    }
}
