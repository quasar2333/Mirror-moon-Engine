package com.ultimate_kevin.mirror_moon_engine.mixin;

import com.ultimate_kevin.mirror_moon_engine.rpg.client.Jx3Tooltip;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Screen.class)
public abstract class ScreenTooltipMixin {
    @Inject(method = "renderWithTooltip", at = @At("HEAD"))
    private void mirrorMoon$beginTip(GuiGraphics graphics, int x, int y, float partial, CallbackInfo ci) {
        com.ultimate_kevin.mirror_moon_engine.rpg.client.Jx3ScreenLayers.begin((Screen)(Object)this);
        Jx3Tooltip.beginScreen((Screen) (Object) this);
    }

    @Inject(method = "renderWithTooltip", at = @At("TAIL"))
    private void mirrorMoon$finishTip(GuiGraphics graphics, int x, int y, float partial, CallbackInfo ci) {
        Jx3Tooltip.finishScreen(graphics, (Screen) (Object) this);
        com.ultimate_kevin.mirror_moon_engine.rpg.client.Jx3ScreenLayers.finish(graphics,(Screen)(Object)this);
        if((Object)this instanceof com.ultimate_kevin.mirror_moon_engine.rpg.client.Jx3DesktopScreen<?> desktop)desktop.renderCarried(graphics,x,y);
    }
}
