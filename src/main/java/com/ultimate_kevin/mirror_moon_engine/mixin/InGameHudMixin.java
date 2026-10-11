package com.ultimate_kevin.mirror_moon_engine.mixin;

import com.ultimate_kevin.mirror_moon_engine.mod.Mod;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import com.ultimate_kevin.mirror_moon_engine.ClientInit;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Gui.class)
public abstract class InGameHudMixin {
    @Inject(method = "renderCrosshair", at = @At("HEAD"), cancellable = true)
    private void hideCrosshairInTopDownView(GuiGraphics context, CallbackInfo ci) {
        if (Mod.isCameraActive(Minecraft.getInstance())) {
            ci.cancel();
        }
    }

    @Inject(method = "render", at = @At("TAIL"))
    private void mirrorMoon$selectedTarget(GuiGraphics context, float tickDelta, CallbackInfo ci) {
        Minecraft client = Minecraft.getInstance();
        if(com.ultimate_kevin.mirror_moon_engine.rpg.client.RpgClient.ready&&com.ultimate_kevin.mirror_moon_engine.rpg.client.RpgClient.connected())return;
        if (!Mod.canInteract(client) || client.options.hideGui || Mod.lockOnTarget == null
                || !Mod.lockOnTarget.isAlive()) {
            return;
        }
        Component label = Component.translatable("mirror_moon_engine.hud.selectedTarget", Mod.lockOnTarget.getDisplayName(),
                ClientInit.primaryActionBinding.getTranslatedKeyMessage(), ClientInit.cancelLock.getTranslatedKeyMessage());
        int width = client.font.width(label);
        int x = (context.guiWidth() - width) / 2;
        context.fill(x - 6, 6, x + width + 6, 23, 0xA0000000);
        context.drawString(client.font, label, x, 10, 0xFFFFFF);
    }
}
