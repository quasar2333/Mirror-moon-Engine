package com.ultimate_kevin.mirror_moon_engine.rpg;

import com.ultimate_kevin.mirror_moon_engine.rpg.model.HudLayout;
import com.ultimate_kevin.mirror_moon_engine.rpg.model.Jx3Viewport;
import com.ultimate_kevin.mirror_moon_engine.rpg.model.SkillCodec;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class Jx3ViewportTest {
    @Test void retinaAndFractionalDpiKeepWindowsAndGlyphsTheSameLogicalSize() {
        for (double dpi : new double[] {1, 1.25, 1.5, 2}) {
            for (double gui : new double[] {1, 2, 3, 4}) {
                var viewport = Jx3Viewport.of((int) Math.ceil(1440 * dpi / gui),
                        (int) Math.ceil(900 * dpi / gui), 1, gui, dpi);
                assertEquals(960, 480 * viewport.scale() * gui / dpi, 1e-9);
                assertEquals(16, 8 * viewport.scale() * gui / dpi, 1e-9);
                assertEquals(23, viewport.local(viewport.screen(23)), 1e-9);
                assertTrue(viewport.screen(new HudLayout.Rect(10, 12, 23, 23, 1))
                        .contains(viewport.screen(20), viewport.screen(22)));
            }
        }
    }

    @Test void highDensityScaleIsRejectedWhenItCannotMapPointerCoordinates() {
        for (double dpi : new double[] {0, -1, Double.NaN, Double.POSITIVE_INFINITY})
            assertThrows(IllegalArgumentException.class, () -> Jx3Viewport.of(720, 450, 1, 2, dpi));
    }

    @Test void oversizedFixedPanelFitsSmallRetinaWindowWithoutChangingPreferredScale() {
        var preferred = Jx3Viewport.of(480, 300, 1.25, 4, 2);
        var fitted = preferred.fitCanvas(480, 300, 389, 254);
        assertTrue(389 * fitted.scale() <= 480);
        assertTrue(254 * fitted.scale() <= 300);
        assertEquals(1.25, preferred.scale());
        assertEquals(80, fitted.local(fitted.screen(80)), 1e-9);
        assertEquals(preferred, preferred.fitCanvas(480, 300, 300, 200));
    }

    @Test void minecraftGuiScaleDoesNotChangeOriginalWindowOrGlyphSize() {
        var guiTwo = Jx3Viewport.of(960, 540, .75, 2);
        var guiFour = Jx3Viewport.of(480, 270, .75, 4);
        assertEquals(192 * guiTwo.scale() * 2, 192 * guiFour.scale() * 4, 1e-9);
        assertEquals(8 * guiTwo.scale() * 2, 8 * guiFour.scale() * 4, 1e-9);
        assertEquals(guiTwo.width(), guiFour.width());
        assertEquals(guiTwo.height(), guiFour.height());
    }

    @Test void nativePointerReturnsToTheDrawnSlotAcrossResolutions() {
        for (int[] size : new int[][] {{480, 270}, {320, 200}, {960, 540}, {688, 768}}) {
            for (double scale : new double[] {.5, .8, 1, 2}) {
                var viewport = Jx3Viewport.of(size[0], size[1], scale, 3);
                double slotX = 104.5, slotY = 68.25;
                assertEquals(slotX, viewport.local(viewport.screen(slotX)), 1e-9);
                assertEquals(slotY, viewport.local(viewport.screen(slotY)), 1e-9);
                var nativeBounds = viewport.screen(new HudLayout.Rect(92, 56, 24, 24, 1));
                assertTrue(nativeBounds.contains(viewport.screen(slotX), viewport.screen(slotY)));
            }
        }
    }

    @Test void oldSavedLayoutsReceiveTheReadableDefaultAndKeepTheirPositions() {
        var layout = SkillCodec.GSON.fromJson("{\"backpackX\":0.32,\"characterX\":0.18,\"jx3LayoutVersion\":4}", HudLayout.class);
        layout.validate();
        assertEquals(1, layout.uiScale);
        assertEquals(.32, layout.backpackX);
        assertEquals(.18, layout.characterX);
        assertEquals(4, layout.jx3LayoutVersion);
        assertTrue(layout.targetMarkerNpc && layout.targetMarkerPlayer && layout.targetFacingEnemy && layout.targetFacingOther);
        assertEquals(60, layout.targetFacingAngle); assertEquals(255, layout.targetFacingAlpha);
        assertEquals(1, layout.targetFacingScale); assertFalse(layout.targetFacingHollow);
    }

    @Test void savedSelectionSwitchesRemainIndependentOfTheExistingLine() {
        var layout = SkillCodec.GSON.fromJson("{\"targetMarkerNpc\":false,\"targetMarkerPlayer\":true,\"targetFacingEnemy\":false,\"targetFacingOther\":true,\"targetLine\":true}", HudLayout.class);
        layout.validate();
        var saved = SkillCodec.GSON.fromJson(SkillCodec.GSON.toJson(layout), HudLayout.class);
        assertFalse(saved.targetMarkerNpc); assertTrue(saved.targetMarkerPlayer);
        assertFalse(saved.targetFacingEnemy); assertTrue(saved.targetFacingOther); assertTrue(saved.targetLine);
        saved.reset();
        assertTrue(saved.targetMarkerNpc && saved.targetMarkerPlayer && saved.targetFacingEnemy && saved.targetFacingOther);
    }

    @Test void invalidSavedScaleIsRejectedBeforeRendering() {
        for (double scale : new double[] {Double.NaN, Double.POSITIVE_INFINITY, 0, .49, 2.01}) {
            var layout = new HudLayout();
            layout.uiScale = scale;
            assertThrows(IllegalArgumentException.class, layout::validate);
        }
    }

    @Test void originalPixelSizesStayConstantWhenTheFramebufferGetsTallerOrWider() {
        for (int[] size : new int[][] {{1920,1080},{1920,1200},{2560,1440},{1280,720}}) {
            for (int guiScale : new int[] {1,2,3,4}) {
                var viewport = Jx3Viewport.of((int)Math.ceil(size[0]/(double)guiScale),
                        (int)Math.ceil(size[1]/(double)guiScale), .75, guiScale);
                assertEquals(720, 480 * viewport.scale() * guiScale, 1e-9);
                assertEquals(33.75, 22.5 * viewport.scale() * guiScale, 1e-9);
                assertEquals(12, 8 * viewport.scale() * guiScale, 1e-9);
            }
        }
        assertThrows(IllegalArgumentException.class, () -> Jx3Viewport.of(640,480,.75,0));
        assertThrows(IllegalArgumentException.class, () -> Jx3Viewport.of(640,480,.75,Double.NaN));
    }
    @Test void facingSettingsRoundTripWithoutChangingLineOrSelectionSwitches() {
        var layout = new HudLayout();
        layout.targetFacingAngle = 90; layout.targetFacingAlpha = 128;
        layout.targetFacingScale = 1.25; layout.targetFacingHollow = true; layout.targetLine = false;
        var saved = SkillCodec.GSON.fromJson(SkillCodec.GSON.toJson(layout), HudLayout.class);
        saved.validate();
        assertEquals(90, saved.targetFacingAngle); assertEquals(128, saved.targetFacingAlpha);
        assertEquals(1.25, saved.targetFacingScale); assertTrue(saved.targetFacingHollow);
        assertFalse(saved.targetLine); assertTrue(saved.targetFacingEnemy && saved.targetFacingOther);
        saved.reset();
        assertEquals(60, saved.targetFacingAngle); assertEquals(255, saved.targetFacingAlpha);
        assertEquals(1, saved.targetFacingScale); assertFalse(saved.targetFacingHollow);
    }
    @Test void unsupportedFacingAnglesAndInvalidOpacityOrScaleAreRejected() {
        for (int angle : new int[]{0, 45, 181}) {
            var layout = new HudLayout(); layout.targetFacingAngle = angle;
            assertThrows(IllegalArgumentException.class, layout::validate);
        }
        for (int alpha : new int[]{-1, 256}) {
            var layout = new HudLayout(); layout.targetFacingAlpha = alpha;
            assertThrows(IllegalArgumentException.class, layout::validate);
        }
        for (double scale : new double[]{Double.NaN, Double.POSITIVE_INFINITY, .49, 2.01}) {
            var layout = new HudLayout(); layout.targetFacingScale = scale;
            assertThrows(IllegalArgumentException.class, layout::validate);
        }
    }
}
