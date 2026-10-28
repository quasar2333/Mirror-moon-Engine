package com.ultimate_kevin.mirror_moon_engine.rpg.client.font;

import com.ultimate_kevin.mirror_moon_engine.rpg.model.Jx3Viewport;

/** Raster resolution is independent of hinted layout metrics and bounded by the 256px atlas. */
public final class Jx3GlyphResolution {
    private Jx3GlyphResolution() {}

    public static float preferred(double displayPixels) {
        if(!Double.isFinite(displayPixels)||displayPixels<=0)throw new IllegalArgumentException("Invalid display pixel density");
        return (float)Math.min(8,Math.max(4,Math.ceil(2*Jx3Viewport.MAX_UI_SCALE*displayPixels)));
    }

    public static float bounded(float requested,float nativeSize,double outlineSpanInEm) {
        if(!Float.isFinite(requested)||requested<1||requested>8||!Float.isFinite(nativeSize)||nativeSize<1||nativeSize>128
                ||!Double.isFinite(outlineSpanInEm)||outlineSpanInEm<=0)
            throw new IllegalArgumentException("Invalid glyph raster envelope");
        // The source supports border radii0..4. Their full padding is four canvas units.
        // Reserve two more physical pixels for hinted/rounded bitmap bounds and atlas padding.
        int safe=(int)Math.floor(254/(nativeSize*.5*outlineSpanInEm+4));
        if(safe<1)throw new IllegalArgumentException("Original font cannot fit its glyph atlas");
        return Math.min(requested,safe);
    }
}
