package com.ultimate_kevin.mirror_moon_engine.mixin;

import com.mojang.blaze3d.platform.InputConstants;
import com.ultimate_kevin.mirror_moon_engine.ClientInit;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.KeyboardHandler;
import org.lwjgl.glfw.GLFW;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(KeyboardHandler.class)
public abstract class KeyboardMixin {
    @org.spongepowered.asm.mixin.injection.Inject(method="keyPress",at=@At("HEAD"),cancellable=true)
    private void mirrorMoon$tipShift(long window,int key,int scan,int action,int modifiers,org.spongepowered.asm.mixin.injection.callback.CallbackInfo ci){
        if(window==net.minecraft.client.Minecraft.getInstance().getWindow().getWindow()) {
            com.ultimate_kevin.mirror_moon_engine.rpg.client.Jx3ScreenMovement.key(key,scan,action);
            com.ultimate_kevin.mirror_moon_engine.rpg.client.Jx3Tooltip.key(key,action);
            if(com.ultimate_kevin.mirror_moon_engine.rpg.client.Jx3ScreenMovement.ownsKey(key,scan))ci.cancel();
            else if(com.ultimate_kevin.mirror_moon_engine.rpg.client.Jx3ScreenSkillInput.key(key,scan,action,modifiers))ci.cancel();
        }
    }
    @org.spongepowered.asm.mixin.injection.Inject(method="keyPress",at=@At("HEAD"),cancellable=true)
    private void mirrorMoon$closeFloatingMenu(long window,int key,int scan,int action,int modifiers,org.spongepowered.asm.mixin.injection.callback.CallbackInfo ci){
        var mc=net.minecraft.client.Minecraft.getInstance();
        if(window==mc.getWindow().getWindow()&&com.ultimate_kevin.mirror_moon_engine.rpg.client.Jx3PartyUi.key(key,action)){ci.cancel();return;}
        if(window==mc.getWindow().getWindow()&&com.ultimate_kevin.mirror_moon_engine.rpg.client.Jx3WorldMarkUi.key(key,action)){ci.cancel();return;}
        if(window==mc.getWindow().getWindow()&&mc.screen==null&&action==GLFW.GLFW_PRESS&&key==GLFW.GLFW_KEY_ESCAPE
                &&com.ultimate_kevin.mirror_moon_engine.client.TargetContextOverlay.open()){
            com.ultimate_kevin.mirror_moon_engine.client.TargetContextOverlay.close();ci.cancel();
        }
    }
    @Redirect(method = "keyPress", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/KeyMapping;set(Lcom/mojang/blaze3d/platform/InputConstants$Key;Z)V"))
    private void mirrorMoon$keepRepeatFromRevivingActions(InputConstants.Key input, boolean pressed, long window,
                                                         int key, int scancode, int action, int modifiers) {
        if (action == GLFW.GLFW_REPEAT && KeyBindingAccessor.mirrorMoon$getKeyToBindings().getAll(input).stream()
                .anyMatch(binding -> binding == ClientInit.primaryActionBinding || binding == ClientInit.useActionBinding)) {
            return;
        }
        KeyMapping.set(input, pressed);
    }

    @Redirect(method = "keyPress", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/KeyMapping;click(Lcom/mojang/blaze3d/platform/InputConstants$Key;)V"))
    private void mirrorMoon$onePressPerAction(InputConstants.Key input, long window, int key, int scancode,
                                              int action, int modifiers) {
        if(modifiers==0&&key>=GLFW.GLFW_KEY_1&&key<=GLFW.GLFW_KEY_8&&com.ultimate_kevin.mirror_moon_engine.rpg.client.RpgHud.shown()
                &&com.ultimate_kevin.mirror_moon_engine.rpg.client.HudSettings.get().numberKeys)return;
        if (action == GLFW.GLFW_REPEAT && KeyBindingAccessor.mirrorMoon$getKeyToBindings().getAll(input).stream()
                .anyMatch(binding -> binding == ClientInit.primaryActionBinding || binding == ClientInit.useActionBinding || binding == ClientInit.toggleBinding
                || binding == ClientInit.controlModeBinding || binding == ClientInit.lockOn || binding == ClientInit.cancelLock || binding == ClientInit.skillAssistant)) {
            // Keep the held state for mining, but OS text-repeat must not issue new attacks.
            return;
        }
        KeyMapping.click(input);
    }
}
