package com.ultimate_kevin.mirror_moon_engine.skill.network.c2s;

import com.ultimate_kevin.mirror_moon_engine.skill.runtime.SkillCaster;
import net.fabricmc.fabric.api.networking.v1.PacketByteBufs;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.PacketByteBuf;
import net.minecraft.util.Identifier;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public final class CastSkillC2SPacket {

    private static final Logger LOGGER = LoggerFactory.getLogger("MirrorMoon");
    private static final ConcurrentHashMap<UUID, Long> LAST_CAST_TICK = new ConcurrentHashMap<>();

    public static final Identifier ID = new Identifier("mirror_moon_engine", "cast_skill");

    private CastSkillC2SPacket() {
    }

    public static PacketByteBuf create(String skillId) {
        PacketByteBuf buf = PacketByteBufs.create();
        buf.writeString(skillId, 256);
        return buf;
    }

    public static void registerServerReceiver() {
        ServerPlayNetworking.registerGlobalReceiver(ID, (server, player, handler, buf, responseSender) -> {
            String skillId = buf.readString(256);
            if (skillId.isBlank() || skillId.length() > 256) {
                LOGGER.warn("[MirrorMoon] Ignore invalid cast request from {}", player.getName().getString());
                return;
            }

            long currentTick = server.getTicks();
            Long lastCastTick = LAST_CAST_TICK.get(player.getUuid());
            if (lastCastTick != null && currentTick - lastCastTick < 1L) {
                return;
            }
            LAST_CAST_TICK.put(player.getUuid(), currentTick);

            server.execute(() -> {
                SkillCaster.CastAttemptResult result = SkillCaster.tryCast(player, skillId, null);
                if (result != SkillCaster.CastAttemptResult.SUCCESS) {
                    LOGGER.debug("[MirrorMoon] Cast rejected: player={}, skill={}, reason={}",
                            player.getName().getString(), skillId, result);
                }
            });
        });
    }

    public static void cleanupRateLimit() {
        if (LAST_CAST_TICK.size() > 1000) {
            LAST_CAST_TICK.clear();
        }
    }
}
