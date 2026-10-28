package com.ultimate_kevin.mirror_moon_engine.rpg.model;

import java.io.IOException;
import java.nio.charset.Charset;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;

/** Original AutoSelectDiamond: levels 1–6, minimum DiamondCost, bound/small stacks first. */
public final class Jx3RefiningPlanner {
    private static final int LEVELS = 6;
    private final Jx3RefiningRules rules;
    private final Jx3RefiningMath math;
    private final double[] costs = new double[LEVELS + 1];

    /** Order is the bag/cell display order; saved Minecraft addresses need not be contiguous. */
    public record Source(int address, int order, int level, boolean bound, int count) {
        public Source {
            if (address < 0 || order < 0 || level < 1 || level > 10 || count < 1 || count > 65535)
                throw new IllegalArgumentException("Invalid original automatic-fill source");
        }
    }
    public record Choice(int address, int count) {}
    public record Plan(List<Choice> choices, boolean insufficient) {
        public Plan { choices = List.copyOf(choices); }
    }

    public Jx3RefiningPlanner(Jx3RefiningRules rules) throws IOException {
        this.rules = java.util.Objects.requireNonNull(rules);
        math = new Jx3RefiningMath(rules);
        try (var input = Jx3RefiningPlanner.class.getResourceAsStream("/assets/mirror_moon_engine/ui/refining/diamond_cost.txt")) {
            if (input == null) throw new IOException("Missing original automatic-fill cost table");
            var table = new Jx3TableIndex(input, Charset.forName("GB18030"), "dwID");
            if (table.size() != 9 || !table.columns().equals(List.of("dwID", "nLevel", "fCost")))
                throw new IOException("Unexpected original automatic-fill cost table");
            for (int level = 1; level <= LEVELS; level++) {
                var row = table.row(level);
                if (!Integer.toString(level).equals(row.get("nLevel"))) throw new IOException("Missing original automatic-fill level");
                // KG_Table's 'f' column loads a float, then promotes it to Lua's double.
                try { costs[level] = Float.parseFloat(row.get("fCost")); }
                catch (NumberFormatException invalid) { throw new IOException("Invalid original material cost", invalid); }
                if (!Double.isFinite(costs[level]) || costs[level] <= 0) throw new IOException("Invalid original material cost");
            }
        }
    }

    public Plan plan(Jx3EquipmentSlot slot, Jx3RefiningRules.Progress progress, List<Source> available,
                     boolean discountEligible, boolean discountEnabled) throws IOException {
        if (rules.atMaximum(slot, progress)) throw new IllegalArgumentException("Original slot is already fully refined");
        var addresses = new HashSet<Integer>();
        var sources = new ArrayList<List<Source>>();
        for (int i = 0; i <= LEVELS; i++) sources.add(new ArrayList<>());
        for (var source : List.copyOf(available)) {
            if (!addresses.add(source.address())) throw new IllegalArgumentException("Duplicate automatic-fill source address");
            // The current original script explicitly scans six levels, even though higher stones exist.
            if (source.level() <= LEVELS) sources.get(source.level()).add(source);
        }
        int maximum = rules.maximumMaterialCount(slot, progress);
        int[] counts = new int[LEVELS + 1];
        double[] values = new double[LEVELS + 1];
        var order = Comparator.comparing(Source::bound).reversed().thenComparingInt(Source::count).thenComparingInt(Source::order);
        for (int level = 1; level <= LEVELS; level++) {
            sources.get(level).sort(order);
            counts[level] = sources.get(level).stream().mapToInt(Source::count).sum();
            if (counts[level] == 0) continue;
            int count = Math.min(maximum, counts[level]);
            int chance = chance(slot, progress, level, count, discountEligible, discountEnabled);
            while (chance == Jx3RefiningRules.PROBABILITY_SCALE && count > 1)
                chance = chance(slot, progress, level, --count, discountEligible, discountEnabled);
            // Preserve the source's fixed-point truncation before deriving a unit percentage.
            values[level] = chance / (double) count * 100 / Jx3RefiningRules.PROBABILITY_SCALE;
        }
        int free = maximum;
        double value = 0;
        int[] chosen = new int[LEVELS + 1];
        for (int level = LEVELS; level >= 1; level--) {
            chosen[level] = Math.min(free, counts[level]);
            value += chosen[level] * values[level];
            free -= chosen[level];
            if (free == 0) break;
        }
        boolean insufficient = value < 100;
        if (!insufficient) {
            var search = new Search(maximum, counts, values);
            search.visit(0, LEVELS, 0, 0);
            chosen = search.best;
        }
        var choices = new ArrayList<Choice>();
        for (int level = 1; level <= LEVELS; level++) {
            int remaining = chosen[level];
            for (var source : sources.get(level)) {
                int amount = Math.min(remaining, source.count());
                if (amount > 0) choices.add(new Choice(source.address(), amount));
                remaining -= amount;
                if (remaining == 0) break;
            }
        }
        return new Plan(choices, insufficient);
    }

    private int chance(Jx3EquipmentSlot slot, Jx3RefiningRules.Progress progress, int level, int count,
                       boolean discountEligible, boolean discountEnabled) throws IOException {
        return math.quote(slot, progress, List.of(new Jx3RefiningMath.Stone(level, count)), discountEligible)
                .displayedChance(discountEnabled);
    }

    private final class Search {
        final int maximum;
        final int[] counts, current = new int[LEVELS + 1];
        final double[] values;
        int[] best = new int[LEVELS + 1];
        double bestCost = Double.POSITIVE_INFINITY;
        Search(int maximum, int[] counts, double[] values) { this.maximum = maximum; this.counts = counts; this.values = values; }
        void visit(int count, int level, double cost, double value) {
            if (cost > bestCost || count > maximum) return;
            if (value >= 100) {
                if (cost < bestCost) { bestCost = cost; best = current.clone(); }
                return;
            }
            if (level == 0 || counts[level] > 0 && value + (maximum - count) * values[level] < 100) return;
            int limit = Math.min(maximum - count, counts[level]);
            for (int amount = 0; amount <= limit; amount++) {
                current[level] = amount;
                visit(count + amount, level - 1, cost + costs[level] * amount, value + values[level] * amount);
            }
            current[level] = 0;
        }
    }
}
