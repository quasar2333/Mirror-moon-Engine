package com.ultimate_kevin.mirror_moon_engine.mixin;

import net.minecraft.client.Keyboard;
import net.minecraft.client.MinecraftClient;
import org.lwjgl.glfw.GLFW;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import com.ultimate_kevin.mirror_moon_engine.button.CustomButtonManager;
import com.ultimate_kevin.mirror_moon_engine.mod.Mod;

@Mixin(Keyboard.class)
public class KeyboardMixin {
    
    @Shadow
    @Final
    private MinecraftClient client;
    
    /**
     * Handle key press for custom button keybinds
     */
    @Inject(
            method = "onKey",
            at = @At("HEAD"),
            cancellable = true
    )
    private void onKeyPressXIV(long window, int key, int scancode, int action, int modifiers, CallbackInfo ci) {
        // Only handle key press events (not release)
        if (action != GLFW.GLFW_PRESS) {
            return;
        }
        
        // Only handle when in game (no screen open)
        if (client.currentScreen != null) {
            return;
        }
        
        // Check if any custom button has this keybind
        if (CustomButtonManager.onKeyPress(key)) {
            ci.cancel();
        }
    }
}
