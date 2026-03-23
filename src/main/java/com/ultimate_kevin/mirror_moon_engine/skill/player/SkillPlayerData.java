package com.ultimate_kevin.mirror_moon_engine.skill.player;

import com.ultimate_kevin.mirror_moon_engine.skill.attribute.AttributeModifierContainer;
import com.ultimate_kevin.mirror_moon_engine.skill.attribute.CombatAttributes;
import com.ultimate_kevin.mirror_moon_engine.skill.buff.BuffContainer;
import com.ultimate_kevin.mirror_moon_engine.skill.model.PlayerCharacterState;
import com.ultimate_kevin.mirror_moon_engine.skill.model.PlayerSkillState;
import com.ultimate_kevin.mirror_moon_engine.skill.model.SkillGcdPolicy;
import com.ultimate_kevin.mirror_moon_engine.skill.runtime.SkillRuntimeSnapshot;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtElement;
import net.minecraft.nbt.NbtList;
import net.minecraft.nbt.NbtString;

import java.util.LinkedHashSet;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 玩家技能数据 — 管理角色选择、技能解锁、GCD、CD、属性
 */
public class SkillPlayerData {

    private static final String NBT_KEY = "MirrorMoonSkillData";

    private final Map<String, PlayerCharacterState> characterStates = new LinkedHashMap<>();
    private final Map<String, PlayerSkillState> skillStates = new LinkedHashMap<>();
    private final CombatAttributes combatAttributes = new CombatAttributes();
    private final AttributeModifierContainer modifierContainer = new AttributeModifierContainer();
    private final BuffContainer buffContainer = new BuffContainer();

    private String activeCharacterId = "";
    private long gcdEndsAtTick = 0L;

    public SkillPlayerData() {
        // Buff 容器与属性修改器容器联动
        buffContainer.setModifierContainer(modifierContainer);
    }

    // ——— 角色管理 ———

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

    // ——— 技能装配 ———

    public void setEquippedSkill(int slot, String skillId) {
        if (!hasActiveCharacter()) return;
        PlayerCharacterState current = getOrCreateCharacterState(activeCharacterId);
        PlayerCharacterState updated = current.withEquippedSkill(slot, skillId);
        characterStates.put(activeCharacterId, updated);
        if (skillId != null && !skillId.isBlank()) {
            unlockSkill(skillId);
        }
    }

    // ——— 技能解锁 ———

    public Set<String> getUnlockedSkills() {
        return skillStates.entrySet().stream()
                .filter(entry -> entry.getValue().unlocked())
                .map(Map.Entry::getKey)
                .collect(Collectors.collectingAndThen(Collectors.toCollection(LinkedHashSet::new), Set::copyOf));
    }

    public void unlockSkill(String skillId) {
        if (skillId == null || skillId.isBlank()) return;
        skillStates.merge(skillId, PlayerSkillState.unlockedState(), (current, ignored) -> current.withUnlocked(true));
    }

    public boolean isSkillUnlocked(String skillId) {
        if (skillId == null || skillId.isBlank()) return false;
        PlayerSkillState state = skillStates.get(skillId);
        if (state != null && state.unlocked()) return true;
        return getActiveCharacterState().equippedSkills().containsValue(skillId);
    }

    public PlayerSkillState getSkillState(String skillId) {
        return skillStates.getOrDefault(skillId, PlayerSkillState.locked());
    }

    // ——— GCD / CD ———

    public boolean isGlobalCooldownReady(long currentTick) {
        return getGlobalCooldownRemaining(currentTick) <= 0;
    }

    public int getGlobalCooldownRemaining(long currentTick) {
        if (gcdEndsAtTick <= currentTick) return 0;
        return (int) Math.max(0L, gcdEndsAtTick - currentTick);
    }

    public void markCast(String skillId, long currentTick, SkillGcdPolicy gcdPolicy, int skillCooldownTicks) {
        if (skillId == null || skillId.isBlank()) return;
        unlockSkill(skillId);
        skillStates.put(skillId, getSkillState(skillId).withCooldown(currentTick, skillCooldownTicks));
        if (gcdPolicy.blocksDuringGcd()) {
            gcdEndsAtTick = Math.max(gcdEndsAtTick, currentTick + gcdPolicy.defaultGcdTicks());
        }
    }

    // ——— 属性系统 ———

    public CombatAttributes getCombatAttributes() {
        return combatAttributes;
    }

    public AttributeModifierContainer getModifierContainer() {
        return modifierContainer;
    }

    /** 重算属性：将所有修改器应用到战斗属性 */
    public void recalculateAttributes() {
        modifierContainer.applyTo(combatAttributes);
    }

    // ——— Buff 系统 ———

