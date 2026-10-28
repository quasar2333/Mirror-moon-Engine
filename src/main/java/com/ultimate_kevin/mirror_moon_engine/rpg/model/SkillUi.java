package com.ultimate_kevin.mirror_moon_engine.rpg.model;

/** Presentation only. These values never grant skills, change damage or select server talents. */
public final class SkillUi {
    public enum Page { SCHOOL, MONSTER }
    public enum TalentKind { LEGACY, CORE, REGULAR, MIXED }
    public Page page = Page.SCHOOL;
    public TalentKind talentKind = TalentKind.LEGACY;
    public int schoolId, mountKungfuId, kungfuId, section, order, iconId;
    /** Explicit display link for original guide icons/recommendations; zero keeps authored skills unlinked. */
    public int originalSkillId;
    /** Original passive Box presentation. Does not change the authored skill's gameplay. */
    public boolean passiveIcon;
    public int talentColor;
    /** Original nAutoPriority: absent excludes a skill from the default assistant; zero is valid. */
    public Integer autoPriority;

    public boolean valid() {
        return page != null && talentKind != null && schoolId >= 0 && schoolId <= 999 && mountKungfuId >= 0 && mountKungfuId <= 999999
                && kungfuId >= 0 && kungfuId <= 999999 && section >= 0 && section <= 1
                && order >= 0 && order <= 999999 && iconId >= 0 && iconId <= 999999
                && originalSkillId >= 0 && originalSkillId <= 999999
                && talentColor >= 0 && talentColor <= 4
                && (autoPriority == null || autoPriority >= -1000000 && autoPriority <= 1000000);
    }
}
