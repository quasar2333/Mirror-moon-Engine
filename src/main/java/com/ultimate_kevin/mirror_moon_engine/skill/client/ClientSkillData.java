package com.ultimate_kevin.mirror_moon_engine.skill.client;

import com.ultimate_kevin.mirror_moon_engine.skill.runtime.SkillRuntimeSnapshot;

import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;

/**
 * 客户端技能数据单例 — 维护从服务端同步来的技能运行时状态
 */
public final class ClientSkillData {

    private static final ClientSkillData INSTANCE = new ClientSkillData();

    private final Set<String> unlockedSkills = new LinkedHashSet<>();
    private final Map<Integer, String> equippedSkillSlots = new LinkedHashMap<>();
    private final Map<String, SkillCooldownSnapshot> skillCooldowns = new LinkedHashMap<>();

    private String characterId = "";
    private int gcdRemainingTicks = 0;

    // 蓝量
    private float currentMana = 0f;
    private float maxMana = 0f;

    private ClientSkillData() {
    }

    public static ClientSkillData getInstance() {
        return INSTANCE;
    }

    // ——— 角色 ———

    public synchronized boolean hasCharacter() {
        return characterId != null && !characterId.isBlank();
    }

    public synchronized String getCharacterId() {
        return characterId;
    }

    public synchronized void setCharacterId(String characterId) {
        this.characterId = characterId == null ? "" : characterId;
    }

    // ——— 技能解锁 ———

    public synchronized Set<String> getUnlockedSkills() {
        return Set.copyOf(unlockedSkills);
    }

    public synchronized void setUnlockedSkills(Collection<String> skills) {
        unlockedSkills.clear();
        if (skills != null) unlockedSkills.addAll(skills);
    }

    public synchronized boolean isSkillUnlocked(String skillId) {
        return skillId != null && unlockedSkills.contains(skillId);
    }

    // ——— 技能槽位 ———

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

    // ——— GCD ———

    public synchronized boolean isGcdReady() {
        return gcdRemainingTicks <= 0;
    }

    public synchronized void setGcdRemainingTicks(int gcdRemainingTicks) {
        this.gcdRemainingTicks = Math.max(0, gcdRemainingTicks);
    }

    public synchronized int getGcdRemainingTicks() {
        return gcdRemainingTicks;
    }

    // ——— 技能 CD ———

    public synchronized void setSkillCooldown(String skillId, int remainingTicks, int totalTicks) {
        if (skillId == null || skillId.isBlank()) return;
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

    // ——— 蓝量 ———

    public synchronized float getCurrentMana() {
        return currentMana;
    }

    public synchronized float getMaxMana() {
        return maxMana;
    }

    public synchronized float getManaPercent() {
        return maxMana > 0 ? currentMana / maxMana : 0f;
    }

    // ——— Tick / 同步 ———

    public synchronized void tick() {
        if (gcdRemainingTicks > 0) {
            gcdRemainingTicks--;
        }

        if (skillCooldowns.isEmpty()) return;
        for (Map.Entry<String, SkillCooldownSnapshot> entry : skillCooldowns.entrySet()) {
            SkillCooldownSnapshot current = entry.getValue();
            if (current.remainingTicks() <= 0) continue;
            entry.setValue(new SkillCooldownSnapshot(current.remainingTicks() - 1, current.totalTicks()));
        }
    }

    public synchronized void applySnapshot(SkillRuntimeSnapshot snapshot) {
        clear();
        if (snapshot == null) return;

        characterId = snapshot.activeCharacterId();
        gcdRemainingTicks = snapshot.gcdRemainingTicks();
        unlockedSkills.addAll(snapshot.unlockedSkills());
        equippedSkillSlots.putAll(snapshot.equippedSkillSlots());
        for (Map.Entry<String, SkillRuntimeSnapshot.SkillCooldown> entry : snapshot.skillCooldowns().entrySet()) {
            skillCooldowns.put(entry.getKey(),
                    new SkillCooldownSnapshot(entry.getValue().remainingTicks(), entry.getValue().totalTicks()));
        }
        currentMana = snapshot.currentMana();
        maxMana = snapshot.maxMana();
    }

    public synchronized void clear() {
        characterId = "";
        gcdRemainingTicks = 0;
        unlockedSkills.clear();
        equippedSkillSlots.clear();
        skillCooldowns.clear();
        currentMana = 0f;
        maxMana = 0f;
    }

    private record SkillCooldownSnapshot(int remainingTicks, int totalTicks) {
        private static final SkillCooldownSnapshot EMPTY = new SkillCooldownSnapshot(0, 0);
    }
}
