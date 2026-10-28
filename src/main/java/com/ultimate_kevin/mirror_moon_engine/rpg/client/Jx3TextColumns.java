package com.ultimate_kevin.mirror_moon_engine.rpg.client;

/** KItemText vertical column origins, in the half-size source canvas. */
final class Jx3TextColumns {
    private Jx3TextColumns() {}

    static Jx3TextFlow.Flow flow(String value, double width, double height, double columnWidth, double spacing,
                                 boolean showAll, boolean autoEtc,
                                 java.util.function.BiFunction<String,Integer,String> head,
                                 java.util.function.ToDoubleFunction<String> measure) {
        return Jx3TextFlow.horizontal(value,height,width,columnWidth,spacing,showAll,autoEtc,head,measure);
    }

    static float x(float start, float width, Jx3TextFlow.Flow columns, int alignment,
                   boolean leftToRight, int index) {
        if (index < 0 || index >= columns.rows().size()) throw new IllegalArgumentException("Invalid text column");
        double block = columns.height();
        double right = start + (alignment == 1 ? (width + block) * .5 : alignment == 2 ? width : block);
        right = Math.floor(right * 2) * .5;
        double step = columns.lineHeight() + columns.rowSpacing();
        // The original VertLtoR branch starts one column width beyond the mirrored left origin.
        return (float) (leftToRight ? right - (columns.rows().size() - 1 - index) * step
                : right - columns.lineHeight() - index * step);
    }
}
