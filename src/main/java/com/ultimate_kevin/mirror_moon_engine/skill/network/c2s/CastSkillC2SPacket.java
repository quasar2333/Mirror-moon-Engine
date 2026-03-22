package com.ultimate_kevin.mirror_moon_engine.skill.network.c2s;

import com.ultimate_kevin.mirror_moon_engine.skill.network.s2c.CastResultS2CPacket;
import com.ultimate_kevin.mirror_moon_engine.skill.runtime.SkillCaster;
import com.ultimate_kevin.mirror_moon_engine.skill.targeting.TargetSnapshot;
import net.fabricmc.fabric.api.networking.v1.PacketByteBufs;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.PacketByteBuf;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.Vec3d;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.concurrent.ConcurrentHashMap;

/**
 * 客户端→服务端：请求施放技能（携带目标快照）
 */
public class CastSkillC2SPacket {

    private static final Logger LOGGER = LoggerFactory.getLogger("MirrorMoon");
    public static final Identifier ID = new Identifier("mirror_moon_engine", "cast_skill");

    // 频率限制
    private static final ConcurrentHashMap<java.util.UUID, Long> lastCastTick = new ConcurrentHashMap<>();

    /** 客户端创建施法请求包 */
    public static PacketByteBuf create(String skillId, int slotId, TargetSnapshot snapshot) {
        PacketByteBuf buf = PacketByteBufs.create();
        buf.writeString(skillId, 256);
        buf.writeVarInt(slotId);
        writeTargetSnapshot(buf, snapshot);
        return buf;
    }

    /** 注册服务端接收器 */
    public static void registerServerReceiver() {
        ServerPlayNetworking.registerGlobalReceiver(ID, (server, player, handler, buf, responseSender) -> {
            String skillId = buf.readString(256);
            int slotId = buf.readVarInt();
            TargetSnapshot snapshot = readTargetSnapshot(buf);

            // 基本校验
            if (skillId.isEmpty() || skillId.length() > 256) {
                LOGGER.warn("[MirrorMoon] 收到无效施法请求: player={}", player.getName().getString());
                return;
            }

            // 频率限制
            long currentTick = server.getTicks();
            Long last = lastCastTick.get(player.getUuid());
            if (last != null && currentTick - last < 1) {
                return;
            }
            lastCastTick.put(player.getUuid(), currentTick);

            // 在服务线程执行施法
            server.execute(() -> {
                try {
                    SkillCaster.CastAttemptResult result = SkillCaster.tryCast(player, skillId, snapshot);
                    CastResultS2CPacket.send(player, skillId, result);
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

    // ——— TargetSnapshot 序列化辅助 ———

    private static void writeTargetSnapshot(PacketByteBuf buf, TargetSnapshot snapshot) {
        TargetSnapshot safe = snapshot == null ? TargetSnapshot.EMPTY : snapshot;
        buf.writeVarInt(safe.entityId());
        buf.writeByte(safe.sourceMode().ordinal());
        buf.writeBoolean(safe.hasGroundPos());
        if (safe.hasGroundPos()) {
            buf.writeDouble(safe.groundPos().x);
            buf.writeDouble(safe.groundPos().y);
            buf.writeDouble(safe.groundPos().z);
        }
    }

    private static TargetSnapshot readTargetSnapshot(PacketByteBuf buf) {
        int entityId = buf.readVarInt();
        TargetSnapshot.SourceMode mode = TargetSnapshot.SourceMode.values()[
                Math.min(buf.readByte(), TargetSnapshot.SourceMode.values().length - 1)];
        boolean hasGround = buf.readBoolean();
        Vec3d groundPos = hasGround ? new Vec3d(buf.readDouble(), buf.readDouble(), buf.readDouble()) : null;
        return new TargetSnapshot(entityId, groundPos, mode);
    }
}
