package com.ultimate_kevin.mirror_moon_engine.skill.combat;

import com.ultimate_kevin.mirror_moon_engine.skill.attribute.CombatAttributes;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.concurrent.ThreadLocalRandom;

/**
 * 分层伤害计算器 — 实现规格书 4.13 的伤害公式分层
 *
 * 公式结构：
 * 1. scaling_damage = base_value + attackCoeff * attackPower + spellCoeff * spellPower
 * 2. critical_layer = scaling_damage * (wasCrit ? 1 + critDamage : 1)
 * 3. mitigated = critical_layer * (1 - defense_reduction)
 * 4. fixed_damage 走独立通道（不暴击）
 * 5. final = mitigated + fixed_damage
 */
public final class DamageCalculator {

    private static final Logger LOGGER = LoggerFactory.getLogger("MirrorMoon");

    /** 防御力减免上限 */
    private static final float MAX_DEFENSE_REDUCTION = 0.75f;
    /** 防御力换算系数（defense / (defense + DEFENSE_SCALE) = 减免比例） */
    private static final float DEFENSE_SCALE = 100.0f;

    private DamageCalculator() {}

    /**
     * 计算 Scaling 伤害通道（依赖攻强/法强，可暴击）
     *
     * @param baseValue    技能基础值
     * @param attackCoeff  攻击力系数
     * @param spellCoeff   法强系数
     * @param casterAttrs  施法者属性
     * @param targetAttrs  目标属性（用于防御减免）
     * @return 伤害结果
     */
    public static DamageResult calculateScaling(
            float baseValue,
            float attackCoeff,
            float spellCoeff,
            CombatAttributes casterAttrs,
            CombatAttributes targetAttrs,
            String damageType
    ) {
        // 1. 属性换算层
        float scalingDamage = baseValue
                + attackCoeff * casterAttrs.getAttackPower()
                + spellCoeff * casterAttrs.getSpellPower();

        if (scalingDamage <= 0) {
            return DamageResult.ZERO;
        }

        // 2. 暴击层
        float critRate = casterAttrs.getCriticalRate();
        float critDamage = casterAttrs.getCriticalDamage();
        boolean wasCritical = ThreadLocalRandom.current().nextFloat() < critRate;

        float afterCrit;
        if (wasCritical) {
            // 暴击：减去目标的爆伤抵抗
            float effectiveCritDamage = critDamage;
            if (targetAttrs != null) {
                effectiveCritDamage = Math.max(0, critDamage - targetAttrs.getCriticalDamageResist());
            }
            afterCrit = scalingDamage * (1.0f + effectiveCritDamage);
        } else {
            afterCrit = scalingDamage;
        }

        // 3. 目标减伤层
        float defenseReduction = 0f;
        if (targetAttrs != null && targetAttrs.getDefense() > 0) {
            defenseReduction = targetAttrs.getDefense() / (targetAttrs.getDefense() + DEFENSE_SCALE);
            defenseReduction = Math.min(defenseReduction, MAX_DEFENSE_REDUCTION);
        }
        float mitigated = afterCrit * (1.0f - defenseReduction);

        float finalDamage = Math.max(0, mitigated);

        LOGGER.debug("[MirrorMoon] 伤害计算: base={}, scaling={}, crit={}, mitigated={}, final={}, wasCrit={}",
                baseValue, scalingDamage, afterCrit, mitigated, finalDamage, wasCritical);

        return new DamageResult(
                baseValue, scalingDamage, afterCrit, mitigated, finalDamage, wasCritical, damageType
        );
    }

    /**
     * 计算固定伤害通道（不依赖攻强，不暴击）
     */
    public static DamageResult calculateFixed(float fixedValue, CombatAttributes targetAttrs, String damageType) {
        if (fixedValue <= 0) return DamageResult.ZERO;

        // 固定伤害可选是否受防御减免（当前版本受减免）
        float defenseReduction = 0f;
        if (targetAttrs != null && targetAttrs.getDefense() > 0) {
            defenseReduction = targetAttrs.getDefense() / (targetAttrs.getDefense() + DEFENSE_SCALE);
            defenseReduction = Math.min(defenseReduction, MAX_DEFENSE_REDUCTION);
        }
        float finalDamage = Math.max(0, fixedValue * (1.0f - defenseReduction));

        return new DamageResult(fixedValue, fixedValue, fixedValue, finalDamage, finalDamage, false, damageType);
    }
}
