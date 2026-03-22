package com.ultimate_kevin.mirror_moon_engine.skill.network.s2c;

import com.ultimate_kevin.mirror_moon_engine.skill.client.ClientSkillData;
import com.ultimate_kevin.mirror_moon_engine.skill.runtime.SkillCaster;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.networking.v1.PacketByteBufs;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.client.MinecraftClient;
import net.minecraft.network.PacketByteBuf;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * 服务端→客户端：施法结果反馈
 */
public final class CastResultS2CPacket {

    private static final Logger LOGGER = LoggerFactory.getLogger("MirrorMoon");
    public static final Identifier ID = new Identifier("mirror_moon_engine", "cast_result");

    private CastResultS2CPacket() {
    }

    /** 发送施法结果给客户端 */
    public static void send(ServerPlayerEntity player, String skillId, SkillCaster.CastAttemptResult result) {
        if (player == null) return;
        PacketByteBuf buf = PacketByteBufs.create();
        buf.writeString(skillId, 256);
        buf.writeVarInt(result.ordinal());
        ServerPlayNetworking.send(player, ID, buf);
    }

    /** 注册客户端接收器 */
    @Environment(EnvType.CLIENT)
    public static void registerClientReceiver() {
        ClientPlayNetworking.registerGlobalReceiver(ID, (client, handler, buf, responseSender) -> {
            String skillId = buf.readString(256);
            int resultOrdinal = buf.readVarInt();
            SkillCaster.CastAttemptResult result = SkillCaster.CastAttemptResult.values()[
                    Math.min(resultOrdinal, SkillCaster.CastAttemptResult.values().length - 1)];

            client.execute(() -> handleCastResult(skillId, result));
        });
    }

    /** 客户端处理施法结果 */
    @Environment(EnvType.CLIENT)
    private static void handleCastResult(String skillId, SkillCaster.CastAttemptResult result) {
        if (result == SkillCaster.CastAttemptResult.SUCCESS) {
            return; // 成功无需额外反馈
        }

        // 在 action bar 显示失败原因
        String message = getFailureMessage(result);
        MinecraftClient client = MinecraftClient.getInstance();
        if (client.player != null && message != null) {
            client.player.sendMessage(Text.literal("§c" + message), true);
        }

        // 记录按钮状态
        ClientSkillData.getInstance(); // 触发状态刷新
        LOGGER.debug("[MirrorMoon] 施法失败: skill={}, reason={}", skillId, result);
    }

    /** 获取失败原因的本地化文本 */
    private static String getFailureMessage(SkillCaster.CastAttemptResult result) {
        return switch (result) {
            case INVALID_REQUEST -> "无效请求";
            case UNKNOWN_SKILL -> "未知技能";
            case MISSING_CHARACTER -> "未选择角色";
            case SKILL_LOCKED -> "技能未解锁";
            case GCD_BLOCKED -> null; // GCD 静默拒绝
            case SKILL_ON_COOLDOWN -> null; // CD 静默拒绝
            case INSUFFICIENT_RESOURCE -> "蓝量不足";
            case INVALID_TARGET -> "无有效目标";
            case TARGET_OUT_OF_RANGE -> "目标超距";
            default -> null;
        };
    }
}
