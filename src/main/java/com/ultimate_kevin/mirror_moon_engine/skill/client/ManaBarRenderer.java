package com.ultimate_kevin.mirror_moon_engine.skill.client;

import com.ultimate_kevin.mirror_moon_engine.mod.Mod;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.util.math.MathHelper;

/**
 * 蓝条 HUD 渲染器 — 带渐变、流光、呼吸光效、消耗闪烁等高级视觉效果
 */
@Environment(EnvType.CLIENT)
public final class ManaBarRenderer {

    // 蓝条尺寸
    private static final int BAR_WIDTH = 81;
    private static final int BAR_HEIGHT = 5;

    // 动画状态
    private static float lastManaPercent = 1.0f;
    private static float displayManaPercent = 1.0f; // 平滑显示值
    private static float trailingManaPercent = 1.0f; // 拖尾值（延迟消耗指示）
    private static int flashTicks = 0;
    private static long animTick = 0;

    private ManaBarRenderer() {
    }

    /** 每帧更新动画状态 */
    public static void tick() {
        animTick++;

        ClientSkillData data = ClientSkillData.getInstance();
        float maxMana = data.getMaxMana();
        float targetPercent = maxMana > 0 ? data.getCurrentMana() / maxMana : 0f;

        // 消耗检测 → 触发闪烁
        if (targetPercent < lastManaPercent - 0.01f) {
            flashTicks = 8;
        }
        lastManaPercent = targetPercent;
        if (flashTicks > 0) flashTicks--;

        // 当前值平滑跟随
        displayManaPercent = MathHelper.lerp(0.15f, displayManaPercent, targetPercent);
        // 拖尾值慢速跟随
        trailingManaPercent = MathHelper.lerp(0.05f, trailingManaPercent, targetPercent);
    }

    /** 渲染蓝条 */
    public static void render(DrawContext context, MinecraftClient client) {
        ClientSkillData data = ClientSkillData.getInstance();
        if (!data.hasCharacter() || client.player == null) return;
        if (data.getMaxMana() <= 0) return;

        int scaledWidth = client.getWindow().getScaledWidth();
        int scaledHeight = client.getWindow().getScaledHeight();

        int barX = scaledWidth / 2 - 91;
        int barY = scaledHeight - 39 - BAR_HEIGHT - 1;

        // 1. 绘制背景（深色渐变底）
        renderBackground(context, barX, barY);

        // 2. 绘制消耗拖尾（淡蓝色延迟条）
        renderTrailingBar(context, barX, barY);

        // 3. 绘制主蓝条（渐变色）
        renderMainBar(context, barX, barY);

        // 4. 绘制流光扫描线
        renderScanLine(context, barX, barY);

        // 5. 绘制呼吸光效（边缘辉光）
        renderGlow(context, barX, barY);

        // 6. 绘制消耗闪烁
        renderFlash(context, barX, barY);

        // 7. 绘制边框
        renderBorder(context, barX, barY);

        // 8. 绘制数值
        renderText(context, client, barX, barY, data);
    }

    /** 背景 — 深色底板 */
    private static void renderBackground(DrawContext context, int x, int y) {
        // 深蓝底 + 轻微像素网格感
        context.fill(x, y, x + BAR_WIDTH, y + BAR_HEIGHT, 0xCC0a0a2e);
        // 内部暗色条纹增加质感
        for (int i = 0; i < BAR_WIDTH; i += 3) {
            context.fill(x + i, y, x + i + 1, y + BAR_HEIGHT, 0x10FFFFFF);
        }
    }

    /** 消耗拖尾 — 蓝量消耗后的延迟消退条 */
    private static void renderTrailingBar(DrawContext context, int x, int y) {
        if (trailingManaPercent <= displayManaPercent + 0.01f) return;
        int trailWidth = (int) (BAR_WIDTH * trailingManaPercent);
        // 淡青色半透明
        context.fill(x, y, x + trailWidth, y + BAR_HEIGHT, 0x4466CCFF);
    }

    /** 主蓝条 — 渐变色填充 */
    private static void renderMainBar(DrawContext context, int x, int y) {
        int fillWidth = (int) (BAR_WIDTH * displayManaPercent);
        if (fillWidth <= 0) return;

        // 逐像素列渐变：从深蓝（左）→ 亮蓝（中）→ 青色（右）
        for (int i = 0; i < fillWidth; i++) {
            float t = (float) i / BAR_WIDTH;

            int r, g, b;
            if (displayManaPercent < 0.2f) {
                // 低蓝量：红色警告渐变
                r = lerp(255, 200, t);
                g = lerp(50, 30, t);
                b = lerp(50, 30, t);
            } else {
                // 正常：深蓝 → 亮蓝渐变
                r = lerp(30, 80, t);
                g = lerp(80, 180, t);
                b = lerp(200, 255, t);
            }

            int color = 0xFF000000 | (r << 16) | (g << 8) | b;
            context.fill(x + i, y, x + i + 1, y + BAR_HEIGHT, color);
        }

        // 顶部高光线（1px亮线）
        int highlightWidth = Math.max(1, fillWidth - 1);
        context.fill(x + 1, y, x + highlightWidth, y + 1, 0x60FFFFFF);
    }

