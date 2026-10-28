package com.ultimate_kevin.mirror_moon_engine.mixin;

import com.ultimate_kevin.mirror_moon_engine.rpg.runtime.RpgNativeStackCount;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ItemStack.class)
public abstract class NativeStackPersistenceMixin {
    @Inject(method = "save", at = @At("RETURN"))
    private void mirrorMoon$saveNativeQuantity(CompoundTag input, CallbackInfoReturnable<CompoundTag> result) {
        RpgNativeStackCount.save((ItemStack) (Object) this, result.getReturnValue());
    }
    @Inject(method = "<init>(Lnet/minecraft/nbt/CompoundTag;)V", at = @At("RETURN"))
    private void mirrorMoon$readNativeQuantity(CompoundTag input, CallbackInfo callback) {
        RpgNativeStackCount.restore((ItemStack) (Object) this, input);
    }
}
