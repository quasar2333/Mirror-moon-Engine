package com.ultimate_kevin.mirror_moon_engine.rpg.client;

import java.nio.charset.StandardCharsets;
import java.util.List;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class Jx3BackpackFitTest {
    private static Jx3Layout source(){
        String text="[Root]\n._WndType=WndFrame\n[Handle_Bag_Normal]\n._Parent=Root\nLeft=63\nTop=112\nRowSpacing=5\n"
                +"[Handle_Bag_Compact]\n._Parent=Root\nLeft=63\nTop=112\n[Handle_Mode]\nWidth=45\nHeight=45\n";
        for(int i=1;i<=6;i++)text+="[Handle_Bag"+i+"]\n._Parent=Handle_Bag_Normal\n"
                +"[Handle_Bag_Content"+i+"]\n._Parent=Handle_Bag"+i+"\nLeft=10\nTop=30\n";
        return Jx3Layout.read(text.getBytes(StandardCharsets.UTF_8));
    }
    @Test void normalCorrectionPreservesOddOriginalPixelWidth(){
        assertEquals(new Jx3BackpackFit.Size(683,624),Jx3BackpackFit.correct(source(),new Jx3BackpackFit.Size(680,900),false,List.of(60),List.of(true)));
    }
    @Test void compactCorrectionUsesItsOwnEightyPixelOverhead(){
        assertEquals(new Jx3BackpackFit.Size(665,624),Jx3BackpackFit.correct(source(),new Jx3BackpackFit.Size(680,900),true,List.of(60),List.of(true)));
    }
    @Test void maximumGrowsHeightInTwentyTwoPixelStepsBeforeWidening(){
        var size=Jx3BackpackFit.maximum(source(),new Jx3BackpackFit.Size(594,624),1920,1080,false,List.of(60,32),List.of(true,true));
        assertEquals(new Jx3BackpackFit.Size(594,668),size);
        assertFalse(Jx3BackpackFit.scrolls(source(),size,false,List.of(60,32),List.of(true,true)));
    }
    @Test void resizeDoesNotGrowHeightWhenScrollbarWasAlreadyHidden(){
        assertEquals(new Jx3BackpackFit.Size(800,624),Jx3BackpackFit.update(source(),new Jx3BackpackFit.Size(594,624),800,900,false,List.of(60),List.of(true)));
    }
    @Test void widthAndHeightLimitsDifferBetweenNormalAndCompact(){
        var before=new Jx3BackpackFit.Size(594,624);
        assertEquals(new Jx3BackpackFit.Size(594,624),Jx3BackpackFit.update(source(),before,1,1,false,List.of(60),List.of(true)));
        assertEquals(new Jx3BackpackFit.Size(575,624),Jx3BackpackFit.update(source(),before,1,1,true,List.of(60),List.of(true)));
        assertEquals(1124,Jx3BackpackFit.update(source(),before,9999,900,false,List.of(60),List.of(true)).width());
    }
    @Test void compactFitKeepsFoldedGroupsOutOfItsContent(){
        var capacities=List.of(60,32,32);var open=List.of(true,false,false);
        assertFalse(Jx3BackpackFit.scrolls(source(),new Jx3BackpackFit.Size(575,624),true,capacities,open));
        assertTrue(Jx3BackpackFit.scrolls(source(),new Jx3BackpackFit.Size(575,624),true,capacities,List.of(true,true,true)));
    }
}
