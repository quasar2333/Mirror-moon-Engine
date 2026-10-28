package com.ultimate_kevin.mirror_moon_engine.rpg.model;

/** WndScroll's source-pixel viewport over variable-height original Handle children. */
public final class Jx3ScrollGroup {
    private final int[] edges;
    private final int viewHeight, stepLength, position;

    public Jx3ScrollGroup(int[] heights, int viewHeight, int stepLength) {
        if (viewHeight < 0 || stepLength < 1) throw new IllegalArgumentException("Invalid scroll viewport");
        edges = new int[heights.length + 1];
        long total = 0;
        for (int i = 0; i < heights.length; i++) {
            if (heights[i] < 1) throw new IllegalArgumentException("Invalid original item height");
            total += heights[i];
            if (total + stepLength > Integer.MAX_VALUE) throw new IllegalArgumentException("Scroll extent overflow");
            edges[i + 1] = (int) total;
        }
        this.viewHeight = Math.min(viewHeight, (int) total);
        this.stepLength = stepLength;
        position = 0;
    }

    private Jx3ScrollGroup(Jx3ScrollGroup source, int position) {
        edges = source.edges;
        viewHeight = source.viewHeight;
        stepLength = source.stepLength;
        this.position = Math.max(0, Math.min(source.maximum(), position));
    }

    public int size() { return edges.length - 1; }
    public int totalHeight() { return edges[edges.length - 1]; }
    public int viewHeight() { return viewHeight; }
    public int position() { return position; }
    public int sourceOffset() { return position * stepLength; }
    public int maximum() { return (int) (((long) totalHeight() - viewHeight + stepLength - 1) / stepLength); }
    public int rowHeight(int index) { return edges[index + 1] - edges[index]; }
    public int rowTop(int index) { return edges[index] - sourceOffset(); }
    public Jx3ScrollGroup atStep(int step) { return new Jx3ScrollGroup(this, step); }

    public int rowAt(double sourceY) {
        if (sourceY < 0 || sourceY >= viewHeight) return -1;
        double contentY = sourceY + sourceOffset();
        int low = 0, high = size();
        while (low < high) {
            int middle = (low + high) >>> 1;
            if (edges[middle + 1] <= contentY) low = middle + 1;
            else high = middle;
        }
        return low < size() ? low : -1;
    }

    public boolean visible(int index) {
        return rowTop(index) < viewHeight && rowTop(index) + rowHeight(index) > 0;
    }
}
