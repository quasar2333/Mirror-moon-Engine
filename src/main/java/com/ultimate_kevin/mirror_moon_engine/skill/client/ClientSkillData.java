package com.ultimate_kevin.mirror_moon_engine.skill.client;

import com.ultimate_kevin.mirror_moon_engine.skill.runtime.SkillRuntimeSnapshot;

import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;

public final class ClientSkillData {

    private static final ClientSkillData INSTANCE = new ClientSkillData();

    private final Set<String> unlockedSkills = new LinkedHashSet<>();
    private final Map<Integer, String> equippedSkillSlots = new LinkedHashMap<>();
    private final Map<String, SkillCooldownSnapshot> skillCooldowns = new LinkedHashMap<>();

    private String characterId = "";
    private int gcdRemainingTicks = 0;

    private ClientSkillData() {
    }

    public static ClientSkillData getInstance() {
        return INSTANCE;
    }

    public synchronized boolean hasCharacter() {
        return characterId != null && !characterId.isBlank();
    }

    public synchronized String getCharacterId() {
        return characterId;
    }

    public synchronized void setCharacterId(String characterId) {
        this.characterId = characterId == null ? "" : characterId;
    }

    public synchronized Set<String> getUnlockedSkills() {
        return Set.copyOf(unlockedSkills);
    }

    public synchronized void setUnlockedSkills(Collection<String> skills) {
        unlockedSkills.clear();
        if (skills != null) {
            unlockedSkills.addAll(skills);
        }
    }

    public synchronized boolean isSkillUnlocked(String skillId) {
        return skillId != null && unlockedSkills.contains(skillId);
    }

    public synchronized void setSkillInSlot(int slot, String skillId) {
        if (skillId == null || skillId.isBlank()) {
            equippedSkillSlots.remove(slot);
            return;
        }
        equippedSkillSlots.put(slot, skillId);
    }

    public synchronized String getSkillInSlot(int slot) {
        return equippedSkillSlots.getOrDefault(slot, "");
    }

    public synchronized boolean isGcdReady() {
        return gcdRemainingTicks <= 0;
    }

    public synchronized void setGcdRemainingTicks(int gcdRemainingTicks) {
        this.gcdRemainingTicks = Math.max(0, gcdRemainingTicks);
    }

    public synchronized int getGcdRemainingTicks() {
        return gcdRemainingTicks;
    }

    public synchronized void setSkillCooldown(String skillId, int remainingTicks, int totalTicks) {
        if (skillId == null || skillId.isBlank()) {
            return;
        }
        skillCooldowns.put(skillId, new SkillCooldownSnapshot(Math.max(0, remainingTicks), Math.max(0, totalTicks)));
    }

    public synchronized int getSkillCdRemaining(String skillId) {
        return skillCooldowns.getOrDefault(skillId, SkillCooldownSnapshot.EMPTY).remainingTicks();
    }

    public synchronized int getSkillCdTotal(String skillId) {
        return skillCooldowns.getOrDefault(skillId, SkillCooldownSnapshot.EMPTY).totalTicks();
    }

    public synchronized boolean isOnCooldown(String skillId) {
        return getSkillCdRemaining(skillId) > 0;
    }

    public synchronized void tick() {
        if (gcdRemainingTicks > 0) {
            gcdRemainingTicks--;
        }

        if (skillCooldowns.isEmpty()) {
            return;
        }

        for (Map.Entry<String, SkillCooldownSnapshot> entry : skillCooldowns.entrySet()) {
            SkillCooldownSnapshot current = entry.getValue();
            if (current.remainingTicks() <= 0) {
                continue;
            }
            entry.setValue(new SkillCooldownSnapshot(current.remainingTicks() - 1, current.totalTicks()));
        }
    }

    public synchronized void applySnapshot(SkillRuntimeSnapshot snapshot) {
        clear();
        if (snapshot == null) {
            return;
        }

        characterId = snapshot.activeCharacterId();
        gcdRemainingTicks = snapshot.gcdRemainingTicks();
        unlockedSkills.addAll(snapshot.unlockedSkills());
        equippedSkillSlots.putAll(snapshot.equippedSkillSlots());
        for (Map.Entry<String, SkillRuntimeSnapshot.SkillCooldown> entry : snapshot.skillCooldowns().entrySet()) {
            skillCooldowns.put(entry.getKey(), new SkillCooldownSnapshot(entry.getValue().remainingTicks(), entry.getValue().totalTicks()));
        }
    }

    public synchronized void clear() {
        characterId = "";
        gcdRemainingTicks = 0;
        unlockedSkills.clear();
        equippedSkillSlots.clear();
        skillCooldowns.clear();
    }

    private record SkillCooldownSnapshot(int remainingTicks, int totalTicks) {
        private static final SkillCooldownSnapshot EMPTY = new SkillCooldownSnapshot(0, 0);
    }
}
