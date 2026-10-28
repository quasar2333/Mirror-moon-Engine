package com.ultimate_kevin.mirror_moon_engine.rpg.client;

import com.ultimate_kevin.mirror_moon_engine.rpg.model.Jx3BookPages;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.BookViewScreen;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Style;
import net.minecraft.util.FormattedCharSequence;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.Function;
import org.lwjgl.glfw.GLFW;

/** Original horizontal CraftReaderPanel, embedded so reading keeps the live bag menu. */
final class Jx3BookReaderDialog {
    private final Jx3Layout layout = Jx3UiSkin.layout("reader");
    private final String title;
    private final Runnable close;
    private final Function<Style, Boolean> clickStyle;
    private final List<Jx3BookPages.Page<FormattedCharSequence>> pages;
    private final List<Jx3OriginalButton> buttons = new ArrayList<>();
    private Jx3OriginalButton previous, next;
    private int left, top, first;

    Jx3BookReaderDialog(String title, BookViewScreen.BookAccess book, int width, int height,
                        Runnable close, Function<Style, Boolean> clickStyle) {
        this.title = title;
        this.close = close;
        this.clickStyle = clickStyle;
        var box = layout.rectangle("Text_HerL", 318, 355);
        int scheme = layout.number("Text_HerL", "FontScheme", 160);
        var font = Jx3UiSkin.font(scheme);
        var authored = new ArrayList<List<FormattedCharSequence>>();
        for (int index = 0; index < book.getPageCount(); index++) authored.add(font.split(book.getPage(index), half(box.width())));
        pages = Jx3BookPages.paginate(authored, Math.max(1, half(box.height()) / lineHeight()));
        resize(width, height);
    }

    private static int half(int value) { return (int) Math.round(value * .5); }
    private int lineHeight() { return Math.max(1, (int) Math.ceil(Jx3UiSkin.fontHeight(layout.number("Text_HerL", "FontScheme", 160)))); }
    void resize(int width, int height) {
        left = Math.max(0, (width - half(layout.width())) / 2);
        top = Math.max(0, (height - half(layout.height())) / 2);
        buttons.clear();
        previous = button("Btn_HerPrev", "", () -> turn(-2));
        next = button("Btn_HerNext", "", () -> turn(2));
        button("Btn_HerExit", "关闭", close);
        button("Btn_HerClose", "", close);
        updateButtons();
    }
    private Jx3OriginalButton button(String section, String label, Runnable action) {
        var box = hit(section);
        var control = new Jx3OriginalButton(box.x(), box.y(), box.width(), box.height(),
                "reader/" + section.toLowerCase(Locale.ROOT), label, layout.number(section, "NormalFont", 18), action);
        buttons.add(control);return control;
    }
    Jx3Layout.Rect hit(String section) {
        var box = layout.rectangle(section, 0, 0);
        return new Jx3Layout.Rect(left + half(box.x()), top + half(box.y()), half(box.width()), half(box.height()));
    }
    int firstPage() { return first; }
    int pageCount() { return pages.size(); }
    boolean hasPrevious() { return previous.visible; }
    boolean hasNext() { return next.visible; }
    private void updateButtons() { previous.visible = first > 0;next.visible = first + 2 < pages.size(); }
    private void turn(int delta) { first = Jx3BookPages.spread(first + delta, pages.size());updateButtons(); }

