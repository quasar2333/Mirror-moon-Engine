package com.ultimate_kevin.mirror_moon_engine.skill.combat;

/**
 * 伤害结果记录 — 保存一次伤害计算的完整过程数据
 * 用于日志、HUD 浮动数字、战斗统计等
 */
public record DamageResult(
        float rawDamage,
        float scalingDamage,
        float criticalDamage,
        float mitigatedDamage,
        float finalDamage,
        boolean wasCritical,
        String damageType
) {
    public static final DamageResult ZERO = new DamageResult(0, 0, 0, 0, 0, false, "NONE");

    public DamageResult {
        rawDamage = Math.max(0, rawDamage);
        scalingDamage = Math.max(0, scalingDamage);
        criticalDamage = Math.max(0, criticalDamage);
        mitigatedDamage = Math.max(0, mitigatedDamage);
        finalDamage = Math.max(0, finalDamage);
        damageType = damageType == null ? "NONE" : damageType;
    }
}
