package com.ultimate_kevin.mirror_moon_engine.mixin;

import com.ultimate_kevin.mirror_moon_engine.client.CharacterFacing;
import com.ultimate_kevin.mirror_moon_engine.mod.Mod;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LocalPlayer.class)
public abstract class ClientPlayerEntityMixin {
    @Inject(method = "tick", at = @At("TAIL"))
    private void mirrorMoon$keepHeadWithBody(CallbackInfo ci) {
        Minecraft client = Minecraft.getInstance();
        if (Mod.isCameraActive(client) && (Object) this == client.player) {
            // Joystick keeps head/body together; traditional mode retains vanilla body animation.
            CharacterFacing.alignModel(client.player);
        }
    }
}
