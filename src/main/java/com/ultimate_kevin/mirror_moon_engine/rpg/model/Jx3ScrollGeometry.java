package com.ultimate_kevin.mirror_moon_engine.rpg.model;

/** WndNewScrollBar's proportional thumb, travel and page operations, in caller coordinates. */
public record Jx3ScrollGeometry(Rect track, Rect thumb, int maximum, int page, int position) {
    public record Rect(double x, double y, double width, double height) {
        public boolean contains(double pointerX, double pointerY) {
            return pointerX >= x && pointerY >= y && pointerX < x + width && pointerY < y + height;
        }

        public Rect scaled(double scale) {
            return new Rect(x * scale, y * scale, width * scale, height * scale);
        }
    }

    public static Jx3ScrollGeometry vertical(double x, double y, double width, double height,
                                              int maximum, int page, int position, boolean autoHide,
                                              boolean autoResize, double fixedLength) {
        if (!Double.isFinite(x) || !Double.isFinite(y) || !Double.isFinite(width)
                || !Double.isFinite(height) || !Double.isFinite(fixedLength)
                || width < 0 || height < 0 || fixedLength < 0 || maximum < 0 || page < 0) {
            throw new IllegalArgumentException("Invalid original scroll geometry");
        }
        position = Math.max(0, Math.min(maximum, position));
        var track = new Rect(x, y, width, height);
        double length = fixedLength;
        if (autoResize) {
            // KGUI 0x18013b5a3: positive page/(maximum+page), otherwise 1/maximum.
            length = height * (page > 0 ? page / ((double) maximum + page)
                    : maximum > 0 ? 1d / maximum : 1d);
        }
        length = Math.min(height, length);
        var thumb = maximum == 0 && autoHide ? null
                : new Rect(x, y + (maximum > 0 ? (height - length) * position / maximum : 0), width, length);
        return new Jx3ScrollGeometry(track, thumb, maximum, page, position);
    }

    public int draggedPosition(double pointerY, double grabOffset) {
        if (thumb == null) return position;
        // KGUI uses single-precision coordinates for both the grab point and travel.
        // Keeping one side in double can truncate an exact middle step to its predecessor.
        float travel = (float) track.height() - (float) thumb.height();
        if (travel <= Math.ulp(1f)) return position;
        float fraction = ((float) pointerY - (float) track.y() - (float) grabOffset) / travel;
        // The original constructor leaves the rounding flag at zero (truncate).
        return (int) Math.max(0, Math.min(maximum, fraction * maximum));
    }

    public int pagedPosition(double pointerY) {
        if (thumb == null) return position;
        if (pointerY < thumb.y()) return Math.max(0, position - page);
        if (pointerY >= thumb.y() + thumb.height()) return (int) Math.min(maximum, (long) position + page);
        return position;
    }
}
