package com.ultimate_kevin.mirror_moon_engine.rpg;

import com.ultimate_kevin.mirror_moon_engine.rpg.model.*;
import java.util.List;
import org.junit.jupiter.api.Test;
import static com.ultimate_kevin.mirror_moon_engine.rpg.model.Jx3EquipmentSlot.*;
import static org.junit.jupiter.api.Assertions.*;

class Jx3RefiningPlannerTest {
    private Jx3RefiningPlanner planner() throws Exception { return new Jx3RefiningPlanner(Jx3RefiningRules.bundled()); }
    private Jx3RefiningRules.Progress current(int level) { return new Jx3RefiningRules.Progress(level, 43900); }
    private Jx3RefiningPlanner.Source source(int address, int level, boolean bound, int count) {
        return new Jx3RefiningPlanner.Source(address, address, level, bound, count);
    }

    @Test void aCheaperMixedLevelPlanReplacesTheOldSingleLevelApproximation() throws Exception {
        var plan = planner().plan(MELEE_WEAPON, current(0), List.of(
                source(0, 1, true, 1), source(1, 1, false, 2), source(2, 2, false, 3), source(3, 3, false, 4)), false, true);
        assertFalse(plan.insufficient());
        assertEquals(List.of(new Jx3RefiningPlanner.Choice(0, 1), new Jx3RefiningPlanner.Choice(1, 2),
                new Jx3RefiningPlanner.Choice(2, 2), new Jx3RefiningPlanner.Choice(3, 4)), plan.choices());
        var quote = new Jx3RefiningMath(Jx3RefiningRules.bundled()).quote(MELEE_WEAPON, current(0), List.of(
                new Jx3RefiningMath.Stone(1, 3), new Jx3RefiningMath.Stone(2, 2), new Jx3RefiningMath.Stone(3, 4)), false);
        assertEquals(Jx3RefiningRules.PROBABILITY_SCALE, quote.chance());
    }

    @Test void boundSmallStacksThenBagOrderDetermineTheActualSourceWithoutChangingThePlanCost() throws Exception {
        var plan = planner().plan(MELEE_WEAPON, current(0), List.of(
                new Jx3RefiningPlanner.Source(0, 0, 5, false, 1),
                new Jx3RefiningPlanner.Source(1, 1, 5, true, 3),
                new Jx3RefiningPlanner.Source(2, 5, 5, true, 1),
                new Jx3RefiningPlanner.Source(1470, 2, 5, true, 1)), false, true);
        assertEquals(List.of(new Jx3RefiningPlanner.Choice(1470, 1)), plan.choices());
    }

    @Test void anInsufficientBagUsesTheOriginalHighestLevelFallbackWithinSixteenUnits() throws Exception {
        var plan = planner().plan(HELM, current(0), List.of(source(0, 1, false, 20),
                source(1, 2, false, 5), source(2, 3, false, 1)), false, true);
        assertTrue(plan.insufficient());
        assertEquals(List.of(new Jx3RefiningPlanner.Choice(0, 10),new Jx3RefiningPlanner.Choice(1, 5),
                new Jx3RefiningPlanner.Choice(2, 1)),plan.choices());
    }

    @Test void theOriginalScriptScansOnlySixLevelsEvenWhenHigherManualMaterialsExist() throws Exception {
        var plan = planner().plan(MELEE_WEAPON, current(0), List.of(source(0, 7, false, 10), source(1, 8, true, 10)), false, true);
        assertTrue(plan.insufficient());
        assertTrue(plan.choices().isEmpty());
    }

    @Test void weaponEighthLevelCanUseMoreThanSixteenUnitsWithoutExceedingTheExpandedLimit() throws Exception {
        var plan = planner().plan(MELEE_WEAPON, current(7), List.of(source(0, 6, false, 2000)), false, true);
        assertFalse(plan.insufficient());
        int count = plan.choices().get(0).count();
        assertTrue(count > 16 && count <= 128);
        assertEquals(Jx3RefiningRules.PROBABILITY_SCALE, new Jx3RefiningMath(Jx3RefiningRules.bundled())
                .quote(MELEE_WEAPON,current(7),List.of(new Jx3RefiningMath.Stone(6,count)),false).chance());
    }

    @Test void onlyAnEligibleEnabledDiscountChangesTheNumberOfRequiredMaterials() throws Exception {
        var sources = List.of(source(0, 3, false, 20));
        var ordinary = planner().plan(MELEE_WEAPON,current(0),sources,false,true);
        var disabled = planner().plan(MELEE_WEAPON,current(0),sources,true,false);
        var eligible = planner().plan(MELEE_WEAPON,current(0),sources,true,true);
        assertEquals(ordinary,disabled);
        assertTrue(eligible.choices().get(0).count() < ordinary.choices().get(0).count());
    }

    @Test void oneSavedSourceCannotBeCountedTwice() throws Exception {
        assertThrows(IllegalArgumentException.class,()->planner().plan(MELEE_WEAPON,current(0),
                List.of(source(0,1,false,10),source(0,2,false,10)),false,true));
    }

    @Test void aFullyStockedExpandedBagCanBePlannedDuringOneUiAction() throws Exception {
        var sources = java.util.stream.IntStream.rangeClosed(1,6)
                .mapToObj(level->source(level,level,false,2000)).toList();
        var plan = assertTimeout(java.time.Duration.ofSeconds(2),
                ()->planner().plan(MELEE_WEAPON,current(5),sources,false,true));
        assertFalse(plan.insufficient());
        assertTrue(plan.choices().stream().mapToInt(Jx3RefiningPlanner.Choice::count).sum()<=128);
    }
}
