package com.ultimate_kevin.mirror_moon_engine.rpg.runtime;

import com.ultimate_kevin.mirror_moon_engine.rpg.model.Jx3ActionBarSlots;
import com.ultimate_kevin.mirror_moon_engine.rpg.model.SkillDefinition;
import com.ultimate_kevin.mirror_moon_engine.rpg.model.SkillKungfu;
import java.util.LinkedHashMap;

/** A default page selects existing slots; it never copies or replaces their contents. */
public final class KungfuBarBindings {
    private KungfuBarBindings() {}

    public static int page(PlayerProgress.Character character, String skill) {
        return character.kungfuBarPages.getOrDefault(skill, 0);
    }

    public static String bind(PlayerProgress.Character character, SkillDefinition heart, int expected, int page) {
        if (heart == null || !heart.kungfu.heart()) return "此心法定义已不存在";
        if (SkillLearning.rank(character, heart) < 1) return "尚未习得此心法";
        if (expected < 0 || expected > Jx3ActionBarSlots.MAIN_PAGES || page < 0 || page > Jx3ActionBarSlots.MAIN_PAGES)
            return "主快捷栏页码无效";
        if (page(character, heart.id) != expected) return "此心法的快捷栏绑定已改变，请重新选择";
        if (page > 0 && !character.kungfuBarPages.containsKey(heart.id) && character.kungfuBarPages.size() >= 256)
            return "心法快捷栏绑定数量已达上限";
        if (page == 0) character.kungfuBarPages.remove(heart.id);
        else character.kungfuBarPages.put(heart.id, page);
        return "";
    }

    public static void sanitize(PlayerProgress.Character character) {
        if (character.kungfuBarPages == null) character.kungfuBarPages = new LinkedHashMap<>();
        character.kungfuBarPages.entrySet().removeIf(entry -> !SkillKungfu.identifier(entry.getKey())
                || entry.getValue() == null || entry.getValue() < 1 || entry.getValue() > Jx3ActionBarSlots.MAIN_PAGES);
        var iterator = character.kungfuBarPages.entrySet().iterator();
        int count = 0;
        while (iterator.hasNext()) {
            iterator.next();
            if (++count > 256) iterator.remove();
        }
    }
}
