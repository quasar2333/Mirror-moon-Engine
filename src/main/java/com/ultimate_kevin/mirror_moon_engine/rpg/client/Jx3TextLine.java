package com.ultimate_kevin.mirror_moon_engine.rpg.client;

import java.util.function.IntFunction;
import java.util.function.ToDoubleFunction;

/** Original horizontal, single-line Text fitting; coordinates use the half-size source canvas. */
final class Jx3TextLine {
    record Fitted(String text, double alignmentWidth) {}
    private Jx3TextLine() {}

    static Fitted fit(String value, double width, boolean showAll, boolean autoEtc,
                      IntFunction<String> head, ToDoubleFunction<String> measure) {
        if (!Double.isFinite(width)) throw new IllegalArgumentException("Invalid text width");
        if (showAll) return new Fitted(value, measure.applyAsDouble(value));
        if (width <= 0) return new Fitted("", 0);
        String visible = head.apply((int) Math.min(Integer.MAX_VALUE, Math.ceil(width)));
        if (!visible.isEmpty() && Character.isHighSurrogate(visible.charAt(visible.length() - 1)))
            visible = visible.substring(0, visible.length() - 1);
        while (!visible.isEmpty() && measure.applyAsDouble(visible) > width)
            visible = withoutLast(visible);
        double measured = measure.applyAsDouble(visible);
        // KGUI first aligns the fitted prefix, then replaces its last glyph with U+2026.
        if (autoEtc && !visible.isEmpty() && visible.length() < value.length())
            visible = withoutLast(visible) + "\u2026";
        return new Fitted(visible, measured);
    }

    private static String withoutLast(String value) {
        return value.substring(0, value.offsetByCodePoints(value.length(), -1));
    }

    static float origin(float start, float size, double textSize, int alignment) {
        double gap = size - textSize;
        double offset = alignment == 1 ? gap * .5 : alignment == 2 ? gap : 0;
        return (float) (Math.floor((start + offset) * 2) * .5);
    }
}
