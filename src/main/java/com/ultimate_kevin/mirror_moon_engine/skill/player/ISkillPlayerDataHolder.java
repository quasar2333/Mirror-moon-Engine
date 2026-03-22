package com.ultimate_kevin.mirror_moon_engine.skill.player;

import net.minecraft.server.network.ServerPlayerEntity;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public interface ISkillPlayerDataHolder {

    Map<UUID, SkillPlayerData> FALLBACK_DATA = new ConcurrentHashMap<>();

    SkillPlayerData mirrorMoon$getSkillPlayerData();

    void mirrorMoon$setSkillPlayerData(SkillPlayerData data);

    static SkillPlayerData getOrCreate(ServerPlayerEntity player) {
        if (player instanceof ISkillPlayerDataHolder holder) {
            SkillPlayerData data = holder.mirrorMoon$getSkillPlayerData();
            if (data == null) {
                data = new SkillPlayerData();
                holder.mirrorMoon$setSkillPlayerData(data);
            }
            return data;
        }
        return FALLBACK_DATA.computeIfAbsent(player.getUuid(), ignored -> new SkillPlayerData());
    }

    static void clear(ServerPlayerEntity player) {
        if (player instanceof ISkillPlayerDataHolder holder) {
            holder.mirrorMoon$setSkillPlayerData(null);
        }
        FALLBACK_DATA.remove(player.getUuid());
    }
}
