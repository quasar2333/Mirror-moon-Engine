package com.ultimate_kevin.mirror_moon_engine.rpg.client;

import java.util.ArrayList;
import java.util.List;
import java.util.function.BiFunction;
import java.util.function.ToDoubleFunction;

/** KItemText horizontal multiline rules in the half-size source canvas. */
final class Jx3TextFlow {
    record Flow(List<Jx3TextLine.Fitted> rows, double lineHeight, double rowSpacing, boolean truncated) {
        double height() { return rows.isEmpty() ? 0 : rows.size() * lineHeight + (rows.size() - 1) * rowSpacing; }
    }

    private Jx3TextFlow() {}

    static Flow horizontal(String value, double width, double height, double fontHeight, double rowSpacing,
                           boolean showAll, boolean autoEtc, BiFunction<String, Integer, String> head,
                           ToDoubleFunction<String> measure) {
        for (double number : new double[]{width, height, fontHeight, rowSpacing})
            if (!Double.isFinite(number)) throw new IllegalArgumentException("Invalid text flow geometry");
        if (fontHeight <= 0) throw new IllegalArgumentException("Invalid text flow font height");
        double lineHeight = nearestSource(fontHeight), spacing = nearestSource(rowSpacing);
        var rows = new ArrayList<Jx3TextLine.Fitted>();
        int at = 0;
        while (at < value.length()) {
            int newline = value.indexOf('\n', at);
            int end = newline < 0 ? value.length() : newline;
            String remaining = value.substring(at, end);
            var fitted = Jx3TextLine.fit(remaining, width, false, false,
                    limit -> head.apply(remaining, limit), measure);
            String visible = fitted.text();
            // The source only permits an empty fitted row when consuming an explicit LF.
            if (visible.isEmpty() && !remaining.isEmpty()) break;
            int consumed = visible.length();
            boolean consumeNewline = at + consumed == end && newline >= 0;
            if (consumed < remaining.length() && closingPunctuation(remaining.codePointAt(consumed))) {
                int next = consumed + Character.charCount(remaining.codePointAt(consumed));
                visible = remaining.substring(0, next);
                consumed = next;
            }
            rows.add(new Jx3TextLine.Fitted(visible, nearestSource(measure.applyAsDouble(visible))));
            at += consumed;
            if (consumeNewline) at++;
            // KGUI appends the current row before deciding whether another row fits.
            double nextBottom = (rows.size() + 1) * lineHeight + rows.size() * spacing;
            if (!showAll && nextBottom - height > .05) break;
        }
        boolean truncated = at < value.length();
        if (truncated && autoEtc && !rows.isEmpty()) {
            int last = rows.size() - 1;
            var row = rows.get(last);
            String text = row.text();
            if (!text.isEmpty()) text = text.substring(0, text.offsetByCodePoints(text.length(), -1));
            rows.set(last, new Jx3TextLine.Fitted(text + "\u2026", row.alignmentWidth()));
        }
        return new Flow(List.copyOf(rows), lineHeight, spacing, truncated);
    }

    private static double nearestSource(double value) { return Math.floor(value * 2 + .5) * .5; }

    static boolean closingPunctuation(int codepoint) {
        return switch (codepoint) {
            case '!', '%', ')', ',', '.', ':', '>', '?', ']', '}',
                    0x2014, 0x2019, 0x201D, 0x2026, 0x3001, 0x3002, 0x300B, 0x3011,
                    0xFF01, 0xFF05, 0xFF09, 0xFF0C, 0xFF1A, 0xFF1F, 0xFF3D, 0xFF5D -> true;
            default -> false;
        };
    }
}
