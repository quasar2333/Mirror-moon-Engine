package com.ultimate_kevin.mirror_moon_engine.client;

import net.minecraft.util.Mth;

/** Converts camera-relative joystick input into the local input used by vanilla travel. */
public final class MovementReference {
    private MovementReference() {}

    public record Input(float sideways, float forward) {}

    /** Use today's camera yaw even during a held key or drag; do not latch a previous direction. */
    public static Input toPlayerInput(float cameraYaw, float playerYaw, float sideways, float forward) {
        float angle = (cameraYaw - playerYaw) * Mth.DEG_TO_RAD;
        float sin = Mth.sin(angle);
        float cos = Mth.cos(angle);
        return new Input(sideways * cos - forward * sin, forward * cos + sideways * sin);
    }
}
