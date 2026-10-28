package com.ultimate_kevin.mirror_moon_engine.rpg.client;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.network.chat.Style;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class Jx3CaptionTextTest {
    @Test void spacingContributesOnlyBetweenVisibleGlyphs() {
        var text = Jx3CaptionText.layout("唐侠 · 7.9尺", 4, glyph -> 3.5);
        assertEquals(9, text.glyphs().size());
        assertEquals(0, text.glyphs().get(0).x());
        assertEquals(5.5, text.glyphs().get(1).x());
        assertEquals(9 * 3.5 + 8 * 2, text.width());
    }

    @Test void emptyAndSingleGlyphHaveNoAdditionalGap() {
        assertEquals(0, Jx3CaptionText.layout("", 4, glyph -> 7).width());
        assertEquals(7, Jx3CaptionText.layout("唐", 4, glyph -> 7).width());
    }

    @Test void zeroSpacingPreservesFractionalAdvancesForCentering() {
        var text = Jx3CaptionText.layout("唐侠", 0, glyph -> 3.25);
        assertEquals(6.5, text.width());
        assertEquals(-3.25, -text.width() / 2);
        assertEquals(3.25, text.glyphs().get(1).x());
    }

    @Test void formattingCodesDoNotCountAsGlyphsOrSpacing() {
        var text = Jx3CaptionText.layout("\u00a7a唐\u00a7r侠", 2, glyph -> 6);
        assertEquals(2, text.glyphs().size());
        assertEquals(13, text.width());
        assertEquals(0x55FF55, text.glyphs().get(0).style().getColor().getValue());
        assertEquals(Style.EMPTY, text.glyphs().get(1).style());
    }

    @Test void supplementaryCodepointsUseOneGlyphAndOutlineOverridesBodyColor() {
        var text = Jx3CaptionText.layout("\u00a7c\ud83d\ude00侠", 1, glyph -> 6);
        assertEquals(2, text.glyphs().size());
        assertEquals(12.5, text.width());
        var colors = new ArrayList<Integer>();
        text.glyphs().get(0).outlined(0xFF3C3C3C).accept((index, style, point) -> {
            colors.add(style.getColor().getValue());
            assertEquals(0x1F600, point);
            return true;
        });
        assertEquals(List.of(0x3C3C3C), colors);
        assertEquals(0xFF5555, text.glyphs().get(0).style().getColor().getValue());
    }

    @Test void undefinedSpacingAndAdvancesAreRejected() {
        assertThrows(IllegalArgumentException.class, () -> Jx3CaptionText.layout("唐", -1, glyph -> 6));
        assertThrows(IllegalArgumentException.class, () -> Jx3CaptionText.layout("唐", 5, glyph -> 6));
        assertThrows(IllegalArgumentException.class, () -> Jx3CaptionText.layout("唐", 0, glyph -> Double.NaN));
        assertThrows(IllegalArgumentException.class, () -> Jx3CaptionText.layout("唐", 0, glyph -> -1));
    }
}
