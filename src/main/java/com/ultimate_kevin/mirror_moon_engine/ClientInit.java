package com.ultimate_kevin.mirror_moon_engine;


import com.ultimate_kevin.mirror_moon_engine.config.Config;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayNetworkHandler;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import org.jetbrains.annotations.Nullable;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.function.Consumer;

@Environment(EnvType.CLIENT)
public class ClientInit implements ClientModInitializer {
    public static ClientInit instance;
    public static KeyBinding toggleBinding;
    public static KeyBinding isoBinding;
    public static KeyBinding lockOn;
    public static KeyBinding cancelLock;
    public static KeyBinding clickToMove;

    public static KeyBinding moveCameraBinding;
    public static KeyBinding zoomInBinding;
    public static KeyBinding zoomOutBinding;
    public static KeyBinding cycleTargetBinding;
    public static KeyBinding rotateCounterClockwise;
    public static KeyBinding rotateClockwase;
    public static KeyBinding interact;
    public static KeyBinding verticalBinding;
    public static KeyBinding autoLock;


    public static boolean isConnectedToServer() {
        ClientPlayNetworkHandler clientPlayNetworkHandler = MinecraftClient.getInstance().getNetworkHandler();
        return clientPlayNetworkHandler != null && clientPlayNetworkHandler.getConnection().isOpen();
    }



    @Override
    public void onInitializeClient() {
        instance = this;
        Config.GSON.load();

        KeyBindingHelper.registerKeyBinding(toggleBinding = new KeyBinding(
                "mirror_moon_engine.binds.toggle",
                InputUtil.Type.KEYSYM,
                GLFW.GLFW_KEY_F4,
                "mirror_moon_engine.binds.category"
        ));
        KeyBindingHelper.registerKeyBinding(isoBinding = new KeyBinding(
                "mirror_moon_engine.binds.iso",
                InputUtil.Type.KEYSYM,
                GLFW.GLFW_KEY_HOME,
                "mirror_moon_engine.binds.category"
        ));
        // 鼠标中键 - 拖动视角
        KeyBindingHelper.registerKeyBinding(moveCameraBinding = new KeyBinding(
                "mirror_moon_engine.binds.moveCamera",
                InputUtil.Type.MOUSE,
                GLFW.GLFW_MOUSE_BUTTON_MIDDLE,
                "mirror_moon_engine.binds.category"
        ));

        // V键 - 锁定目标
        KeyBindingHelper.registerKeyBinding(lockOn = new KeyBinding(
                "mirror_moon_engine.binds.lockOn",
                InputUtil.Type.KEYSYM,
                GLFW.GLFW_KEY_V,
                "mirror_moon_engine.binds.category"
        ));

        // Z键 - 取消锁定
        KeyBindingHelper.registerKeyBinding(cancelLock = new KeyBinding(
                "mirror_moon_engine.binds.cancelLock",
                InputUtil.Type.KEYSYM,
                GLFW.GLFW_KEY_Z,
                "mirror_moon_engine.binds.category"
        ));

        KeyBindingHelper.registerKeyBinding(clickToMove = new KeyBinding(
                "mirror_moon_engine.binds.clickToMove",
                InputUtil.Type.MOUSE,
                InputUtil.UNKNOWN_KEY.getCode(),
                "mirror_moon_engine.binds.category"
        ));
        // 放大视角
        KeyBindingHelper.registerKeyBinding(zoomInBinding = new KeyBinding(
                "mirror_moon_engine.binds.zoomIn",
                InputUtil.Type.KEYSYM,
                GLFW.GLFW_KEY_PAGE_UP,
                "mirror_moon_engine.binds.category"
        ));
        // 缩小视角
        KeyBindingHelper.registerKeyBinding(zoomOutBinding = new KeyBinding(
                "mirror_moon_engine.binds.zoomOut",
                InputUtil.Type.KEYSYM,
                GLFW.GLFW_KEY_PAGE_DOWN,
                "mirror_moon_engine.binds.category"
        ));
        KeyBindingHelper.registerKeyBinding(verticalBinding = new KeyBinding(
                "mirror_moon_engine.binds.verticalBinding",
                InputUtil.Type.KEYSYM,
                GLFW.GLFW_KEY_RIGHT_ALT,
                "mirror_moon_engine.binds.category"
        ));
        KeyBindingHelper.registerKeyBinding(rotateClockwase = new KeyBinding(
                "mirror_moon_engine.binds.rotateClockwise",
                InputUtil.Type.KEYSYM,
                GLFW.GLFW_KEY_RIGHT,
                "mirror_moon_engine.binds.category"
        ));
        KeyBindingHelper.registerKeyBinding(interact = new KeyBinding(
                "mirror_moon_engine.binds.interact",
                InputUtil.Type.KEYSYM,
                GLFW.GLFW_KEY_G,
                "mirror_moon_engine.binds.category"
        ));
        KeyBindingHelper.registerKeyBinding(rotateCounterClockwise = new KeyBinding(
                "mirror_moon_engine.binds.rotateCounterClockwise",
                InputUtil.Type.KEYSYM,
                GLFW.GLFW_KEY_LEFT,
                "mirror_moon_engine.binds.category"
        ));

        KeyBindingHelper.registerKeyBinding(autoLock = new KeyBinding(
                "mirror_moon_engine.binds.autoLock",
                InputUtil.Type.MOUSE,
                GLFW.GLFW_MOUSE_BUTTON_1,
                "mirror_moon_engine.binds.category"
        ));


        // Client side stuff



       /* WorldRenderEvents.BLOCK_OUTLINE.register(((worldRenderContext, blockOutlineContext) -> {
            if(Mod.enabled && Mod.crosshairTarget  instanceof BlockHitResult && blockOutlineContext.blockPos().equals(((BlockHitResult) Mod.crosshairTarget).getBlockPos())){
                drawCuboidShapeOutline(worldRenderContext.matrixStack(),worldRenderContext.consumers().getBuffer(RenderLayer.getSolid()), VoxelShapes.cuboid(new Box(blockOutlineContext.blockPos()).expand(0.7)), (double)blockOutlineContext.blockPos().getX() - worldRenderContext.camera().getPos().getX(), (double)blockOutlineContext.blockPos().getY() - worldRenderContext.camera().getPos().getY(), (double)blockOutlineContext.blockPos().getZ() - worldRenderContext.camera().getPos().getZ(), 0.0F, 0.0F, 0.0F, 0.4F);
            }
            return true;
        }));*/
    }

}