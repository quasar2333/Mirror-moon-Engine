package com.ultimate_kevin.mirror_moon_engine.rpg;

import com.ultimate_kevin.mirror_moon_engine.rpg.model.UiSkinDefinition;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class Jx3FontProjectionTest {
    @Test void sourcePixelProjectionUsesTheSameHalfSizeOffsetForBothAxes() {
        var font = new UiSkinDefinition.OriginalFont();
        font.projectionSize = 1; assertEquals(.5f, font.projectionOffset());
        font.projectionSize = 2; assertEquals(1, font.projectionOffset());
        font.borderSize = 1; assertEquals(0, font.projectionOffset());
    }

    @Test void fixedOriginalProjectionRgbKeepsTheParentOpacity() {
        var font = new UiSkinDefinition.OriginalFont(); font.projectionColor = 0xFF333333;
        assertEquals(0xFF333333, font.projectionArgb(0xFFFFFFFF));
        assertEquals(0x80333333, font.projectionArgb(0x80FF0000));
        assertEquals(0xFF333333, font.projectionArgb(0x00FFFFFF));
        font.projectionColor = 0x80665544;
        assertEquals(0x40665544, font.projectionArgb(0x80FFFFFF));
    }
}
