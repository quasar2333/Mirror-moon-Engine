package com.ultimate_kevin.mirror_moon_engine.mixin;

import com.mojang.blaze3d.platform.InputConstants;
import com.ultimate_kevin.mirror_moon_engine.ClientInit;
import com.ultimate_kevin.mirror_moon_engine.client.WorldMouseInput;
import com.ultimate_kevin.mirror_moon_engine.config.Config;
import com.ultimate_kevin.mirror_moon_engine.mod.Mod;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.MouseHandler;
import net.minecraft.client.gui.components.spectator.SpectatorGui;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Inventory;
import org.lwjgl.glfw.GLFW;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(MouseHandler.class)
public abstract class MouseMixin {
    @Shadow @Final private Minecraft minecraft;
    @Shadow private double xpos;
    @Shadow private double ypos;
    @Shadow private double accumulatedDX;
    @Shadow private double accumulatedDY;
    @Shadow private boolean ignoreFirstMove;
    @Unique private Boolean mirrorMoon$pointerVisible;
    @Unique private double mirrorMoon$restoreX;
    @Unique private double mirrorMoon$restoreY;
    @Unique private boolean mirrorMoon$dragCaptured;
    @Unique private boolean mirrorMoon$keepDragStartDelta;

    @Inject(method="onPress",at=@At("HEAD"),cancellable=true)
    private void mirrorMoon$partyOverlay(long window,int button,int action,int modifiers,CallbackInfo ci){
        if(com.ultimate_kevin.mirror_moon_engine.rpg.client.Jx3MapGuide.mouse(window,button,action)
                ||com.ultimate_kevin.mirror_moon_engine.rpg.client.Jx3PartyUi.mouse(window,button,action)
                ||com.ultimate_kevin.mirror_moon_engine.rpg.client.Jx3WorldMarkUi.mouse(window,button,action))ci.cancel();
    }

    // Keep vanilla focus/lock bookkeeping. Only change the OS cursor mode.
    @Inject(method = "grabMouse", at = @At("TAIL"))
    private void synchronizePointerAfterLock(CallbackInfo ci) {
        if (Mod.isCameraActive(minecraft)) {
            // Vanilla refreshes physical key states here on Windows/Linux. Require a new
            // action press after a menu rather than reviving a key held before it opened.
            WorldMouseInput.reset();
            Mod.primaryAction.end();
            ClientInit.moveCameraBinding.setDown(false);
            ClientInit.primaryActionBinding.setDown(false);
            ClientInit.useActionBinding.setDown(false);
            while (ClientInit.primaryActionBinding.consumeClick()) { }
            while (ClientInit.useActionBinding.consumeClick()) { }
        }
        synchronizePointerMode(true);
    }

    @Inject(method = "turnPlayer", at = @At("HEAD"))
    private void synchronizePointerWithCamera(CallbackInfo ci) {
        com.ultimate_kevin.mirror_moon_engine.rpg.client.Jx3ScreenCamera.checkContext();
        if (Mod.canInteract(minecraft)) {
            WorldMouseInput.advanceTime();
        } else {
            WorldMouseInput.reset();
            if (ClientInit.moveCameraBinding != null) {
                ClientInit.moveCameraBinding.setDown(false);
            }
        }
        synchronizePointerMode(false);
    }

    @Inject(method = "releaseMouse", at = @At("HEAD"))
    private void cancelWorldGestures(CallbackInfo ci) {
        WorldMouseInput.reset();
        mirrorMoon$dragCaptured = false;
        mirrorMoon$pointerVisible = null;
        mirrorMoon$keepDragStartDelta = false;
    }