    /** 流光扫描线 — 从左到右循环的亮光条 */
    private static void renderScanLine(DrawContext context, int x, int y) {
        int fillWidth = (int) (BAR_WIDTH * displayManaPercent);
        if (fillWidth <= 4) return;

        // 扫描位置 — 周期2秒（40tick）
        float cycle = (animTick % 40) / 40.0f;
        int scanX = (int) (fillWidth * cycle);
        int scanWidth = 4;

        for (int i = 0; i < scanWidth && (scanX + i) < fillWidth; i++) {
            // 中心最亮，边缘淡出
            float intensity = 1.0f - Math.abs(i - scanWidth / 2.0f) / (scanWidth / 2.0f);
            int alpha = (int) (intensity * 100);
            context.fill(x + scanX + i, y, x + scanX + i + 1, y + BAR_HEIGHT,
                    (alpha << 24) | 0xCCEEFF);
        }
    }

    /** 呼吸光效 — 边缘柔和脉动辉光 */
    private static void renderGlow(DrawContext context, int x, int y) {
        int fillWidth = (int) (BAR_WIDTH * displayManaPercent);
        if (fillWidth <= 0) return;

        // 正弦呼吸 — 周期3秒（60tick）
        float breath = (float) (Math.sin(animTick * 0.1047) * 0.5 + 0.5); // 0~1
        int glowAlpha = (int) (20 + breath * 30);

        // 顶部辉光
        context.fill(x, y - 1, x + fillWidth, y, (glowAlpha << 24) | 0x4488FF);
        // 底部辉光
        context.fill(x, y + BAR_HEIGHT, x + fillWidth, y + BAR_HEIGHT + 1,
                (glowAlpha << 24) | 0x4488FF);
        // 右端辉光（充能边缘光）
        if (fillWidth > 2) {
            int edgeAlpha = (int) (40 + breath * 40);
            context.fill(x + fillWidth - 1, y, x + fillWidth, y + BAR_HEIGHT,
                    (edgeAlpha << 24) | 0x88CCFF);
        }
    }

    /** 消耗闪烁 — 蓝量减少时短暂白色闪烁 */
    private static void renderFlash(DrawContext context, int x, int y) {
        if (flashTicks <= 0) return;
        int fillWidth = (int) (BAR_WIDTH * displayManaPercent);
        if (fillWidth <= 0) return;

        // 闪烁强度递减
        int alpha = (int) (flashTicks / 8.0f * 120);
        context.fill(x, y, x + fillWidth, y + BAR_HEIGHT, (alpha << 24) | 0xFFFFFF);
    }

    /** 精致边框 — 双层描边 */
    private static void renderBorder(DrawContext context, int x, int y) {
        int outerColor = 0xAA111133; // 暗蓝外框
        int innerColor = 0x60334466; // 浅蓝内框

        // 外框
        context.fill(x - 1, y - 1, x + BAR_WIDTH + 1, y, outerColor);                    // 上
        context.fill(x - 1, y + BAR_HEIGHT, x + BAR_WIDTH + 1, y + BAR_HEIGHT + 1, outerColor); // 下
        context.fill(x - 1, y, x, y + BAR_HEIGHT, outerColor);                            // 左
        context.fill(x + BAR_WIDTH, y, x + BAR_WIDTH + 1, y + BAR_HEIGHT, outerColor);    // 右

        // 圆角装饰点（模拟圆角）
        context.fill(x - 1, y - 1, x, y, innerColor);
        context.fill(x + BAR_WIDTH, y - 1, x + BAR_WIDTH + 1, y, innerColor);
        context.fill(x - 1, y + BAR_HEIGHT, x, y + BAR_HEIGHT + 1, innerColor);
        context.fill(x + BAR_WIDTH, y + BAR_HEIGHT, x + BAR_WIDTH + 1, y + BAR_HEIGHT + 1, innerColor);
    }

    /** 数值文本 */
    private static void renderText(DrawContext context, MinecraftClient client,
                                    int barX, int barY, ClientSkillData data) {
        int currentInt = (int) data.getCurrentMana();
        int maxInt = (int) data.getMaxMana();
        String text = currentInt + "/" + maxInt;

        // 呼吸色变
        float breath = (float) (Math.sin(animTick * 0.08) * 0.5 + 0.5);
        int textR = (int) (100 + breath * 55);
        int textG = (int) (150 + breath * 55);
        int textB = 255;
        int textColor = 0xFF000000 | (textR << 16) | (textG << 8) | textB;

        context.drawTextWithShadow(client.textRenderer, text, barX + BAR_WIDTH + 3, barY - 1, textColor);
    }

    /** 线性插值辅助 */
    private static int lerp(int a, int b, float t) {
        return (int) (a + (b - a) * t);
    }

    /** 重置状态 */
    public static void reset() {
        lastManaPercent = 1.0f;
        displayManaPercent = 1.0f;
        trailingManaPercent = 1.0f;
        flashTicks = 0;
        animTick = 0;
    }
}
