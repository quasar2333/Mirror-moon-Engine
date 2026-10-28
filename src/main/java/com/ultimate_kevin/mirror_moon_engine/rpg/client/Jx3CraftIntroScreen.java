package com.ultimate_kevin.mirror_moon_engine.rpg.client;

import com.ultimate_kevin.mirror_moon_engine.rpg.model.Jx3CraftGuideCatalog;
import com.ultimate_kevin.mirror_moon_engine.rpg.model.Jx3GuideText;
import com.ultimate_kevin.mirror_moon_engine.rpg.runtime.RpgDesktopMenu;
import net.minecraft.client.gui.GuiGraphics;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/** CraftIntroduce's read-only browser, hosted as an independent normal desktop window. */
public final class Jx3CraftIntroScreen extends Jx3OriginalPanelScreen {
    private final Jx3CraftGuideCatalog catalog = Jx3LifeCraftCatalog.guide();
    private final Map<Integer, Jx3GuideText.Flow> descriptions = new HashMap<>();
    private Jx3CraftGuideCatalog.Entry selected, previous;
    private List<Jx3CraftGuideCatalog.Entry> oldCategory = List.of();
    private int category = 1, queuedCategory, queuedSelection, oldSelection, direction;
    private long changedAt, categoryAt;
    private boolean positioned, dragging;
    private double grabX, grabY;
    private Jx3OriginalButton back, next;

    public Jx3CraftIntroScreen() {
        super("craft_intro", "生活技艺", null);
        if (catalog == null) throw new IllegalStateException("原技艺介绍未加载");
        selected = catalog.category(category).get(0); changedAt = System.nanoTime();
    }
    static void open() {
        if (net.minecraft.client.Minecraft.getInstance().screen instanceof Jx3DesktopScreen<?> desktop)
            desktop.show(RpgDesktopMenu.CRAFT_INTRO);
    }
    private Jx3Layout.Rect panel() { return new Jx3Layout.Rect(left, top, half(original.width()), half(original.height())); }
    boolean desktopContains(double x, double y) { return panel().contains(viewport.local(x), viewport.local(y)); }
    Jx3Layout.Rect desktopBounds() { return screenRectangle(panel()); }
    Jx3Layout.Rect controlHit(String name) { return screenRectangle(rect(name)); }
    int selectedId() { return selected.id(); }
    int categoryId() { return category; }
    private static double elapsed(long start) { return (System.nanoTime() - start) / 1_000_000d; }
    private static double fraction(double elapsed, double duration) { return Math.max(0, Math.min(1, elapsed / duration)); }