    @Unique
    private void synchronizePointerMode(boolean cursorWasLocked) {
        if (!minecraft.mouseHandler.isMouseGrabbed() || !minecraft.isWindowActive()
                || minecraft.screen != null || minecraft.getOverlay() != null) {
            return;
        }
        boolean cameraActive = Mod.isCameraActive(minecraft);
        boolean dragging = cameraActive && Mod.isCameraControlHeld();
        boolean visible = cameraActive && !dragging;
        if (!cursorWasLocked && mirrorMoon$pointerVisible != null && mirrorMoon$pointerVisible == visible) {
            return;
        }
        mirrorMoon$pointerVisible = visible;
        if (!mirrorMoon$keepDragStartDelta) {
            accumulatedDX = 0.0;
            accumulatedDY = 0.0;
        }
        mirrorMoon$keepDragStartDelta = false;
        ignoreFirstMove = true;

        long window = minecraft.getWindow().getWindow();
        int mode = visible ? GLFW.GLFW_CURSOR_NORMAL : GLFW.GLFW_CURSOR_DISABLED;
        if (dragging && !mirrorMoon$dragCaptured) {
            mirrorMoon$restoreX = xpos;
            mirrorMoon$restoreY = ypos;
            mirrorMoon$dragCaptured = true;
        } else if (visible && mirrorMoon$dragCaptured) {
            xpos = Mth.clamp(mirrorMoon$restoreX, 0.0, minecraft.getWindow().getScreenWidth() - 1.0);
            ypos = Mth.clamp(mirrorMoon$restoreY, 0.0, minecraft.getWindow().getScreenHeight() - 1.0);
            mirrorMoon$dragCaptured = false;
        } else if (!cameraActive) {
            mirrorMoon$dragCaptured = false;
        }
        // Capture only during a drag, so rotation can continue beyond the window edges.
        if (GLFW.glfwGetInputMode(window, GLFW.GLFW_CURSOR) != mode) {
            InputConstants.grabOrReleaseMouse(window, mode, xpos, ypos);
        }
    }

    @Inject(method = "onMove", at = @At("HEAD"), cancellable = true)
    private void measureGesture(long window, double newX, double newY, CallbackInfo ci) {
        if(com.ultimate_kevin.mirror_moon_engine.rpg.client.Jx3ScreenCamera.move(window,newX,newY)){ci.cancel();return;}
        if (window == minecraft.getWindow().getWindow() && Mod.canInteract(minecraft) && !ignoreFirstMove) {
            boolean wasDragging = Mod.isCameraControlHeld();
            WorldMouseInput.move(newX, newY);
            // Preserve the crossing event: a quick flick can consist of a single large delta.
            mirrorMoon$keepDragStartDelta = !wasDragging && Mod.isCameraControlHeld();
        }
    }

