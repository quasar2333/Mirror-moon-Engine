package com.ultimate_kevin.mirror_moon_engine.rpg.runtime;

import com.ultimate_kevin.mirror_moon_engine.rpg.model.SkillDefinition;

/** Shared server checks and UI reasons; requests never grant a heart or reset a skill clock. */
public final class KungfuActivation {
    private KungfuActivation() {}
    public static String failure(PlayerProgress.Character character,SkillDefinition heart,boolean casting,boolean combat,
                                 boolean available,long cooldown) {
        if (heart == null || !heart.kungfu.heart()) return "此心法定义已不存在";
        if (!available || !character.enabled) return "当前状态不能切换心法";
        if (casting) return "运功期间不能切换心法";
        if (combat) return "战斗期间不能切换心法";
        if (SkillLearning.rank(character,heart) < 1) return "尚未习得此心法";
        if (character.stats.level < heart.growth.minimumLevel) return "尚未达到此心法的使用等级";
        if (heart.id.equals(character.activeKungfu)) return "当前心法已启用";
        return cooldown > 0 ? "此心法尚在调息" : "";
    }
}
