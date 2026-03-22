package com.ultimate_kevin.mirror_moon_engine.skill.client;

import com.ultimate_kevin.mirror_moon_engine.skill.network.c2s.CastSkillC2SPacket;
import com.ultimate_kevin.mirror_moon_engine.skill.targeting.TargetSnapshot;
import com.ultimate_kevin.mirror_moon_engine.skill.targeting.TargetingContext;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.MinecraftClient;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * 客户端施法网关 — 所有施法请求的唯一出口
 * HUD按钮、快捷键、自定义按钮均通过此网关发送C2S包
 */
@Environment(EnvType.CLIENT)
public class ClientCastGateway {

    private static final Logger LOGGER = LoggerFactory.getLogger("MirrorMoon");

    /**
     * 请求施放技能（发送C2S包到服务端）
     * @param skillId 技能完整ID
     */
    public static void requestCast(String skillId) {
        requestCast(skillId, -1);
    }

    /**
     * 请求施放技能（携带槽位号）
     * @param skillId 技能完整ID
     * @param slotId  技能槽位号（-1 表示未指定）
     */
    public static void requestCast(String skillId, int slotId) {
        if (skillId == null || skillId.isEmpty()) return;

        MinecraftClient client = MinecraftClient.getInstance();
        if (client.player == null || client.player.networkHandler == null) return;

        // 客户端预检查
        ClientSkillData data = ClientSkillData.getInstance();
        if (!data.hasCharacter()) {
            LOGGER.debug("[MirrorMoon] 客户端拒绝施法：未选择角色");
            return;
        }

        // 从 TargetingContext 采集目标快照
        TargetSnapshot snapshot = TargetingContext.getInstance().captureSnapshot();

        // 触发施法转身动画（有锁定目标时）
        if (snapshot.hasEntityTarget()) {
            CastTurnAnimator.getInstance().triggerCastTurn(snapshot.entityId());
        }

        // 发送C2S施法包
        ClientPlayNetworking.send(CastSkillC2SPacket.ID,
                CastSkillC2SPacket.create(skillId, slotId, snapshot));
    }
}
