package com.ultimate_kevin.mirror_moon_engine.rpg.model;

import java.util.Arrays;
import java.util.function.BiPredicate;

/** Assigns one unit per ingredient, including overlapping alternatives and stack capacities. */
public final class Jx3CraftAllocation {
    private Jx3CraftAllocation() {}

    /** Capacity form of Hall's condition: every subset needs enough matching units.
     * Repeated alternatives share their supply; counting each ingredient separately overstates it.
     * At most nine ingredients means only 511 subsets, independent of the batch limit. */
    public static int maximumBatches(int ingredients, int[] counts, BiPredicate<Integer, Integer> accepts, int limit) {
        if (ingredients < 1 || ingredients > 9 || limit < 1) return 0;
        int full = (1 << ingredients) - 1;
        long[] supply = new long[full + 1];
        for (int slot = 0; slot < counts.length; slot++) {
            if (counts[slot] <= 0) continue;
            int mask = 0;
            for (int ingredient = 0; ingredient < ingredients; ingredient++)
                if (accepts.test(ingredient, slot)) mask |= 1 << ingredient;
            supply[mask] += counts[slot];
        }
        for (int bit = 1; bit <= full; bit <<= 1)
            for (int mask = 0; mask <= full; mask++) if ((mask & bit) != 0) supply[mask] += supply[mask ^ bit];
        long maximum = limit;
        for (int subset = 1; subset <= full; subset++)
            maximum = Math.min(maximum, (supply[full] - supply[full ^ subset]) / Integer.bitCount(subset));
        return (int) maximum;
    }

    public static int[] assign(int ingredients, int[] counts, BiPredicate<Integer, Integer> accepts) {
        if (ingredients < 1 || ingredients > 9) return null;
        int[] assignment = new int[ingredients];
        Arrays.fill(assignment, -1);
        for (int ingredient = 0; ingredient < ingredients; ingredient++) {
            if (!place(ingredient, counts, accepts, assignment, new boolean[ingredients], new boolean[counts.length])) return null;
        }
        return assignment;
    }

    /** Pick this craft's units while preserving a feasible assignment for later crafts. */
    public static int[] assignBatch(int ingredients, int[] counts, BiPredicate<Integer, Integer> accepts, int batches) {
        if (ingredients < 1 || ingredients > 9 || batches < 1) return null;
        if (batches == 1) return assign(ingredients, counts, accepts);
        int full = (1 << ingredients) - 1;
        int[] masks = new int[counts.length], left = counts.clone(), result = new int[ingredients];
        long[] supply = new long[full + 1], slack = new long[full + 1];
        for (int slot = 0; slot < counts.length; slot++) if (counts[slot] > 0) {
            for (int ingredient = 0; ingredient < ingredients; ingredient++)
                if (accepts.test(ingredient, slot)) masks[slot] |= 1 << ingredient;
            supply[masks[slot]] += counts[slot];
        }
        for (int bit = 1; bit <= full; bit <<= 1)
            for (int subset = 0; subset <= full; subset++) if ((subset & bit) != 0) supply[subset] += supply[subset ^ bit];
        for (int subset = 1; subset <= full; subset++) {
            slack[subset] = supply[full] - supply[full ^ subset] - (long) batches * Integer.bitCount(subset);
            if (slack[subset] < 0) return null;
        }
        for (int ingredient = 0; ingredient < ingredients; ingredient++) {
            int bit = 1 << ingredient, chosen = -1;
            for (int slot = 0; slot < left.length; slot++) {
                if (left[slot] <= 0 || (masks[slot] & bit) == 0) continue;
                boolean safe = true;
                for (int subset = 1; subset <= full; subset++)
                    if ((subset & bit) == 0 && (subset & masks[slot]) != 0 && slack[subset] == 0) { safe = false; break; }
                if (safe) { chosen = slot; break; }
            }
            if (chosen < 0) return null;
            result[ingredient] = chosen; left[chosen]--;
            for (int subset = 1; subset <= full; subset++)
                slack[subset] += ((subset & bit) == 0 ? 0 : 1) - ((subset & masks[chosen]) == 0 ? 0 : 1);
        }
        return result;
    }

    private static boolean place(int ingredient, int[] counts, BiPredicate<Integer, Integer> accepts,
                                 int[] assignment, boolean[] visited, boolean[] stacks) {
        if (visited[ingredient]) return false;
        visited[ingredient] = true;
        for (int slot = 0; slot < counts.length; slot++) {
            if (stacks[slot] || counts[slot] <= 0 || !accepts.test(ingredient, slot)) continue;
            stacks[slot] = true;
            int used = 0;
            for (int value : assignment) if (value == slot) used++;
            if (used < counts[slot]) { assignment[ingredient] = slot; return true; }
            for (int previous = 0; previous < assignment.length; previous++) {
                if (assignment[previous] == slot && place(previous, counts, accepts, assignment, visited, stacks)) {
                    assignment[ingredient] = slot; return true;
                }
            }
        }
        return false;
    }
}
