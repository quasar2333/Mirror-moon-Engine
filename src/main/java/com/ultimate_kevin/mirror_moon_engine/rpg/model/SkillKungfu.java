package com.ultimate_kevin.mirror_moon_engine.rpg.model;

/** Gameplay membership is explicit; old UI grouping metadata remains presentation only. */
public final class SkillKungfu {
    public int mountId;
    public String required = "";

    public boolean heart() { return mountId > 0; }
    public static boolean identifier(String value) {
        return value != null && value.length() <= 96 && value.matches("[a-z0-9_]{1,32}:[a-z0-9_/]{1,64}")
                && !value.endsWith("/") && !value.contains(":/") && !value.contains("//");
    }
    public boolean valid(SkillDefinition skill) {
        if (mountId < 0 || mountId > 999999 || required == null || !required.isEmpty() && !identifier(required)
                || required.equals(skill.id)) return false;
        if (!heart()) return true;
        return required.isEmpty() && skill.ui != null && skill.ui.page == SkillUi.Page.SCHOOL
                && skill.ui.mountKungfuId == mountId && skill.growth != null && skill.growth.talentGroup.isEmpty()
                && skill.castMode == SkillDefinition.CastMode.INSTANT && skill.targetMode == SkillDefinition.TargetMode.SELF
                && !skill.participatesInGcd && skill.charges == 1 && skill.costs != null && skill.costs.isEmpty()
                && skill.effects != null && skill.effects.isEmpty();
    }
}
