package com.ultimate_kevin.mirror_moon_engine.client;

/** A mode owns both movement and facing; mouse gestures never switch modes implicitly. */
public enum ControlMode {
    JOYSTICK,
    TRADITIONAL;

    public ControlMode next() {
        return this == JOYSTICK ? TRADITIONAL : JOYSTICK;
    }

    public boolean steersWithCamera(boolean rightDragging) {
        return this == TRADITIONAL && rightDragging;
    }

    public String translationKey() {
        return "mirror_moon_engine.mode." + name().toLowerCase(java.util.Locale.ROOT);
    }
}
