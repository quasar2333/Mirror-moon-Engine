package com.ultimate_kevin.mirror_moon_engine.rpg.model;

/** Original NewSkillPanel color frames and presentation rules; no inferred combat restrictions. */
public final class Jx3TalentAppearance {
    private Jx3TalentAppearance() {}

    public static int frame(int color) {
        return switch (color) {
            case 1 -> 1;
            case 2 -> 2;
            case 3 -> 4;
            case 4 -> 5;
            default -> -1;
        };
    }

    public static int displayedColor(SkillDefinition skill, int coreColor, boolean selected) {
        if (selected) return skill.ui.talentColor;
        return skill.ui.talentKind == SkillUi.TalentKind.REGULAR ? coreColor : 0;
    }

    public static boolean matchingCore(SkillDefinition skill, int coreColor) {
        return skill.ui.talentKind != SkillUi.TalentKind.REGULAR || skill.ui.talentColor == 0
                || skill.ui.talentColor == coreColor;
    }
}
