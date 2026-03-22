package com.ultimate_kevin.mirror_moon_engine.skill.runtime;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;

/**
 * 技能运行时快照 — 用于 S2C 同步到客户端
 */
public record SkillRuntimeSnapshot(
        String activeCharacterId,
        Set<String> unlockedSkills,
        Map<Integer, String> equippedSkillSlots,
        int gcdRemainingTicks,
        Map<String, SkillCooldown> skillCooldowns,
        float currentMana,
        float maxMana
) {
    public static final SkillRuntimeSnapshot EMPTY = new SkillRuntimeSnapshot(
            "", Set.of(), Map.of(), 0, Map.of(), 0f, 0f);

    public SkillRuntimeSnapshot {
        activeCharacterId = activeCharacterId == null ? "" : activeCharacterId;
        unlockedSkills = Collections.unmodifiableSet(new LinkedHashSet<>(unlockedSkills == null ? Set.of() : unlockedSkills));
        equippedSkillSlots = Collections.unmodifiableMap(new LinkedHashMap<>(equippedSkillSlots == null ? Map.of() : equippedSkillSlots));
        gcdRemainingTicks = Math.max(0, gcdRemainingTicks);
        skillCooldowns = Collections.unmodifiableMap(new LinkedHashMap<>(skillCooldowns == null ? Map.of() : skillCooldowns));
        currentMana = Math.max(0, currentMana);
        maxMana = Math.max(0, maxMana);
    }

    public record SkillCooldown(int remainingTicks, int totalTicks) {
        public SkillCooldown {
            remainingTicks = Math.max(0, remainingTicks);
            totalTicks = Math.max(0, totalTicks);
        }
    }
}
