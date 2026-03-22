package com.ultimate_kevin.mirror_moon_engine.skill.client;

import com.ultimate_kevin.mirror_moon_engine.skill.network.c2s.CastSkillC2SPacket;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.MinecraftClient;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

@Environment(EnvType.CLIENT)
public final class ClientCastGateway {

    private static final Logger LOGGER = LoggerFactory.getLogger("MirrorMoon");

    private ClientCastGateway() {
    }

    public static void requestCast(String skillId) {
        if (skillId == null || skillId.isBlank()) {
            return;
        }

        MinecraftClient client = MinecraftClient.getInstance();
        if (client.player == null || client.player.networkHandler == null) {
            return;
        }

        ClientSkillData data = ClientSkillData.getInstance();
        if (!data.hasCharacter()) {
            LOGGER.debug("[MirrorMoon] Reject client cast without selected character");
            return;
        }

        ClientPlayNetworking.send(CastSkillC2SPacket.ID, CastSkillC2SPacket.create(skillId));
    }

    public static void executeCommand(String command) {
        if (command == null || command.isBlank()) {
            return;
        }
        MinecraftClient client = MinecraftClient.getInstance();
        if (client.player != null && client.player.networkHandler != null) {
            client.player.networkHandler.sendChatCommand(command);
        }
    }
}
