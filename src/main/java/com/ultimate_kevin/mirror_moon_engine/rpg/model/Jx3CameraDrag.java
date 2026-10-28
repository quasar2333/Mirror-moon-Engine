package com.ultimate_kevin.mirror_moon_engine.rpg.model;

/** A window-background press can become a camera drag; it never becomes a world click. */
public final class Jx3CameraDrag {
    public record Delta(double x, double y) {}
    private int button = -1;
    private double startX, startY, lastX, lastY;
    private long started;
    private boolean dragging;

    public boolean press(int pressed, double x, double y, long now) {
        if (button >= 0) return false;
        button = pressed; startX = lastX = x; startY = lastY = y; started = now;
        return true;
    }
    public Delta move(double x, double y, long now) {
        if (button < 0) return new Delta(0, 0);
        boolean wasDragging = dragging;
        dragging |= Math.hypot(x - startX, y - startY) >= 6 || now - started >= 200;
        double dx = x - (wasDragging ? lastX : startX), dy = y - (wasDragging ? lastY : startY);
        lastX = x; lastY = y;
        return dragging ? new Delta(dx, dy) : new Delta(0, 0);
    }
    public void rebase(double x, double y) { lastX = x; lastY = y; }
    public boolean release(int released) {
        if (button != released) return false;
        reset(); return true;
    }
    public boolean held() { return button >= 0; }
    public boolean dragging() { return dragging; }
    public int button() { return button; }
    public void reset() { button = -1; dragging = false; }
}
