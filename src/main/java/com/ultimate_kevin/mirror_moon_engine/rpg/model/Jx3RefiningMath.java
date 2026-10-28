package com.ultimate_kevin.mirror_moon_engine.rpg.model;

import java.io.IOException;
import java.util.List;

/** 9976 KDiamondManager cost, training and fixed-point chance calculations for RefinePanel. */
public final class Jx3RefiningMath {
    private static final double[] SUBTYPE = {.42, .83, .5, .56, 1, 1, .71, 1, .5, .71, .71};
    private static final int[] BOX_SUBTYPE = {0, 0, 1, 2, 3, 4, 5, 5, 6, 7, 8, 9, 10};
    private static final double RATE_FACTOR = .37037037037037035;
    private final Jx3RefiningRules rules;
    private final double purple, orange, orangeRate, commission, exchange, train, trainBase, normalDiscount, newPlayerDiscount;

    /** Original Other-table Genre 10 material level and the server-verified requested quantity. */
    public record Stone(int level, int count) {
        public Stone {
            if (level < 1 || level > 10 || count < 1 || count > 1_000_000)
                throw new IllegalArgumentException("Invalid original refining stone selection");
        }
    }
    public record Quote(int copper, int vigor, int training, int chance, int discountedChance, boolean discountEligible) {
        public int displayedChance(boolean discountEnabled) { return discountEnabled && discountEligible ? discountedChance : chance; }
    }

    public Jx3RefiningMath(Jx3RefiningRules rules) throws IOException {
        this.rules = java.util.Objects.requireNonNull(rules);
        purple = qualityCoefficient(rules.integerConstant("PurpleEquipLevel"), 4);
        orange = qualityCoefficient(rules.integerConstant("OrangeEquipLevel"), 5);
        orangeRate = orangeRateMultiplier(purple, orange);
        commission = rules.floatConstant("EquipCommissionCof", Float.NaN);
        exchange = rules.floatConstant("ExchangeCoef", Float.NaN);
        train = rules.floatConstant("ExchangeTrainCof", Float.NaN);
        trainBase = rules.floatConstant("ExchangeTrainBase", Float.NaN);
        // GameWorldConstList omits the first key: its native loader default is exactly 1.0f.
        normalDiscount = rules.floatConstant("StrengthEquipDiscountCof", 1f);
        newPlayerDiscount = rules.floatConstant("StrengthEquipScriptDiscountCof", Float.NaN);
    }

    /** Original KDiamondManager quality curve; the colour multiplier is 4 for purple and 5 for orange. */
    public static double qualityCoefficient(int level, int quality) {
        if (level < 1 || level > 1_000_000 || quality < 1 || quality > 5)
            throw new IllegalArgumentException("Invalid original refining quality");
        double product = (double) level * quality;
        if (product < 6400) return Math.min(.4, 160 / product) + .8;
        if (product < 16800) return 2244.571 / product + .474286;
        if (product < 100000) return 3868.398 / product + .377629;
        if (product < 130000) return 14880 / product + .28;
        return 26450 / product + .195;
    }

    /** Native Init normalises levels 7–8 against the existing six-level purple progression. */
    static double orangeRateMultiplier(double purple, double orange) {
        double seventh = 1 / ((Math.pow(3.7, -6) + Math.pow(3.7, -6)) * RATE_FACTOR * orange);
        double eighth = 1 / (Math.pow(3.7, -7) / .525 * RATE_FACTOR * orange);
        double lastTwo = seventh + eighth;
        double totalOrange = 0, totalPurple = 0;
        double[] denominator = {3.5, 3, 2.5, 2, 1.5, 1};
        for (int level = 0; level < 6; level++) {
            double rate = Math.pow(3.7, -level) / denominator[level] * RATE_FACTOR;
            totalOrange += 1 / (rate * orange);
            totalPurple += 1 / (rate * purple);
        }
        totalOrange += lastTwo;
        return lastTwo / (totalOrange - totalPurple);
    }

    public Quote quote(Jx3EquipmentSlot slot, Jx3RefiningRules.Progress progress, List<Stone> materials, boolean discountEligible) throws IOException {
        if (materials.isEmpty() || materials.size() > 128) throw new IllegalArgumentException("Original refining requires 1–128 selected materials");
        int level = rules.effectiveLevel(slot, progress), box = Jx3RefiningRules.nativeBox(slot);
        if (rules.atMaximum(slot, progress)) throw new IllegalArgumentException("Original slot refinement is already at its limit");
        discountEligible = discountEligible && progress.level() < 6;
        double quality = level < 6 ? purple : orange;
        double coefficient = SUBTYPE[BOX_SUBTYPE[box]];
        double pricePoints = level * (99000 / (exchange * coefficient * quality));
        double trainPoints = level * trainBase / (train * quality);
        double rate = 0;
        for (var stone : List.copyOf(materials)) {
            double points = stone.level() == 3 ? 13.690000000000001 : Math.pow(3.7, stone.level() - 1);
            pricePoints += stone.count() * points;
            trainPoints += stone.count() * points;
            rate += stone.count() * stoneChance(box, level, stone.level()) / normalDiscount;
        }
        rate = Math.min(1, rate);
        double discountedRate = discountEligible ? Math.min(1, rate / newPlayerDiscount) : rate;
        return new Quote(nativeInteger(exchange * pricePoints * commission), rules.vigorCost(slot, progress),
                Math.max(100, nativeInteger(train * trainPoints)), nativeInteger(rate * Jx3RefiningRules.PROBABILITY_SCALE),
                nativeInteger(discountedRate * Jx3RefiningRules.PROBABILITY_SCALE), discountEligible);
    }

    private double stoneChance(int box, int currentLevel, int stoneLevel) {
        int difference = stoneLevel - currentLevel;
        if (difference < -4) return 0;
        double levelCoefficient = currentLevel < 7 ? (5 - currentLevel) * .5 + 1
                : 1.05 / Math.pow(2, currentLevel - 6);
        double amount = difference - 1 == 2 ? 13.690000000000001 : Math.pow(3.7, difference - 1);
        double quality = currentLevel < 6 ? purple : orangeRate * orange;
        return amount / levelCoefficient * RATE_FACTOR * SUBTYPE[BOX_SUBTYPE[box]] * quality;
    }

    private static int nativeInteger(double value) {
        if (!Double.isFinite(value) || value < 0 || value > Integer.MAX_VALUE)
            throw new IllegalArgumentException("Original refining calculation exceeds its native integer range");
        return (int) value;
    }

    /** Original NewPlayerStrength.lua; eligibility is supplied by server-owned character and buff data. */
    public static boolean newPlayerDiscount(boolean dataReady, long createdAt, boolean usedForSlot, int recordedLevel, boolean hasBuff31036) {
        return dataReady && createdAt >= 1713999600L && !usedForSlot && recordedLevel >= 0 && recordedLevel < 6 && hasBuff31036;
    }
}
