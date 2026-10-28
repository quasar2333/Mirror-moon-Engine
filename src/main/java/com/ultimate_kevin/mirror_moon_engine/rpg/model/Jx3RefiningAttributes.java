package com.ultimate_kevin.mirror_moon_engine.rpg.model;

import java.util.List;

/** Native GetMagicAttribByStrengthLevel, including its separate coefficient table and rounding. */
public final class Jx3RefiningAttributes {
    // SO3ItemHouseX64.dll 0x180040550, read by the actual magic-attribute path at 0x180023684.
    private static final double[] COEFFICIENT = {0, .005, .013, .024, .038, .055, .075, .098, .124};
    private Jx3RefiningAttributes() {}

    /** RefinePanel.GetStrength compares the slot's saved quality with this item's quality level. */
    public static int effectiveLevel(Jx3EquipmentCatalog.Entry item, Jx3RefiningRules.Progress slot, int intrinsic) {
        int maximum = item.integer("MaxStrengthLevel");
        if (maximum < 0 || maximum > 8 || intrinsic < 0 || intrinsic > maximum)
            throw new IllegalArgumentException("Unsupported original intrinsic refinement level");
        return slot.quality() >= item.integer("Level") && slot.level() >= intrinsic
                ? Math.min(slot.level(), maximum) : intrinsic;
    }

    private static double strengthen(double value, int level) {
        if (!Double.isFinite(value) || value != Math.rint(value) || value < Integer.MIN_VALUE || value > Integer.MAX_VALUE)
            throw new IllegalArgumentException("Original refinement requires a native integer attribute");
        double delta = value * COEFFICIENT[level] + .5;
        if (delta < Integer.MIN_VALUE || delta > Integer.MAX_VALUE)
            throw new IllegalArgumentException("Original refinement delta exceeds its integer range");
        long result = (long) value + (int) delta;
        if (result < Integer.MIN_VALUE || result > Integer.MAX_VALUE)
            throw new IllegalArgumentException("Original refined attribute exceeds its integer range");
        return result;
    }

    public static Jx3EquipmentAttributes.Attribute apply(Jx3RefiningRules rules,
            Jx3EquipmentAttributes.Attribute value, int level) {
        if (level < 0 || level >= COEFFICIENT.length) throw new IllegalArgumentException("Invalid original refinement level");
        // Native strengthening operates on Magic1–16. Base attributes use GetBaseAttrib without this pass.
        if (level == 0 || !value.magic()) return value;
        var flags = rules.strengthable(value.type());
        if (!flags.firstValue() && !flags.secondValue()) return value;
        return new Jx3EquipmentAttributes.Attribute(value.type(), true, value.originalId(),
                flags.firstValue() ? strengthen(value.minimum(), level) : value.minimum(),
                flags.firstValue() ? strengthen(value.maximum(), level) : value.maximum(),
                flags.secondValue() ? strengthen(value.secondMinimum(), level) : value.secondMinimum(),
                flags.secondValue() ? strengthen(value.secondMaximum(), level) : value.secondMaximum());
    }

    public static List<Jx3EquipmentAttributes.Attribute> apply(Jx3RefiningRules rules,
            List<Jx3EquipmentAttributes.Attribute> values, int level) {
        return values.stream().map(value -> apply(rules, value, level)).toList();
    }
}
