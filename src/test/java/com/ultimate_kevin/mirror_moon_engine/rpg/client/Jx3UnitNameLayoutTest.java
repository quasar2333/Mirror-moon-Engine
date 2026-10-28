package com.ultimate_kevin.mirror_moon_engine.rpg.client;

import java.nio.charset.StandardCharsets;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class Jx3UnitNameLayoutTest {
    private static Jx3Layout source() {
        return Jx3Layout.read("""
                [Target]
                ._WndType=WndFrame
                [Handle_Name]
                ._WndType=Handle
                ._Parent=Target
                Left=86
                Top=22
                Width=210
                Height=18
                HandleType=3
                HAlign=1
                VAlign=1
                ContentVAlign=1
                """.getBytes(StandardCharsets.US_ASCII));
    }

    @Test void autosizedNameKeepsItsWidthWhenWiderThanItsParent() {
        var box=Jx3UnitNameLayout.target(source(),144,9);
        assertEquals(144,box.width());
        assertEquals(23.5,box.x());
        assertEquals(11,box.y());
        assertEquals(95.5,box.x()+box.width()*.5);
    }

    @Test void fractionalTextExtentIsCenteredBeforeGlyphRasterSnapping() {
        var box=Jx3UnitNameLayout.target(source(),81.25,8.5);
        assertEquals(54.875,box.x());
        assertEquals(11.25,box.y());
        assertEquals(81.25,box.width());
        assertEquals(8.5,box.height());
    }
}
