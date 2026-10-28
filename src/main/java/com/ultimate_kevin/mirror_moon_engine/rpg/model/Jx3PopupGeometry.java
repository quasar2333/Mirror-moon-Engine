package com.ultimate_kevin.mirror_moon_engine.rpg.model;

/** PopupMenu.lua's edge reversal and ten-pixel margins, in the half-size canvas. */
public record Jx3PopupGeometry(int x, int y, int width, int height, int padding, int rowHeight, int rows) {
    /** PopupMenu.lua's 20px-above/30px-below content bounds, in the half-size canvas. */
    public static int contentHeight(int anchorY, int requested, boolean above, int viewportHeight) {
        int before = anchorY - 10, after = viewportHeight - anchorY - 15;
        return Math.max(0, Math.min(requested, above ? before : Math.max(before, after)));
    }
    public static Jx3PopupGeometry place(int anchorX, int anchorY, int contentWidth, int minimumWidth,
                                         int rowHeight, int rows, boolean above, int viewportWidth, int viewportHeight) {
        int padding = 5;
        int width = Math.max(minimumWidth, Math.max(10, contentWidth) + padding * 2);
        int height = rows * rowHeight + padding * 2;
        int x = anchorX, y = above ? anchorY - height : anchorY;
        if (x + width > viewportWidth) x = x - width >= 0 ? x - width : viewportWidth - width;
        if (y + height > viewportHeight) y = y - height >= 0 ? y - height : viewportHeight - height;
        return new Jx3PopupGeometry(Math.max(0, x), Math.max(0, y), width, height, padding, rowHeight, rows);
    }

    public int itemAt(double pointerX, double pointerY) {
        if (pointerX < x + padding || pointerX >= x + width - padding || pointerY < y + padding) return -1;
        int index = (int) ((pointerY - y - padding) / rowHeight);
        return index < rows ? index : -1;
    }

    public int itemY(int index) { return y + padding + index * rowHeight; }
    public int itemWidth() { return width - padding * 2; }
}
