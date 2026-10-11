package com.ultimate_kevin.mirror_moon_engine.client;

/** Latches the purpose of a press so losing a combat target cannot turn a hold into mining. */
public final class PrimaryActionState<T> {
    private boolean active;
    private T target;

    public void begin(T selectedTarget) {
        active = true;
        target = selectedTarget;
    }

    public void end() {
        active = false;
        target = null;
    }

    public T target() {
        return target;
    }

    public boolean canMine() {
        return active && target == null;
    }
}
