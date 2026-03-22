package com.ultimate_kevin.mirror_moon_engine.skill.network.c2s;

import com.ultimate_kevin.mirror_moon_engine.skill.player.ISkillPlayerDataHolder;
import com.ultimate_kevin.mirror_moon_engine.skill.player.SkillPlayerData;
import com.ultimate_kevin.mirror_moon_engine.skill.runtime.SkillCaster;
import net.fabricmc.fabric.api.networking.v1.PacketByteBufs;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.PacketByteBuf;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.Identifier;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * 客户端→服务端：请求施放技能
 */
public class CastSkillC2SPacket {

    private static final Logger LOGGER = LoggerFactory.getLogger("MirrorMoon");
    public static final Identifier ID = new Identifier("mirror_moon_engine", "cast_skill");

    // 频率限制：同一玩家每tick最多施放1次
    private static final java.util.concurrent.ConcurrentHashMap<java.util.UUID, Long> lastCastTick = new java.util.concurrent.ConcurrentHashMap<>();

    /** 客户端发送施法请求 */
    public static PacketByteBuf create(String skillId) {
        PacketByteBuf buf = PacketByteBufs.create();
        buf.writeString(skillId, 256);
        return buf;
    }

    /** 注册服务端接收器 */
    public static void registerServerReceiver() {
        ServerPlayNetworking.registerGlobalReceiver(ID, (server, player, handler, buf, responseSender) -> {
            String skillId = buf.readString(256);

            // 基本校验
            if (skillId.isEmpty() || skillId.length() > 256) {
                LOGGER.warn("[MirrorMoon] 收到无效施法请求: player={}", player.getName().getString());
                return;
            }

            // 频率限制
            long currentTick = server.getTicks();
            Long last = lastCastTick.get(player.getUuid());
            if (last != null && currentTick - last < 1) {
                return; // 同tick内重复请求，静默丢弃
            }
            lastCastTick.put(player.getUuid(), currentTick);

            // 在服务线程执行施法
            server.execute(() -> {
                try {
                    SkillCaster.tryCast(player, skillId, null);
                } catch (Exception e) {
                    LOGGER.error("[MirrorMoon] 施法请求处理异常: player={}, skill={}",
                            player.getName().getString(), skillId, e);
                }
            });
        });
    }

    /** 定期清理过期的频率限制记录 */
    public static void cleanupRateLimit() {
        if (lastCastTick.size() > 1000) {
            lastCastTick.clear();
        }
    }
}
