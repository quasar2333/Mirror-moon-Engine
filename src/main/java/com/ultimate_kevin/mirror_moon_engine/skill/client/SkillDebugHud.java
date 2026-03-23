package com.ultimate_kevin.mirror_moon_engine.skill.client;

import com.ultimate_kevin.mirror_moon_engine.button.CustomButton;
import com.ultimate_kevin.mirror_moon_engine.button.CustomButtonManager;
import com.ultimate_kevin.mirror_moon_engine.skill.model.SkillTemplate;
import com.ultimate_kevin.mirror_moon_engine.skill.runtime.SkillTemplateRegistry;
import com.ultimate_kevin.mirror_moon_engine.skill.targeting.TargetingContext;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;

import java.util.concurrent.CopyOnWriteArrayList;

/**
 * 调试 HUD — 鼠标悬停技能按钮时显示调试信息卡片
 * 非 hover 状态仅显示简要状态和施法日志
 */
@Environment(EnvType.CLIENT)
public final class SkillDebugHud {

    private static final CopyOnWriteArrayList<TimedMessage> messages = new CopyOnWriteArrayList<>();
    private static final int MAX_MESSAGES = 8;

    // 当前 hover 的技能 ID（供 SkillDebugRenderer 读取）
    private static volatile String hoveredSkillId = "";

    private SkillDebugHud() {}

    public static void addMessage(String text, int color) {
        if (messages.size() >= MAX_MESSAGES) messages.remove(0);
        messages.add(new TimedMessage(text, color, System.currentTimeMillis()));
    }

    /** 获取当前 hover 的技能 ID（供 3D 渲染器使用） */
    public static String getHoveredSkillId() {
        return hoveredSkillId;
    }

    /** HudRenderCallback */
    public static void render(DrawContext context, float tickDelta) {
        if (!SkillDebugRenderer.isEnabled()) {
            hoveredSkillId = "";
            return;
        }
        MinecraftClient client = MinecraftClient.getInstance();
        if (client.player == null) return;
        TextRenderer font = client.textRenderer;

        // 检测 hover 的技能按钮
        CustomButton hovered = CustomButtonManager.getHoveredButton();
        if (hovered != null && hovered.isSkillButton()) {
            hoveredSkillId = hovered.skillId;
            renderSkillTooltip(context, font, hovered);
        } else {
            hoveredSkillId = "";
        }

        // 右上角简要信息
        renderBriefStatus(context, font, client);

        // 施法日志
        renderCastLog(context, font, client);
    }

    /** 鼠标 hover 技能按钮时的调试信息卡片 */
    private static void renderSkillTooltip(DrawContext context, TextRenderer font, CustomButton button) {
        SkillTemplate template = SkillTemplateRegistry.get(button.skillId);
        if (template == null) return;

        ClientSkillData data = ClientSkillData.getInstance();
        int tooltipX = button.x;
        int tooltipY = button.y - 10; // 在按钮上方

        String[] lines = {
                "§e" + template.name() + "§r §7(" + template.id() + ")",
                "§7施法: " + template.castMode().name()
                        + "  目标: " + template.targetMode().name(),
                "§b射程: " + String.format("%.1f", template.range())
                        + "  CD: " + template.cooldownTicks() + "t"
                        + "  蓝耗: " + template.manaCost(),
                "§7GCD策略: " + template.gcdPolicy().name(),
                template.isCastBar()
                        ? "§d读条: " + template.castTimeTicks() + "t (" + (template.castTimeTicks() / 20.0f) + "s)"
                        : template.isChannel()
                        ? "§d通道: " + template.channelDurationTicks() + "t, 间隔" + template.channelTickInterval() + "t"
                        : "§d瞬发",
                "§7效果数: " + template.effects().size()
                        + "  条件数: " + template.conditions().size(),
                data.isOnCooldown(button.skillId)
                        ? "§cCD剩余: " + data.getSkillCdRemaining(button.skillId) + "t"
                        : "§aCD就绪",
                data.isSkillUnlocked(button.skillId) ? "§a已解锁" : "§c未解锁"
        };

        // 计算卡片宽度
        int maxWidth = 0;
        for (String line : lines) {
            maxWidth = Math.max(maxWidth, font.getWidth(line));
        }
        int cardW = maxWidth + 10;
        int cardH = lines.length * 10 + 6;

        // 向上偏移
        tooltipY -= cardH;
        if (tooltipY < 2) tooltipY = button.y + button.size + 4;

        // 半透明背景
        context.fill(tooltipX - 2, tooltipY - 2, tooltipX + cardW + 2, tooltipY + cardH + 2, 0xCC000000);
        // 边框
        context.fill(tooltipX - 2, tooltipY - 2, tooltipX + cardW + 2, tooltipY - 1, 0xFF555555);
        context.fill(tooltipX - 2, tooltipY + cardH + 1, tooltipX + cardW + 2, tooltipY + cardH + 2, 0xFF555555);

        int y = tooltipY + 2;
        for (String line : lines) {
            context.drawText(font, line, tooltipX + 3, y, 0xFFFFFFFF, true);
            y += 10;
        }
    }

    /** 右上角简要状态 */
    private static void renderBriefStatus(DrawContext ctx, TextRenderer font, MinecraftClient client) {
        int screenW = client.getWindow().getScaledWidth();
        int y = 4;

        drawRight(ctx, font, screenW, y, "§e[技能调试 F7]§r", 0xFFFFFF00);
        y += 12;

        ClientSkillData data = ClientSkillData.getInstance();
        if (data.hasCharacter()) {
            drawRight(ctx, font, screenW, y,
                    String.format("蓝: %.0f/%.0f  GCD: %s",
                            data.getCurrentMana(), data.getMaxMana(),
                            data.isGcdReady() ? "§a✓§r" : "§c" + data.getGcdRemainingTicks() + "t§r"),
                    0xFFAAAAAA);
            y += 10;
        }

        // 目标
        var targeting = TargetingContext.getInstance();
        int lockId = targeting.getHardLockEntityId();
        if (lockId >= 0 && client.world != null) {
            Entity e = client.world.getEntityById(lockId);
            if (e instanceof LivingEntity living) {
                drawRight(ctx, font, screenW, y,
                        String.format("§c⊕§r %s  %.1fm  %.0f/%.0fHP",
                                living.getName().getString(),
                                client.player.distanceTo(living),
                                living.getHealth(), living.getMaxHealth()),
                        0xFFFF8888);
                y += 10;
            }
        }
    }

    /** 施法结果日志 */
    private static void renderCastLog(DrawContext ctx, TextRenderer font, MinecraftClient client) {
        int screenW = client.getWindow().getScaledWidth();
        int y = client.getWindow().getScaledHeight() - 80;
        long now = System.currentTimeMillis();
        messages.removeIf(msg -> now - msg.timestamp > 5000);

        for (int i = messages.size() - 1; i >= 0; i--) {
            TimedMessage msg = messages.get(i);
            float age = (now - msg.timestamp) / 5000f;
            int alpha = (int) ((1f - age) * 255);
            alpha = Math.max(40, Math.min(255, alpha));
            int fadedColor = (alpha << 24) | (msg.color & 0x00FFFFFF);
            drawRight(ctx, font, screenW, y, msg.text, fadedColor);
            y -= 10;
        }
    }

    private static void drawRight(DrawContext ctx, TextRenderer font, int screenW, int y, String text, int color) {
        ctx.drawText(font, text, screenW - font.getWidth(text) - 4, y, color, true);
    }

    private record TimedMessage(String text, int color, long timestamp) {}
}
