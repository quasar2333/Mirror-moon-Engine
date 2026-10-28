package com.ultimate_kevin.mirror_moon_engine.rpg.client;

import org.joml.Matrix4fc;
import org.joml.Vector4f;

/** Physical coordinates for axis-aligned, orthographic atlas quads. */
final class Jx3ImageCoordinates {
    private Jx3ImageCoordinates() {}

    record Mapping(float x, float y, float width, float height) {}

    static Mapping project(Matrix4fc clip, float left, float top, float right, float bottom,
                           int[] viewport, int subpixelBits) {
        var a = new Vector4f(left, top, 0, 1).mul(clip);
        var b = new Vector4f(right, top, 0, 1).mul(clip);
        var c = new Vector4f(left, bottom, 0, 1).mul(clip);
        var d = new Vector4f(right, bottom, 0, 1).mul(clip);
        if (a.w <= 0 || a.w != b.w || a.w != c.w || a.w != d.w
                || viewport[2] <= 0 || viewport[3] <= 0) return null;
        double units = Math.scalb(1.0, Math.max(0, Math.min(16, subpixelBits)));
        float ax = screen(a.x / a.w, viewport[0], viewport[2], units);
        float ay = screen(a.y / a.w, viewport[1], viewport[3], units);
        float bx = screen(b.x / b.w, viewport[0], viewport[2], units);
        float by = screen(b.y / b.w, viewport[1], viewport[3], units);
        float cx = screen(c.x / c.w, viewport[0], viewport[2], units);
        float cy = screen(c.y / c.w, viewport[1], viewport[3], units);
        float dx = screen(d.x / d.w, viewport[0], viewport[2], units);
        float dy = screen(d.y / d.w, viewport[1], viewport[3], units);
        if (!Float.isFinite(ax + ay + bx + by + cx + cy + dx + dy)
                || ay != by || ax != cx || bx != dx || cy != dy || ax == bx || ay == cy) return null;
        return new Mapping(ax, ay, bx - ax, cy - ay);
    }

    private static float screen(float ndc, int origin, int size, double units) {
        // Use the hardware rasterizer's subpixel grid, retaining authored half-pixel edges.
        return (float) (Math.rint((origin + (ndc + 1.0) * size * .5) * units) / units);
    }
}
