package com.ultimate_kevin.mirror_moon_engine;


import com.ultimate_kevin.mirror_moon_engine.config.Config;
import com.ultimate_kevin.mirror_moon_engine.skill.client.ClientSkillData;
import com.ultimate_kevin.mirror_moon_engine.skill.client.SkillButtonBridge;
import com.ultimate_kevin.mirror_moon_engine.skill.network.s2c.SkillStateSyncS2CPacket;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayNetworkHandler;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import org.lwjgl.glfw.GLFW;

@Environment(EnvType.CLIENT)
public class ClientInit implements ClientModInitializer {
    public static ClientInit instance;
    public static KeyBinding toggleBinding;      // F4 - 切换俯视角模式
    public static KeyBinding moveCameraBinding;  // 鼠标中键 - 拖动视角
    public static KeyBinding lockOn;             // V - 锁定目标
    public static KeyBinding cancelLock;         // Z - 取消锁定
    public static KeyBinding editModeBinding;    // F6 - 切换按钮编辑模式
    public static KeyBinding addButtonBinding;   // B - 添加新按钮 (编辑模式下)


    public static boolean isConnectedToServer() {
        ClientPlayNetworkHandler clientPlayNetworkHandler = MinecraftClient.getInstance().getNetworkHandler();
        return clientPlayNetworkHandler != null && clientPlayNetworkHandler.getConnection().isOpen();
    }



    @Override
    public void onInitializeClient() {
        instance = this;
        Config.GSON.load();
        SkillStateSyncS2CPacket.registerClientReceiver();

        // F4 - 切换俯视角模式
        KeyBindingHelper.registerKeyBinding(toggleBinding = new KeyBinding(
                "mirror_moon_engine.binds.toggle",
                InputUtil.Type.KEYSYM,
                GLFW.GLFW_KEY_F4,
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

        // F6键 - 切换按钮编辑模式
        KeyBindingHelper.registerKeyBinding(editModeBinding = new KeyBinding(
                "mirror_moon_engine.binds.editMode",
                InputUtil.Type.KEYSYM,
                GLFW.GLFW_KEY_F6,
                "mirror_moon_engine.binds.category"
        ));

        // B键 - 添加新按钮 (编辑模式下)
        KeyBindingHelper.registerKeyBinding(addButtonBinding = new KeyBinding(
                "mirror_moon_engine.binds.addButton",
                InputUtil.Type.KEYSYM,
                GLFW.GLFW_KEY_B,
                "mirror_moon_engine.binds.category"
        ));

        // Load custom button config
        com.ultimate_kevin.mirror_moon_engine.button.CustomButtonConfig.load();

        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> {
            ClientSkillData.getInstance().clear();
            SkillButtonBridge.reset();
        });
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            ClientSkillData.getInstance().tick();
            SkillButtonBridge.syncAll();
        });



       /* WorldRenderEvents.BLOCK_OUTLINE.register(((worldRenderContext, blockOutlineContext) -> {
            if(Mod.enabled && Mod.crosshairTarget  instanceof BlockHitResult && blockOutlineContext.blockPos().equals(((BlockHitResult) Mod.crosshairTarget).getBlockPos())){
                drawCuboidShapeOutline(worldRenderContext.matrixStack(),worldRenderContext.consumers().getBuffer(RenderLayer.getSolid()), VoxelShapes.cuboid(new Box(blockOutlineContext.blockPos()).expand(0.7)), (double)blockOutlineContext.blockPos().getX() - worldRenderContext.camera().getPos().getX(), (double)blockOutlineContext.blockPos().getY() - worldRenderContext.camera().getPos().getY(), (double)blockOutlineContext.blockPos().getZ() - worldRenderContext.camera().getPos().getZ(), 0.0F, 0.0F, 0.0F, 0.4F);
            }
            return true;
        }));*/
    }

}
