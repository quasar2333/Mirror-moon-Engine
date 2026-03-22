package com.ultimate_kevin.mirror_moon_engine.mixin.server;

import com.ultimate_kevin.mirror_moon_engine.skill.player.ISkillPlayerDataHolder;
import com.ultimate_kevin.mirror_moon_engine.skill.player.SkillPlayerData;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtElement;
import net.minecraft.server.network.ServerPlayerEntity;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 服务端玩家实体 Mixin — 挂载技能数据并接入 NBT 持久化
 */
@Mixin(ServerPlayerEntity.class)
public class ServerPlayerEntityMixin implements ISkillPlayerDataHolder {

    @Unique
    private static final Logger mirrorMoon$LOGGER = LoggerFactory.getLogger("MirrorMoon");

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

    /** 保存玩家数据到 NBT */
    @Inject(method = "writeCustomDataToNbt", at = @At("TAIL"))
    private void mirrorMoon$writeNbt(NbtCompound nbt, CallbackInfo ci) {
        try {
            if (mirrorMoon$skillPlayerData != null) {
                nbt.put(SkillPlayerData.nbtKey(), mirrorMoon$skillPlayerData.toNbt());
            }
        } catch (Exception e) {
            mirrorMoon$LOGGER.error("[MirrorMoon] 保存技能数据到 NBT 失败", e);
        }
    }

    /** 从 NBT 读取玩家数据 */
    @Inject(method = "readCustomDataFromNbt", at = @At("TAIL"))
    private void mirrorMoon$readNbt(NbtCompound nbt, CallbackInfo ci) {
        try {
            if (nbt.contains(SkillPlayerData.nbtKey(), NbtElement.COMPOUND_TYPE)) {
                if (mirrorMoon$skillPlayerData == null) {
                    mirrorMoon$skillPlayerData = new SkillPlayerData();
                }
                mirrorMoon$skillPlayerData.readFromNbt(nbt.getCompound(SkillPlayerData.nbtKey()));
            }
        } catch (Exception e) {
            mirrorMoon$LOGGER.error("[MirrorMoon] 从 NBT 读取技能数据失败", e);
        }
    }
}
