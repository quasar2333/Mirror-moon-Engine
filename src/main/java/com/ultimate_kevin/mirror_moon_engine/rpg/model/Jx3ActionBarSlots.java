package com.ultimate_kevin.mirror_moon_engine.rpg.model;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** ActionBar.lua: 16 slots per bar, five main pages, and three independent bars. */
public final class Jx3ActionBarSlots {
    public static final int SLOTS_PER_BAR = 16;
    public static final int MAIN_PAGES = 5;
    public static final int SECONDARY = MAIN_PAGES * SLOTS_PER_BAR;
    public static final int CUSTOM_ONE = SECONDARY + SLOTS_PER_BAR;
    public static final int CUSTOM_TWO = CUSTOM_ONE + SLOTS_PER_BAR;
    public static final int TOTAL = CUSTOM_TWO + SLOTS_PER_BAR;

    private Jx3ActionBarSlots() {}

    public static List<String> empty() { return new ArrayList<>(Collections.nCopies(TOTAL, "")); }

    public static List<String> upgrade(List<String> previous) {
        if (previous == null || previous.size() != 8 && previous.size() != 16 && previous.size() != TOTAL)
            throw new IllegalArgumentException("快捷栏存档长度无效");
        var result = new ArrayList<>(previous);
        if (result.size() == 8) {
            for (String skill : List.of("healing_dance", "flowing_lotus", "bleeding_spear", "sword_finish", "interrupt", "last_stand"))
                result.add("mirror_moon_engine:" + skill);
        }
        while (result.size() < TOTAL) result.add("");
        if (result.stream().anyMatch(value -> value == null || value.length() > 100))
            throw new IllegalArgumentException("快捷栏存档招式无效");
        return result;
    }

    public static int main(int page, int position) {
        if (page < 1 || page > MAIN_PAGES || position < 0 || position >= SLOTS_PER_BAR) return -1;
        return (page - 1) * SLOTS_PER_BAR + position;
    }

    public static int page(int current, int delta) {
        return Math.floorMod(current - 1 + delta, MAIN_PAGES) + 1;
    }
}
