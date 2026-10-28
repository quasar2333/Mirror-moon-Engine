package com.ultimate_kevin.mirror_moon_engine.rpg.runtime;

import com.ultimate_kevin.mirror_moon_engine.rpg.model.CombatPreset;
import java.util.LinkedHashMap;

/** Six server-owned reference tuples from ActionBarBind, with compare-before-write. */
public final class CombatPresets {
    private CombatPresets() {}

    public static String save(PlayerProgress.Character character, int slot, long expected, CombatPreset preset) {
        if (slot < 1 || slot > 6 || preset == null || !preset.valid()) return "战斗预设无效";
        if (character.combatPresetRevision != expected) return "战斗预设已改变，请重新打开";
        if (character.combatPresetRevision == Long.MAX_VALUE) return "战斗预设版本已达上限";
        if (preset.empty()) character.combatPresets.remove(slot);
        else character.combatPresets.put(slot, preset);
        character.combatPresetRevision++;
        return "";
    }

    public static void sanitize(PlayerProgress.Character character) {
        if (character.combatPresets == null) character.combatPresets = new LinkedHashMap<>();
        character.combatPresets.entrySet().removeIf(e -> e.getKey() == null || e.getKey() < 1 || e.getKey() > 6
                || e.getValue() == null || !e.getValue().valid() || e.getValue().empty());
        character.combatPresetRevision = Math.max(0, character.combatPresetRevision);
        character.presetPageSequence = Math.max(0, character.presetPageSequence);
        character.presetPage = Math.max(0, Math.min(5, character.presetPage));
    }
}
