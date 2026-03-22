package com.ultimate_kevin.mirror_moon_engine.skill.client;

import com.ultimate_kevin.mirror_moon_engine.skill.network.c2s.CastSkillC2SPacket;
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
        if (skillId == null || skillId.isEmpty()) return;

        MinecraftClient client = MinecraftClient.getInstance();
        if (client.player == null || client.player.networkHandler == null) return;

        // 客户端预检查（减少无效请求）
        ClientSkillData data = ClientSkillData.getInstance();
        if (!data.hasCharacter()) {
            LOGGER.debug("[MirrorMoon] 客户端拒绝施法：未选择角色");
            return;
        }

        // 发送C2S施法包
        ClientPlayNetworking.send(CastSkillC2SPacket.ID, CastSkillC2SPacket.create(skillId));
    }

    /**
     * 执行通用命令（非技能按钮的命令执行）
     * @param command 命令字符串（不含前导/）
     */
    public static void executeCommand(String command) {
        if (command == null || command.isEmpty()) return;
        MinecraftClient client = MinecraftClient.getInstance();
        if (client.player != null && client.player.networkHandler != null) {
            client.player.networkHandler.sendChatCommand(command);
        }
    }
}
