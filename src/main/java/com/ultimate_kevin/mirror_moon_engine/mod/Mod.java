package com.ultimate_kevin.mirror_moon_engine.mod;

import com.mojang.blaze3d.platform.InputConstants;
import com.ultimate_kevin.mirror_moon_engine.ClientInit;
import com.ultimate_kevin.mirror_moon_engine.client.PrimaryActionState;
import com.ultimate_kevin.mirror_moon_engine.client.WorldMouseInput;
import com.ultimate_kevin.mirror_moon_engine.config.Config;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import org.lwjgl.glfw.GLFW;

/** Client camera state. Never executes attacks or sends interaction packets. */
public final class Mod {
    public static float yaw;
    public static float pitch = 45.0F;
    public static float zoom = 3.0F;
    public static boolean enabled;
    public static CameraType lastPerspective = CameraType.FIRST_PERSON;

    /** Visible cursor target; MinecraftClient.crosshairTarget is reach/occlusion checked. */
    public static HitResult crosshairTarget;
    public static HitResult groundTarget;
    /** UI selection may pass through scenery; this is never an unchecked action target. */
    public static EntityHitResult hoveredTarget;
    public static Entity lockOnTarget;
    public static final PrimaryActionState<Entity> primaryAction = new PrimaryActionState<>();

    private Mod() {}

    public static boolean isCameraActive(Minecraft client) {
        return enabled && client.player != null && client.player.isAlive()
                && client.level != null && client.getCameraEntity() == client.player
                && !client.player.isSleeping() && !client.player.isFallFlying();
    }

    public static boolean canInteract(Minecraft client) {
        return isCameraActive(client) && client.screen == null && client.getOverlay() == null && client.isWindowActive()
                && client.mouseHandler.isMouseGrabbed() && !client.isPaused();
    }

    public static boolean isCameraControlHeld() {
        return WorldMouseInput.isDragging() || isMiddleCameraHeld()
                || com.ultimate_kevin.mirror_moon_engine.rpg.client.Jx3ScreenCamera.dragging();
    }

    public static boolean isMiddleCameraHeld() {
        return ClientInit.moveCameraBinding != null && ClientInit.moveCameraBinding.isDown();
    }

    public static void onControlModeChanged(Minecraft client) {
        WorldMouseInput.reset();
        primaryAction.end();
        crosshairTarget = null;
        hoveredTarget = null;
        client.hitResult = null;
        client.crosshairPickEntity = null;
        ClientInit.moveCameraBinding.setDown(false);
        ClientInit.primaryActionBinding.setDown(false);
        ClientInit.useActionBinding.setDown(false);
        while (ClientInit.primaryActionBinding.consumeClick()) { }
        while (ClientInit.useActionBinding.consumeClick()) { }
        if (client.gameMode != null) {
            client.gameMode.stopDestroyBlock();
        }
        if (client.player != null) {
            client.player.displayClientMessage(Component.translatable("mirror_moon_engine.mode.changed",
                    Component.translatable(Config.GSON.instance().controls().translationKey())), true);
        }
    }

    public static void setEnabled(Minecraft client, boolean value) {
        if (enabled == value || (value && (client.player == null || client.level == null))) {
            return;
        }
        if (value) {
            lastPerspective = client.options.getCameraType();
            yaw = client.player.getYRot();
            pitch = 45.0F;
            enabled = true;
            client.options.setCameraType(CameraType.THIRD_PERSON_BACK);
        } else {
            enabled = false;
            client.options.setCameraType(lastPerspective);
        }
        WorldMouseInput.reset();
        if (ClientInit.moveCameraBinding != null) {
            ClientInit.moveCameraBinding.setDown(false);
        }
        if (ClientInit.lockOn != null) {
            while (ClientInit.lockOn.consumeClick()) { }
            while (ClientInit.cancelLock.consumeClick()) { }
        }
        crosshairTarget = null;
        hoveredTarget = null;
        lockOnTarget = null;
        primaryAction.end();
        if (ClientInit.primaryActionBinding != null) {
            ClientInit.primaryActionBinding.setDown(false);
            while (ClientInit.primaryActionBinding.consumeClick()) { }
        }
        if (ClientInit.useActionBinding != null) {
            ClientInit.useActionBinding.setDown(false);
            while (ClientInit.useActionBinding.consumeClick()) { }
        }
        client.hitResult = null;
        client.crosshairPickEntity = null;
        if (client.gameMode != null) {
            client.gameMode.stopDestroyBlock();
        }
        // Do not carry held world actions across a camera transition.
        client.options.keyAttack.setDown(false);
        client.options.keyUse.setDown(false);
        client.options.keyPickItem.setDown(false);
        while (client.options.keyAttack.consumeClick()) { }
        while (client.options.keyUse.consumeClick()) { }
        while (client.options.keyPickItem.consumeClick()) { }
        if (client.screen == null && client.isWindowActive()) {
            client.mouseHandler.grabMouse();
            InputConstants.grabOrReleaseMouse(client.getWindow().getWindow(),
                    isCameraActive(client) ? GLFW.GLFW_CURSOR_NORMAL : GLFW.GLFW_CURSOR_DISABLED,
                    client.getWindow().getScreenWidth() / 2.0, client.getWindow().getScreenHeight() / 2.0);
        }
    }

    public static void reset(Minecraft client) {
        setEnabled(client, false);
        crosshairTarget = null;
        hoveredTarget = null;
        lockOnTarget = null;
        primaryAction.end();
        WorldMouseInput.reset();
    }
}
