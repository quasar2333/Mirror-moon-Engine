package com.ultimate_kevin.mirror_moon_engine;

import com.ultimate_kevin.mirror_moon_engine.skill.network.c2s.CastSkillC2SPacket;
import com.ultimate_kevin.mirror_moon_engine.skill.network.s2c.SkillStateSyncS2CPacket;
import com.ultimate_kevin.mirror_moon_engine.skill.player.ISkillPlayerDataHolder;
import com.ultimate_kevin.mirror_moon_engine.skill.player.SkillDemoDataBootstrap;
import com.ultimate_kevin.mirror_moon_engine.skill.player.SkillPlayerData;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;

public class ServerInit implements ModInitializer {


    @Override
    public void onInitialize() {
        CastSkillC2SPacket.registerServerReceiver();
        ServerTickEvents.END_SERVER_TICK.register(server -> CastSkillC2SPacket.cleanupRateLimit());
        ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> {
            SkillPlayerData data = ISkillPlayerDataHolder.getOrCreate(handler.getPlayer());
            SkillDemoDataBootstrap.seedIfMissing(data);
            SkillStateSyncS2CPacket.send(handler.getPlayer(), data, server.getTicks());
        });
        ServerPlayerEvents.COPY_FROM.register((oldPlayer, newPlayer, alive) -> {
            SkillPlayerData newData = ISkillPlayerDataHolder.getOrCreate(newPlayer);
            newData.copyFrom(ISkillPlayerDataHolder.getOrCreate(oldPlayer));
            SkillDemoDataBootstrap.seedIfMissing(newData);
        });
        ServerPlayerEvents.AFTER_RESPAWN.register((oldPlayer, newPlayer, alive) ->
                SkillStateSyncS2CPacket.send(newPlayer, ISkillPlayerDataHolder.getOrCreate(newPlayer), newPlayer.getServerWorld().getServer().getTicks()));
        ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> ISkillPlayerDataHolder.clear(handler.getPlayer()));
    }
}