    public BuffContainer getBuffContainer() {
        return buffContainer;
    }

    /** 每 tick 调用，处理蓝量自然恢复 + 属性重算 */
    public void tick() {
        combatAttributes.tickManaRegen();
        // 属性修改器脏位检测，自动重算
        if (modifierContainer.isDirty()) {
            recalculateAttributes();
        }
        // Buff tick 由 ServerInit 中的 BuffTickEngine 驱动
    }

    // ——— 快照生成 ———

    public SkillRuntimeSnapshot createRuntimeSnapshot(long currentTick) {
        if (!hasActiveCharacter()) {
            return SkillRuntimeSnapshot.EMPTY;
        }

        LinkedHashMap<String, SkillRuntimeSnapshot.SkillCooldown> cooldowns = new LinkedHashMap<>();
        for (Map.Entry<String, PlayerSkillState> entry : skillStates.entrySet()) {
            if (!entry.getValue().unlocked()) continue;
            cooldowns.put(
                    entry.getKey(),
                    new SkillRuntimeSnapshot.SkillCooldown(
                            entry.getValue().cooldownRemainingTicks(currentTick),
                            entry.getValue().cooldownTotalTicks()
                    )
            );
        }

        // 构建 Buff 快照列表
        java.util.List<SkillRuntimeSnapshot.BuffSnapshot> buffSnapshots = new java.util.ArrayList<>();
        for (com.ultimate_kevin.mirror_moon_engine.skill.buff.BuffInstance bi : buffContainer.getAllBuffs()) {
            if (!bi.getDefinition().isVisibleOnHud()) continue;
            buffSnapshots.add(new SkillRuntimeSnapshot.BuffSnapshot(
                    bi.getBuffId(),
                    bi.getDefinition().name(),
                    bi.getCategory().name(),
                    bi.getRemainingTicks(),
                    bi.getDefinition().durationTicks(),
                    bi.getCurrentStacks(),
                    bi.getDefinition().maxStacks()
            ));
        }

        return new SkillRuntimeSnapshot(
                activeCharacterId,
                getUnlockedSkills(),
                new LinkedHashMap<>(getActiveCharacterState().equippedSkills()),
                getGlobalCooldownRemaining(currentTick),
                cooldowns,
                combatAttributes.getCurrentMana(),
                combatAttributes.getMaxMana(),
                buffSnapshots
        );
    }

    // ——— 数据复制 ———

    public void copyFrom(SkillPlayerData other) {
        if (other == null) return;
        characterStates.clear();
        characterStates.putAll(other.characterStates);
        skillStates.clear();
        skillStates.putAll(other.skillStates);
        activeCharacterId = other.activeCharacterId;
        gcdEndsAtTick = other.gcdEndsAtTick;
        combatAttributes.copyFrom(other.combatAttributes);
        modifierContainer.copyFrom(other.modifierContainer);
        buffContainer.copyFrom(other.buffContainer);
        buffContainer.setModifierContainer(modifierContainer);
    }

    // ——— NBT 持久化 ———

    public NbtCompound toNbt() {
        NbtCompound nbt = new NbtCompound();
        nbt.putString("activeCharacterId", activeCharacterId);
        nbt.putLong("gcdEndsAtTick", gcdEndsAtTick);

        // 角色状态
        NbtCompound charsNbt = new NbtCompound();
        for (Map.Entry<String, PlayerCharacterState> entry : characterStates.entrySet()) {
            charsNbt.put(entry.getKey(), playerCharacterStateToNbt(entry.getValue()));
        }
        nbt.put("characters", charsNbt);

        // 技能状态
        NbtCompound skillsNbt = new NbtCompound();
        for (Map.Entry<String, PlayerSkillState> entry : skillStates.entrySet()) {
            skillsNbt.put(entry.getKey(), playerSkillStateToNbt(entry.getValue()));
        }
        nbt.put("skills", skillsNbt);

        // 属性
        nbt.put("combatAttributes", combatAttributes.toNbt());

        // Buff
        nbt.put("buffContainer", buffContainer.toNbt());

        return nbt;
    }

