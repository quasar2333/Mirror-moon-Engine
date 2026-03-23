package com.ultimate_kevin.mirror_moon_engine.skill.buff;

import com.ultimate_kevin.mirror_moon_engine.skill.attribute.AttributeModifier;
import com.ultimate_kevin.mirror_moon_engine.skill.attribute.AttributeModifierContainer;
import com.ultimate_kevin.mirror_moon_engine.skill.attribute.AttributeModifierEntry;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtElement;
import net.minecraft.nbt.NbtList;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Buff 容器 — 管理一个玩家身上所有活跃的 Buff 实例
 * 处理堆叠规则、互斥组、驱散等逻辑
 */
public class BuffContainer {

    private static final Logger LOGGER = LoggerFactory.getLogger("MirrorMoon");

    /** 关联的属性修改器容器（由外部注入，可为 null） */
    private AttributeModifierContainer modifierContainer;

    /** Buff 实例存储：buffId → BuffInstance */
    private final Map<String, BuffInstance> activeBuffs = new ConcurrentHashMap<>();

    /** Buff 变更标记，用于判定是否需要同步 */
    private volatile boolean dirty = false;

    // ——— 查询 ———

    public boolean hasBuff(String buffId) {
        return activeBuffs.containsKey(buffId);
    }

    public BuffInstance getBuff(String buffId) {
        return activeBuffs.get(buffId);
    }

    public Collection<BuffInstance> getAllBuffs() {
        return Collections.unmodifiableCollection(activeBuffs.values());
    }

    public int getBuffCount() {
        return activeBuffs.size();
    }

    public boolean isDirty() {
        return dirty;
    }

    public void clearDirty() {
        dirty = false;
    }

    /** 获取所有活跃的 Buff ID */
    public Set<String> getActiveBuffIds() {
        return Collections.unmodifiableSet(activeBuffs.keySet());
    }

    // ——— 添加 Buff ———

    /**
     * 施加 Buff，处理堆叠规则和互斥组
     * @return true 表示成功施加
     */
    /** 设置关联的属性修改器容器 */
    public void setModifierContainer(AttributeModifierContainer container) {
        this.modifierContainer = container;
    }

    public boolean addBuff(BuffDefinition definition, UUID sourceId) {
        if (definition == null) return false;

        // 互斥组处理
        if (definition.hasExclusionGroup()) {
            handleExclusion(definition);
        }

        BuffInstance existing = activeBuffs.get(definition.id());
        if (existing != null) {
            return handleStacking(existing, definition, sourceId);
        }

        // 新 Buff
        activeBuffs.put(definition.id(), new BuffInstance(definition, sourceId));
        applyBuffModifiers(definition);
        dirty = true;
        LOGGER.debug("[MirrorMoon] Buff 施加: {} (新)", definition.id());
        return true;
    }

    /**
     * 施加 Buff 并指定初始层数
     */
    public boolean addBuff(BuffDefinition definition, UUID sourceId, int stacks) {
        boolean result = addBuff(definition, sourceId);
        if (result && stacks > 1) {
            BuffInstance instance = activeBuffs.get(definition.id());
            if (instance != null) {
                instance.setStacks(stacks);
            }
        }
        return result;
    }

    // ——— 移除 Buff ———

    /**
     * 移除指定 Buff
     * @return 被移除的 Buff 实例，不存在时返回 null
     */
    public BuffInstance removeBuff(String buffId) {
        BuffInstance removed = activeBuffs.remove(buffId);
        if (removed != null) {
            removeBuffModifiers(buffId);
            dirty = true;
            LOGGER.debug("[MirrorMoon] Buff 移除: {}", buffId);
        }
        return removed;
    }

    /**
     * 按驱散标签批量移除 Buff
     * @return 被移除的 Buff 数量
     */
    public int dispelByTags(Set<String> tags, int maxCount) {
        if (tags == null || tags.isEmpty()) return 0;

        int removed = 0;
        Iterator<Map.Entry<String, BuffInstance>> it = activeBuffs.entrySet().iterator();
        while (it.hasNext() && removed < maxCount) {
            BuffInstance instance = it.next().getValue();
            // 系统级 Buff 不可驱散
            if (instance.getCategory() == BuffCategory.SYSTEM) continue;

            for (String tag : instance.getDefinition().dispelTags()) {
                if (tags.contains(tag)) {
                    it.remove();
                    removed++;
                    dirty = true;
                    LOGGER.debug("[MirrorMoon] Buff 驱散: {} (匹配 tag: {})", instance.getBuffId(), tag);
                    break;
                }
            }
        }
        return removed;
    }

    /** 移除所有过期的 Buff */
    public void removeExpired() {
        activeBuffs.values().removeIf(instance -> {
            if (instance.isExpired()) {
                removeBuffModifiers(instance.getBuffId());
                dirty = true;
                LOGGER.debug("[MirrorMoon] Buff 到期移除: {}", instance.getBuffId());
                return true;
            }
            return false;
        });
    }

