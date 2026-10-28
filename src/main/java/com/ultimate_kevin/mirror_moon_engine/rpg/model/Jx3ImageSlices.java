package com.ultimate_kevin.mirror_moon_engine.rpg.model;

import java.util.ArrayList;
import java.util.List;

/** KGUI ImageType10/11/12: source thirds; destination edges min(extent/3, source*scale/3). */
public final class Jx3ImageSlices {
    private Jx3ImageSlices() {}

    public record Quad(float sourceX, float sourceY, float sourceWidth, float sourceHeight,
                       float x, float y, float width, float height) {}

    /** Flip source UVs while preserving destination winding and the original atlas bounds. */
    public static List<Quad> flipVertical(int sourceWidth,int sourceHeight,float width,float height) {
        return plan(0,sourceWidth,sourceHeight,width,height,1).stream()
                .map(q->new Quad(q.sourceX(),sourceHeight-q.sourceY(),q.sourceWidth(),-q.sourceHeight(),q.x(),q.y(),q.width(),q.height())).toList();
    }

    /** ImageType1 crops both the destination and original UV interval from the left. */
    public static List<Quad> horizontalPercentage(int sourceWidth, int sourceHeight,
                                                float width, float height, double percentage) {
        plan(0, sourceWidth, sourceHeight, width, height, 1);
        if (Double.isNaN(percentage)) throw new IllegalArgumentException("原进度比例无效");
        float fraction = (float) Math.max(0, Math.min(1, percentage));
        if (fraction == 0 || width == 0 || height == 0) return List.of();
        return List.of(new Quad(0, 0, sourceWidth * fraction, sourceHeight,
                0, 0, width * fraction, height));
    }

    public static List<Quad> plan(int imageType, int sourceWidth, int sourceHeight,
                                  float width, float height, float pixelScale) {
        if (sourceWidth <= 0 || sourceHeight <= 0 || !Float.isFinite(width) || !Float.isFinite(height)
                || !Float.isFinite(pixelScale) || width < 0 || height < 0 || pixelScale <= 0)
            throw new IllegalArgumentException("原图片尺寸无效");
        if (width == 0 || height == 0) return List.of();
        boolean horizontal = imageType == 10 || imageType == 11;
        boolean vertical = imageType == 10 || imageType == 12;
        float[] sx = sourceCuts(sourceWidth, horizontal), sy = sourceCuts(sourceHeight, vertical);
        float[] dx = destinationCuts(sourceWidth, width, pixelScale, horizontal);
        float[] dy = destinationCuts(sourceHeight, height, pixelScale, vertical);
        var result = new ArrayList<Quad>();
        for (int row = 0; row < sy.length - 1; row++) {
            for (int column = 0; column < sx.length - 1; column++) {
                result.add(new Quad(sx[column], sy[row], sx[column + 1] - sx[column], sy[row + 1] - sy[row],
                        dx[column], dy[row], dx[column + 1] - dx[column], dy[row + 1] - dy[row]));
            }
        }
        return List.copyOf(result);
    }

    private static float[] sourceCuts(int size, boolean split) {
        return split ? new float[]{0, size / 3f, size * (2f / 3f), size} : new float[]{0, size};
    }

    private static float[] destinationCuts(int source, float size, float scale, boolean split) {
        if (!split) return new float[]{0, size};
        float edge = Math.min(size / 3f, source * scale / 3f);
        return new float[]{0, edge, size - edge, size};
    }
}
