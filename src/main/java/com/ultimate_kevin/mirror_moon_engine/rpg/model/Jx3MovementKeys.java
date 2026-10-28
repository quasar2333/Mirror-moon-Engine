package com.ultimate_kevin.mirror_moon_engine.rpg.model;

import java.util.HashSet;
import java.util.Set;
import java.util.function.BiPredicate;

/** Held game keys survive opening a window; newly typed keys remain text until released. */
public final class Jx3MovementKeys {
    private record Key(int code, int scan) {}
    private final Set<Key> held = new HashSet<>();
    private final Set<Key> movement = new HashSet<>();

    public void press(int code, int scan, boolean textInput) {
        var key = new Key(code, scan);
        if (held.add(key) && !textInput) movement.add(key);
    }
    public void release(int code, int scan) {
        var key = new Key(code, scan);
        held.remove(key); movement.remove(key);
    }
    public boolean down(BiPredicate<Integer, Integer> matches) {
        return movement.stream().anyMatch(key -> matches.test(key.code(), key.scan()));
    }
    public void clear() { held.clear(); movement.clear(); }
}
