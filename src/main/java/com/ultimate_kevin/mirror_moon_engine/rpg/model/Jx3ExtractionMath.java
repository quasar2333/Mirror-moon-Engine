package com.ultimate_kevin.mirror_moon_engine.rpg.model;

import java.io.IOException;
import java.nio.charset.Charset;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.TreeMap;

/** Original KDiamondManager equipment-box extraction value, fee and ValueToDiamond conversion. */
public final class Jx3ExtractionMath {
    private static final double[] SUBTYPE = {.42, .83, .5, .56, 1, 1, .71, 1, .5, .71, .71};
    private static final int[] BOX_SUBTYPE = {0, 0, 1, 2, 3, 4, 5, 5, 6, 7, 8, 9, 10};
    private final Jx3RefiningRules rules;
    private final TreeMap<Integer, List<Material>> returns = new TreeMap<>();
    private final double returnRate, normalDiscount, scriptDiscount;
    private final int basePrice, maximumFee, orangeQuality;

    public record Material(int table, int id, int count) {
        public Material {
            if (table != 5 || id < 1 || count < 1 || count > 1_000_000)
                throw new IllegalArgumentException("Invalid original extraction material");
        }
    }
    public record Quote(double value, int copper, List<Material> materials, boolean discounted) {
        public Quote { materials = List.copyOf(materials); }
    }

    public Jx3ExtractionMath(Jx3RefiningRules rules) throws IOException {
        this.rules = java.util.Objects.requireNonNull(rules);
        basePrice = rules.integerConstant("BasePriceOfOneLevelDiamond");
        maximumFee = rules.integerConstant("UnStrengthCostMax");
        orangeQuality = rules.integerConstant("OrangeEquipLevel");
        returnRate = rules.floatConstant("UnStrengthValueReturnRateMin", Float.NaN);
        if (returnRate != rules.floatConstant("UnStrengthValueReturnRateMax", Float.NaN))
            throw new IOException("The verified current extraction return range has changed");
        normalDiscount = rules.floatConstant("StrengthEquipDiscountCof", 1f);
        scriptDiscount = rules.floatConstant("StrengthEquipScriptDiscountCof", Float.NaN);
        var bound = new LinkedHashMap<Integer, Integer>();
        for (var item : Jx3StoneCatalog.bundled().all()) {
            if (!item.bound() || Integer.parseInt(item.effective().getOrDefault("SubType", "0")) == 0
                    || Integer.parseInt(item.effective().getOrDefault("MaxExistAmount", "0")) != 0) continue;
            if (bound.putIfAbsent(item.level(), item.id()) != null) throw new IOException("Ambiguous original bound diamond level");
        }
        String text;
        try (var input = Jx3ExtractionMath.class.getResourceAsStream("/assets/mirror_moon_engine/ui/refining/extraction_returns.tab")) {
            if (input == null) throw new IOException("Missing original extraction return table");
            byte[] raw = input.readNBytes(262145);
            if (raw.length > 262144) throw new IOException("Original extraction return table exceeds the limit");
            text = new String(raw, Charset.forName("GB18030"));
        }
        var lines = text.lines().filter(line -> !line.isBlank()).toList();
        var expected = new ArrayList<String>(); expected.add("MaxValue");
        for (int i = 1; i <= 8; i++) { expected.add("DiamondLevel" + i); expected.add("DiamondAmount" + i); }
        expected.addAll(List.of("FaultyDiamondTabType", "FaultyDiamondTabIndex", "FaultyDiamondCount"));
        if (lines.size() < 2 || lines.size() > 2048 || !Jx3TableIndex.fields(lines.get(0)).equals(expected))
            throw new IOException("Unexpected original extraction return header");
        for (String line : lines.subList(1, lines.size())) {
            var values = Jx3TableIndex.fields(line);
            if (values.size() != expected.size()) throw new IOException("Invalid original extraction return row");
            var merged = new TreeMap<Integer, Integer>();
            for (int i = 1; i <= 16; i += 2) {
                int level = number(values.get(i)), count = number(values.get(i + 1));
                if (level == 0 && count == 0) continue;
                var identity = bound.get(level);
                if (identity == null || count == 0) throw new IOException("Missing original bound extraction material");
                merged.merge(identity, count, Math::addExact);
            }
            int count = number(values.get(19));
            if (count > 0) {
                if (number(values.get(17)) != 5) throw new IOException("Unsupported original extraction material table");
                merged.merge(number(values.get(18)), count, Math::addExact);
            }
            var materials = merged.entrySet().stream().map(row -> new Material(5, row.getKey(), row.getValue())).toList();
            if (materials.isEmpty() || returns.putIfAbsent(number(values.get(0)), materials) != null)
                throw new IOException("Duplicate or empty original extraction return row");
        }
    }

    private static int number(String value) throws IOException {
        if (value.isBlank()) return 0;
        if (!value.matches("[0-9]{1,9}")) throw new IOException("Invalid original extraction number");
        return Integer.parseInt(value);
    }

    /** Native extraction uses saved level/quality, including an outdated season's progress. */
    public Quote quote(Jx3EquipmentSlot position, Jx3RefiningRules.Progress progress, boolean discountEligible) {
        if (progress.level() < 1 || progress.level() > rules.box(position).maximumLevel() || progress.quality() < 1)
            throw new IllegalArgumentException("No valid original slot refinement to extract");
        int quality = progress.level() >= 7 ? orangeQuality : progress.quality();
        double coefficient = SUBTYPE[BOX_SUBTYPE[Jx3RefiningRules.nativeBox(position)]]
                * .37037037037037035 * qualityCoefficient(quality, progress.level() >= 7 ? 5 : 4);
        double total = 0;
        for (int level = 1; level <= progress.level(); level++) {
            double weight = level < 8 ? (6 - level) * .5 + 1 : 1.05 / Math.pow(2, level - 7);
            double value = weight / coefficient * (level == 3 ? 13.690000000000001 : Math.pow(3.7, level - 1));
            if (level >= 6) value *= .83;
            if (discountEligible && level < 7) value *= scriptDiscount;
            total += value;
        }
        double returned = total * returnRate * normalDiscount;
        if (!Double.isFinite(returned) || returned < 0 || returned > Integer.MAX_VALUE)
            throw new IllegalArgumentException("Original extraction exceeds the native integer range");
        // The fee uses the untruncated value. Material conversion truncates it first.
        int copper = (int) Math.min(maximumFee, returned * basePrice * .01);
        return new Quote(returned, copper, materials((int) returned), discountEligible);
    }

    /** The extraction path intentionally uses the older two-piece curve, not the refining chance curve. */
    public static double qualityCoefficient(int quality, int color) {
        if (quality < 1 || quality > 1_000_000 || color < 4 || color > 5)
            throw new IllegalArgumentException("Invalid original extraction quality");
        double product = (double) quality * color;
        return product < 6400 ? Math.min(.4, 160 / product) + .8 : 2244.571 / product + .474286;
    }

    /** Native ordered-map lower_bound, falling back to the largest MaxValue above the table's range. */
    public List<Material> materials(int value) {
        if (value < 0) throw new IllegalArgumentException("Invalid original extraction value");
        var row = returns.ceilingEntry(value);
        return (row == null ? returns.lastEntry() : row).getValue();
    }
}
