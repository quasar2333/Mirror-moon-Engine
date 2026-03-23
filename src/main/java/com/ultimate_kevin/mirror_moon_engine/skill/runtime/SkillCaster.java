package com.ultimate_kevin.mirror_moon_engine.skill.runtime;

import com.ultimate_kevin.mirror_moon_engine.skill.attribute.CombatAttributes;
import com.ultimate_kevin.mirror_moon_engine.skill.condition.ConditionResult;
import com.ultimate_kevin.mirror_moon_engine.skill.condition.SkillCondition;
import com.ultimate_kevin.mirror_moon_engine.skill.condition.SkillConditionContext;
import com.ultimate_kevin.mirror_moon_engine.skill.effect.SkillEffectExecutor;
import com.ultimate_kevin.mirror_moon_engine.skill.model.SkillTemplate;
import com.ultimate_kevin.mirror_moon_engine.skill.model.PlayerSkillState;
import com.ultimate_kevin.mirror_moon_engine.skill.network.s2c.SkillStateSyncS2CPacket;
import com.ultimate_kevin.mirror_moon_engine.skill.player.ISkillPlayerDataHolder;
import com.ultimate_kevin.mirror_moon_engine.skill.player.SkillPlayerData;
import com.ultimate_kevin.mirror_moon_engine.skill.targeting.TargetSnapshot;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * 施法判定器 — 服务端施法的核心入口
 * 完整流程：角色检查 → 解锁检查 → GCD → CD → 资源 → 条件模块 → 目标 → 扣资源 → 标记施法 → 执行效果
 */
public final class SkillCaster {

    private static final Logger LOGGER = LoggerFactory.getLogger("MirrorMoon");

    private SkillCaster() {}

    public static CastAttemptResult tryCast(ServerPlayerEntity player, String skillId, TargetSnapshot targetSnapshot) {
        if (player == null || skillId == null || skillId.isBlank()) {
            return CastAttemptResult.INVALID_REQUEST;
        }

        long currentTick = player.getServerWorld().getServer().getTicks();
        SkillPlayerData playerData = ISkillPlayerDataHolder.getOrCreate(player);
        SkillTemplate template = SkillTemplateRegistry.get(skillId);

        // 基础判定
        CastAttemptResult result = validateBasic(playerData, template, currentTick);
        if (result != CastAttemptResult.SUCCESS) {
            SkillStateSyncS2CPacket.send(player, playerData, currentTick);
            logReject(player, skillId, result);
            return result;
        }

        // 资源检查
        CombatAttributes attrs = playerData.getCombatAttributes();
        int manaCost = template.manaCost();
        if (manaCost > 0 && !attrs.hasEnoughMana(manaCost)) {
            SkillStateSyncS2CPacket.send(player, playerData, currentTick);
            logReject(player, skillId, CastAttemptResult.INSUFFICIENT_RESOURCE);
            return CastAttemptResult.INSUFFICIENT_RESOURCE;
        }

        // 条件模块检查
        TargetSnapshot snapshot = targetSnapshot != null ? targetSnapshot : TargetSnapshot.EMPTY;
        if (!template.conditions().isEmpty()) {
            SkillConditionContext condCtx = SkillConditionContext.create(player, playerData, snapshot, currentTick);
            for (SkillCondition condition : template.conditions()) {
                ConditionResult condResult = condition.test(condCtx);
                if (!condResult.passed()) {
                    SkillStateSyncS2CPacket.send(player, playerData, currentTick);
                    LOGGER.debug("[MirrorMoon] 条件失败: skill={}, code={}, msg={}",
                            skillId, condResult.failureCode(), condResult.failureMessage());
                    return CastAttemptResult.CONDITION_FAILED;
                }
            }
        }

        // 目标解析 — 始终尝试解析锁定目标，供投射物等效果使用
        LivingEntity targetEntity = resolveTarget(player, snapshot);

        // TARGETED 模式强制要求有效目标
        if (template.requiresTarget()) {
            if (targetEntity == null) {
                SkillStateSyncS2CPacket.send(player, playerData, currentTick);
                logReject(player, skillId, CastAttemptResult.INVALID_TARGET);
                return CastAttemptResult.INVALID_TARGET;
            }

            double dist = player.distanceTo(targetEntity);
            if (dist > template.range()) {
                SkillStateSyncS2CPacket.send(player, playerData, currentTick);
                logReject(player, skillId, CastAttemptResult.TARGET_OUT_OF_RANGE);
                return CastAttemptResult.TARGET_OUT_OF_RANGE;
            }
        }

        // === 施法成功 ===

        if (manaCost > 0) {
            attrs.consumeMana(manaCost);
        }

        playerData.markCast(skillId, currentTick, template.gcdPolicy(), template.cooldownTicks());
        SkillEffectExecutor.executeAll(player, targetEntity, template);
        SkillStateSyncS2CPacket.send(player, playerData, currentTick);

        LOGGER.info("[MirrorMoon] 施法成功: player={}, skill={}, mana={}/{}",
                player.getName().getString(), skillId,
                (int) attrs.getCurrentMana(), (int) attrs.getMaxMana());

        return CastAttemptResult.SUCCESS;
    }

    private static CastAttemptResult validateBasic(SkillPlayerData playerData, SkillTemplate template, long currentTick) {
        if (playerData == null || template == null) {
            return template == null ? CastAttemptResult.UNKNOWN_SKILL : CastAttemptResult.INVALID_REQUEST;
        }
        if (!playerData.hasActiveCharacter()) {
            return CastAttemptResult.MISSING_CHARACTER;
        }
        if (!playerData.isSkillUnlocked(template.id())) {
            return CastAttemptResult.SKILL_LOCKED;
        }
        if (template.gcdPolicy().blocksDuringGcd() && !playerData.isGlobalCooldownReady(currentTick)) {
            return CastAttemptResult.GCD_BLOCKED;
        }
        PlayerSkillState skillState = playerData.getSkillState(template.id());
        if (skillState.isOnCooldown(currentTick)) {
            return CastAttemptResult.SKILL_ON_COOLDOWN;
        }
        return CastAttemptResult.SUCCESS;
    }

    private static LivingEntity resolveTarget(ServerPlayerEntity player, TargetSnapshot snapshot) {
        if (!snapshot.hasEntityTarget()) return null;
        ServerWorld world = player.getServerWorld();
        Entity entity = world.getEntityById(snapshot.entityId());
        if (entity instanceof LivingEntity living && living.isAlive()) {
            return living;
        }
        return null;
    }

    private static void logReject(ServerPlayerEntity player, String skillId, CastAttemptResult result) {
        LOGGER.warn("[MirrorMoon] 施法拒绝: player={}, skill={}, reason={}",
                player.getName().getString(), skillId, result);
    }

    /** 施法结果枚举 */
    public enum CastAttemptResult {
        SUCCESS,
        INVALID_REQUEST,
        UNKNOWN_SKILL,
        MISSING_CHARACTER,
        SKILL_LOCKED,
        GCD_BLOCKED,
        SKILL_ON_COOLDOWN,
        INSUFFICIENT_RESOURCE,
        INVALID_TARGET,
        TARGET_OUT_OF_RANGE,
        CONDITION_FAILED
    }
}
