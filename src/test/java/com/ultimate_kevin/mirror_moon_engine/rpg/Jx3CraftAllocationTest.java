package com.ultimate_kevin.mirror_moon_engine.rpg;

import com.ultimate_kevin.mirror_moon_engine.rpg.model.Jx3CraftAllocation;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class Jx3CraftAllocationTest {
    @Test void countsSharedAlternativeSupplyOnceAcrossTheWholeBatch() {
        assertEquals(2, Jx3CraftAllocation.maximumBatches(3, new int[]{8}, (i, s) -> true, 999));
        assertEquals(0, Jx3CraftAllocation.maximumBatches(2, new int[]{100, 0}, (i, s) -> i == s, 999));
        assertEquals(999, Jx3CraftAllocation.maximumBatches(2, new int[]{Integer.MAX_VALUE, Integer.MAX_VALUE}, (i, s) -> true, 999));
    }
    @Test void preservesAlternativesNeededByLaterCrafts() {
        // Slots B, C, A. A greedy first craft B+C strands the two A units.
        java.util.function.BiPredicate<Integer, Integer> accepts = (i, s) -> i == 0 ? s != 1 : s != 2;
        int[] counts = {1, 1, 2};
        assertEquals(2, Jx3CraftAllocation.maximumBatches(2, counts, accepts, 999));
        var first = Jx3CraftAllocation.assignBatch(2, counts, accepts, 2);
        assertNotNull(first);
        for (int s : first) counts[s]--;
        assertNotNull(Jx3CraftAllocation.assign(2, counts, accepts));
    }
    @Test void batchBoundAndReservationsAgreeWithExhaustiveSmallInventories() {
        var random = new java.util.Random(7575);
        for (int sample = 0; sample < 200; sample++) {
            int ingredients = 1 + random.nextInt(3);
            int[] counts = {random.nextInt(4), random.nextInt(4), random.nextInt(4)};
            int[] masks = {random.nextInt(1 << ingredients), random.nextInt(1 << ingredients), random.nextInt(1 << ingredients)};
            java.util.function.BiPredicate<Integer, Integer> accepts = (i, s) -> (masks[s] & (1 << i)) != 0;
            int expected = 0;
            while (expected < 3 && brute(0, (expected + 1) * ingredients, ingredients, counts.clone(), masks)) expected++;
            assertEquals(expected, Jx3CraftAllocation.maximumBatches(ingredients, counts, accepts, 3));
            for (int left = expected; left > 0; left--) {
                int[] assigned = Jx3CraftAllocation.assignBatch(ingredients, counts, accepts, left);
                assertNotNull(assigned);
                for (int i = 0; i < ingredients; i++) { assertTrue(accepts.test(i, assigned[i])); assertTrue(counts[assigned[i]]-- > 0); }
            }
        }
    }
    private static boolean brute(int unit, int total, int ingredients, int[] counts, int[] masks) {
        if (unit == total) return true;
        for (int s = 0; s < counts.length; s++) if (counts[s] > 0 && (masks[s] & (1 << (unit % ingredients))) != 0) {
            counts[s]--; boolean found = brute(unit + 1, total, ingredients, counts, masks); counts[s]++;
            if (found) return true;
        }
        return false;
    }
    @Test void reassignsAnAlternativeWhenAnotherIngredientNeedsItsOnlyMatchingStack() {
        assertArrayEquals(new int[]{1, 0}, Jx3CraftAllocation.assign(2, new int[]{1, 1}, (ingredient, stack) -> ingredient == 0 || stack == 0));
    }
    @Test void followsAnAlternatingChainInsteadOfGreedilyReportingMissingMaterials() {
        var result = Jx3CraftAllocation.assign(3, new int[]{1, 1, 1}, (ingredient, stack) -> switch (ingredient) {
            case 0 -> stack < 2; case 1 -> stack > 0; default -> stack == 0;
        });
        assertArrayEquals(new int[]{1, 2, 0}, result);
    }
    @Test void sharesAStackUpToItsCapacityWithoutReusingConsumedUnits() {
        assertArrayEquals(new int[]{0, 0, 1}, Jx3CraftAllocation.assign(3, new int[]{2, 1}, (ingredient, stack) -> ingredient < 2 || stack == 1));
        assertNull(Jx3CraftAllocation.assign(3, new int[]{2, 0}, (ingredient, stack) -> true));
    }
    @Test void excludesLockedOrDisabledStacksRepresentedByZeroCapacity() {
        assertArrayEquals(new int[]{1}, Jx3CraftAllocation.assign(1, new int[]{0, 1}, (ingredient, stack) -> true));
        assertNull(Jx3CraftAllocation.assign(1, new int[]{0, 0}, (ingredient, stack) -> true));
    }
}