    @Redirect(method = "turnPlayer", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/player/LocalPlayer;turn(DD)V"))
    private void keepPlayerLookIndependent(LocalPlayer player, double deltaX, double deltaY) {
        if (!Mod.isCameraActive(minecraft)) {
            player.turn(deltaX, deltaY);
        } else if (Mod.canInteract(minecraft) && Mod.isCameraControlHeld()) {
            // Vanilla already applied sensitivity, smoothing and inverted Y to these deltas.
            Mod.yaw = Mth.wrapDegrees(Mod.yaw + (float) deltaX * 0.15F);
            Mod.pitch = Mth.clamp(Mod.pitch + (float) deltaY * 0.15F, 10.0F, 85.0F);
            WorldMouseInput.cameraMoved();
            // Character facing is advanced once per game tick, with matching interpolation
            // endpoints. Writing it here as well made frame and tick updates fight each other.
        }
    }

    @Inject(method = "onScroll", at = @At("HEAD"), cancellable = true)
    private void mirrorMoonPartyScroll(long window,double horizontal,double vertical,CallbackInfo ci){
        if(com.ultimate_kevin.mirror_moon_engine.rpg.client.Jx3PartyUi.scroll(window,vertical))ci.cancel();
    }

    @Redirect(method = "onScroll", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/entity/player/Inventory;swapPaint(D)V"))
    private void zoomOrScroll(Inventory inventory, double amount) {
        if (com.ultimate_kevin.mirror_moon_engine.rpg.client.Jx3Tooltip.worldScroll(
                xpos*minecraft.getWindow().getGuiScaledWidth()/minecraft.getWindow().getScreenWidth(),
                ypos*minecraft.getWindow().getGuiScaledHeight()/minecraft.getWindow().getScreenHeight(),amount)) return;
        if(Mod.canInteract(minecraft)&&com.ultimate_kevin.mirror_moon_engine.rpg.client.RpgClient.ready
                &&com.ultimate_kevin.mirror_moon_engine.rpg.client.Jx3UiSkin.hudReady()
                &&com.ultimate_kevin.mirror_moon_engine.rpg.client.Jx3ChatPane.scroll(
                xpos*minecraft.getWindow().getGuiScaledWidth()/minecraft.getWindow().getScreenWidth(),
                ypos*minecraft.getWindow().getGuiScaledHeight()/minecraft.getWindow().getScreenHeight(),amount))return;
        if (Mod.canInteract(minecraft) && Config.GSON.instance().scrollWheelZoom
                && !minecraft.options.keyShift.isDown()) {
            Mod.zoom = Mth.clamp(Mod.zoom - (float) amount * 0.2F, 0.5F, 5.0F);
        } else if (!com.ultimate_kevin.mirror_moon_engine.rpg.client.RpgClient.originalBackpackActive()) {
            inventory.swapPaint(amount);
        }
    }

    @Redirect(method = "onPress", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/KeyMapping;set(Lcom/mojang/blaze3d/platform/InputConstants$Key;Z)V"))
    private void routeMouseButtonState(InputConstants.Key key, boolean pressed) {
        if (isGestureButton(key) && Mod.isCameraActive(minecraft)) {
            // Reserve physical left/right only in the world. Menus already handled this event.
            for (KeyMapping binding : minecraft.options.keyMappings) {
                if (binding.matchesMouse(key.getValue())) {
                    binding.setDown(false);
                }
            }
            if (Mod.canInteract(minecraft)) {
                WorldMouseInput.button(minecraft, key.getValue(), pressed);
            } else {
                WorldMouseInput.reset();
            }
            return;
        }
        if (!isCameraButton(key)) {
            KeyMapping.set(key, pressed);
            return;
        }

        // This runs after vanilla's focus, cursor locking, and GUI dispatch.
        boolean controllingCamera = Mod.canInteract(minecraft);
        ClientInit.moveCameraBinding.setDown(controllingCamera && pressed);
        if (controllingCamera) {
            // A release must also clear any gameplay binding held before the mode changed.
            for (KeyMapping binding : minecraft.options.keyMappings) {
                if (binding != ClientInit.moveCameraBinding && binding.matchesMouse(key.getValue())) {
                    binding.setDown(false);
                }
            }
            return;
        }
        // Forge dispatches to every matching binding, preserving vanilla pick-block.
        KeyMapping.set(key, pressed);
    }

    @Redirect(method = "onPress", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/KeyMapping;click(Lcom/mojang/blaze3d/platform/InputConstants$Key;)V"))
    private void routeMouseButtonPress(InputConstants.Key key) {
        if (isGestureButton(key) && Mod.isCameraActive(minecraft)) {
            return;
        }
        if (!isCameraButton(key)) {
            KeyMapping.click(key);
            return;
        }
        if (Mod.canInteract(minecraft)) {
            return;
        }
        KeyMapping.click(key);
    }

    @Redirect(method = "onPress", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/gui/components/spectator/SpectatorGui;onMouseMiddleClick()V"))
    private void reserveSpectatorCameraButton(SpectatorGui hud) {
        if (!Mod.canInteract(minecraft) || ClientInit.moveCameraBinding == null
                || !ClientInit.moveCameraBinding.matchesMouse(GLFW.GLFW_MOUSE_BUTTON_MIDDLE)) {
            hud.onMouseMiddleClick();
        }
    }

    @Unique
    private static boolean isGestureButton(InputConstants.Key key) {
        return key.getType() == InputConstants.Type.MOUSE
                && (key.getValue() == GLFW.GLFW_MOUSE_BUTTON_LEFT || key.getValue() == GLFW.GLFW_MOUSE_BUTTON_RIGHT);
    }

    @Unique
    private static boolean isCameraButton(InputConstants.Key key) {
        return key.getType() == InputConstants.Type.MOUSE && ClientInit.moveCameraBinding != null
                && ClientInit.moveCameraBinding.matchesMouse(key.getValue());
    }

}
