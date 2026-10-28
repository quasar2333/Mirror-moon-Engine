package com.ultimate_kevin.mirror_moon_engine.rpg.model;

/** ActionBarBind's five fields reference existing systems; they contain no items or skill copies. */
public record CombatPreset(String heart, int equipment, int talent, int page, int name) {
    public static final CombatPreset EMPTY = new CombatPreset("", 0, 0, 0, 0);

    public boolean valid() {
        return heart != null && (heart.isEmpty() || SkillKungfu.identifier(heart))
                && equipment >= 0 && equipment <= 4 && talent >= 0 && talent <= 5
                && page >= 0 && page <= Jx3ActionBarSlots.MAIN_PAGES && name >= 0 && name <= 5;
    }

    public boolean empty() { return equals(EMPTY); }
}
