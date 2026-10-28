package com.ultimate_kevin.mirror_moon_engine.rpg.client;

import net.minecraft.network.chat.Component;

/** Numeric filtering over the same original WndEdit paint and native editing state. */
final class Jx3OriginalNumberField extends Jx3OriginalEditBox {
    Jx3OriginalNumberField(Jx3Layout layout, String section, Jx3Layout.Rect bounds) {
        this(layout, section, bounds, Component.empty());
    }
    Jx3OriginalNumberField(Jx3Layout layout, String section, Jx3Layout.Rect bounds, Component title) {
        super(layout, section, bounds, title);
        setFilter(value -> value.matches("[0-9]*"));
    }
}