    public void readFromNbt(NbtCompound nbt) {
        if (nbt == null) return;

        activeCharacterId = nbt.getString("activeCharacterId");
        gcdEndsAtTick = nbt.getLong("gcdEndsAtTick");

        // 角色状态
        characterStates.clear();
        if (nbt.contains("characters", NbtElement.COMPOUND_TYPE)) {
            NbtCompound charsNbt = nbt.getCompound("characters");
            for (String key : charsNbt.getKeys()) {
                characterStates.put(key, playerCharacterStateFromNbt(charsNbt.getCompound(key)));
            }
        }

        // 技能状态
        skillStates.clear();
        if (nbt.contains("skills", NbtElement.COMPOUND_TYPE)) {
            NbtCompound skillsNbt = nbt.getCompound("skills");
            for (String key : skillsNbt.getKeys()) {
                skillStates.put(key, playerSkillStateFromNbt(skillsNbt.getCompound(key)));
            }
        }

        // 属性
        if (nbt.contains("combatAttributes", NbtElement.COMPOUND_TYPE)) {
            combatAttributes.readFromNbt(nbt.getCompound("combatAttributes"));
        }

        // Buff
        if (nbt.contains("buffContainer", NbtElement.COMPOUND_TYPE)) {
            buffContainer.readFromNbt(nbt.getCompound("buffContainer"));
        }
    }

    /** 获取 NBT 存储的根 key */
    public static String nbtKey() {
        return NBT_KEY;
    }

    // ——— 内部 NBT 序列化辅助 ———

    private static NbtCompound playerCharacterStateToNbt(PlayerCharacterState state) {
        NbtCompound nbt = new NbtCompound();
        nbt.putString("selectedRoleId", state.selectedRoleId());
        nbt.putInt("level", state.level());
        nbt.putLong("experience", state.experience());

        NbtList nodeList = new NbtList();
        for (String nodeId : state.unlockedNodeIds()) {
            nodeList.add(NbtString.of(nodeId));
        }
        nbt.put("unlockedNodeIds", nodeList);

        NbtCompound slotsNbt = new NbtCompound();
        for (Map.Entry<Integer, String> entry : state.equippedSkills().entrySet()) {
            slotsNbt.putString(String.valueOf(entry.getKey()), entry.getValue());
        }
        nbt.put("equippedSkills", slotsNbt);

        NbtCompound resNbt = new NbtCompound();
        for (Map.Entry<String, Integer> entry : state.resourceValues().entrySet()) {
            resNbt.putInt(entry.getKey(), entry.getValue());
        }
        nbt.put("resourceValues", resNbt);

        nbt.putInt("currentHealth", state.currentHealth());
        nbt.putInt("currentShield", state.currentShield());
        nbt.putString("buttonLayoutId", state.buttonLayoutId());
        return nbt;
    }

    private static PlayerCharacterState playerCharacterStateFromNbt(NbtCompound nbt) {
        String roleId = nbt.getString("selectedRoleId");
        int level = nbt.getInt("level");
        long exp = nbt.getLong("experience");

        LinkedHashSet<String> unlocked = new LinkedHashSet<>();
        NbtList nodeList = nbt.getList("unlockedNodeIds", NbtElement.STRING_TYPE);
        for (int i = 0; i < nodeList.size(); i++) {
            unlocked.add(nodeList.getString(i));
        }

        LinkedHashMap<Integer, String> slots = new LinkedHashMap<>();
        NbtCompound slotsNbt = nbt.getCompound("equippedSkills");
        for (String key : slotsNbt.getKeys()) {
            try { slots.put(Integer.parseInt(key), slotsNbt.getString(key)); }
            catch (NumberFormatException ignored) {}
        }

        LinkedHashMap<String, Integer> resources = new LinkedHashMap<>();
        NbtCompound resNbt = nbt.getCompound("resourceValues");
        for (String key : resNbt.getKeys()) {
            resources.put(key, resNbt.getInt(key));
        }

        int health = nbt.getInt("currentHealth");
        int shield = nbt.getInt("currentShield");
        String layoutId = nbt.getString("buttonLayoutId");

        return new PlayerCharacterState(roleId, level, exp, unlocked, slots, resources, health, shield, layoutId);
    }

    private static NbtCompound playerSkillStateToNbt(PlayerSkillState state) {
        NbtCompound nbt = new NbtCompound();
        nbt.putBoolean("unlocked", state.unlocked());
        nbt.putInt("skillLevel", state.skillLevel());
        nbt.putLong("cooldownEndsAtTick", state.cooldownEndsAtTick());
        nbt.putInt("cooldownTotalTicks", state.cooldownTotalTicks());
        nbt.putInt("chargesCurrent", state.chargesCurrent());
        nbt.putInt("chargesMax", state.chargesMax());
        return nbt;
    }

    private static PlayerSkillState playerSkillStateFromNbt(NbtCompound nbt) {
        return new PlayerSkillState(
                nbt.getBoolean("unlocked"),
                nbt.getInt("skillLevel"),
                nbt.getLong("cooldownEndsAtTick"),
                nbt.getInt("cooldownTotalTicks"),
                nbt.getInt("chargesCurrent"),
                nbt.getInt("chargesMax")
        );
    }
}
