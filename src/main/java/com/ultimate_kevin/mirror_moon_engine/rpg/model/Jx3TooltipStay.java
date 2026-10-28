package com.ultimate_kevin.mirror_moon_engine.rpg.model;

/** Normal Tip.lua ShiftStay: hold one eligible snapshot until both Shift keys are released. */
public final class Jx3TooltipStay<T> {
    private Object owner, skin;
    private boolean initialized, leftShift, rightShift, seen;
    private int width, height, candidateLimit, scrollLimit, scroll;
    private T candidate, held;

    public boolean begin(Object nextOwner, Object nextSkin, int nextWidth, int nextHeight) {
        if (nextWidth < 1 || nextHeight < 1) throw new IllegalArgumentException("Invalid tooltip viewport");
        boolean resized = initialized && (width != nextWidth || height != nextHeight);
        if (!initialized || skin != nextSkin) clearTooltip();
        else if (owner != nextOwner) candidate = null;
        owner = nextOwner;
        skin = nextSkin;
        width = nextWidth;
        height = nextHeight;
        initialized = true;
        seen = false;
        return resized;
    }

    public boolean offer(T value, boolean eligible, int limit) {
        if (limit < 0) throw new IllegalArgumentException("Invalid tooltip scroll range");
        seen = true;
        if (held != null) return true;
        candidate = eligible ? value : null;
        candidateLimit = limit;
        if (shiftDown() && candidate != null) holdCandidate();
        return held != null;
    }

    public void key(boolean left, boolean pressed) {
        if (left) leftShift = pressed; else rightShift = pressed;
        if (!shiftDown()) clearTooltip();
        else if (held == null && candidate != null) holdCandidate();
    }

    private void holdCandidate() {
        held = candidate;
        scrollLimit = candidateLimit;
        scroll = 0;
    }

    public void replaceHeld(T value, int limit) {
        if (held == null || limit < 0) throw new IllegalStateException("No held tooltip to resize");
        held = value;
        scrollLimit = limit;
        scroll = Math.min(scroll, limit);
    }

    public boolean scroll(double amount) {
        if (held == null || !Double.isFinite(amount)) return false;
        // Minecraft wheel units are adapted to one original half-size text row.
        scroll = (int) Math.round(Math.max(0, Math.min(scrollLimit, scroll - amount * 9)));
        return true;
    }

    public void end() {
        if (!seen && held == null) candidate = null;
    }

    public void clearTooltip() {
        candidate = held = null;
        candidateLimit = scrollLimit = scroll = 0;
    }

    public void focusLost() {
        leftShift = rightShift = false;
        clearTooltip();
    }

    public boolean owns(Object value) { return initialized && owner == value; }
    public boolean shiftDown() { return leftShift || rightShift; }
    public T held() { return held; }
    public int offset() { return scroll; }
}
