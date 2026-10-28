package com.ultimate_kevin.mirror_moon_engine.rpg.client;

import com.ultimate_kevin.mirror_moon_engine.rpg.network.RpgNetwork;
import com.ultimate_kevin.mirror_moon_engine.rpg.runtime.RpgDesktopMenu;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import java.util.ArrayList;
import java.util.List;

/** CraftPanel's three original rows, sharing the normal-window desktop and input. */
public final class Jx3LifeCraftScreen extends Jx3OriginalPanelScreen {
    private record EntryHit(Jx3LifeCraftCatalog.Entry entry, int x, int y, Jx3Layout.Rect hit) {}
    private final List<EntryHit> hits = new ArrayList<>();
    private boolean positioned, dragging;
    private int pressed = -1;
    private double grabX, grabY, pressX, pressY, dragPixels;
    private boolean craftMoved;
    private int pressedButton = -1;

    public Jx3LifeCraftScreen() { super("life_craft", "生活技艺", null); }
    @Override protected Jx3Layout.Rect rect(String section) {
        var r = super.rect(section);
        if (!section.equals("Btn_Help")) return r;
        // 9976 keeps the callback and original 24px states but zeroes the legacy
        // widget size. Expose that entry at its source position using its actual art.
        var icon = Jx3UiSkin.sprite("life_craft/btn_help_normal");
        return new Jx3Layout.Rect(r.x(), r.y(), half(icon.width), half(icon.height));
    }
    public static void open() {
        if (Jx3DesktopScreen.available() && Jx3UiSkin.layout("life_craft") != null)
            Jx3DesktopScreen.open(RpgDesktopMenu.LIFE_CRAFT);
    }
    boolean desktopContains(double x, double y) {
        return panel().contains(viewport.local(x), viewport.local(y));
    }
    Jx3Layout.Rect controlHit(String name) { return screenRectangle(rect(name)); }
    Jx3Layout.Rect desktopBounds() { return screenRectangle(panel()); }
    private Jx3Layout.Rect panel() { return new Jx3Layout.Rect(left, top, half(original.width()), half(original.height())); }
    @Override protected void initContents() {
        if (!positioned) { center(); positioned = true; }
        left = Math.max(0, Math.min(width - half(original.width()), left));
        top = Math.max(0, Math.min(height - half(original.height()), top));
        dragging = false; cancelCraftDrag();
        button("Btn_Close", "", this::onClose);
        button("Btn_Help", "", Jx3CraftIntroScreen::open);
        hits.clear();
        for (int type : new int[]{1, 2, 0}) {
            var row = rect(type == 1 ? "Handle_gathering" : type == 2 ? "Handle_manufacture" : "Handle_general");
            int i = 0;
            for (var entry : Jx3LifeCraftCatalog.entries()) if (entry.type() == type) {
                int x = row.x() + i++ * half(original.number("Handle_CraftMod", "Width", 140)), y = row.y();
                var sprite = Jx3UiSkin.sprite("life_craft/" + (type == 1 ? "gather_normal" : "make_normal"));
                hits.add(new EntryHit(entry, x, y, new Jx3Layout.Rect(x + half(45), y + half(7), half(sprite.width), half(sprite.height))));
            }
        }
    }
    private void nativeImage(GuiGraphics g, String alias, int x, int y) {
        var sprite = Jx3UiSkin.sprite(alias);
        Jx3UiSkin.draw(g, alias, x, y, half(sprite.width), half(sprite.height));
    }
    private void rowImage(GuiGraphics g, String section) {
        var r = rect(section); var sprite = Jx3UiSkin.sprite(skin + "/" + section.toLowerCase(java.util.Locale.ROOT));
        g.setColor(1, 1, 1, original.number(section, "Alpha", 255) / 255f);
        Jx3UiSkin.draw(g, skin + "/" + section.toLowerCase(java.util.Locale.ROOT), r.x(), r.y(),
                r.width() > 0 ? r.width() : half(sprite.width), r.height() > 0 ? r.height() : half(sprite.height));
        g.setColor(1, 1, 1, 1);
    }
    @Override protected void renderContents(GuiGraphics g, int mx, int my, float partial) {
        background(g); label(g, "Text_PanelTitle_770x500", "生活技艺");
        for (int i = 1; i <= 3; i++) for (String name : List.of("Image_BG" + i, "Image_BG" + i + "_1", "Image_SideBG" + i, "Image_SideName" + i)) rowImage(g, name);
        for (int i = 1; i <= 3; i++) rowImage(g, "Image_Arrow" + i);
        EntryHit hovered = null;
        for (var hit : hits) {
            var entry = hit.entry(); boolean over = hit.hit().contains(mx, my);
            if (over) hovered = hit;
            String state = !entry.available() ? "disabled" : pressed == entry.id() && over ? "pressed" : over ? "hover" : "normal";
            nativeImage(g, "life_craft/" + (entry.type() == 1 ? "gather_" : "make_") + (over ? "hover" : "normal"), hit.x() + half(45), hit.y() + half(7));
            nativeImage(g, entry.sprite(state), hit.x() + half(56), hit.y() + half(24));
            // Text_Name's original location is relative to the repeated Handle_CraftMod.
            Jx3OriginalText.drawBox(g, original, "Text_Name", entry.name(),
                    hit.x() + half(60), hit.y() + half(11), half(81), half(20),
                    entry.available() ? 0xFFFFFFFF : 0xFF9CA5A7);
        }
        super.renderContents(g, mx, my, partial);
        if (hovered != null && !draggingCraft()) {
            var entry = hovered.entry();
            String title = "<text>text=\"" + entry.name() + "\\n\" font=18</text>";
            String status = "<text>text=\"\\n" + (entry.available() ? "点击查看制造配方，可拖入快捷栏" : "暂未开放") + "\" font=18</text>";
            Jx3HelpTooltip.render(g, title + entry.description() + status, mx, my);
        }
    }
    @Override protected boolean clickContents(double x, double y, int button) {
        if (super.clickContents(x, y, button)) return true;
        if (button == 0 || button == 1) for (var hit : hits) if (hit.hit().contains(x, y)) {
            if (hit.entry().available() && minecraft.player.containerMenu.getCarried().isEmpty()
                    && minecraft.player.inventoryMenu.getCarried().isEmpty()) {
                pressed = hit.entry().id(); pressedButton = button; pressX = x; pressY = y; craftMoved = false;
                // Hand_Pick carries the original 44px Box object, distinct from the overview illustration.
                dragPixels = 22 * viewport.scale() * minecraft.getWindow().getGuiScale();
            }
            return true;
        }
        if (button == 0 && new Jx3Layout.Rect(left, top, half(original.width()), half(33)).contains(x, y)) {
            dragging = true; grabX = x - left; grabY = y - top; return true;
        }
        return panel().contains(x, y);
    }
    @Override protected boolean releaseContents(double x, double y, int button) {
        if (dragging && button == 0) { dragging = false; return true; }
        if (button != pressedButton && pressed >= 0) return true;
        int id = pressed; boolean moved = craftMoved;
        // Hit-test while dragging still exposes empty cells; cancelling first hides the destination.
        int dropSlot = id >= 0 && button == 0 && moved ? Jx3Hud.slotAt(HudSettings.get(), viewport.screen(x), viewport.screen(y),
                minecraft.getWindow().getGuiScaledWidth(), minecraft.getWindow().getGuiScaledHeight()) : -1;
        cancelCraftDrag();
        if (id >= 0 && button == 0 && moved) {
            if (!panel().contains(x, y) && minecraft.player.containerMenu.getCarried().isEmpty()) {
                int slot = dropSlot;
                if (slot >= 0 && RpgClient.connected()) {
                    if (Jx3ActionBars.acceptsDrop(slot, hasShiftDown()))
                        RpgNetwork.CHANNEL.sendToServer(new RpgNetwork.BindLifeCraft(slot, id));
                    else RpgClient.notify("快捷栏已锁定，按住 Shift 可更改已有快捷项", false);
                }
            }
            return true;
        }
        if (id >= 0 && (button == 0 || button == 1)) {
            for (var hit : hits) if (hit.entry().id() == id && hit.hit().contains(x, y)) {
                if (minecraft.screen instanceof Jx3DesktopScreen<?> desktop
                        && desktop.window(RpgDesktopMenu.CRAFTING) instanceof Jx3CraftingScreen craft) {
                    desktop.show(RpgDesktopMenu.CRAFTING); craft.chooseProfession(id);
                } else RpgNetwork.CHANNEL.sendToServer(new RpgNetwork.OpenCrafting(id));
                break;
            }
            return true;
        }
        return super.releaseContents(x, y, button);
    }
    @Override protected boolean dragContents(double x, double y, int button, double dx, double dy) {
        if (pressed >= 0 && pressedButton == 0 && button == 0) {
            if (Math.hypot(x - pressX, y - pressY) >= 3) craftMoved = true;
            return true;
        }
        if (!dragging || button != 0) return super.dragContents(x, y, button, dx, dy);
        left = (int)Math.round(x - grabX); top = (int)Math.round(y - grabY);
        clearWidgets(); initContents(); dragging = true;
        return true;
    }
    boolean draggingCraft() { return pressed >= 0 && pressedButton == 0 && craftMoved; }
    void cancelCraftDrag() { pressed = -1; pressedButton = -1; craftMoved = false; }
    int draggedIconSize() { return Math.max(1, (int)Math.round(dragPixels / (viewport.scale() * minecraft.getWindow().getGuiScale()))); }
    void renderDraggedCraft(GuiGraphics graphics, double x, double y) {
        var entry = Jx3LifeCraftCatalog.entry(pressed); if (entry == null) return;
        int size = draggedIconSize();
        Jx3UiSkin.draw(graphics, entry.shortcutSprite(), (int)Math.round(x-size/2d), (int)Math.round(y-size/2d), size, size);
        graphics.flush();
    }
    Jx3Layout.Rect entryHit(int id) { return screenRectangle(hits.stream().filter(hit -> hit.entry().id()==id).findFirst().orElseThrow().hit()); }
    @Override public void tick() { if (!minecraft.isWindowActive()) cancelCraftDrag(); super.tick(); }
    @Override public boolean keyPressed(int key, int scan, int mods) {
        if (key == org.lwjgl.glfw.GLFW.GLFW_KEY_ESCAPE && pressed >= 0) { cancelCraftDrag(); return true; }
        return super.keyPressed(key, scan, mods);
    }
    @Override public void onClose() { cancelCraftDrag(); if (!Jx3DesktopScreen.closeWindow(this)) super.onClose(); }
}
