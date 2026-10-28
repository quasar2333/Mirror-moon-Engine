package com.ultimate_kevin.mirror_moon_engine.rpg;

import com.ultimate_kevin.mirror_moon_engine.rpg.model.Jx3RefiningMath;
import com.ultimate_kevin.mirror_moon_engine.rpg.model.Jx3RefiningRules;
import java.util.List;
import org.junit.jupiter.api.Test;
import static com.ultimate_kevin.mirror_moon_engine.rpg.model.Jx3EquipmentSlot.*;
import static org.junit.jupiter.api.Assertions.*;

class Jx3RefiningMathTest {
    private Jx3RefiningMath math() throws Exception { return new Jx3RefiningMath(Jx3RefiningRules.bundled()); }
    private Jx3RefiningRules.Progress current(int level) { return new Jx3RefiningRules.Progress(level, 43900); }

    @Test void firstLevelUsesOriginalFloatCommissionAndFixedPointProbability() throws Exception {
        var quote = math().quote(MELEE_WEAPON, current(0), List.of(new Jx3RefiningMath.Stone(1, 1)), false);
        assertEquals(new Jx3RefiningMath.Quote(209, 25, 100, 16107, 16107, false), quote);
        // 0.7 is stored as a float in the source settings, so 300 copper truncates to 209.
        assertEquals(16107, quote.displayedChance(true));
    }

    @Test void highLevelMaterialCapsProbabilityAndStillChargesItsRealCost() throws Exception {
        var quote = math().quote(MELEE_WEAPON, current(0), List.of(new Jx3RefiningMath.Stone(6, 1)), false);
        assertEquals(new Jx3RefiningMath.Quote(145622, 25, 138, 1048576, 1048576, false), quote);
        var many = math().quote(CHEST, current(0), List.of(new Jx3RefiningMath.Stone(1, 128)), false);
        assertEquals(26879, many.copper());
        assertEquals(1048576, many.chance());
    }

    @Test void originalWeaponAndClothingCostsDoNotReuseBaseScoreCoefficients() throws Exception {
        var weapon = math().quote(MELEE_WEAPON, current(1), List.of(new Jx3RefiningMath.Stone(3, 2)), true);
        assertEquals(new Jx3RefiningMath.Quote(483143, 50, 100, 139060, 463533, true), weapon);
        assertEquals(139060, weapon.displayedChance(false));
        assertEquals(463533, weapon.displayedChance(true));
        var chest = math().quote(CHEST, current(5), List.of(new Jx3RefiningMath.Stone(6, 4)), true);
        assertEquals(new Jx3RefiningMath.Quote(2587544, 150, 699, 268455, 894853, true), chest);
        assertEquals(weapon, math().quote(BIG_SWORD, current(1), List.of(new Jx3RefiningMath.Stone(3, 2)), true));
    }

    @Test void seventhAndEighthLevelsUseOrangeNormalisationAndCannotReceiveTheNewPlayerDiscount() throws Exception {
        var seventh = math().quote(MELEE_WEAPON, current(6), List.of(new Jx3RefiningMath.Stone(6, 8)), true);
        assertEquals(new Jx3RefiningMath.Quote(3548953, 175, 1253, 303902, 303902, false), seventh);
        var eighth = math().quote(MELEE_WEAPON, current(7), List.of(new Jx3RefiningMath.Stone(6, 16)), true);
        assertEquals(new Jx3RefiningMath.Quote(5111261, 200, 2387, 156449, 156449, false), eighth);
        assertEquals(.345626423690205, Jx3RefiningMath.qualityCoefficient(43900, 4), 1e-15);
        assertEquals(.4152727272727273, Jx3RefiningMath.qualityCoefficient(22000, 5), 1e-15);
    }

    @Test void oldQualityProgressIsNotChargedAsCurrentProgressAndVeryLowStonesHaveZeroChance() throws Exception {
        var materials = List.of(new Jx3RefiningMath.Stone(1, 1));
        assertEquals(math().quote(CHEST, current(0), materials, false),
                math().quote(CHEST, new Jx3RefiningRules.Progress(8, 22000), materials, false));
        assertEquals(0, math().quote(MELEE_WEAPON, current(6), materials, false).chance());
        var low = math().quote(HELM, current(5), List.of(new Jx3RefiningMath.Stone(1, 10)), true);
        assertEquals(new Jx3RefiningMath.Quote(1792327, 150, 146, 1083, 3613, true), low);
    }

    @Test void theOriginalNewPlayerScriptRequiresDateRemoteStateSlotHistoryAndBuff() {
        assertTrue(Jx3RefiningMath.newPlayerDiscount(true, 1713999600L, false, 5, true));
        assertFalse(Jx3RefiningMath.newPlayerDiscount(true, 1713999599L, false, 5, true));
        assertFalse(Jx3RefiningMath.newPlayerDiscount(false, 1713999600L, false, 5, true));
        assertFalse(Jx3RefiningMath.newPlayerDiscount(true, 1713999600L, true, 5, true));
        assertFalse(Jx3RefiningMath.newPlayerDiscount(true, 1713999600L, false, 6, true));
        assertFalse(Jx3RefiningMath.newPlayerDiscount(true, 1713999600L, false, 5, false));
    }

    @Test void unavailableSelectionsCannotProduceAQuote() throws Exception {
        var math = math();
        assertThrows(IllegalArgumentException.class, () -> math.quote(CHEST, current(6), List.of(new Jx3RefiningMath.Stone(6, 1)), false));
        assertThrows(IllegalArgumentException.class, () -> math.quote(ARROW, current(0), List.of(new Jx3RefiningMath.Stone(6, 1)), false));
        assertThrows(IllegalArgumentException.class, () -> math.quote(CHEST, current(0), List.of(), false));
        assertThrows(IllegalArgumentException.class, () -> math.quote(CHEST, current(0), List.of(new Jx3RefiningMath.Stone(10, 1_000_000)), false));
        assertThrows(IllegalArgumentException.class, () -> new Jx3RefiningMath.Stone(0, 1));
        assertThrows(IllegalArgumentException.class, () -> Jx3RefiningMath.qualityCoefficient(0, 4));
    }
}
