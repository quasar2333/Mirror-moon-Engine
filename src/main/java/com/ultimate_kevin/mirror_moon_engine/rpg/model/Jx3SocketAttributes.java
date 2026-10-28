package com.ultimate_kevin.mirror_moon_engine.rpg.model;

/** SO3ItemHouse GetSlotAttrib scaling; distinct from refinement's additive half-up path. */
public final class Jx3SocketAttributes {
    private Jx3SocketAttributes() {}

    /** Native 0x180020798: levels0–6 and7+ use separate double expressions. */
    public static double coefficient(int level) {
        if (level < 0 || level > 10) throw new IllegalArgumentException("Invalid original diamond level");
        return level <= 6 ? level * .195 : (level * .65 - 3.2) * 1.3;
    }

    private static double scale(double value, double coefficient) {
        if (!Double.isFinite(value) || value != Math.rint(value) || value < Integer.MIN_VALUE || value > Integer.MAX_VALUE)
            throw new IllegalArgumentException("Original socket attribute requires an integer");
        // Preserve the native operation order and cvttsd2si truncation, including negative values.
        double result = value * coefficient * 43900 / 27800;
        long truncated = (long) result;
        if (truncated < Integer.MIN_VALUE || truncated > Integer.MAX_VALUE)
            throw new IllegalArgumentException("Original socket attribute exceeds its integer range");
        return truncated;
    }

    public static Jx3EquipmentAttributes.Attribute apply(Jx3RefiningRules rules,
            Jx3EquipmentAttributes.Attribute value, int diamondLevel) {
        double coefficient = coefficient(diamondLevel);
        var flags = rules.strengthable(value.type());
        if (!flags.firstValue() && !flags.secondValue()) return value;
        return new Jx3EquipmentAttributes.Attribute(value.type(), value.magic(), value.originalId(),
                flags.firstValue() ? scale(value.minimum(), coefficient) : value.minimum(),
                flags.firstValue() ? scale(value.maximum(), coefficient) : value.maximum(),
                flags.secondValue() ? scale(value.secondMinimum(), coefficient) : value.secondMinimum(),
                flags.secondValue() ? scale(value.secondMaximum(), coefficient) : value.secondMaximum());
    }
}
