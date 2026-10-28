package com.ultimate_kevin.mirror_moon_engine.rpg;

import com.ultimate_kevin.mirror_moon_engine.rpg.model.UiSkinDefinition.Animation;
import java.util.List;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class Jx3AnimationTest {
    @Test void oneShotKeepsItsFinalFrameUntilTheExactEndAndThenHides(){
        var a=new Animation(List.of(new Animation.Frame("first",75),new Animation.Frame("last",75)));
        assertEquals("first",a.frameAt(0,1));assertEquals("last",a.frameAt(149,1));
        assertNull(a.frameAt(150,1));assertNull(a.frameAt(975,1));
    }
    @Test void finitePlaybackCompletesAllRequestedLoopsWhileOriginalInfinitePlaybackContinues(){
        var a=new Animation(List.of(new Animation.Frame("first",100),new Animation.Frame("last",100)));
        assertEquals("first",a.frameAt(200,2));assertEquals("last",a.frameAt(399,2));assertNull(a.frameAt(400,2));
        assertEquals("first",a.frameAt(400,-1));assertEquals("first",a.frameAt(-1,1));
    }
    @Test void originalFrameDurationsAreRespectedAndLoopWithoutSkippingTheLastFrame(){
        var a=new Animation(List.of(new Animation.Frame("first",100),new Animation.Frame("second",250),new Animation.Frame("last",50)));
        assertEquals("first",a.frameAt(99));assertEquals("second",a.frameAt(100));
        assertEquals("second",a.frameAt(349));assertEquals("last",a.frameAt(350));
        assertEquals("last",a.frameAt(399));assertEquals("first",a.frameAt(400));
        assertEquals("first",a.frameAt(-1));
    }
}