    void render(GuiGraphics g, int mx, int my, float partial) {
        g.flush();g.pose().pushPose();g.pose().translate(0, 0, 700);
        for (String section : List.of("Image_Glassmorphism_836x512_1", "Image_Bg1_836x512_1",
                "Image_Bg2_836x512_1", "Image_Bg3_836x512_1", "Image_Title_836x512_1",
                "Image_Shading_836x512_1", "Image_Shading2_836x512_1", "Image_Shading3_836x512_1")) {
            var box = hit(section);
            Jx3UiSkin.draw(g, "reader/" + section.toLowerCase(Locale.ROOT), box.x(), box.y(), box.width(), box.height());
        }
        // Init.UpdateTitle overrides the INI's scheme 2 with the source scheme 40.
        var box = hit("Text_HerTitle");var font = Jx3UiSkin.font(40);
        String heading = font.plainSubstrByWidth(title, box.width());
        g.drawString(font, heading, box.x() + (box.width() - font.width(heading)) / 2,
                box.y() + (box.height() - Jx3UiSkin.fontHeight(40)) / 2f, Jx3UiSkin.textColor(40, "", 0xFFFFFFFF), false);
        page(g, "Text_HerL", "Text_HerPNumL", first);
        page(g, "Text_HerR", "Text_HerPNumR", first + 1);
        for (var control : buttons) control.render(g, mx, my, partial);
        var style = styleAt(mx, my);
        if (style != null) g.renderComponentHoverEffect(Jx3UiSkin.font(160), style, mx, my);
        g.flush();g.pose().popPose();
    }
    private void page(GuiGraphics g, String section, String number, int index) {
        if (index >= pages.size()) return;
        var box = hit(section);int scheme = layout.number(section, "FontScheme", 160);
        var font = Jx3UiSkin.font(scheme);var lines = pages.get(index).lines();
        Jx3GuiGraphics.localScissor(g, box.x(), box.y(), box.x() + box.width(), box.y() + box.height());
        for (int row = 0; row < lines.size(); row++) g.drawString(font, lines.get(row), box.x(), box.y() + row * lineHeight(), Jx3UiSkin.textColor(scheme, "", 0xFF000000), false);
        g.disableScissor();
        text(g, number, "第" + Jx3BookPages.number(index + 1) + "页");
    }
    private void text(GuiGraphics g, String section, String value) {
        Jx3OriginalText.draw(g, layout, section, value, left, top, 0xFFFFFFFF);
    }
    private Style styleAt(double x, double y) {
        for (int column = 0; column < 2; column++) {
            int index = first + column;if (index >= pages.size()) continue;
            var box = hit(column == 0 ? "Text_HerL" : "Text_HerR");
            if (x < box.x() || x >= box.x() + box.width() || y < box.y() || y >= box.y() + box.height()) continue;
            int row = (int) ((y - box.y()) / lineHeight());var lines = pages.get(index).lines();
            if (row < lines.size()) return Jx3UiSkin.font(160).getSplitter().componentStyleAtWidth(lines.get(row), (int) (x - box.x()));
        }
        return null;
    }
    void click(double x, double y, int button) {
        for (var control : buttons) if (control.mouseClicked(x, y, button)) return;
        if (button != 0) return;
        var style = styleAt(x, y);if (style == null) return;
        var event = style.getClickEvent();
        if (event != null && event.getAction() == ClickEvent.Action.CHANGE_PAGE) {
            try {
                sourcePage(Integer.parseInt(event.getValue()) - 1);
            } catch (NumberFormatException ignored) {}
        } else clickStyle.apply(style);
    }
    void release(double x, double y, int button) { for (var control : buttons) control.mouseReleased(x, y, button); }
    void sourcePage(int source) {
        for (int index = 0; index < pages.size(); index++) if (pages.get(index).sourcePage() == source) {
            first = Jx3BookPages.spread(index, pages.size());updateButtons();break;
        }
    }
    boolean key(int key) {
        if (key == GLFW.GLFW_KEY_ESCAPE) close.run();
        else if (key == GLFW.GLFW_KEY_RIGHT || key == GLFW.GLFW_KEY_PAGE_DOWN) turn(2);
        else if (key == GLFW.GLFW_KEY_LEFT || key == GLFW.GLFW_KEY_PAGE_UP) turn(-2);
        else if (key == GLFW.GLFW_KEY_HOME) { first = 0;updateButtons(); }
        else if (key == GLFW.GLFW_KEY_END) { first = Jx3BookPages.spread(pages.size(), pages.size());updateButtons(); }
        return true;
    }
}
