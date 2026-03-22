package com.ultimate_kevin.mirror_moon_engine.mixin;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.hud.InGameHud;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import com.ultimate_kevin.mirror_moon_engine.api.HotbarClickHandler;
import com.ultimate_kevin.mirror_moon_engine.button.CustomButtonManager;
import com.ultimate_kevin.mirror_moon_engine.config.Config;
import com.ultimate_kevin.mirror_moon_engine.mod.Mod;
import com.ultimate_kevin.mirror_moon_engine.skill.client.ClientSkillData;

@Mixin(InGameHud.class)
public class InGameHudMixin {
    @Shadow
    @Final
    private MinecraftClient client;

    // 蓝条消耗闪烁效果
    @Unique private float mirrorMoon$lastManaPercent = 1.0f;
    @Unique private int mirrorMoon$manaFlashTicks = 0;

    @Inject(
            method = "renderCrosshair", at = @At("HEAD"), cancellable = true
    )
    private void crosshairPreXIV(DrawContext context, CallbackInfo ci) {
        if (Mod.enabled) {
            ci.cancel();
        }
    }

    /**
     * Draw highlight on hovered hotbar slot
     */
    @Inject(
            method = "renderHotbar",
            at = @At("TAIL")
    )
    private void renderHotbarHighlightXIV(float tickDelta, DrawContext context, CallbackInfo ci) {
        if (!Mod.enabled || !Config.GSON.instance().hotbarClick || client.player == null) {
            return;
        }

        int hoveredSlot = HotbarClickHandler.getCurrentHoveredSlot();
        if (hoveredSlot >= 0 && hoveredSlot <= 8) {
            int scaledWidth = client.getWindow().getScaledWidth();
            int scaledHeight = client.getWindow().getScaledHeight();

            int hotbarWidth = 182;
            int slotSize = 20;
            int hotbarHeight = 22;

            int hotbarX = (scaledWidth - hotbarWidth) / 2;
            int hotbarY = scaledHeight - hotbarHeight;
            int slotX = hotbarX + 1 + hoveredSlot * slotSize;
            int slotY = hotbarY + 1;

            context.fill(slotX, slotY, slotX + slotSize, slotY + slotSize, 0x40FFFFFF);
        }
    }

    /**
     * Render custom buttons and mana bar on the HUD
     */
    @Inject(
            method = "render",
            at = @At("TAIL")
    )
    private void renderCustomButtonsXIV(DrawContext context, float tickDelta, CallbackInfo ci) {
        CustomButtonManager.render(context);
        mirrorMoon$renderManaBar(context);
    }

    /**
     * 绘制蓝条 — 位于原版生命条下方
     */
    @Unique
    private void mirrorMoon$renderManaBar(DrawContext context) {
        ClientSkillData data = ClientSkillData.getInstance();
        if (!data.hasCharacter()) return;
        if (client.player == null) return;

        float maxMana = data.getMaxMana();
        if (maxMana <= 0) return;

        float currentMana = data.getCurrentMana();
        float manaPercent = currentMana / maxMana;

        // 检查是否刚消耗蓝量（用于闪烁效果）
        if (manaPercent < mirrorMoon$lastManaPercent - 0.01f) {
            mirrorMoon$manaFlashTicks = 6; // 闪烁 6 tick
        }
        mirrorMoon$lastManaPercent = manaPercent;
        if (mirrorMoon$manaFlashTicks > 0) {
            mirrorMoon$manaFlashTicks--;
        }

        int scaledWidth = client.getWindow().getScaledWidth();
        int scaledHeight = client.getWindow().getScaledHeight();

        // 位置：原版心形血条下方（左半边）
        // 原版血条位于 scaledHeight - 39，从 scaledWidth/2 - 91 开始
        int barWidth = 81;
        int barHeight = 5;
        int barX = scaledWidth / 2 - 91;
        int barY = scaledHeight - 39 - barHeight - 1; // 血条上方

        // 背景（深蓝色半透明）
        int bgColor = 0xAA0a0a2e;
        context.fill(barX, barY, barX + barWidth, barY + barHeight, bgColor);

        // 蓝量填充
        int fillWidth = (int) (barWidth * manaPercent);
        if (fillWidth > 0) {
            int barColor;
            if (mirrorMoon$manaFlashTicks > 0 && mirrorMoon$manaFlashTicks % 2 == 0) {
                barColor = 0xFFFFFFFF; // 闪烁时变白
            } else if (manaPercent < 0.2f) {
                barColor = 0xFFFF4444; // 低蓝量红色警告
            } else {
                barColor = 0xFF4488FF; // 正常蓝色
            }
            context.fill(barX, barY, barX + fillWidth, barY + barHeight, barColor);
        }

        // 边框（深色）
        int borderColor = 0xAA222244;
        context.fill(barX - 1, barY, barX, barY + barHeight, borderColor);
        context.fill(barX + barWidth, barY, barX + barWidth + 1, barY + barHeight, borderColor);
        context.fill(barX - 1, barY - 1, barX + barWidth + 1, barY, borderColor);
        context.fill(barX - 1, barY + barHeight, barX + barWidth + 1, barY + barHeight + 1, borderColor);

        // 数值文本（小字）
        String manaText = (int) currentMana + "/" + (int) maxMana;
        int textX = barX + barWidth + 3;
        int textY = barY - 1;
        context.drawTextWithShadow(client.textRenderer, manaText, textX, textY, 0xFF6699FF);
    }
}
