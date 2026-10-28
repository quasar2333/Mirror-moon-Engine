package com.ultimate_kevin.mirror_moon_engine.mixin;

import com.ultimate_kevin.mirror_moon_engine.rpg.runtime.RpgNativeStackCount;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(FriendlyByteBuf.class)
public abstract class NativeStackNetworkMixin {
    // Forge adds this method; it has no obfuscated Minecraft mapping.
    @ModifyVariable(method = "writeItemStack", at = @At("HEAD"), argsOnly = true, remap = false)
    private ItemStack mirrorMoon$writeNativeQuantity(ItemStack stack) { return RpgNativeStackCount.outbound(stack); }
    @Inject(method = "readItem", at = @At("RETURN"))
    private void mirrorMoon$readNativeQuantity(CallbackInfoReturnable<ItemStack> result) {
        RpgNativeStackCount.inbound(result.getReturnValue());
    }
}
