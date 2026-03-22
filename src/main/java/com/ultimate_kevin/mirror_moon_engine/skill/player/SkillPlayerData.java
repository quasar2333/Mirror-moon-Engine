package com.ultimate_kevin.mirror_moon_engine.skill.player;

import com.ultimate_kevin.mirror_moon_engine.skill.model.PlayerCharacterState;
import com.ultimate_kevin.mirror_moon_engine.skill.model.PlayerSkillState;
import com.ultimate_kevin.mirror_moon_engine.skill.model.SkillGcdPolicy;
import com.ultimate_kevin.mirror_moon_engine.skill.runtime.SkillRuntimeSnapshot;

import java.util.LinkedHashSet;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

public class SkillPlayerData {

    private final Map<String, PlayerCharacterState> characterStates = new LinkedHashMap<>();
    private final Map<String, PlayerSkillState> skillStates = new LinkedHashMap<>();

    private String activeCharacterId = "";
    private long gcdEndsAtTick = 0L;

    public boolean hasActiveCharacter() {
        return activeCharacterId != null && !activeCharacterId.isBlank();
    }

    public String getActiveCharacterId() {
        return activeCharacterId;
    }

    public void selectCharacter(String characterId) {
        activeCharacterId = characterId == null ? "" : characterId;
        if (hasActiveCharacter()) {
            characterStates.computeIfAbsent(activeCharacterId, ignored -> PlayerCharacterState.empty(""));
        }
    }

    public PlayerCharacterState getOrCreateCharacterState(String characterId) {
        return characterStates.computeIfAbsent(characterId, ignored -> PlayerCharacterState.empty(""));
    }

    public void setCharacterState(String characterId, PlayerCharacterState state) {
        if (characterId == null || characterId.isBlank() || state == null) {
            return;
        }
        characterStates.put(characterId, state);
    }

    public PlayerCharacterState getActiveCharacterState() {
        if (!hasActiveCharacter()) {
            return PlayerCharacterState.empty("");
        }
        return getOrCreateCharacterState(activeCharacterId);
    }

    public void setEquippedSkill(int slot, String skillId) {
        if (!hasActiveCharacter()) {
            return;
        }
        PlayerCharacterState current = getOrCreateCharacterState(activeCharacterId);
        PlayerCharacterState updated = current.withEquippedSkill(slot, skillId);
        characterStates.put(activeCharacterId, updated);
        if (skillId != null && !skillId.isBlank()) {
            unlockSkill(skillId);
        }
    }

    public Set<String> getUnlockedSkills() {
        return skillStates.entrySet().stream()
                .filter(entry -> entry.getValue().unlocked())
                .map(Map.Entry::getKey)
                .collect(Collectors.collectingAndThen(Collectors.toCollection(LinkedHashSet::new), Set::copyOf));
    }

    public void unlockSkill(String skillId) {
        if (skillId == null || skillId.isBlank()) {
            return;
        }
        skillStates.merge(skillId, PlayerSkillState.unlockedState(), (current, ignored) -> current.withUnlocked(true));
    }

    public boolean isSkillUnlocked(String skillId) {
        if (skillId == null || skillId.isBlank()) {
            return false;
        }
        PlayerSkillState state = skillStates.get(skillId);
        if (state != null && state.unlocked()) {
            return true;
        }
        return getActiveCharacterState().equippedSkills().containsValue(skillId);
    }

    public PlayerSkillState getSkillState(String skillId) {
        return skillStates.getOrDefault(skillId, PlayerSkillState.locked());
    }

    public boolean isGlobalCooldownReady(long currentTick) {
        return getGlobalCooldownRemaining(currentTick) <= 0;
    }

    public int getGlobalCooldownRemaining(long currentTick) {
        if (gcdEndsAtTick <= currentTick) {
            return 0;
        }
        return (int) Math.max(0L, gcdEndsAtTick - currentTick);
    }

    public void markCast(String skillId, long currentTick, SkillGcdPolicy gcdPolicy, int skillCooldownTicks) {
        if (skillId == null || skillId.isBlank()) {
            return;
        }
        unlockSkill(skillId);
        skillStates.put(skillId, getSkillState(skillId).withCooldown(currentTick, skillCooldownTicks));
        if (gcdPolicy.blocksDuringGcd()) {
            gcdEndsAtTick = Math.max(gcdEndsAtTick, currentTick + gcdPolicy.defaultGcdTicks());
        }
    }

    public SkillRuntimeSnapshot createRuntimeSnapshot(long currentTick) {
        if (!hasActiveCharacter()) {
            return SkillRuntimeSnapshot.EMPTY;
        }

        LinkedHashMap<String, SkillRuntimeSnapshot.SkillCooldown> cooldowns = new LinkedHashMap<>();
        for (Map.Entry<String, PlayerSkillState> entry : skillStates.entrySet()) {
            if (!entry.getValue().unlocked()) {
                continue;
            }
            cooldowns.put(
                    entry.getKey(),
                    new SkillRuntimeSnapshot.SkillCooldown(
                            entry.getValue().cooldownRemainingTicks(currentTick),
                            entry.getValue().cooldownTotalTicks()
                    )
            );
        }

        return new SkillRuntimeSnapshot(
                activeCharacterId,
                getUnlockedSkills(),
                new LinkedHashMap<>(getActiveCharacterState().equippedSkills()),
                getGlobalCooldownRemaining(currentTick),
                cooldowns
        );
    }

    public void copyFrom(SkillPlayerData other) {
        if (other == null) {
            return;
        }
        characterStates.clear();
        characterStates.putAll(other.characterStates);
        skillStates.clear();
        skillStates.putAll(other.skillStates);
        activeCharacterId = other.activeCharacterId;
        gcdEndsAtTick = other.gcdEndsAtTick;
    }
}
