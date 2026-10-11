package com.ultimate_kevin.mirror_moon_engine.client;

/** Window-coordinate gestures. A press becomes either one release-click or a drag, never both. */
public final class MouseGestures {
    public static final int LEFT = 0;
    public static final int RIGHT = 1;
    public static final long HOLD_MILLIS = 200;
    public static final double DRAG_DISTANCE = 6.0;

    private final Press[] buttons = new Press[2];

    public void press(int button, double x, double y, long now) {
        if (buttons[button] != null) {
            return;
        }
        Press press = new Press(x, y, now);
        buttons[button] = press;
        Press other = buttons[1 - button];
        if (other != null) {
            // Chording camera buttons cannot select, clear, or open a menu on either release.
            press.dragging = true;
            other.dragging = true;
        }
    }

    public void move(double x, double y, long now) {
        for (Press press : buttons) {
            if (press != null && !press.dragging) {
                double dx = x - press.x;
                double dy = y - press.y;
                press.dragging = dx * dx + dy * dy >= DRAG_DISTANCE * DRAG_DISTANCE;
            }
        }
        advanceTime(now);
    }

    public void advanceTime(long now) {
        for (Press press : buttons) {
            if (press != null && now - press.started >= HOLD_MILLIS) {
                press.dragging = true;
            }
        }
    }

    public boolean release(int button, double x, double y, long now) {
        move(x, y, now);
        Press press = buttons[button];
        buttons[button] = null;
        return press != null && !press.dragging;
    }

    public boolean isDragging() {
        return isDragging(LEFT) || isDragging(RIGHT);
    }

    public boolean isDragging(int button) {
        return buttons[button] != null && buttons[button].dragging;
    }

    public void cancelClicks() {
        for (Press press : buttons) {
            if (press != null) {
                press.dragging = true;
            }
        }
    }

    public void reset() {
        buttons[LEFT] = null;
        buttons[RIGHT] = null;
    }

    private static final class Press {
        final double x;
        final double y;
        final long started;
        boolean dragging;

        Press(double x, double y, long started) {
            this.x = x;
            this.y = y;
            this.started = started;
        }
    }
}
