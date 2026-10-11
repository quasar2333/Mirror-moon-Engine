package com.ultimate_kevin.mirror_moon_engine.client;

import com.ultimate_kevin.mirror_moon_engine.mod.Mod;
import java.util.Locale;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.EntityHitResult;

/** Local target actions only; gameplay interaction remains subject to the server's normal rules. */
public final class TargetContextScreen extends Screen {
    private final Entity target;
    private Button interactButton;
    private int panelX;
    private int panelY;
    private int panelWidth;
    private int panelHeight;

    public TargetContextScreen(Entity target) {
        super(Component.translatable("mirror_moon_engine.context.title"));
        this.target = target;
    }

    @Override
    protected void init() {
        panelWidth = Math.min(260, width - 20);
        panelHeight = target instanceof Player ? 144 : 170;
        panelX = (width - panelWidth) / 2;
        panelY = Math.max(4, (height - panelHeight) / 2);
        int y = panelY + 62;
        addRenderableWidget(Button.builder(Component.translatable("mirror_moon_engine.context.select"), button -> {
            Mod.lockOnTarget = target;
            onClose();
        }).bounds(panelX + 10, y, panelWidth - 20, 20).build());
        y += 26;
        if (!(target instanceof Player)) {
            interactButton = addRenderableWidget(Button.builder(Component.translatable("mirror_moon_engine.context.interact"), button -> {
                onClose();
                WorldMouseInput.requestInteraction(target);
            }).bounds(panelX + 10, y, panelWidth - 20, 20).build());
            y += 26;
        }
        addRenderableWidget(Button.builder(Component.translatable("mirror_moon_engine.context.clear"), button -> {
            Mod.lockOnTarget = null;
            onClose();
        }).bounds(panelX + 10, y, panelWidth - 20, 20).build());
        addRenderableWidget(Button.builder(Component.translatable("gui.cancel"), button -> onClose())
                .bounds(panelX + 10, y + 26, panelWidth - 20, 20).build());
        updateInteractionButton();
    }

    private void updateInteractionButton() {
        if (interactButton != null && minecraft != null) {
            interactButton.active = CursorTargeting.interactionHit(minecraft,
                    new EntityHitResult(target, target.getBoundingBox().getCenter())) instanceof EntityHitResult;
            interactButton.setTooltip(Tooltip.create(Component.translatable(interactButton.active
                    ? "mirror_moon_engine.context.interactHint" : "mirror_moon_engine.context.unreachable")));
        }
    }

    @Override
    public void tick() {
        if (minecraft == null || !Mod.isCameraActive(minecraft)
                || WorldMouseInput.selectableTarget(minecraft, new EntityHitResult(target)) == null) {
            onClose();
            return;
        }
        updateInteractionButton();
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    public void render(GuiGraphics context, int mouseX, int mouseY, float delta) {
        renderBackground(context);
        context.fill(panelX, panelY, panelX + panelWidth, panelY + panelHeight, 0xEF17212B);
        context.drawCenteredString(font, title, width / 2, panelY + 10, 0x9CD4EE);
        context.drawCenteredString(font, font.plainSubstrByWidth(target.getDisplayName().getString(), panelWidth - 20),
                width / 2, panelY + 27, 0xFFFFFF);
        String distance = minecraft != null && minecraft.player != null
                ? String.format(Locale.ROOT, "%.1f", minecraft.player.distanceTo(target)) : "—";
        Component details = Component.translatable("mirror_moon_engine.context.details", target.getType().getDescription(), distance);
        context.drawCenteredString(font, font.plainSubstrByWidth(details.getString(), panelWidth - 20),
                width / 2, panelY + 43, 0xB5C5D0);
        super.render(context, mouseX, mouseY, delta);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (mouseX < panelX || mouseX >= panelX + panelWidth || mouseY < panelY || mouseY >= panelY + panelHeight) {
            onClose();
            return true;
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }
}
