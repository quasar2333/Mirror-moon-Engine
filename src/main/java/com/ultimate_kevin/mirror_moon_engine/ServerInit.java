package com.ultimate_kevin.mirror_moon_engine;

import com.ultimate_kevin.mirror_moon_engine.skill.buff.BuffRegistry;
import com.ultimate_kevin.mirror_moon_engine.skill.buff.BuffTickEngine;
import com.ultimate_kevin.mirror_moon_engine.skill.condition.SkillConditionType;
import com.ultimate_kevin.mirror_moon_engine.skill.data.BuffDefinitionLoader;
import com.ultimate_kevin.mirror_moon_engine.skill.data.DataLoadResult;
import com.ultimate_kevin.mirror_moon_engine.skill.data.SkillTemplateLoader;
import com.ultimate_kevin.mirror_moon_engine.skill.command.MirrorMoonCommand;
import com.ultimate_kevin.mirror_moon_engine.skill.effect.SkillEffectType;
import com.ultimate_kevin.mirror_moon_engine.skill.network.c2s.CastSkillC2SPacket;
import com.ultimate_kevin.mirror_moon_engine.skill.network.s2c.SkillStateSyncS2CPacket;
import com.ultimate_kevin.mirror_moon_engine.skill.player.ISkillPlayerDataHolder;
import com.ultimate_kevin.mirror_moon_engine.skill.player.SkillDemoDataBootstrap;
import com.ultimate_kevin.mirror_moon_engine.skill.player.SkillPlayerData;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.server.network.ServerPlayerEntity;

public class ServerInit implements ModInitializer {

    private static final Logger LOGGER = LoggerFactory.getLogger("MirrorMoon");

    /** 蓝量同步间隔（每 10 tick = 0.5 秒同步一次蓝量） */
    private static final int MANA_SYNC_INTERVAL = 10;
    private static int tickCounter = 0;

    @Override
    public void onInitialize() {
        // 注册硬编码默认值（作为回退）
        BuffRegistry.registerDefaults();

        // JSON 数据驱动加载
        loadJsonData();

        // 注册投射物实体类型
        com.ultimate_kevin.mirror_moon_engine.skill.projectile.SkillProjectileEntityTypes.init();

        CastSkillC2SPacket.registerServerReceiver();

        // 注册 /mm 管理命令
        CommandRegistrationCallback.EVENT.register(MirrorMoonCommand::register);

        // 服务端 tick：蓝量回复 + Buff tick + 定期同步 + 频率限制清理
        ServerTickEvents.END_SERVER_TICK.register(server -> {
            tickCounter++;
            CastSkillC2SPacket.cleanupRateLimit();

            long currentTick = server.getTicks();
            boolean shouldSync = tickCounter % MANA_SYNC_INTERVAL == 0;

            for (ServerPlayerEntity player : server.getPlayerManager().getPlayerList()) {
                SkillPlayerData data = ISkillPlayerDataHolder.getOrCreate(player);
                data.tick(); // 蓝量回复

                // Buff 生命周期驱动
                BuffTickEngine.tick(player, data.getBuffContainer());

                // Buff 变更时立即同步
                if (data.getBuffContainer().isDirty()) {
                    SkillStateSyncS2CPacket.send(player, data, currentTick);
                    data.getBuffContainer().clearDirty();
                } else if (shouldSync) {
                    SkillStateSyncS2CPacket.send(player, data, currentTick);
                }
            }
        });

        // 玩家加入：注入 demo 数据 + 初始同步
        ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> {
            SkillPlayerData data = ISkillPlayerDataHolder.getOrCreate(handler.getPlayer());
            SkillDemoDataBootstrap.seedIfMissing(data);
            SkillStateSyncS2CPacket.send(handler.getPlayer(), data, server.getTicks());
        });

        // 死亡/维度切换时复制数据
        ServerPlayerEvents.COPY_FROM.register((oldPlayer, newPlayer, alive) -> {
            SkillPlayerData newData = ISkillPlayerDataHolder.getOrCreate(newPlayer);
            newData.copyFrom(ISkillPlayerDataHolder.getOrCreate(oldPlayer));
            SkillDemoDataBootstrap.seedIfMissing(newData);
        });

        // 重生后同步
        ServerPlayerEvents.AFTER_RESPAWN.register((oldPlayer, newPlayer, alive) ->
                SkillStateSyncS2CPacket.send(newPlayer,
                        ISkillPlayerDataHolder.getOrCreate(newPlayer),
                        newPlayer.getServerWorld().getServer().getTicks()));

        // 断开连接时清理
        ServerPlayConnectionEvents.DISCONNECT.register((handler, server) ->
                ISkillPlayerDataHolder.clear(handler.getPlayer()));
    }

    /** 从 JSON 目录加载技能和 Buff 定义 */
    private void loadJsonData() {
        LOGGER.info("[MirrorMoon] 开始加载 JSON 数据...");

        // 确保效果/条件类型在 Codec 解码前已注册
        SkillEffectType.bootstrap();
        SkillConditionType.bootstrap();

        // 加载技能模板
        SkillTemplateLoader skillLoader = new SkillTemplateLoader();
        var skillResults = skillLoader.loadAndRegister();
        if (skillResults.isEmpty()) {
            LOGGER.info("[MirrorMoon] 无 JSON 技能文件，使用硬编码默认技能");
        }

        // 加载 Buff 定义
        BuffDefinitionLoader buffLoader = new BuffDefinitionLoader();
        var buffResults = buffLoader.loadAndRegister();
        if (buffResults.isEmpty()) {
            LOGGER.info("[MirrorMoon] 无 JSON Buff 文件，使用硬编码默认 Buff");
        }
    }
}
