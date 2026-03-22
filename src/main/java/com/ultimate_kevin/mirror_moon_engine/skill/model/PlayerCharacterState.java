package com.ultimate_kevin.mirror_moon_engine.skill.model;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

public record PlayerCharacterState(
        String selectedRoleId,
        int level,
        long experience,
        Set<String> unlockedNodeIds,
        Map<Integer, String> equippedSkills,
        Map<String, Integer> resourceValues,
        int currentHealth,
        int currentShield,
        String buttonLayoutId
) {
    private static final Codec<Set<String>> STRING_SET_CODEC = Codec.list(Codec.STRING)
            .xmap(LinkedHashSet::new, ArrayList::new);
    private static final Codec<Map<Integer, String>> SLOT_MAP_CODEC = Codec.unboundedMap(Codec.INT, Codec.STRING)
            .xmap(LinkedHashMap::new, LinkedHashMap::new);
    private static final Codec<Map<String, Integer>> RESOURCE_MAP_CODEC = Codec.unboundedMap(Codec.STRING, Codec.INT)
            .xmap(LinkedHashMap::new, LinkedHashMap::new);

    public static final Codec<PlayerCharacterState> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Codec.STRING.fieldOf("selected_role_id").forGetter(PlayerCharacterState::selectedRoleId),
            Codec.INT.optionalFieldOf("level", 1).forGetter(PlayerCharacterState::level),
            Codec.LONG.optionalFieldOf("experience", 0L).forGetter(PlayerCharacterState::experience),
            STRING_SET_CODEC.optionalFieldOf("unlocked_node_ids", new LinkedHashSet<>()).forGetter(PlayerCharacterState::unlockedNodeIds),
            SLOT_MAP_CODEC.optionalFieldOf("equipped_skills", new LinkedHashMap<>()).forGetter(PlayerCharacterState::equippedSkills),
            RESOURCE_MAP_CODEC.optionalFieldOf("resource_values", new LinkedHashMap<>()).forGetter(PlayerCharacterState::resourceValues),
            Codec.INT.optionalFieldOf("current_health", 20).forGetter(PlayerCharacterState::currentHealth),
            Codec.INT.optionalFieldOf("current_shield", 0).forGetter(PlayerCharacterState::currentShield),
            Codec.STRING.optionalFieldOf("button_layout_id", "").forGetter(PlayerCharacterState::buttonLayoutId)
    ).apply(instance, PlayerCharacterState::new));

    public PlayerCharacterState {
        level = Math.max(1, level);
        experience = Math.max(0L, experience);
        unlockedNodeIds = Set.copyOf(new LinkedHashSet<>(unlockedNodeIds));
        equippedSkills = Map.copyOf(new LinkedHashMap<>(equippedSkills));
        resourceValues = Map.copyOf(new LinkedHashMap<>(resourceValues));
        currentHealth = Math.max(0, currentHealth);
        currentShield = Math.max(0, currentShield);
    }

    public static PlayerCharacterState empty(String roleId) {
        return new PlayerCharacterState(
                roleId,
                1,
                0L,
                new LinkedHashSet<>(),
                new LinkedHashMap<>(),
                new LinkedHashMap<>(),
                20,
                0,
                ""
        );
    }

    public PlayerCharacterState withUnlockedNode(String nodeId) {
        LinkedHashSet<String> unlocked = new LinkedHashSet<>(unlockedNodeIds);
        unlocked.add(nodeId);
        return new PlayerCharacterState(selectedRoleId, level, experience, unlocked, equippedSkills, resourceValues, currentHealth, currentShield, buttonLayoutId);
    }

    public PlayerCharacterState withEquippedSkill(int slot, String skillId) {
        LinkedHashMap<Integer, String> slots = new LinkedHashMap<>(equippedSkills);
        if (skillId == null || skillId.isBlank()) {
            slots.remove(slot);
        } else {
            slots.put(slot, skillId);
        }
        return new PlayerCharacterState(selectedRoleId, level, experience, unlockedNodeIds, slots, resourceValues, currentHealth, currentShield, buttonLayoutId);
    }

    public boolean isNodeUnlocked(String nodeId) {
        return unlockedNodeIds.contains(nodeId);
    }

    public Optional<String> getEquippedSkill(int slot) {
        String skillId = equippedSkills.get(slot);
        if (skillId == null || skillId.isBlank()) {
            return Optional.empty();
        }
        return Optional.of(skillId);
    }
}