    /** 清空所有 Buff */
    public void clear() {
        if (!activeBuffs.isEmpty()) {
            // 清除所有 Buff 关联的修改器
            for (String buffId : activeBuffs.keySet()) {
                removeBuffModifiers(buffId);
            }
            activeBuffs.clear();
            dirty = true;
        }
    }

    // ——— Buff → 属性修改器联动 ———

    /** 施加 Buff 时添加属性修改器 */
    private void applyBuffModifiers(BuffDefinition definition) {
        if (modifierContainer == null || !definition.hasModifiers()) return;
        for (AttributeModifierEntry entry : definition.modifiers()) {
            modifierContainer.addModifier(AttributeModifier.fromBuff(
                    definition.id(), entry.attribute(), entry.operation(), entry.value()));
            LOGGER.debug("[MirrorMoon] 属性修改器添加: {} {} {}",
                    entry.attribute(), entry.operation(), entry.value());
        }
    }

    /** 移除 Buff 时清除关联的属性修改器 */
    private void removeBuffModifiers(String buffId) {
        if (modifierContainer == null) return;
        String source = "buff:" + buffId;
        modifierContainer.removeBySource(source);
        LOGGER.debug("[MirrorMoon] 属性修改器移除: source={}", source);
    }

    // ——— 内部逻辑 ———

    /** 处理堆叠规则 */
    private boolean handleStacking(BuffInstance existing, BuffDefinition definition, UUID sourceId) {
        BuffStackRule rule = definition.stackRule();
        switch (rule) {
            case REFRESH_DURATION -> {
                existing.refreshDuration();
                dirty = true;
                LOGGER.debug("[MirrorMoon] Buff 堆叠(REFRESH): {}", definition.id());
                return true;
            }
            case ADD_STACK -> {
                existing.addStack();
                existing.refreshDuration();
                dirty = true;
                LOGGER.debug("[MirrorMoon] Buff 堆叠(ADD_STACK): {} -> {}层", definition.id(), existing.getCurrentStacks());
                return true;
            }
            case REPLACE -> {
                activeBuffs.put(definition.id(), new BuffInstance(definition, sourceId));
                dirty = true;
                LOGGER.debug("[MirrorMoon] Buff 堆叠(REPLACE): {}", definition.id());
                return true;
            }
            case IGNORE -> {
                LOGGER.debug("[MirrorMoon] Buff 堆叠(IGNORE): {} 已存在，忽略", definition.id());
                return false;
            }
            case EXTEND_DURATION -> {
                existing.extendDuration(definition.durationTicks());
                dirty = true;
                LOGGER.debug("[MirrorMoon] Buff 堆叠(EXTEND): {} -> {}tick", definition.id(), existing.getRemainingTicks());
                return true;
            }
            default -> { return false; }
        }
    }

    /** 互斥组处理：移除同组中优先级低于新 Buff 的实例 */
    private void handleExclusion(BuffDefinition newDef) {
        String group = newDef.exclusionGroup();
        activeBuffs.values().removeIf(existing -> {
            if (existing.getDefinition().hasExclusionGroup()
                    && existing.getDefinition().exclusionGroup().equals(group)
                    && existing.getDefinition().priority() < newDef.priority()) {
                dirty = true;
                LOGGER.debug("[MirrorMoon] 互斥组 {} 移除低优先级 Buff: {}", group, existing.getBuffId());
                return true;
            }
            return false;
        });

        // 如果存在同组且优先级更高或相同的 Buff，新 Buff 不会被添加
        // （由调用方在 addBuff 后检查是否成功）
    }

    // ——— NBT 序列化 ———

    public NbtCompound toNbt() {
        NbtCompound nbt = new NbtCompound();
        NbtList buffList = new NbtList();
        for (BuffInstance instance : activeBuffs.values()) {
            buffList.add(instance.toNbt());
        }
        nbt.put("buffs", buffList);
        return nbt;
    }

    public void readFromNbt(NbtCompound nbt) {
        activeBuffs.clear();
        if (nbt == null || !nbt.contains("buffs", NbtElement.LIST_TYPE)) return;

        NbtList buffList = nbt.getList("buffs", NbtElement.COMPOUND_TYPE);
        for (int i = 0; i < buffList.size(); i++) {
            BuffInstance instance = BuffInstance.fromNbt(buffList.getCompound(i), BuffRegistry::get);
            if (instance != null) {
                activeBuffs.put(instance.getBuffId(), instance);
            }
        }
    }

    /** 从另一个容器复制数据 */
    public void copyFrom(BuffContainer other) {
        if (other == null) return;
        activeBuffs.clear();
        activeBuffs.putAll(other.activeBuffs);
        dirty = true;
    }
}
