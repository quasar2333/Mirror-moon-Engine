package com.ultimate_kevin.mirror_moon_engine.skill.model;

public record PlayerSkillState(
        boolean unlocked,
        int skillLevel,
        long cooldownEndsAtTick,
        int cooldownTotalTicks,
        int chargesCurrent,
        int chargesMax
) {
    public PlayerSkillState {
        skillLevel = Math.max(1, skillLevel);
        cooldownEndsAtTick = Math.max(0L, cooldownEndsAtTick);
        cooldownTotalTicks = Math.max(0, cooldownTotalTicks);
        chargesMax = Math.max(0, chargesMax);
        chargesCurrent = Math.max(0, Math.min(chargesCurrent, chargesMax));
    }

    public static PlayerSkillState locked() {
        return new PlayerSkillState(false, 1, 0L, 0, 0, 0);
    }

    public static PlayerSkillState unlockedState() {
        return new PlayerSkillState(true, 1, 0L, 0, 1, 1);
    }

    public PlayerSkillState withUnlocked(boolean unlocked) {
        return new PlayerSkillState(unlocked, skillLevel, cooldownEndsAtTick, cooldownTotalTicks, chargesCurrent, chargesMax);
    }

    public PlayerSkillState withCooldown(long currentTick, int totalTicks) {
        if (totalTicks <= 0) {
            return new PlayerSkillState(unlocked, skillLevel, 0L, 0, chargesCurrent, chargesMax);
        }
        return new PlayerSkillState(unlocked, skillLevel, currentTick + totalTicks, totalTicks, chargesCurrent, chargesMax);
    }

    public boolean isOnCooldown(long currentTick) {
        return cooldownRemainingTicks(currentTick) > 0;
    }

    public int cooldownRemainingTicks(long currentTick) {
        if (cooldownEndsAtTick <= currentTick) {
            return 0;
        }
        return (int) Math.max(0L, cooldownEndsAtTick - currentTick);
    }
}
