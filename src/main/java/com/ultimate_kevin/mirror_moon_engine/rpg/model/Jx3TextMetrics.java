package com.ultimate_kevin.mirror_moon_engine.rpg.model;

/** Snap text after the complete canvas transform, rather than rounding its design coordinates. */
public final class Jx3TextMetrics {
    private Jx3TextMetrics() {}

    public static float snap(float coordinate, float scale, float translation, double guiPixelScale) {
        if (!Float.isFinite(scale) || scale == 0 || !Double.isFinite(guiPixelScale) || guiPixelScale <= 0)
            return coordinate;
        double physical = (coordinate * (double) scale + translation) * guiPixelScale;
        return (float) ((Math.round(physical) / guiPixelScale - translation) / scale);
    }

    public static float baselineOrigin(float coordinate, float ascent, float baseline,
                                       float scale, float translation, double guiPixelScale) {
        if (!Float.isFinite(ascent) || !Float.isFinite(baseline) || ascent <= 0 || baseline <= 0)
            return snap(coordinate, scale, translation, guiPixelScale);
        return snap(coordinate + baseline, scale, translation, guiPixelScale) - ascent;
    }
}
