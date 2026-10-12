package com.ultimate_kevin.mirror_moon_engine.rpg;

import com.ultimate_kevin.mirror_moon_engine.rpg.model.Jx3Anchor;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class Jx3AnchorTest {
    @Test void originalOffsetsStayFixedWhileViewportSizeChanges() {
        var player=Jx3Anchor.parse("TOPLEFT,TOPLEFT,5,13");
        assertEquals(new Jx3Anchor.Position(3,7),player.position(420,240,199,60,0,.5));
        assertEquals(new Jx3Anchor.Position(3,7),player.position(640,360,199,60,0,.5));
        var chat=Jx3Anchor.parse("BOTTOMLEFT,BOTTOMLEFT,5,-150");
        assertEquals(new Jx3Anchor.Position(3,82),chat.position(420,240,188,83,19,.5));
        assertEquals(new Jx3Anchor.Position(3,202),chat.position(640,360,188,83,19,.5));
    }
    @Test void limitedViewportBoundsPreserveUsableInputAndRestoreExactOriginalOffsetAfterGrowing() {
        var target=Jx3Anchor.parse("TOPLEFT,TOPLEFT,480,13");
        assertEquals(new Jx3Anchor.Position(221,7),target.position(420,240,199,60,0,.5));
        assertEquals(new Jx3Anchor.Position(240,7),target.position(480,300,199,60,0,.5));
        var bottom=Jx3Anchor.parse("BOTTOMLEFT,BOTTOMLEFT,0,0");
        assertEquals(new Jx3Anchor.Position(0,138),bottom.position(420,240,188,83,19,.5));
    }
    @Test void unverifiedNamesInvalidCountsAndUnboundedCoordinatesAreRejected() {
        assertThrows(IllegalArgumentException.class,()->Jx3Anchor.parse("CENTER,CENTER,0,0"));
        assertThrows(IllegalArgumentException.class,()->Jx3Anchor.parse("TOPLEFT,TOPLEFT,1"));
        assertThrows(IllegalArgumentException.class,()->Jx3Anchor.parse("TOPLEFT,TOPLEFT,2147483647,0"));
    }
}