    @Override protected void initContents() {
        if (!positioned) {
            left = (width - half(original.width())) / 2;
            top = (height - half(original.height())) / 2 - half(50);
            positioned = true;
        }
        left = Math.max(0, Math.min(width - panel().width(), left));
        top = Math.max(0, Math.min(height - panel().height(), top));
        dragging = false;
        button("Btn_Close", "", this::onClose);
        back = button("Btn_Left", "", () -> changeCategory(category - 1, 0));
        next = button("Btn_Right", "", () -> changeCategory(category + 1, 0));
        var ok = rect("Btn_OK");
        addRenderableWidget(Jx3OriginalButton.template(original, skin, "Btn_OK", "Text_BtnOk",
                ok.x(), ok.y(), catalog.strings().get("STR_I_KNOW"), this::onClose));
        updateButtons();
    }
    private void updateButtons() { back.active = queuedCategory == 0 && category > 1; next.active = queuedCategory == 0 && category < 3; }
    private void select(Jx3CraftGuideCatalog.Entry entry) {
        if (entry == null || entry.id() == selected.id()) return;
        previous = selected; selected = entry; changedAt = System.nanoTime();
        Jx3Tooltip.dismiss();
    }
    private void changeCategory(int value, int id) {
        if (value < 1 || value > 3 || queuedCategory != 0 || categoryAt != 0 && elapsed(categoryAt) < 400) return;
        if (value == category) { select(catalog.entry(id)); return; }
        oldCategory = catalog.category(category); oldSelection = selected.id();
        queuedCategory = value; queuedSelection = id; direction = Integer.signum(value - category);
        categoryAt = System.nanoTime(); updateButtons(); Jx3Tooltip.dismiss();
    }
    @Override public void tick() {
        if (queuedCategory != 0 && elapsed(categoryAt) >= 100) {
            category = queuedCategory; queuedCategory = 0;
            select(queuedSelection == 0 ? catalog.category(category).get(0) : catalog.entry(queuedSelection));
            updateButtons();
        }
        if (!minecraft.isWindowActive()) dragging = false;
        super.tick();
    }
    private void sprite(GuiGraphics g, String alias, String section, float dx, float dy, int alpha) {
        var r = rect(section); var source = Jx3UiSkin.sprite(alias);
        Jx3OriginalImage.draw(g, alias, original.number(section, "ImageType", 0), alpha,
                r.x() + dx, r.y() + dy, r.width() > 0 ? r.width() : source.width * .5f,
                r.height() > 0 ? r.height() : source.height * .5f, .5f);
    }
    private void sprite(GuiGraphics g, String section) {
        sprite(g, skin + "/" + section.toLowerCase(Locale.ROOT), section, 0, 0, original.number(section, "Alpha", 255));
    }
    private Jx3Layout.Rect entryRect(List<Jx3CraftGuideCatalog.Entry> entries, int index) {
        var area = rect("Handle_CraftMods"); int width = original.number("Handle_CraftMod", "Width", 93);
        // HandleType3/HAlign1 centers the entire row; preserve half-pixel source offsets.
        int x = area.x() + (int)Math.round((area.width() * 2 - entries.size() * width) * .25 + index * width * .5);
        return new Jx3Layout.Rect(x, area.y(), half(width), half(original.number("Handle_CraftMod", "Height", 100)));
    }
    Jx3Layout.Rect entryHit(int id) {
        var entries = catalog.category(category);
        for (int i = 0; i < entries.size(); i++) if (entries.get(i).id() == id) return screenRectangle(entryRect(entries, i));
        throw new IllegalArgumentException("当前分类无此技艺");
    }
    private void row(GuiGraphics g, List<Jx3CraftGuideCatalog.Entry> entries, int selectedId, float offset, int mx, int my) {
        var template = rect("Handle_CraftMod");
        for (int i = 0; i < entries.size(); i++) {
            var entry = entries.get(i); var r = entryRect(entries, i);
            float dx = r.x() - template.x() + offset;
            sprite(g, entry.icon(), "Image_Icon", dx, 0, 255);
            if (entry.id() == selectedId) sprite(g, "craft_intro/image_clight2", "Image_CLight2", dx, 0, 255);
            if (entry.id() == selectedId || offset == 0 && r.contains(mx, my))
                sprite(g, "craft_intro/image_clight", "Image_CLight", dx, 0, 255);
            sprite(g, entry.nameSprite(), "Image_Name", dx, 0, 255);
        }
    }
    @Override protected void renderContents(GuiGraphics g, int mx, int my, float partial) {
        // The source glass/background use independent image types, including original nine-slicing.
        for (String section : original.names())
            if (original.value(section, "._WndType", "").equals("Image")
                    && original.value(section, "._Parent", "").startsWith("Handle_Bg_")) sprite(g, section);
        label(g, "Text_PanelTitle_770x510", Jx3UiSkin.originalText("STR_GM_BUGCRAFT", "生活技艺"));
        sprite(g, "Image_themeAni_Bg");
        double age = elapsed(changedAt);
        int themeAlpha = previous == null ? (int)Math.round(255 * fraction(age, 500)) : (int)Math.round(80 + 175 * fraction(age - 200, 500));
        sprite(g, selected.background(), "Image_theme", 0, 0, themeAlpha);
        if (previous != null && age < 300) sprite(g, previous.background(), "Image_theme", 0, 0, (int)Math.round(255 * (1 - age / 300)));
        sprite(g, "Image_NameTitle_Bg");
        sprite(g, selected.title(), "Image_NameTitle", 0, 0, (int)Math.round(255 * fraction(age - (previous == null ? 0 : 200), 500)));
        sprite(g, "Image_TypeBg"); sprite(g, "Image_TypeBg1");
        sprite(g, selected.category(), "Image_Type", 0, 0, 255);
        var area = rect("Handle_CraftArea");
        Jx3GuiGraphics.localScissor(g, area.x(), area.y(), area.x() + area.width(), area.y() + area.height());
        double sliding = categoryAt == 0 ? 1 : fraction(elapsed(categoryAt) - 100, 300);
        if (queuedCategory != 0) row(g, oldCategory, oldSelection, 0, -1, -1);
        else {
            if (sliding < 1) row(g, oldCategory, oldSelection, (float)(-direction * area.width() * sliding), -1, -1);
            row(g, catalog.category(category), selected.id(), (float)(direction * area.width() * (1 - sliding)), mx, my);
        }
        g.disableScissor();
        var details = rect("Handle_IntroduceArea");
        double slide = Math.min(1, age / 500);
        float dx = (float)(details.width() * (slide >= 1 ? 0 : Math.pow(2, -10 * slide)));
        Jx3GuiGraphics.localScissor(g, details.x(), details.y(), details.x() + details.width(), details.y() + details.height());
        g.pose().pushPose(); g.pose().translate(dx, 0, 0);
        for (String section : List.of("Image_TypeBg1_0!", "Image_Separate1", "Image_Separate2")) sprite(g, section);
        label(g, "Text_Title", catalog.strings().get("STR_TITLE"));
        label(g, "Text_ProductTitle", catalog.strings().get("STR_PRODUCT"));
        label(g, "Text_AboutTitle", catalog.strings().get("STR_SKILL"));
        var description = descriptions.computeIfAbsent(selected.id(), ignored -> Jx3GuideText.flow(
                Jx3GuideText.parse(selected.description()), rect("Handle_Text").width(), new Jx3GuideText.Metrics() {
                    public double width(int font, String value) { return Jx3UiSkin.font(font).getSplitter().stringWidth(value); }
                    public double height(int font) { return Jx3UiSkin.fontHeight(font); }
                }));
        var text = rect("Handle_Text");
        for (var run : description.runs()) g.drawString(Jx3UiSkin.font(run.font()), run.text(), text.x() + run.x(), text.y() + run.y(), Jx3UiSkin.textColor(run.font(), "", 0xFFFFFFFF), false);
        String tooltip = "";
        var productTemplate = rect("Handle_ProductMod");
        for (int i = 0; i < selected.products().size(); i++) {
            var product = selected.products().get(i); int x = i % 3 * half(74), y = i / 3 * half(69);
            sprite(g, "craft_intro/image_productbg", "Image_ProductBg", x, y, 255);
            sprite(g, product.sprite(), "Image_Product", x, y, 255);
            Jx3OriginalText.draw(g, original, "Text_materialName", product.name(), left + x, top + y, 0xFFFFFFFF);
            if (dx == 0 && new Jx3Layout.Rect(productTemplate.x() + x, productTemplate.y() + y, half(74), half(69)).contains(mx, my)) tooltip = product.description();
        }
        var related = catalog.related(selected);
        if (related != null) {
            sprite(g, related.icon(), "Image_Icon1", 0, 0, 255);
            sprite(g, related.nameSprite(), "Image_AName", 0, 0, 255);
            if (dx == 0 && rect("Handle_About").contains(mx, my)) sprite(g, "Image_ALight");
        }
        g.flush(); g.pose().popPose(); g.disableScissor();
        super.renderContents(g, mx, my, partial);
        if (!tooltip.isEmpty()) Jx3HelpTooltip.render(g, tooltip, mx, my, 150);
    }
    @Override protected boolean clickContents(double x, double y, int button) {
        if (super.clickContents(x, y, button)) return true;
        if (button == 0 && queuedCategory == 0 && (categoryAt == 0 || elapsed(categoryAt) >= 400)) {
            var entries = catalog.category(category);
            for (int i = 0; i < entries.size(); i++) if (entryRect(entries, i).contains(x, y)) { select(entries.get(i)); return true; }
            var related = catalog.related(selected);
            if (related != null && elapsed(changedAt) >= 500 && rect("Handle_About").contains(x, y)) {
                changeCategory(related.type(), related.id()); return true;
            }
        }
        if (button == 0 && new Jx3Layout.Rect(left, top, half(original.number(original.root(), "DragAreaWidth", 772)), half(80)).contains(x, y)) {
            dragging = true; grabX = x - left; grabY = y - top;
        }
        return panel().contains(x, y);
    }
    @Override protected boolean dragContents(double x, double y, int button, double dx, double dy) {
        if (!dragging || button != 0) return super.dragContents(x, y, button, dx, dy);
        left = (int)Math.round(x - grabX); top = (int)Math.round(y - grabY);
        clearWidgets(); initContents(); dragging = true; return true;
    }
    @Override protected boolean releaseContents(double x, double y, int button) {
        if (button == 0 && dragging) { dragging = false; return true; }
        return super.releaseContents(x, y, button);
    }
    @Override public void onClose() { if (!Jx3DesktopScreen.closeWindow(this)) super.onClose(); }
}
