package com.ultimate_kevin.mirror_moon_engine.rpg.client;

import com.ultimate_kevin.mirror_moon_engine.rpg.model.HudLayout;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractButton;
import net.minecraft.client.gui.components.AbstractSliderButton;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/** Original TargetFaceSet controls. Changes join the parent settings draft. */
public final class Jx3TargetFaceScreen extends Jx3ScaledScreen {
    private final Screen parent;
    private final HudLayout destination;
    private final Jx3Layout original;
    private static final int[] ANGLES={30,60,90,135,180};
    private int angle, alpha;
    private double scale;
    private boolean hollow, angleMenu;
    private int left, top;

    public Jx3TargetFaceScreen(Screen parent, HudLayout draft) {
        super(Component.literal("面向设置"));
        this.parent = parent;
        destination = draft;
        original = Jx3UiSkin.layout("target_face");
        angle = draft.targetFacingAngle;
        alpha = draft.targetFacingAlpha;
        scale = draft.targetFacingScale;
        hollow = draft.targetFacingHollow;
    }

    public static boolean ready() {
        return Jx3UiSkin.layout("target_face") != null && Jx3UiSkin.has("target_face/image_bg")
                && Jx3UiSkin.layout("popup") != null && Jx3UiSkin.has("popup/image_bg")
                && java.util.Arrays.stream(ANGLES).allMatch(a -> Jx3FacingRenderer.variantReady(a, false) && Jx3FacingRenderer.variantReady(a, true));
    }
    private static int half(int value) { return (int) Math.round(value * .5); }

    @Override protected void initContents() {
        left = Math.max(0, (width - half(original.width())) / 2);
        top = Math.max(0, (height - half(original.height())) / 2);
        button("Btn_Close", "", this::onClose);
        button("Btn_Sure", "确定", () -> {
            destination.targetFacingAngle = angle;
            destination.targetFacingAlpha = alpha;
            destination.targetFacingScale = scale;
            destination.targetFacingHollow = hollow;
            onClose();
        });
        var angleBox = original.rectangle("Text_AngleNum", 144, 21);
        addRenderableWidget(new AbstractButton(left + half(angleBox.x()), top + half(angleBox.y()),
                half(angleBox.width()), half(angleBox.height()), Component.literal("角度")) {
            @Override public void onPress() { angleMenu = !angleMenu; rebuildWidgets(); }
            @Override protected void renderWidget(GuiGraphics g, int x, int y, float partial) {
                var r = original.rectangle("Btn_Angle", 20, 20);
                Jx3UiSkin.drawState(g, "target_face/btn_angle", isHoveredOrFocused() ? "hover" : "normal",
                        left + half(r.x()), top + half(r.y()), half(r.width()), half(r.height()));
            }
            @Override protected void updateWidgetNarration(NarrationElementOutput output) { defaultButtonNarrationText(output); }
        });
        slider("Scroll_Size", "Image_Size", "Btn_Size", (scale - .5) / 1.5, value -> scale = .5 + Math.round(value * 24) / 16d);
        slider("Scroll_TS", "Image_TS", "Btn_TS", alpha / 255d, value -> alpha = (int) Math.round(value * 255));
        checkBox("CBox_Solid", false);
        checkBox("CBox_Hollow", true);
        if (angleMenu) {
            for (int i = 0; i < ANGLES.length; i++) {
                final int selected = ANGLES[i];
                addRenderableWidget(new AbstractButton(left + half(angleBox.x()), top + half(angleBox.y() + angleBox.height()) + i * 12,
                        half(angleBox.width()), 12, Component.literal(selected + "°")) {
                    @Override public void onPress() { angle = selected; angleMenu = false; rebuildWidgets(); }
                    @Override protected void renderWidget(GuiGraphics g, int x, int y, float partial) {
                        // Keep the complete dropdown above the parent labels and
                        // sliders, including batched font draws beneath later rows.
                        g.flush(); g.pose().pushPose(); g.pose().translate(0, 0, 650);
                        if (selected == ANGLES[0]) {
                            var popup = Jx3UiSkin.layout("popup");
                            Jx3OriginalImage.draw(g, "popup/image_bg", popup.number("Image_Bg", "ImageType", 10),
                                    popup.number("Image_Bg", "Alpha", 255), getX() - 2, getY() - 2,
                                    getWidth() + 4, ANGLES.length * 12 + 4, .5f);
                        }
                        Jx3UiSkin.drawState(g, "target_face/btn_sure", isHoveredOrFocused() ? "hover" : "normal", getX(), getY(), getWidth(), getHeight());
                        var originalFont = Jx3UiSkin.font(18);
                        g.drawString(originalFont, getMessage(), getX() + (getWidth() - originalFont.width(getMessage())) / 2,
                                getY() + Math.round((getHeight() - Jx3UiSkin.fontHeight(18)) / 2), 0xFFFFFFFF, false);
                        g.flush(); g.pose().popPose();
                    }
                    @Override protected void updateWidgetNarration(NarrationElementOutput output) { defaultButtonNarrationText(output); }
                });
            }
        }
    }

