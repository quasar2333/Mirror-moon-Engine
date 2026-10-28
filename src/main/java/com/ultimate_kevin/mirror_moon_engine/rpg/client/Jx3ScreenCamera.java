package com.ultimate_kevin.mirror_moon_engine.rpg.client;

import com.mojang.blaze3d.platform.InputConstants;
import com.ultimate_kevin.mirror_moon_engine.ClientInit;
import com.ultimate_kevin.mirror_moon_engine.MirrorMoonEngine;
import com.ultimate_kevin.mirror_moon_engine.config.Config;
import com.ultimate_kevin.mirror_moon_engine.mod.Mod;
import com.ultimate_kevin.mirror_moon_engine.rpg.model.Jx3CameraDrag;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.util.Mth;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ScreenEvent;
import net.minecraftforge.eventbus.api.Event;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import org.lwjgl.glfw.GLFW;

/** Camera-only gestures behind windows; GUI actions and world interaction stay separate. */
@net.minecraftforge.fml.common.Mod.EventBusSubscriber(modid=MirrorMoonEngine.MOD_ID,value=Dist.CLIENT)
public final class Jx3ScreenCamera {
    private static final Jx3CameraDrag DRAG = new Jx3CameraDrag();
    private static Screen owner;
    private static boolean captured;
    private static double restoreX, restoreY;
    private Jx3ScreenCamera() {}

    private static boolean allowed(Screen screen) {
        var mc = Minecraft.getInstance();
        return screen != null && screen == mc.screen && Jx3ScreenMovement.allows(mc)
                && Mod.isCameraActive(mc) && mc.isWindowActive() && !mc.isPaused();
    }
    @SubscribeEvent public static void pressed(ScreenEvent.MouseButtonPressed.Post event) {
        if (!allowed(event.getScreen())) return;
        int button = event.getButton();
        if (button != 0 && button != 1 && (ClientInit.moveCameraBinding == null
                || !ClientInit.moveCameraBinding.matchesMouse(button))) return;
        boolean background = !event.wasHandled();
        if (event.getScreen() instanceof Jx3ScaledContainerScreen<?> container)
            background = container.cameraBackground(event.getMouseX(), event.getMouseY(), button);
        if(event.getScreen() instanceof Jx3DesktopScreen<?> desktop)background=desktop.cameraBackground(event.getMouseX(),event.getMouseY(),button,background);
        if (!background) return;
        var mc = Minecraft.getInstance();
        if (DRAG.press(button, mc.mouseHandler.xpos(), mc.mouseHandler.ypos(), Util.getMillis())) {
            owner = event.getScreen();
            restoreX = mc.mouseHandler.xpos(); restoreY = mc.mouseHandler.ypos();
            event.setResult(Event.Result.ALLOW);
        }
    }
    @SubscribeEvent public static void released(ScreenEvent.MouseButtonReleased.Pre event) {
        if (owner == event.getScreen() && DRAG.button() == event.getButton()) {
            cancel(); event.setCanceled(true);
        }
    }
    @SubscribeEvent public static void guiDrag(ScreenEvent.MouseDragged.Pre event) {
        if (owner == event.getScreen() && DRAG.button() == event.getMouseButton()) event.setCanceled(true);
    }
    /** True consumes motion once the camera has captured the cursor, without moving GUI widgets. */
    public static boolean move(long window, double x, double y) {
        var mc = Minecraft.getInstance();
        if (window != mc.getWindow().getWindow()) return false;
        checkContext();
        if (owner == null) return false;
        var delta = DRAG.move(x, y, Util.getMillis());
        if (!DRAG.dragging()) return false;
        double sensitivity = mc.options.sensitivity().get() * .6 + .2;
        double multiplier = sensitivity * sensitivity * sensitivity * 8 * .15;
        Mod.yaw = Mth.wrapDegrees(Mod.yaw + (float) (delta.x() * multiplier));
        Mod.pitch = Mth.clamp(Mod.pitch + (float) (delta.y() * multiplier * (mc.options.invertYMouse().get() ? -1 : 1)), 10, 85);
        if (!captured) {
            captured = true;
            DRAG.rebase(restoreX, restoreY);
            InputConstants.grabOrReleaseMouse(window, GLFW.GLFW_CURSOR_DISABLED, restoreX, restoreY);
        }
        return true;
    }
    public static boolean dragging() { return DRAG.dragging(); }
    public static boolean steering() { return DRAG.dragging() && Config.GSON.instance().controls().steersWithCamera(DRAG.button() == 1); }
    public static void checkContext() { if (owner != null && !allowed(owner)) cancel(); }
    public static void cancel() {
        boolean restore = captured;
        owner = null; captured = false; DRAG.reset();
        if (restore) {
            var mc = Minecraft.getInstance();
            InputConstants.grabOrReleaseMouse(mc.getWindow().getWindow(), GLFW.GLFW_CURSOR_NORMAL,
                    Mth.clamp(restoreX, 0, mc.getWindow().getScreenWidth() - 1),
                    Mth.clamp(restoreY, 0, mc.getWindow().getScreenHeight() - 1));
        }
    }
}
