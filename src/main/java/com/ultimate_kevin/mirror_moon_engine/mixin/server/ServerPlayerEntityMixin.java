package com.ultimate_kevin.mirror_moon_engine.mixin.server;

import com.ultimate_kevin.mirror_moon_engine.skill.player.ISkillPlayerDataHolder;
import com.ultimate_kevin.mirror_moon_engine.skill.player.SkillPlayerData;
import net.minecraft.server.network.ServerPlayerEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

@Mixin(ServerPlayerEntity.class)
public class ServerPlayerEntityMixin implements ISkillPlayerDataHolder {

    @Unique
    private SkillPlayerData mirrorMoon$skillPlayerData;

    @Override
    public SkillPlayerData mirrorMoon$getSkillPlayerData() {
        return mirrorMoon$skillPlayerData;
    }

    @Override
    public void mirrorMoon$setSkillPlayerData(SkillPlayerData data) {
        mirrorMoon$skillPlayerData = data;
    }
}
