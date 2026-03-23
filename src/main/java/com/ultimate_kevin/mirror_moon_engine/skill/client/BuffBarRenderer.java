package com.ultimate_kevin.mirror_moon_engine.skill.client;

import com.ultimate_kevin.mirror_moon_engine.skill.client.ClientSkillData.ClientBuffSnapshot;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.Identifier;

import java.util.List;

/**
 * Buff 图标条 HUD 渲染器
 * 在屏幕顶部居中显示当前活跃的增益和减益图标
 */
@Environment(EnvType.CLIENT)
public final class BuffBarRenderer {

    // 布局常量
    private static final int ICON_SIZE = 20;
    private static final int ICON_PADDING = 2;
    private static final int TOP_MARGIN = 4;
    private static final int BUFF_DEBUFF_GAP = 8;

    // 颜色
    private static final int BUFF_BG_COLOR = 0x8800AA00;     // 半透明绿
    private static final int DEBUFF_BG_COLOR = 0x88AA0000;    // 半透明红
    private static final int EXPIRING_BG_COLOR = 0x88FFAA00;  // 半透明橙（即将过期）
    private static final int TEXT_COLOR = 0xFFFFFFFF;
    private static final int STACK_COLOR = 0xFFFFFF00;

    private BuffBarRenderer() {}

    /**
     * HUD 渲染入口，由 ClientInit 注册
     */
    public static void render(DrawContext drawContext, float tickDelta) {
        MinecraftClient client = MinecraftClient.getInstance();
        if (client.player == null || client.options.hudHidden) return;

        List<ClientBuffSnapshot> buffs = ClientSkillData.getInstance().getActiveBuffs();
        if (buffs.isEmpty()) return;

        int screenWidth = client.getWindow().getScaledWidth();

        // 分离增益和减益
        List<ClientBuffSnapshot> buffList = buffs.stream().filter(ClientBuffSnapshot::isBuff).toList();
        List<ClientBuffSnapshot> debuffList = buffs.stream().filter(ClientBuffSnapshot::isDebuff).toList();

        // 计算总宽度
        int buffWidth = buffList.size() * (ICON_SIZE + ICON_PADDING) - (buffList.isEmpty() ? 0 : ICON_PADDING);
        int debuffWidth = debuffList.size() * (ICON_SIZE + ICON_PADDING) - (debuffList.isEmpty() ? 0 : ICON_PADDING);
        int totalWidth = buffWidth + debuffWidth + (buffList.isEmpty() || debuffList.isEmpty() ? 0 : BUFF_DEBUFF_GAP);

        int startX = (screenWidth - totalWidth) / 2;
        int y = TOP_MARGIN;

        // 绘制增益
        int x = startX;
        for (ClientBuffSnapshot bs : buffList) {
            renderBuffIcon(drawContext, bs, x, y, BUFF_BG_COLOR);
            x += ICON_SIZE + ICON_PADDING;
        }

        // 间隔
        if (!buffList.isEmpty() && !debuffList.isEmpty()) {
            x += BUFF_DEBUFF_GAP - ICON_PADDING;
        }

        // 绘制减益
        for (ClientBuffSnapshot bs : debuffList) {
            renderBuffIcon(drawContext, bs, x, y, DEBUFF_BG_COLOR);
            x += ICON_SIZE + ICON_PADDING;
        }
    }

    /**
     * 绘制单个 Buff 图标
     */
    private static void renderBuffIcon(DrawContext ctx, ClientBuffSnapshot bs, int x, int y, int defaultBgColor) {
        MinecraftClient client = MinecraftClient.getInstance();

        // 背景色（即将过期时闪烁）
        int bgColor = defaultBgColor;
        if (bs.isAboutToExpire()) {
            // 每 0.5 秒闪烁一次
            boolean blink = (System.currentTimeMillis() / 500) % 2 == 0;
            bgColor = blink ? EXPIRING_BG_COLOR : defaultBgColor;
        }

        // 绘制背景方块
        ctx.fill(x, y, x + ICON_SIZE, y + ICON_SIZE, bgColor);

        // 绘制边框
        int borderColor = bs.isBuff() ? 0xFF00CC00 : 0xFFCC0000;
        ctx.drawHorizontalLine(x, x + ICON_SIZE - 1, y, borderColor);
        ctx.drawHorizontalLine(x, x + ICON_SIZE - 1, y + ICON_SIZE - 1, borderColor);
        ctx.drawVerticalLine(x, y, y + ICON_SIZE - 1, borderColor);
        ctx.drawVerticalLine(x + ICON_SIZE - 1, y, y + ICON_SIZE - 1, borderColor);

        // 首字母作为图标文字（后续可替换为纹理）
        String initial = bs.name().isEmpty() ? "?" : bs.name().substring(0, 1);
        int textX = x + (ICON_SIZE - client.textRenderer.getWidth(initial)) / 2;
        int textY = y + 2;
        ctx.drawText(client.textRenderer, initial, textX, textY, TEXT_COLOR, true);

        // 剩余时间（秒）
        float remainSec = bs.remainingSeconds();
        String timeText = remainSec >= 60 ? ((int)(remainSec / 60)) + "m" : ((int) remainSec) + "s";
        int timeX = x + (ICON_SIZE - client.textRenderer.getWidth(timeText)) / 2;
        int timeY = y + ICON_SIZE - 8;
        ctx.drawText(client.textRenderer, timeText, timeX, timeY, TEXT_COLOR, false);

        // 层数（> 1 层时显示）
        if (bs.currentStacks() > 1) {
            String stackText = String.valueOf(bs.currentStacks());
            int stackX = x + ICON_SIZE - client.textRenderer.getWidth(stackText) - 1;
            int stackY = y + 1;
            ctx.drawText(client.textRenderer, stackText, stackX, stackY, STACK_COLOR, true);
        }

        // 进度条（底部 2 像素高）
        float pct = bs.remainingPercent();
        int barWidth = (int)(pct * (ICON_SIZE - 2));
        int barColor = bs.isBuff() ? 0xFF00FF00 : 0xFFFF4444;
        ctx.fill(x + 1, y + ICON_SIZE - 2, x + 1 + barWidth, y + ICON_SIZE - 1, barColor);
    }
}
