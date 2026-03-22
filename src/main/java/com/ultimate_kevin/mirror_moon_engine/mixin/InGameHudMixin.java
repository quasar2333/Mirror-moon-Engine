package com.ultimate_kevin.mirror_moon_engine.mixin;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.hud.InGameHud;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import com.ultimate_kevin.mirror_moon_engine.api.HotbarClickHandler;
import com.ultimate_kevin.mirror_moon_engine.button.CustomButtonManager;
import com.ultimate_kevin.mirror_moon_engine.config.Config;
import com.ultimate_kevin.mirror_moon_engine.mod.Mod;
import com.ultimate_kevin.mirror_moon_engine.skill.client.ManaBarRenderer;

@Mixin(InGameHud.class)
public class InGameHudMixin {
    @Shadow
    @Final
    private MinecraftClient client;

    @Inject(
            method = "renderCrosshair", at = @At("HEAD"), cancellable = true
    )
    private void crosshairPreXIV(DrawContext context, CallbackInfo ci) {
        if (Mod.enabled) {
            ci.cancel();
        }
    }

    @Inject(
            method = "renderHotbar",
            at = @At("TAIL")
    )
    private void renderHotbarHighlightXIV(float tickDelta, DrawContext context, CallbackInfo ci) {
        if (!Mod.enabled || !Config.GSON.instance().hotbarClick || client.player == null) {
            return;
        }

        int hoveredSlot = HotbarClickHandler.getCurrentHoveredSlot();
        if (hoveredSlot >= 0 && hoveredSlot <= 8) {
            int scaledWidth = client.getWindow().getScaledWidth();
            int scaledHeight = client.getWindow().getScaledHeight();

            int hotbarWidth = 182;
            int slotSize = 20;
            int hotbarHeight = 22;

            int hotbarX = (scaledWidth - hotbarWidth) / 2;
            int hotbarY = scaledHeight - hotbarHeight;
            int slotX = hotbarX + 1 + hoveredSlot * slotSize;
            int slotY = hotbarY + 1;

            context.fill(slotX, slotY, slotX + slotSize, slotY + slotSize, 0x40FFFFFF);
        }
    }

    @Inject(
            method = "render",
            at = @At("TAIL")
    )
    private void renderCustomButtonsXIV(DrawContext context, float tickDelta, CallbackInfo ci) {
        CustomButtonManager.render(context);
        ManaBarRenderer.render(context, client);
    }
}
