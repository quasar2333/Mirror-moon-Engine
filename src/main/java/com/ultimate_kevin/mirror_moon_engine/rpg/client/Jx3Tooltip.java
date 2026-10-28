package com.ultimate_kevin.mirror_moon_engine.rpg.client;

import com.ultimate_kevin.mirror_moon_engine.mixin.ClientTextTooltipAccessor;
import com.ultimate_kevin.mirror_moon_engine.rpg.model.Jx3TooltipGeometry;
import com.ultimate_kevin.mirror_moon_engine.rpg.model.Jx3TooltipStay;
import com.ultimate_kevin.mirror_moon_engine.rpg.model.Jx3Viewport;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.tooltip.*;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FormattedText;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.client.ForgeHooksClient;
import org.lwjgl.glfw.GLFW;
import java.util.ArrayList;
import java.util.List;

/** Original normal TipPanel layout and ShiftStay, retaining real tooltip extensions. */
public final class Jx3Tooltip {
    public record Frame(Jx3TooltipGeometry.Rect bounds, int rows, int images, boolean item,
                        boolean deferred, int contentHeight, Font bodyFont, String source,
                        boolean staying, int scrollOffset) {}
    private record Row(FormattedCharSequence text, ClientTooltipComponent image, Font font, int height, int color) {
        int width() { return text != null ? font.width(text) : image.getWidth(font); }
    }
    private record Prepared(List<ClientTooltipComponent> components, List<Row> rows, Font font,
                            ItemStack stack, boolean item, boolean deferred, String skill,
                            Jx3TooltipGeometry.Rect bounds, int height, int images) {
        int scrollLimit() { return Math.max(0, height - bounds.contentHeight()); }
    }
    private static final Jx3TooltipStay<Prepared> STAY = new Jx3TooltipStay<>();
    private static Frame last;
    private static String skillContext;
    private static int capturedButtons;
    private Jx3Tooltip() {}
    public static Frame lastFrame() { return last; }
    public static boolean staying() { return STAY.held() != null; }
    public static void dismiss(){STAY.clearTooltip();capturedButtons=0;last=null;}

    public static void skill(GuiGraphics graphics, Font font, List<Component> lines, int x, int y, String id) {
        String previous = skillContext;
        skillContext = id;
        try { graphics.renderComponentTooltip(font, lines, x, y); }
        finally { skillContext = previous; }
    }

    private static Jx3Viewport viewport(Screen screen) {
        if(screen instanceof Jx3DesktopScreen<?> desktop)return desktop.tooltipViewport();
        return screen instanceof Jx3ScaledScreen scaled ? scaled.uiViewport()
                : screen instanceof Jx3ScaledContainerScreen<?> scaled ? scaled.uiViewport()
                : screen instanceof Jx3ChatScreen chat ? chat.uiViewport() : null;
    }

    public static void beginScreen(Screen screen) {
        if(screen instanceof Jx3DesktopScreen<?> desktop)desktop.beginTooltip();
        var view = viewport(screen);
        if (view == null) STAY.clearTooltip();
        begin(screen, view == null ? screen.width : view.width(), view == null ? screen.height : view.height());
    }

    public static void finishScreen(GuiGraphics output, Screen screen) {
        var view = viewport(screen);
        if (view == null) { STAY.end(); return; }
        var canvas = Jx3GuiGraphics.canvas(output, view);
        try { finish(canvas); }
        finally { canvas.flush(); }
    }

    public static void begin(Object owner, int width, int height) {
        if (!STAY.owns(owner) && !staying()) capturedButtons = 0;
        boolean resized = STAY.begin(owner, Jx3UiSkin.layout("tip"), width, height);
        if (resized && STAY.held() != null) {
            var old = STAY.held();
            var rows = rows(old.components(), old.font(), old.item(), old.skill(), width);
            int contentWidth = rows.stream().mapToInt(Row::width).max().orElse(0);
            int contentHeight = height(rows);
            var rect = Jx3TooltipGeometry.requested(old.bounds().x(), old.bounds().y(),
                    contentWidth + Jx3TooltipGeometry.BORDER, contentHeight + Jx3TooltipGeometry.BORDER, width, height);
            var updated = new Prepared(old.components(), rows, old.font(), old.stack(), old.item(), old.deferred(),
                    old.skill(), rect, contentHeight, old.images());
            STAY.replaceHeld(updated, updated.scrollLimit());
        }
    }

    public static void finish(GuiGraphics graphics) {
        if(Jx3PartyUi.active()){dismiss();STAY.end();return;}
        if (STAY.held() != null) draw(graphics, STAY.held(), true, STAY.offset());
        STAY.end();
    }

