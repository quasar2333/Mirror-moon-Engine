package com.ultimate_kevin.mirror_moon_engine.mixin;

import com.ultimate_kevin.mirror_moon_engine.rpg.runtime.RpgServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Native pickups/container returns consume real RPG capacity after migration. */
@Mixin(Inventory.class)
public abstract class PlayerBagPickupMixin {
    @Shadow @Final public Player player;
    @Inject(method = "add(ILnet/minecraft/world/item/ItemStack;)Z", at = @At("HEAD"), cancellable = true)
    private void mirrorMoon$pickup(int slot, ItemStack stack, CallbackInfoReturnable<Boolean> callback) {
        if (slot >= 0 || !(player instanceof ServerPlayer serverPlayer)) return;
        var runtime = RpgServer.get(serverPlayer.server);
        if (!runtime.bags.active(serverPlayer)) return;
        int moved = runtime.bags.get(serverPlayer).insert(stack);
        callback.setReturnValue(moved > 0);
    }
}
