package com.ultimate_kevin.mirror_moon_engine.rpg.client;

import java.util.List;
import java.util.function.ToDoubleFunction;

/** Original horizontal glyph gaps, measured in the half-size source canvas. */
final class Jx3TextSpacing {
    private Jx3TextSpacing() {}

    static double sourceGap(double sourcePixels) {
        if (!Double.isFinite(sourcePixels)) throw new IllegalArgumentException("Invalid source font spacing");
        return Math.floor(sourcePixels + .5) * .5;
    }

    static double width(double advance, int glyphs, double gap) {
        if (!Double.isFinite(advance) || !Double.isFinite(gap) || glyphs < 0)
            throw new IllegalArgumentException("Invalid glyph spacing metrics");
        return advance + Math.max(0, glyphs - 1) * gap;
    }

    static String prefix(String value, double width, List<Integer> glyphEnds, ToDoubleFunction<String> measure) {
        if (!Double.isFinite(width)) throw new IllegalArgumentException("Invalid glyph spacing width");
        int end = 0;
        for (int next : glyphEnds) {
            if (next <= end || next > value.length()) throw new IllegalArgumentException("Invalid glyph boundary");
            if (measure.applyAsDouble(value.substring(0, next)) > width) break;
            end = next;
        }
        return value.substring(0, end);
    }
}
