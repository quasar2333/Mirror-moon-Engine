package com.ultimate_kevin.mirror_moon_engine.rpg.runtime;

import com.ultimate_kevin.mirror_moon_engine.rpg.model.*;
import java.util.*;
import java.util.function.ToIntFunction;

/** Prepares every selected pool, cost and shortcut before a single server-thread commit. */
public final class TalentRecommendations {
    private TalentRecommendations() {}
    public static final class Prepared {
        private final String failure, expected, heart;
        private final int plan;
        private final long cost;
        private final Map<String, Integer> ranks, buffs;
        private final Map<String, String> selections;
        private final List<String> loadout;
        private boolean committed;
        private Prepared(String failure, TalentRecommendation request, long cost, Map<String, Integer> ranks,
                         Map<String, String> selections, Map<String, Integer> buffs, List<String> loadout) {
            this.failure = failure; this.expected = request.selections(); this.heart = request.heart(); this.plan = request.plan();
            this.cost = cost; this.ranks = Map.copyOf(ranks); this.selections = Map.copyOf(selections);
            this.buffs = Map.copyOf(buffs); this.loadout = List.copyOf(loadout);
        }
        public String failure() { return failure; }
        public boolean valid() { return failure.isEmpty(); }
        public long cost() { return cost; }
        public Map<String, Integer> buffs() { return buffs; }
        public Map<String, String> selections() { return selections; }
        public List<String> loadout() { return loadout; }
        public void commit(PlayerProgress.Character c) {
            if (!valid() || committed || c.cultivation < cost || !heart.equals(c.activeKungfu) || plan != c.talentPlan
                    || !expected.equals(TalentRecommendation.fingerprint(c.talents))) throw new IllegalStateException("奇穴准备结果已失效");
            c.cultivation -= cost; c.skillRanks.putAll(ranks); c.talents.clear(); c.talents.putAll(selections);
            c.loadout.clear(); c.loadout.addAll(loadout);
            c.talentPlans.put(plan, new LinkedHashMap<>(selections)); committed = true;
        }
    }
    private static Prepared failure(TalentRecommendation request, String message) {
        return new Prepared(message, request, 0, Map.of(), Map.of(), Map.of(), List.of());
    }
    private static boolean context(SkillDefinition skill, SkillDefinition heart) {
        return skill.ui.page == SkillUi.Page.SCHOOL && skill.ui.schoolId == heart.ui.schoolId
                && skill.ui.mountKungfuId == heart.kungfu.mountId
                && (skill.kungfu.required.isEmpty() || skill.kungfu.required.equals(heart.id));
    }
    /** Keep already selected mixed choices in their existing native point/shortcut slots. */
    private static List<String> mixedOrder(Map<String, String> before, String pool, List<String> chosen) {
        var result = new ArrayList<>(Collections.nCopies(3, "")); var remaining = new ArrayList<>(chosen);
        for (int index = 0; index < 3; index++) {
            String previous = before.get(pool + "#" + index);
            if (previous == null && index == 0) previous = before.get(pool);
            if (remaining.remove(previous)) result.set(index, previous);
        }
        for (int index = 0; index < 3; index++) if (result.get(index).isEmpty()) result.set(index, remaining.remove(0));
        return result;
    }
    public static Prepared prepare(PlayerProgress.Character c, TalentRecommendation request,
                                   Map<String, SkillDefinition> library, ToIntFunction<String> revision,
                                   SkillRequirements.Context conditions) {
        try{return prepare(c,request,library,revision,conditions,Jx3TalentRules.bundled());}
        catch(java.io.IOException invalid){throw new IllegalStateException("内置奇穴费用规则无法读取",invalid);}
    }
    public static Prepared prepare(PlayerProgress.Character c,TalentRecommendation request,
                                   Map<String,SkillDefinition> library,ToIntFunction<String> revision,
                                   SkillRequirements.Context conditions,Jx3TalentRules rules){
        if (!request.heart().equals(c.activeKungfu) || request.plan() != c.talentPlan
                || !request.selections().equals(TalentRecommendation.fingerprint(c.talents)))
            return failure(request, "心法或奇穴方案已改变，请重新确认");
        var heart = library.get(request.heart());
        if (heart == null || !heart.kungfu.heart() || SkillLearning.rank(c, heart) < 1 || c.stats.level < heart.growth.minimumLevel)
            return failure(request, "请先启用已学会的心法");
        for (var entry : request.revisions().entrySet())
            if (!library.containsKey(entry.getKey()) || revision.applyAsInt(entry.getKey()) != entry.getValue())
                return failure(request, "武学资料已更新，请重新打开指导");
        if (c.loadout == null || c.loadout.size() != Jx3ActionBarSlots.TOTAL) return failure(request, "快捷栏资料无效");
        var pools = new LinkedHashMap<String, List<String>>();
        long cost = 0; var ranks = new LinkedHashMap<String, Integer>(); var buffs = new LinkedHashMap<String, Integer>();
        for (String id : request.chosen()) {
            var skill = library.get(id);
            if (skill == null || skill.kungfu.heart() || !context(skill, heart) || skill.growth.talentGroup.isEmpty())
                return failure(request, "推荐中有不属于当前心法的奇穴");
            if (c.stats.level < skill.growth.minimumLevel) return failure(request, "尚未达到推荐奇穴的学习等级");
            pools.computeIfAbsent(skill.growth.talentKey(), unused -> new ArrayList<>()).add(id);
            if (SkillLearning.rank(c, skill) == 0) {
                String reason = SkillLearning.learnFailure(c, skill, conditions); if (!reason.isEmpty()) return failure(request, reason);
                cost += skill.growth.costFor(1); ranks.put(id, 1);
                skill.growth.unlock.consumedBuffs(conditions).forEach((key, count) -> buffs.merge(key, count, Integer::sum));
            }
        }
        for (var entry : buffs.entrySet()) if (conditions.buffStacks(entry.getKey()) < entry.getValue())
            return failure(request, "学习所需状态层数不足");
        var selections = new LinkedHashMap<>(c.talents); var replacements = new HashMap<String, String>();
        for (var pool : pools.entrySet()) {
            var members = library.values().stream().filter(s -> s.growth.talentKey().equals(pool.getKey())).toList();
            int limit = members.get(0).growth.talentChoices;
            if (pool.getValue().size() != limit || limit != 1 && limit != 3
                    || members.stream().anyMatch(s -> s.growth.talentChoices != limit || !context(s, heart)
                    || limit == 3 && s.ui.talentKind != SkillUi.TalentKind.MIXED))
                return failure(request, "推荐奇穴池配置不一致，混选池需要三个不同招式");
            var before = new ArrayList<String>();
            for (int index = 0; index < limit; index++) before.add(c.talents.getOrDefault(pool.getKey() + (limit == 1 ? "" : "#" + index),
                    index == 0 ? c.talents.getOrDefault(pool.getKey(), "") : ""));
            var after = limit == 3 ? mixedOrder(c.talents, pool.getKey(), pool.getValue()) : pool.getValue();
            selections.remove(pool.getKey()); for (int index = 0; index < 3; index++) selections.remove(pool.getKey() + "#" + index);
            if (limit == 1) selections.put(pool.getKey(), after.get(0)); else TalentSelections.replace(selections, pool.getKey(), after);
            for (int index = 0; index < limit; index++) if (!before.get(index).isEmpty() && !before.get(index).equals(after.get(index)))
                replacements.put(before.get(index), after.get(index));
        }
        var future = new PlayerProgress.Character(); future.stats = c.stats; future.skillRanks.putAll(c.skillRanks); future.skillRanks.putAll(ranks);
        if (!TalentSelections.validPlan(future, selections, library)) return failure(request, "推荐中有无效的奇穴选择");
        try{cost=Math.addExact(cost,NativeTalentCosts.quote(heart,c.talents,selections,library,rules));}
        catch(IllegalArgumentException invalid){return failure(request,invalid.getMessage());}
        if(cost!=request.cost())return failure(request,"修为费用已改变，请重新确认");
        if(cost>c.cultivation)return failure(request,"修为不足以学习并应用推荐奇穴");
        var loadout = new ArrayList<>(c.loadout);
        if (request.replaceShortcuts()) for (int slot = 0; slot < loadout.size(); slot++)
            if (!c.itemShortcuts.containsKey(slot) && replacements.containsKey(loadout.get(slot))) loadout.set(slot, replacements.get(loadout.get(slot)));
        return new Prepared("", request, cost, ranks, selections, buffs, loadout);
    }
}