    private void button(String section, String label, Runnable action) {
        var r = original.rectangle(section, 0, 0);
        addRenderableWidget(new AbstractButton(left + half(r.x()), top + half(r.y()), half(r.width()), half(r.height()), Component.literal(label)) {
            @Override public void onPress() { action.run(); }
            @Override protected void renderWidget(GuiGraphics g, int x, int y, float partial) {
                Jx3UiSkin.drawState(g, "target_face/" + section.toLowerCase(java.util.Locale.ROOT), isHoveredOrFocused() ? "hover" : "normal", getX(), getY(), getWidth(), getHeight());
                if (!label.isEmpty()) {
                    g.pose().pushPose(); g.pose().translate(0, 0, 0);
                    Jx3OriginalText.draw(g, original, "Text_Sure", label, left, top, 0xFFFFFFFF);
                    g.pose().popPose();
                }
            }
            @Override protected void updateWidgetNarration(NarrationElementOutput output) { defaultButtonNarrationText(output); }
        });
    }
    private void slider(String section, String image, String thumb, double value, java.util.function.DoubleConsumer change) {
        var r = original.rectangle(section, 168, 19);
        addRenderableWidget(new AbstractSliderButton(left + half(r.x()), top + half(r.y()), half(r.width()), half(r.height()), Component.literal(section), value) {
            @Override protected void updateMessage() {}
            @Override protected void applyValue() { change.accept(value); }
            @Override public void renderWidget(GuiGraphics g, int x, int y, float partial) {
                var track = original.rectangle(image, 146, 9);
                Jx3UiSkin.draw(g, "target_face/" + image.toLowerCase(java.util.Locale.ROOT), left + half(track.x()), top + half(track.y()), half(track.width()), half(track.height()));
                Jx3UiSkin.drawState(g, "target_face/" + thumb.toLowerCase(java.util.Locale.ROOT), isHoveredOrFocused() ? "hover" : "normal",
                        getX() + (int) Math.round(value * (getWidth() - half(32))), getY() - half(2), half(32), half(24));
            }
        });
    }
    private void checkBox(String section, boolean value) {
        var r = original.rectangle(section, 70, 30);
        addRenderableWidget(new AbstractButton(left + half(r.x()), top + half(r.y()), half(r.width()), half(r.height()), Component.literal(section)) {
            @Override public void onPress() { hollow = value; }
            @Override protected void renderWidget(GuiGraphics g, int x, int y, float partial) {
                String state = hollow == value ? (isHoveredOrFocused() ? "checked_hover" : "checked") : (isHoveredOrFocused() ? "hover" : "normal");
                Jx3UiSkin.drawState(g, "target_face/" + section.toLowerCase(java.util.Locale.ROOT), state, getX(), getY(), half(24), half(24));
            }
            @Override protected void updateWidgetNarration(NarrationElementOutput output) { defaultButtonNarrationText(output); }
        });
    }
    @Override protected boolean clickContents(double x, double y, int button) {
        // The dropdown covers the sliders. Handle its visible rows first;
        // Screen otherwise dispatches to older children underneath it.
        if (angleMenu && button == 0) {
            var r = original.rectangle("Text_AngleNum", 144, 21);
            int menuX = left + half(r.x()), menuY = top + half(r.y() + r.height());
            if (x >= menuX && x < menuX + half(r.width()) && y >= menuY && y < menuY + ANGLES.length * 12) {
                angle = ANGLES[(int) ((y - menuY) / 12)];
                angleMenu = false; rebuildWidgets(); return true;
            }
        }
        return super.clickContents(x, y, button);
    }
    @Override public boolean keyPressed(int key, int scan, int modifiers) {
        if (key == org.lwjgl.glfw.GLFW.GLFW_KEY_ESCAPE && angleMenu) {
            angleMenu = false; rebuildWidgets(); return true;
        }
        return super.keyPressed(key, scan, modifiers);
    }
    @Override protected void renderContents(GuiGraphics g, int x, int y, float partial) {
        var bg = original.rectangle("Image_Bg", 300, 206);
        Jx3UiSkin.draw(g, "target_face/image_bg", left + half(bg.x()), top + half(bg.y()), half(bg.width()), half(bg.height()));
        Jx3UiSkin.draw(g, "target_face/image_anglebg", left + half(102), top + half(37), half(147), half(22));
        for (var text : java.util.Map.of("Text_Title", "面向设置", "Text_Angle", "角度", "Text_Size", "大小", "Text_Tansparant", "透明度",
                "Text_Type", "类型", "Text_Solid", "实心", "Text_Hollow", "空心", "Text_AngleNum", angle + "°",
                "Text_SizeNum", String.format(java.util.Locale.ROOT, "%.2f", scale), "Text_TS", Integer.toString(alpha)).entrySet()) {
            g.pose().pushPose(); g.pose().translate(0, 0, 0);
            Jx3OriginalText.draw(g, original, text.getKey(), text.getValue(), left, top, 0xFFFFFFFF);
            g.pose().popPose();
        }
        super.renderContents(g, x, y, partial);
    }
    @Override public boolean isPauseScreen() { return false; }
    @Override public void onClose() { minecraft.setScreen(parent); }
}
