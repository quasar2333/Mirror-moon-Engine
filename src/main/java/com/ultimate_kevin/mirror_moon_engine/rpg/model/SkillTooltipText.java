package com.ultimate_kevin.mirror_moon_engine.rpg.model;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/** User-facing skill values share the authoritative rank calculation and resource labels. */
public final class SkillTooltipText {
    private SkillTooltipText() {}
    private static String number(double value) { return BigDecimal.valueOf(value).stripTrailingZeros().toPlainString(); }

    public static List<String> basic(SkillDefinition skill, int rank, Map<String, RpgRules.Resource> resources) {
        return basic(skill,rank,resources,List.of());
    }
    public static List<String> basic(SkillDefinition skill, int rank, Map<String, RpgRules.Resource> resources,java.util.Collection<String> recipes) {
        var effective = SkillRecipe.apply(SkillGrowth.atRank(skill, Math.max(1, rank)),recipes);
        var lines = new ArrayList<String>();
        lines.add(skill.name + " · " + (rank > 0 ? rank + "重" : "未学会"));
        if (!skill.description.isEmpty()) lines.add(skill.description);
        lines.add("运功 " + number(effective.castTicks / 20d) + "秒  调息 " + number(effective.cooldownTicks / 20d) + "秒");
        lines.add("距离 " + number(effective.range) + "尺");
        String costs = effective.costs.entrySet().stream().filter(entry -> entry.getValue() > 0).map(entry -> {
            var resource = resources.get(entry.getKey());
            return (resource == null ? entry.getKey() : resource.name()) + " " + number(entry.getValue());
        }).collect(Collectors.joining("、"));
        if (!costs.isEmpty()) lines.add("消耗 " + costs);
        if(!recipes.isEmpty())lines.add("已装备秘籍 "+recipes.size()+"/"+SkillRecipeState.MAX_ACTIVE);
        return List.copyOf(lines);
    }
}
