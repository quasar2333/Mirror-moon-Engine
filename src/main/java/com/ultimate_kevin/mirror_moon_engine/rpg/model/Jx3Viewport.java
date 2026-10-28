package com.ultimate_kevin.mirror_moon_engine.rpg.model;

/** Half-size original UI coordinates, measured in logical display pixels. */
public record Jx3Viewport(int width, int height, double scale) {
    public static final double DEFAULT_UI_SCALE = 1;
    public static final int SCALE_VERSION = 2;
    public static final double MIN_UI_SCALE = .5;
    public static final double MAX_UI_SCALE = 2;

    public static Jx3Viewport of(int guiWidth, int guiHeight, double uiScale, double guiPixelScale) {
        return of(guiWidth, guiHeight, uiScale, guiPixelScale, 1);
    }

    public static Jx3Viewport of(int guiWidth, int guiHeight, double uiScale, double guiPixelScale,
                                double displayPixelScale) {
        if (guiWidth < 1 || guiHeight < 1 || !Double.isFinite(uiScale)
                || uiScale < MIN_UI_SCALE || uiScale > MAX_UI_SCALE
                || !Double.isFinite(guiPixelScale) || guiPixelScale <= 0
                || !Double.isFinite(displayPixelScale) || displayPixelScale <= 0) {
            throw new IllegalArgumentException("界面尺寸或缩放无效");
        }
        double scale = uiScale * 2 * displayPixelScale / guiPixelScale;
        return new Jx3Viewport((int) Math.ceil(guiWidth / scale),
                (int) Math.ceil(guiHeight / scale), scale);
    }

    public double local(double screenCoordinate) { return screenCoordinate / scale; }

    /** A fixed panel can shrink to fit a small window without changing the saved user setting. */
    public Jx3Viewport fitCanvas(int guiWidth, int guiHeight, int minimumWidth, int minimumHeight) {
        if (guiWidth < 1 || guiHeight < 1 || minimumWidth < 1 || minimumHeight < 1)
            throw new IllegalArgumentException("界面最小尺寸无效");
        double fitted = Math.min(scale, Math.min(guiWidth / (double) minimumWidth,
                guiHeight / (double) minimumHeight));
        return new Jx3Viewport((int) Math.ceil(guiWidth / fitted),
                (int) Math.ceil(guiHeight / fitted), fitted);
    }
    public double screen(double localCoordinate) { return localCoordinate * scale; }
    public int pixel(double localCoordinate) { return (int) Math.round(screen(localCoordinate)); }

    public HudLayout.Rect screen(HudLayout.Rect rectangle) {
        return new HudLayout.Rect(pixel(rectangle.x()), pixel(rectangle.y()),
                (int) Math.ceil(rectangle.width() * scale),
                (int) Math.ceil(rectangle.height() * scale), (float) (rectangle.scale() * scale));
    }
}
