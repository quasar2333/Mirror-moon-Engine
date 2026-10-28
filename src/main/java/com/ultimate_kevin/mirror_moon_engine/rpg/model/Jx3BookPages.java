package com.ultimate_kevin.mirror_moon_engine.rpg.model;

import java.util.ArrayList;
import java.util.List;

/** Two-page CraftReader navigation; overflowing authored pages retain every line. */
public final class Jx3BookPages {
    private Jx3BookPages() {}

    public record Page<T>(int sourcePage, List<T> lines) {}

    public static <T> List<Page<T>> paginate(List<List<T>> authoredPages, int rows) {
        if (rows < 1) throw new IllegalArgumentException("书页行数无效");
        var result = new ArrayList<Page<T>>();
        for (int source = 0; source < authoredPages.size(); source++) {
            var lines = authoredPages.get(source);
            if (lines.isEmpty()) result.add(new Page<>(source, List.of()));
            for (int start = 0; start < lines.size(); start += rows) {
                result.add(new Page<>(source, List.copyOf(lines.subList(start, Math.min(start + rows, lines.size())))));
            }
        }
        if (result.isEmpty()) result.add(new Page<>(0, List.of()));
        return List.copyOf(result);
    }

    public static int spread(int firstPage, int pages) {
        if (pages < 1) throw new IllegalArgumentException("书页数量无效");
        return Math.max(0, Math.min(firstPage, (pages - 1) / 2 * 2)) / 2 * 2;
    }

    public static String number(int page) {
        if (page < 1 || page > 9999) return Integer.toString(page);
        String digits = "零一二三四五六七八九", units = "千百十";
        var result = new StringBuilder();
        boolean zero = false;
        for (int divisor = 1000, position = 0; divisor >= 1; divisor /= 10, position++) {
            int digit = page / divisor % 10;
            if (digit == 0) {
                if (!result.isEmpty() && page % divisor != 0) zero = true;
            } else {
                if (zero) result.append('零');
                zero = false;
                if (!(divisor == 10 && digit == 1 && result.isEmpty())) result.append(digits.charAt(digit));
                if (divisor > 1) result.append(units.charAt(position));
            }
        }
        return result.toString();
    }
}
