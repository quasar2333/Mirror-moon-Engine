package com.ultimate_kevin.mirror_moon_engine;

import com.ultimate_kevin.mirror_moon_engine.config.Config;
import com.ultimate_kevin.mirror_moon_engine.skill.client.CastTurnAnimator;
import com.ultimate_kevin.mirror_moon_engine.skill.client.BuffBarRenderer;
import com.ultimate_kevin.mirror_moon_engine.skill.client.ClientSkillData;
import com.ultimate_kevin.mirror_moon_engine.skill.client.ManaBarRenderer;
import com.ultimate_kevin.mirror_moon_engine.skill.client.SkillButtonBridge;
import com.ultimate_kevin.mirror_moon_engine.skill.client.SkillDebugHud;
import com.ultimate_kevin.mirror_moon_engine.skill.client.SkillDebugRenderer;
import com.ultimate_kevin.mirror_moon_engine.skill.network.s2c.CastResultS2CPacket;
import com.ultimate_kevin.mirror_moon_engine.skill.network.s2c.SkillStateSyncS2CPacket;
import com.ultimate_kevin.mirror_moon_engine.skill.targeting.TargetingContext;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderEvents;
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
    public static KeyBinding debugModeBinding;   // F7 - 切换技能调试可视化


    public static boolean isConnectedToServer() {
        ClientPlayNetworkHandler clientPlayNetworkHandler = MinecraftClient.getInstance().getNetworkHandler();
        return clientPlayNetworkHandler != null && clientPlayNetworkHandler.getConnection().isOpen();
    }



    @Override
    public void onInitializeClient() {
        instance = this;
        Config.GSON.load();

        // 注册投射物实体渲染器
        net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry.register(
                com.ultimate_kevin.mirror_moon_engine.skill.projectile.SkillProjectileEntityTypes.SKILL_PROJECTILE,
                com.ultimate_kevin.mirror_moon_engine.skill.projectile.SkillProjectileRenderer::new
        );

        // 注册网络包接收器
        SkillStateSyncS2CPacket.registerClientReceiver();
        CastResultS2CPacket.registerClientReceiver();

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

        // F7键 - 切换技能调试可视化
        KeyBindingHelper.registerKeyBinding(debugModeBinding = new KeyBinding(
                "mirror_moon_engine.binds.debugMode",
                InputUtil.Type.KEYSYM,
                GLFW.GLFW_KEY_F7,
                "mirror_moon_engine.binds.category"
        ));

        // Load custom button config
        com.ultimate_kevin.mirror_moon_engine.button.CustomButtonConfig.load();

        // Buff 图标条 HUD 渲染
        HudRenderCallback.EVENT.register(BuffBarRenderer::render);

        // 调试 HUD
        HudRenderCallback.EVENT.register(SkillDebugHud::render);

        // 3D 调试线条渲染
        WorldRenderEvents.LAST.register(SkillDebugRenderer::render);

        // 断开连接时清理
        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> {
            ClientSkillData.getInstance().clear();
            SkillButtonBridge.reset();
            TargetingContext.getInstance().reset();
            CastTurnAnimator.getInstance().reset();
            ManaBarRenderer.reset();
        });

        // 客户端 tick
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            ClientSkillData.getInstance().tick();
            TargetingContext.getInstance().update();
            ManaBarRenderer.tick();
            SkillButtonBridge.syncAll();

            // F7 切换调试模式
            if (debugModeBinding.wasPressed()) {
                SkillDebugRenderer.toggle();
                if (client.player != null) {
                    String msg = SkillDebugRenderer.isEnabled()
                            ? "§a[调试模式] 技能可视化 已开启§r"
                            : "§c[调试模式] 技能可视化 已关闭§r";
                    client.player.sendMessage(net.minecraft.text.Text.literal(msg), true);
                }
            }
        });
    }

}
