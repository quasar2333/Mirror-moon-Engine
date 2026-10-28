package com.ultimate_kevin.mirror_moon_engine.rpg.client;

/** Equipment Box bounds stay in half-source-pixel canvas coordinates. */
final class Jx3EquipmentBoxLayout {
    private Jx3EquipmentBoxLayout() {}

    static Jx3ControlLayout.Box bounds(Jx3Layout source, String section) {
        return Jx3ControlLayout.within(source, section, source.root()).half();
    }

    static int nativeOrigin(double origin, double size) {
        return (int) Math.floor(origin + (size - 16) * .5);
    }

    static float shift(double origin, double size, int nativeOrigin) {
        return (float) (origin + (size - 16) * .5 - nativeOrigin);
    }
}