    public static void key(int key, int action) {
        if (key == GLFW.GLFW_KEY_LEFT_SHIFT || key == GLFW.GLFW_KEY_RIGHT_SHIFT) {
            if (action != GLFW.GLFW_REPEAT) STAY.key(key == GLFW.GLFW_KEY_LEFT_SHIFT, action == GLFW.GLFW_PRESS);
        }
    }

    public static void focusLost() { STAY.focusLost(); capturedButtons = 0; }

    public static void checkContext() {
        var client = Minecraft.getInstance();
        if (client.player == null || client.level == null || !RpgClient.connected() || !Jx3UiSkin.has("tip/image_bg")) focusLost();
        else if (client.screen == null && client.options.hideGui) { STAY.clearTooltip(); capturedButtons = 0; }
    }

    private static boolean contains(Object owner, double x, double y) {
        if (owner == null && !RpgHud.shown()) return false;
        if (!STAY.owns(owner) || STAY.held() == null) return false;
        var rect = STAY.held().bounds();
        return x >= rect.x() && x < rect.x() + rect.width() && y >= rect.y() && y < rect.y() + rect.height();
    }

    public static boolean press(Object owner, double x, double y, int button) {
        if (button < 0 || button > 7 || !contains(owner, x, y)) return false;
        capturedButtons |= 1 << button;
        return true;
    }

    public static boolean release(Object owner, int button) {
        if (!STAY.owns(owner) || button < 0 || button > 7 || (capturedButtons & (1 << button)) == 0) return false;
        capturedButtons &= ~(1 << button);
        return true;
    }

    public static boolean drag(Object owner, int button) {
        return STAY.owns(owner) && button >= 0 && button <= 7 && (capturedButtons & (1 << button)) != 0;
    }

    public static boolean scroll(Object owner, double x, double y, double amount) {
        return contains(owner, x, y) && STAY.scroll(amount);
    }

    public static boolean worldButton(Minecraft client, int button, boolean pressed) {
        if (client.screen != null) return false;
        if (!pressed) return release(null, button);
        var view = Jx3UiMetrics.viewport(client.getWindow().getGuiScaledWidth(), client.getWindow().getGuiScaledHeight(), HudSettings.get().uiScale);
        double x = view.local(client.mouseHandler.xpos() * client.getWindow().getGuiScaledWidth() / client.getWindow().getScreenWidth());
        double y = view.local(client.mouseHandler.ypos() * client.getWindow().getGuiScaledHeight() / client.getWindow().getScreenHeight());
        return press(null, x, y, button);
    }

    public static boolean worldScroll(double x, double y, double amount) {
        var client = Minecraft.getInstance();
        if (client.screen != null) return false;
        var view = Jx3UiMetrics.viewport(client.getWindow().getGuiScaledWidth(), client.getWindow().getGuiScaledHeight(), HudSettings.get().uiScale);
        return scroll(null, view.local(x), view.local(y), amount);
    }

    private static FormattedText formatted(FormattedCharSequence sequence) {
        var parts = new ArrayList<FormattedText>();
        sequence.accept((index, style, codepoint) -> {
            parts.add(FormattedText.of(new String(Character.toChars(codepoint)), style));
            return true;
        });
        return FormattedText.composite(parts);
    }

    private static List<Row> rows(List<ClientTooltipComponent> components, Font body, boolean item, String skill, int width) {
        var rows = new ArrayList<Row>();
        int limit = Jx3TooltipGeometry.wrapWidth(item || skill != null, width);
        boolean first = true;
        for (var component : components) {
            if (component instanceof ClientTextTooltip) {
                int scheme = item && first ? 60 : item ? 0 : 18;
                var face = item && first ? Jx3UiSkin.font(60) : body;
                var text = ((ClientTextTooltipAccessor) component).mirrorMoon$text();
                var split = face.split(formatted(text), limit);
                if (split.isEmpty()) split = List.of(FormattedCharSequence.EMPTY);
                for (var line : split) rows.add(new Row(line, null, face, Math.round(Jx3UiSkin.fontHeight(scheme)),
                        Jx3UiSkin.textColor(scheme, "", 0xFFF0F0F0)));
                first = false;
            } else rows.add(new Row(null, component, body, component.getHeight(), 0xFFFFFFFF));
        }
        return List.copyOf(rows);
    }

    private static int height(List<Row> rows) {
        return rows.stream().mapToInt(Row::height).sum() + Math.max(0, rows.size() - 1) * Jx3TooltipGeometry.ROW_SPACING;
    }

