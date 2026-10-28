package com.ultimate_kevin.mirror_moon_engine.rpg.runtime;

import com.ultimate_kevin.mirror_moon_engine.rpg.model.Jx3ActionBarSlots;
import com.ultimate_kevin.mirror_moon_engine.rpg.model.Jx3LifeCraftAction;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

/** A life-craft shortcut is a third object kind, separate from skills and inventory. */
public final class LifeCraftBindings {
    private LifeCraftBindings() {}

    public static boolean bind(PlayerProgress.Character character, int slot, int profession) {
        if (!slot(slot) || !Jx3LifeCraftAction.manufacturing(profession)) return false;
        character.loadout.set(slot, "");
        character.itemShortcuts.remove(slot);
        character.lifeCraftShortcuts.put(slot, profession);
        return true;
    }

    public static boolean swap(PlayerProgress.Character character, int from, int to) {
        if (!slot(from) || !slot(to)) return false;
        if (from == to) return true;
        Collections.swap(character.loadout, from, to);
        swap(character.itemShortcuts, from, to);
        swap(character.lifeCraftShortcuts, from, to);
        return true;
    }

    private static <T> void swap(Map<Integer, T> values, int from, int to) {
        T first = values.remove(from), second = values.remove(to);
        if (first != null) values.put(to, first);
        if (second != null) values.put(from, second);
    }

    public static void sanitize(PlayerProgress.Character character) {
        if (character.lifeCraftShortcuts == null) character.lifeCraftShortcuts = new LinkedHashMap<>();
        character.lifeCraftShortcuts.entrySet().removeIf(entry -> entry.getKey() == null || !slot(entry.getKey())
                || entry.getValue() == null || !Jx3LifeCraftAction.manufacturing(entry.getValue())
                || !character.loadout.get(entry.getKey()).isEmpty() || character.itemShortcuts.containsKey(entry.getKey()));
    }

    private static boolean slot(int slot) { return slot >= 0 && slot < Jx3ActionBarSlots.TOTAL; }
}
