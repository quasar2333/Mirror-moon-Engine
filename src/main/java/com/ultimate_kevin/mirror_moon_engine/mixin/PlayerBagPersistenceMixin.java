package com.ultimate_kevin.mirror_moon_engine.mixin;

import com.ultimate_kevin.mirror_moon_engine.rpg.runtime.RpgServer;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Include live item mutations in the same player NBT snapshot as worn equipment. */
@Mixin(Entity.class)
public abstract class PlayerBagPersistenceMixin {
    @Inject(method = "saveWithoutId", at = @At("HEAD"))
    private void mirrorMoon$saveBags(CompoundTag tag, CallbackInfoReturnable<CompoundTag> callback) {
        if ((Object) this instanceof ServerPlayer player) {
            RpgServer.get(player.server).bags.persist(player);RpgServer.get(player.server).banks.persist(player);
            RpgServer.get(player.server).equipmentExtras.persist(player);
        }
    }
}