    public static void render(GuiGraphics graphics, Font caller, ItemStack stack, List<ClientTooltipComponent> components,
                              int x, int y, ClientTooltipPositioner positioner, boolean deferred) {
        var client = Minecraft.getInstance();
        if (Jx3DesktopScreen.background() || components.isEmpty() || STAY.owns(client.screen) && staying()) return;
        boolean item = stack != null && !stack.isEmpty();
        var body = item ? Jx3UiSkin.font(0) : caller == client.font ? Jx3UiSkin.font(18) : caller;
        var pre = ForgeHooksClient.onRenderTooltipPre(stack == null ? ItemStack.EMPTY : stack, graphics, x, y,
                graphics.guiWidth(), graphics.guiHeight(), components, body, positioner);
        if (pre.isCanceled()) return;
        body = pre.getFont(); x = pre.getX(); y = pre.getY();
        var rows = rows(components, body, item, skillContext, graphics.guiWidth());
        int width = rows.stream().mapToInt(Row::width).max().orElse(0), height = height(rows);
        Jx3TooltipGeometry.Rect rect;
        if (item && Jx3DesktopScreen.current() instanceof AbstractContainerScreen<?> screen && screen.getSlotUnderMouse() != null) {
            var slot = screen.getSlotUnderMouse();
            rect = Jx3TooltipGeometry.place(screen.getGuiLeft() + slot.x - 2, screen.getGuiTop() + slot.y - 2, 20,
                    width, height, graphics.guiWidth(), graphics.guiHeight());
        } else if (pre.getTooltipPositioner() instanceof DefaultTooltipPositioner) {
            rect = Jx3TooltipGeometry.place(x, y, 20, width, height, graphics.guiWidth(), graphics.guiHeight());
        } else {
            var point = pre.getTooltipPositioner().positionTooltip(graphics.guiWidth(), graphics.guiHeight(), x, y,
                    width + Jx3TooltipGeometry.BORDER, height + Jx3TooltipGeometry.BORDER);
            rect = Jx3TooltipGeometry.requested(point.x(), point.y(), width + Jx3TooltipGeometry.BORDER,
                    height + Jx3TooltipGeometry.BORDER, graphics.guiWidth(), graphics.guiHeight());
        }
        int images = (int) rows.stream().filter(row -> row.image() != null).count();
        var prepared = new Prepared(List.copyOf(components), rows, body, stack == null ? ItemStack.EMPTY : stack.copy(),
                item, deferred, skillContext, rect, height, images);
        // Original Skill.lua enables normal skill ShiftStay and hides its share footer.
        // Item ShiftStay depends on original source/copy/preview metadata and remains separate.
        boolean eligible = skillContext != null && (client.screen == null || viewport(client.screen) != null);
        if (!STAY.offer(prepared, eligible, prepared.scrollLimit())) draw(graphics, prepared, false, 0);
    }

    private static void draw(GuiGraphics graphics, Prepared prepared, boolean staying, int offset) {
        if(Jx3ScreenLayers.defer(graphics,Jx3UiSkin.layout("tip"),()->draw(graphics,prepared,staying,offset)))return;
        var rect = prepared.bounds();
        String source = prepared.skill() == null ? prepared.item() ? "item:" + prepared.stack().getItem() : "control" : "skill:" + prepared.skill();
        last = new Frame(rect, prepared.rows().size(), prepared.images(), prepared.item(), prepared.deferred(),
                prepared.height(), prepared.font(), source, staying, offset);
        ForgeHooksClient.onRenderTooltipColor(prepared.stack(), graphics, rect.x(), rect.y(), prepared.font(), prepared.components());
        graphics.flush(); graphics.pose().pushPose(); graphics.pose().translate(0, 0, 800);
        try {
            var original=Jx3UiSkin.layout("tip");
            graphics.setColor(1,1,1,1);
            Jx3OriginalImage.draw(graphics,"tip/image_bg",original.number("Image_Bg","ImageType",10),
                    original.number("Image_Bg","Alpha",212),rect.x(),rect.y(),rect.width(),rect.height(),.5f);
            graphics.setColor(1, 1, 1, 1);
            Jx3GuiGraphics.localScissor(graphics, rect.contentX(), rect.contentY(), rect.contentX() + rect.contentWidth(), rect.contentY() + rect.contentHeight());
            int cy = rect.contentY() - offset;
            for (var row : prepared.rows()) {
                if (row.text() != null) graphics.drawString(row.font(), row.text(), rect.contentX(), cy, row.color(), false);
                else {
                    row.image().renderText(row.font(), rect.contentX(), cy, graphics.pose().last().pose(), graphics.bufferSource());
                    row.image().renderImage(row.font(), rect.contentX(), cy, graphics);
                }
                cy += row.height() + Jx3TooltipGeometry.ROW_SPACING;
            }
        } finally {
            graphics.flush(); graphics.disableScissor(); graphics.setColor(1, 1, 1, 1); graphics.pose().popPose();
        }
    }
}
