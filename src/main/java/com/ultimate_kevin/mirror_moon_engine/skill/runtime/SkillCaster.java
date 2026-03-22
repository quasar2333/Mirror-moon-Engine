package com.ultimate_kevin.mirror_moon_engine.skill.runtime;

import com.ultimate_kevin.mirror_moon_engine.skill.model.PlayerSkillState;
import com.ultimate_kevin.mirror_moon_engine.skill.model.SkillTemplate;
import com.ultimate_kevin.mirror_moon_engine.skill.network.s2c.SkillStateSyncS2CPacket;
import com.ultimate_kevin.mirror_moon_engine.skill.player.ISkillPlayerDataHolder;
import com.ultimate_kevin.mirror_moon_engine.skill.player.SkillPlayerData;
import net.minecraft.server.network.ServerPlayerEntity;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class SkillCaster {

    private static final Logger LOGGER = LoggerFactory.getLogger("MirrorMoon");

    private SkillCaster() {
    }

    public static CastAttemptResult tryCast(ServerPlayerEntity player, String skillId, Object targetSnapshot) {
        if (player == null || skillId == null || skillId.isBlank()) {
            return CastAttemptResult.INVALID_REQUEST;
        }

        long currentTick = player.getServerWorld().getServer().getTicks();
        SkillPlayerData playerData = ISkillPlayerDataHolder.getOrCreate(player);
        SkillTemplate template = SkillTemplateRegistry.get(skillId);
        CastAttemptResult result = tryCast(playerData, template, currentTick);
        SkillStateSyncS2CPacket.send(player, playerData, currentTick);

        if (result != CastAttemptResult.SUCCESS) {
            LOGGER.debug("[MirrorMoon] Cast rejected: player={}, skill={}, reason={}",
                    player.getName().getString(), skillId, result);
        }
        return result;
    }

    public static CastAttemptResult tryCast(SkillPlayerData playerData, SkillTemplate template, long currentTick) {
        if (playerData == null || template == null) {
            return template == null ? CastAttemptResult.UNKNOWN_SKILL : CastAttemptResult.INVALID_REQUEST;
        }

        if (!playerData.hasActiveCharacter()) {
            return CastAttemptResult.MISSING_CHARACTER;
        }

        String skillId = template.id();
        if (!playerData.isSkillUnlocked(skillId)) {
            return CastAttemptResult.SKILL_LOCKED;
        }

        if (template.gcdPolicy().blocksDuringGcd() && !playerData.isGlobalCooldownReady(currentTick)) {
            return CastAttemptResult.GCD_BLOCKED;
        }

        PlayerSkillState skillState = playerData.getSkillState(skillId);
        if (skillState.isOnCooldown(currentTick)) {
            return CastAttemptResult.SKILL_ON_COOLDOWN;
        }

        playerData.markCast(skillId, currentTick, template.gcdPolicy(), template.cooldownTicks());
        return CastAttemptResult.SUCCESS;
    }

    public enum CastAttemptResult {
        SUCCESS,
        INVALID_REQUEST,
        UNKNOWN_SKILL,
        MISSING_CHARACTER,
        SKILL_LOCKED,
        GCD_BLOCKED,
        SKILL_ON_COOLDOWN
    }
}
