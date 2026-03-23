package com.ultimate_kevin.mirror_moon_engine.skill.client;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;

import java.util.concurrent.CopyOnWriteArrayList;

/**
 * 调试 HUD 层 — 在屏幕右上角显示技能、目标状态信息
 */
@Environment(EnvType.CLIENT)
public final class SkillDebugHud {

    private static final CopyOnWriteArrayList<TimedMessage> messages = new CopyOnWriteArrayList<>();
    private static final int MAX_MESSAGES = 8;

    private SkillDebugHud() {}

    /** 添加施法结果消息 */
    public static void addMessage(String text, int color) {
        if (messages.size() >= MAX_MESSAGES) {
            messages.remove(0);
        }
        messages.add(new TimedMessage(text, color, System.currentTimeMillis()));
    }

    /** HudRenderCallback */
    public static void render(DrawContext context, float tickDelta) {
        if (!SkillDebugRenderer.isEnabled()) return;
        MinecraftClient client = MinecraftClient.getInstance();
        if (client.player == null) return;

        int screenW = client.getWindow().getScaledWidth();
        int y = 4;
        int padding = 4;

        // 标题
        String title = "§e[技能调试]§r";
        context.drawText(client.textRenderer, title,
                screenW - client.textRenderer.getWidth("§e[技能调试]§r") - padding, y, 0xFFFFFF00, true);
        y += 12;

        // 角色信息
        ClientSkillData data = ClientSkillData.getInstance();
        if (data.hasCharacter()) {
            drawLine(context, client, screenW, y, "角色: " + data.getCharacterId(), 0xFFAAAAAA);
            y += 10;
            drawLine(context, client, screenW, y,
                    String.format("蓝量: %.0f/%.0f", data.getCurrentMana(), data.getMaxMana()), 0xFF55AAFF);
            y += 10;
            drawLine(context, client, screenW, y,
                    "GCD: " + (data.isGcdReady() ? "§a就绪§r" : "§c" + data.getGcdRemainingTicks() + "t§r"), 0xFFFFFFFF);
            y += 10;
        }

        // 目标信息
        var targeting = com.ultimate_kevin.mirror_moon_engine.skill.targeting.TargetingContext.getInstance();
        y += 4;
        int hardLockId = targeting.getHardLockEntityId();
        if (hardLockId >= 0 && client.world != null) {
            Entity lockEntity = client.world.getEntityById(hardLockId);
            if (lockEntity instanceof LivingEntity living) {
                drawLine(context, client, screenW, y,
                        "锁定: " + living.getName().getString(), 0xFFFF4444);
                y += 10;
                drawLine(context, client, screenW, y,
                        String.format("距离: %.1f 血量: %.0f/%.0f",
                                client.player.distanceTo(living),
                                living.getHealth(), living.getMaxHealth()), 0xFFFF8888);
                y += 10;
            }
        } else {
            drawLine(context, client, screenW, y, "锁定: §7无§r", 0xFF888888);
            y += 10;
        }

        int softId = targeting.getSoftCandidateEntityId();
        if (softId >= 0 && softId != hardLockId && client.world != null) {
            Entity soft = client.world.getEntityById(softId);
            if (soft instanceof LivingEntity living) {
                drawLine(context, client, screenW, y,
                        "索敌: " + living.getName().getString(), 0xFFAAAAFF);
                y += 10;
            }
        }

        // 施法日志
        y += 8;
        long now = System.currentTimeMillis();
        messages.removeIf(msg -> now - msg.timestamp > 5000); // 5秒后消失
        for (TimedMessage msg : messages) {
            float age = (now - msg.timestamp) / 5000f;
            int alpha = (int) ((1f - age) * 255);
            alpha = Math.max(40, Math.min(255, alpha));
            int fadedColor = (alpha << 24) | (msg.color & 0x00FFFFFF);
            drawLine(context, client, screenW, y, msg.text, fadedColor);
            y += 10;
        }
    }

    private static void drawLine(DrawContext context, MinecraftClient client,
                                 int screenW, int y, String text, int color) {
        int textW = client.textRenderer.getWidth(text);
        context.drawText(client.textRenderer, text, screenW - textW - 4, y, color, true);
    }

    private record TimedMessage(String text, int color, long timestamp) {}
}
