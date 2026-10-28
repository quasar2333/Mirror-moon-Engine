package com.ultimate_kevin.mirror_moon_engine.rpg.model;

/** Original WndScroll step units over a clipped, fixed-height Handle item group. */
public record Jx3PixelScroll(int rows, int pageRows, int rowHeight, int stepLength, int position) {
    // KWndScroll constructor 0x1800d77ef; menu INI does not override the step length.
    public static final int DEFAULT_STEP_LENGTH = 10;

    public Jx3PixelScroll {
        if (rows < 1 || pageRows < 1 || pageRows > rows || rowHeight < 1 || stepLength < 1
                || (long) rows * rowHeight + stepLength > Integer.MAX_VALUE) {
            throw new IllegalArgumentException("Invalid original pixel scroll extent");
        }
        int maximum = (int) (((long) (rows - pageRows) * rowHeight + stepLength - 1) / stepLength);
        position = Math.max(0, Math.min(maximum, position));
    }

    public int maximum() { return (int) (((long) (rows - pageRows) * rowHeight + stepLength - 1) / stepLength); }
    public int sourceOffset() { return position * stepLength; }
    public int viewHeight() { return pageRows * rowHeight; }
    public int firstRow() { return Math.min(rows, sourceOffset() / rowHeight); }
    public int lastRowExclusive() { return (int) Math.min(rows, ((long) sourceOffset() + viewHeight() + rowHeight - 1) / rowHeight); }
    public int rowTop(int row) { return row * rowHeight - sourceOffset(); }

    public int rowAt(double sourceY) {
        if (sourceY < 0 || sourceY >= viewHeight()) return -1;
        int index = (int) ((sourceY + sourceOffset()) / rowHeight);
        return index < rows ? index : -1;
    }

    public Jx3PixelScroll atStep(int step) { return new Jx3PixelScroll(rows, pageRows, rowHeight, stepLength, step); }

    public Jx3PixelScroll atNativeOffset(int offset) {
        return atStep((int) ((long) Math.max(0, Math.min(rows - pageRows, offset)) * rowHeight / stepLength));
    }

    public Jx3PixelScroll reveal(int row) {
        if (row < 0 || row >= rows) return this;
        int top = row * rowHeight, bottom = top + rowHeight;
        if (top < sourceOffset()) return atStep(top / stepLength);
        if (bottom > sourceOffset() + viewHeight()) return atStep((bottom - viewHeight() + stepLength - 1) / stepLength);
        return this;
    }
}
