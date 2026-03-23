package com.ultimate_kevin.mirror_moon_engine.skill.buff;

import net.minecraft.nbt.NbtCompound;

import java.util.UUID;
import java.util.function.Function;

/**
 * Buff 运行时实例 — 挂载于玩家身上的活跃 Buff
 * 记录来源、剩余时间、当前层数、tick 计数器等动态数据
 */
public class BuffInstance {

    private final BuffDefinition definition;
    private final UUID sourceId;

    private int remainingTicks;
    private int currentStacks;
    private int tickCounter; // 周期结算计数器

    public BuffInstance(BuffDefinition definition, UUID sourceId) {
        this.definition = definition;
        this.sourceId = sourceId;
        this.remainingTicks = definition.durationTicks();
        this.currentStacks = 1;
        this.tickCounter = 0;
    }

    // ——— Getter ———

    public BuffDefinition getDefinition() { return definition; }
    public String getBuffId() { return definition.id(); }
    public UUID getSourceId() { return sourceId; }
    public int getRemainingTicks() { return remainingTicks; }
    public int getCurrentStacks() { return currentStacks; }
    public BuffCategory getCategory() { return definition.category(); }

    /** 剩余时间（秒） */
    public float getRemainingSeconds() {
        return remainingTicks / 20.0f;
    }

    /** 是否已过期 */
    public boolean isExpired() {
        return remainingTicks <= 0;
    }

    // ——— 运行时操作 ———

    /**
     * 每 tick 调用，返回是否需要进行周期结算
     */
    public boolean tick() {
        if (remainingTicks > 0) {
            remainingTicks--;
        }
        if (definition.hasTick()) {
            tickCounter++;
            if (tickCounter >= definition.tickInterval()) {
                tickCounter = 0;
                return true; // 需要周期结算
            }
        }
        return false;
    }

    /** 刷新持续时间到定义的默认值 */
    public void refreshDuration() {
        this.remainingTicks = definition.durationTicks();
    }

    /** 延长持续时间 */
    public void extendDuration(int ticks) {
        this.remainingTicks += ticks;
    }

    /** 增加层数（不超过最大层数） */
    public boolean addStack() {
        if (currentStacks < definition.maxStacks()) {
            currentStacks++;
            return true;
        }
        return false;
    }

    /** 设置层数 */
    public void setStacks(int stacks) {
        this.currentStacks = Math.max(1, Math.min(stacks, definition.maxStacks()));
    }

    /** 减少层数，返回剩余层数 */
    public int removeStack(int count) {
        currentStacks = Math.max(0, currentStacks - count);
        return currentStacks;
    }

    // ——— NBT 序列化 ———

    public NbtCompound toNbt() {
        NbtCompound nbt = new NbtCompound();
        nbt.putString("buffId", getBuffId());
        nbt.putUuid("sourceId", sourceId);
        nbt.putInt("remainingTicks", remainingTicks);
        nbt.putInt("currentStacks", currentStacks);
        nbt.putInt("tickCounter", tickCounter);
        return nbt;
    }

    /**
     * 从 NBT 恢复 Buff 实例
     * @param nbt 序列化数据
     * @param registry 用于查找 BuffDefinition 的注册表
     * @return 恢复的实例，如果定义不存在则返回 null
     */
    public static BuffInstance fromNbt(NbtCompound nbt, Function<String, BuffDefinition> definitionLookup) {
        if (nbt == null) return null;
        String buffId = nbt.getString("buffId");
        BuffDefinition def = definitionLookup.apply(buffId);
        if (def == null) return null;

        UUID source = nbt.containsUuid("sourceId") ? nbt.getUuid("sourceId") : new UUID(0, 0);
        BuffInstance instance = new BuffInstance(def, source);
        instance.remainingTicks = nbt.getInt("remainingTicks");
        instance.currentStacks = Math.max(1, nbt.getInt("currentStacks"));
        instance.tickCounter = nbt.getInt("tickCounter");
        return instance;
    }
}
