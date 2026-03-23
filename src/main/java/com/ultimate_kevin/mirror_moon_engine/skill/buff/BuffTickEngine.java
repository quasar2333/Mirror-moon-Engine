package com.ultimate_kevin.mirror_moon_engine.skill.buff;

import com.ultimate_kevin.mirror_moon_engine.skill.effect.DamageEffect;
import com.ultimate_kevin.mirror_moon_engine.skill.effect.SkillEffectContext;
import net.minecraft.entity.LivingEntity;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Buff Tick 驱动器 — 每 tick 驱动 Buff 生命周期
 * 负责：过期移除、DOT/HOT 周期结算
 */
public final class BuffTickEngine {

    private static final Logger LOGGER = LoggerFactory.getLogger("MirrorMoon");

    private BuffTickEngine() {}

    /**
     * 每 tick 调用一次，处理玩家身上所有 Buff 的 tick 逻辑
     * @param player 服务端玩家
     * @param container 该玩家的 Buff 容器
     */
    public static void tick(ServerPlayerEntity player, BuffContainer container) {
        if (player == null || container == null) return;
        if (container.getBuffCount() == 0) return;

        for (BuffInstance instance : container.getAllBuffs()) {
            boolean shouldTick = instance.tick();

            // DOT/HOT 周期结算
            if (shouldTick && !instance.isExpired()) {
                executePeriodicEffect(player, instance);
            }
        }

        // 移除所有过期 Buff
        container.removeExpired();
    }

    /**
     * 执行 Buff 的周期性效果（DOT/HOT）
     * Phase 2 暂时只支持 DOT 伤害，后续扩展为可配置的 Buff 效果列表
     */
    private static void executePeriodicEffect(ServerPlayerEntity player, BuffInstance instance) {
        BuffDefinition def = instance.getDefinition();

        // 根据 Buff 类别判定周期效果类型
        if (def.category() == BuffCategory.DEBUFF) {
            // DOT：每层每 tick 造成固定伤害
            float damagePerStack = 5.0f; // TODO Phase 2: 从 Buff 效果配置中读取
            float totalDamage = damagePerStack * instance.getCurrentStacks();

            if (totalDamage > 0 && player.isAlive()) {
                // 通过技能伤害系统造成 DOT 伤害
                net.minecraft.entity.damage.DamageSource source = player.getWorld()
                        .getDamageSources().create(DamageEffect.SKILL_SPELL);
                player.damage(source, totalDamage);

                LOGGER.debug("[MirrorMoon] DOT 结算: buff={}, stacks={}, damage={}, target={}",
                        def.id(), instance.getCurrentStacks(), totalDamage, player.getName().getString());
            }
        }
        // TODO Phase 2 任务5: 支持 HOT（治疗）等更多周期效果
    }

    /**
     * 对目标实体执行 Buff 的周期性效果
     * 用于目标身上的 Buff DOT 结算
     */
    public static void tickTarget(LivingEntity target, BuffContainer container, ServerWorld world) {
        if (target == null || container == null || !target.isAlive()) return;
        if (container.getBuffCount() == 0) return;

        for (BuffInstance instance : container.getAllBuffs()) {
            boolean shouldTick = instance.tick();
            if (shouldTick && !instance.isExpired()) {
                executePeriodicEffectOnTarget(target, instance, world);
            }
        }
        container.removeExpired();
    }

    private static void executePeriodicEffectOnTarget(LivingEntity target, BuffInstance instance, ServerWorld world) {
        BuffDefinition def = instance.getDefinition();
        if (def.category() == BuffCategory.DEBUFF) {
            float damagePerStack = 5.0f;
            float totalDamage = damagePerStack * instance.getCurrentStacks();
            if (totalDamage > 0 && target.isAlive()) {
                net.minecraft.entity.damage.DamageSource source = world
                        .getDamageSources().create(DamageEffect.SKILL_SPELL);
                target.damage(source, totalDamage);
                LOGGER.debug("[MirrorMoon] DOT 结算(目标): buff={}, stacks={}, damage={}",
                        def.id(), instance.getCurrentStacks(), totalDamage);
            }
        }
    }
}
