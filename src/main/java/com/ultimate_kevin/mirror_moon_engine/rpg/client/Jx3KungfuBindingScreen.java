package com.ultimate_kevin.mirror_moon_engine.rpg.client;

import com.ultimate_kevin.mirror_moon_engine.rpg.model.CombatPreset;
import com.ultimate_kevin.mirror_moon_engine.rpg.model.SkillDefinition;
import com.ultimate_kevin.mirror_moon_engine.rpg.model.HudLayout;
import com.ultimate_kevin.mirror_moon_engine.rpg.model.Jx3ActionBarGeometry;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import java.util.List;
import java.util.Locale;
import java.util.stream.IntStream;

/** Original ActionBarBind: six reference presets and the independent state-page component. */
public final class Jx3KungfuBindingScreen extends Jx3ScaledScreen {
    @Override protected Jx3PopupMenu activePopup(){return menu;}

    private Jx3Layout.Rect panel;
    private Jx3PopupMenu menu;
    private Jx3ConfirmDialog confirmation;
    private List<SkillDefinition> hearts = List.of();
    private String selected = "";
    private int first, heartFirst, selectedPlan = 1, menuKind;
    private long libraryVersion, expectedRevision;
    private CombatPreset draft = CombatPreset.EMPTY;
    private final boolean fromMainbar;

    public Jx3KungfuBindingScreen() { this(false); }
    public Jx3KungfuBindingScreen(boolean fromMainbar) { super(Component.literal("战斗预设"));this.fromMainbar=fromMainbar; }
    public static boolean ready() { return Jx3UiSkin.layout("action_bind") != null && !Jx3CombatPresets.name(0).isEmpty(); }
    private static Jx3Layout source() { return Jx3UiSkin.layout("action_bind"); }
    private static int half(int value) { return (int) Math.round(value * .5); }
    @Override protected int minimumCanvasWidth() { return half(source().width()) + 4; }
    @Override protected int minimumCanvasHeight() { return half(source().height()) + 4; }
    private static boolean contains(Jx3Layout.Rect r, double x, double y) {
        return x >= r.x() && x < r.x() + r.width() && y >= r.y() && y < r.y() + r.height();
    }
    private void selectPlan(int slot) {
        selectedPlan = slot;expectedRevision = Jx3CombatPresets.revision();draft = Jx3CombatPresets.preset(slot);
        int index = IntStream.range(0, hearts.size()).filter(i -> hearts.get(i).id.equals(draft.heart())).findFirst().orElse(0);
        heartFirst = index / 4 * 4;menu = null;
    }
    @Override protected void initContents() {
        libraryVersion = RpgClient.libraryChanges;hearts = Jx3KungfuBars.learned();
        if (hearts.stream().noneMatch(heart -> heart.id.equals(selected))) {
            selected = hearts.stream().anyMatch(heart -> heart.id.equals(Jx3KungfuBars.currentId()))
                    ? Jx3KungfuBars.currentId() : hearts.stream().findFirst().map(heart -> heart.id).orElse("");
        }
        int w = half(source().width()), h = half(source().height() - (hearts.isEmpty() ? source().number("Wnd_State", "Height", 134) : 0));
        var at = source().anchor().position(width, height, w, h, 0, .5);
        int x=at.x(),y=at.y();
        if(fromMainbar){
            // ActionBarBind.Open receives the gear's absolute origin; TOP opens down, BOTTOM up.
            var hud=HudSettings.get();var window=minecraft.getWindow();
            var view=Jx3UiMetrics.viewport(window.getGuiScaledWidth(),window.getGuiScaledHeight(),hud.uiScale);
            var frame=Jx3Hud.rectangleDesign(hud,HudLayout.Part.PRIMARY,view.width(),view.height());
            var gear=Jx3ActionBars.control("Btn_setting",hud);
            x=(int)Math.round(uiViewport().local(view.screen(frame.x()+gear.x()*frame.scale())));
            y=(int)Math.round(uiViewport().local(view.screen(frame.y()+gear.y()*frame.scale())));
            if(!Jx3ActionBarGeometry.top(hud))y-=h;
        }
        panel = new Jx3Layout.Rect(Math.max(0, Math.min(width - w, x)), Math.max(0, Math.min(height - h, y)), w, h);
        first = Math.max(0, Math.min(first, Math.max(0, hearts.size() - 4)));
        confirmation = null;selectPlan(selectedPlan);
    }
    private Jx3Layout.Rect part(String section) {
        var sprite = Jx3UiSkin.sprite("action_bind/" + section.toLowerCase(Locale.ROOT));
        var r = source().rectangle(section, sprite == null ? 0 : sprite.width, sprite == null ? 0 : sprite.height);
        return new Jx3Layout.Rect(panel.x() + half(r.x()), panel.y() + half(r.y()), half(r.width()), half(r.height()));
    }
    private static Jx3Layout.Rect shift(Jx3Layout.Rect r, int x) { return new Jx3Layout.Rect(r.x() + x, r.y(), r.width(), r.height()); }
    private Jx3Layout.Rect closeBox() { return part("Btn_Close"); }
    private Jx3Layout.Rect heartBox(int index) { return shift(part("Box_State1"), half((index - first) * 39)); }
    private Jx3Layout.Rect planHeartBox(int index) { return shift(part("Box_Kungfu1"), half((index - heartFirst) * 39)); }
    private Jx3Layout.Rect planBox(int index) { return shift(part("Handle_TypeMode"), half((index - 1) * 23)); }
    private Jx3Layout.Rect talentBox(int index) { return shift(part("Handle_CT1"), half(index * 23)); }
    private void image(GuiGraphics g, String section) {
        var r = part(section);Jx3UiSkin.draw(g, "action_bind/" + section.toLowerCase(Locale.ROOT), r.x(), r.y(), r.width(), r.height());
    }
    private void imageAt(GuiGraphics g, String section, Jx3Layout.Rect box) {
        var base = part(section);Jx3UiSkin.draw(g, "action_bind/" + section.toLowerCase(Locale.ROOT), box.x(), box.y(), base.width(), base.height());
    }
    private void text(GuiGraphics g, String section, String value) { textAt(g, section, value, part(section)); }
    private void textAt(GuiGraphics g, String section, String value, Jx3Layout.Rect r) {
        Jx3OriginalText.drawBox(g, source(), section, value, r.x(), r.y(), r.width(), r.height(), 0xFFE4DEC9);
    }
    private void button(GuiGraphics g, String section, int mx, int my, boolean enabled) {
        var r = part(section);Jx3UiSkin.drawState(g, "action_bind/" + section.toLowerCase(Locale.ROOT), !enabled ? "disabled" : contains(r, mx, my) ? "hover" : "normal", r.x(), r.y(), r.width(), r.height());
    }
    private boolean talentAvailable(int number) {
        if (number == 0) return true;
        var stats=RpgClient.state.getAsJsonObject("stats");
        int required=RpgClient.state.has("talentPlanLevel")?RpgClient.state.get("talentPlanLevel").getAsInt():80;
        return number>=1&&number<=5&&!draft.heart().isEmpty()&&stats!=null&&stats.get("level").getAsInt()>=required;
    }
    private void updateDraft(String heart, Integer equipment, Integer talent, Integer page, Integer name) {
        draft = new CombatPreset(heart == null ? draft.heart() : heart, equipment == null ? draft.equipment() : equipment,
                talent == null ? draft.talent() : talent, page == null ? draft.page() : page, name == null ? draft.name() : name);
    }
    private void popup(int kind, String section, List<String> labels) {
        var at = part(section);menuKind = kind;
        menu = new Jx3PopupMenu(labels, at.x(), at.y(), at.width(), true, width, height);
    }
    private static List<String> pageNames() { return List.of(Jx3CombatPresets.pageName(1), Jx3CombatPresets.pageName(2), Jx3CombatPresets.pageName(3), Jx3CombatPresets.pageName(4), Jx3CombatPresets.pageName(5), Jx3CombatPresets.pageName(0)); }

    @Override protected void renderContents(GuiGraphics g, int mx, int my, float partial) {
        for (String section : List.of("Image_Bg_248x312", "Image_Bg_Title_248x312", "Image_Bg_248x312_Ornament", "Image_TextureL_248x312", "Image_TextureR_248x312")) image(g, section);
        text(g, "Text_Title", "战斗预设");text(g, "Text_New_2", "方案");
        for (int n = 1; n <= 6; n++) {
            var box = planBox(n);String prefix = Jx3CombatPresets.preset(n).heart().isEmpty() ? "Image_TypeEmpty_" : "Image_Type_";
            imageAt(g, prefix + (selectedPlan == n ? "Select" : contains(box, mx, my) ? "On" : "Normal"), box);
            var label = part("Text_Type");textAt(g, "Text_Type", Integer.toString(n), shift(label, half((n - 1) * 23)));
        }
        image(g, "Image_ChoiceNameBg");image(g, "Image_BtnScheme1");text(g, "Text_ChoiceNameTitle", "命名");text(g, "Text_ChoiceName", Jx3CombatPresets.name(draft.name()));
        text(g, "Text_XinFa", "心法");SkillDefinition hovered = null;
        for (int index = heartFirst; index < Math.min(hearts.size(), heartFirst + 4); index++) {
            var heart = hearts.get(index);var box = planHeartBox(index);SkillIcons.draw(g, heart, box.x(), box.y(), box.width());
            if (heart.id.equals(draft.heart())) Jx3UiSkin.draw(g, "actionbar/slot_border", box.x(), box.y(), box.width(), box.height());
            if (contains(box, mx, my)) hovered = heart;
        }
        if (hearts.size() > 4) {button(g, "Btn_Pre", mx, my, heartFirst > 0);button(g, "Btn_Next", mx, my, heartFirst + 4 < hearts.size());}
        text(g, "Text_QixueCLTitle", "武学");
        for (int index = 0; index < 6; index++) {
            int number = index == 5 ? 0 : index + 1;var box = talentBox(index);boolean available = talentAvailable(number);
            imageAt(g, !available ? "Image_CL1Disable" : draft.talent() == number ? "Image_CL1Down" : contains(box, mx, my) ? "Image_CL1Over" : "Image_CL1Normal", box);
            textAt(g, "Text_CT1", number == 0 ? "\\" : Integer.toString(number), shift(part("Text_CT1"), half(index * 23)));
        }
        text(g, "Text_Equipment", "装备");
        for (int n : new int[]{1,2,3,4,0}) {
            var box = part("CheckBox_PageNum" + n);Jx3UiSkin.drawState(g, "action_bind/checkbox_pagenum" + n,
                    draft.equipment() == n ? "checked" : contains(box, mx, my) ? "hover" : "normal", box.x(), box.y(), box.width(), box.height());
            text(g, "Text_PageNum" + n, n == 0 ? "\\" : Integer.toString(n));
        }
        image(g, "Image_ShortcutsBg");var arrow = part("Image_Shortcuts");
        Jx3UiSkin.draw(g, draft.heart().isEmpty()?"action_bind/image_shortcuts_disabled":contains(part("Handle_Shortcuts"), mx, my) ? "action_bind/image_shortcuts_hover" : "action_bind/image_shortcuts", arrow.x(), arrow.y(), arrow.width(), arrow.height());
        text(g, "Text_ShortcutsTitle", "快捷栏");text(g, "Text_ShortcutsClass", Jx3CombatPresets.pageName(draft.heart().isEmpty()?0:draft.page()));
        button(g, "Btn_Save", mx, my, true);text(g, "Text_Save", "保存");button(g, "Btn_Delete", mx, my, !Jx3CombatPresets.preset(selectedPlan).empty());text(g, "Text_Delete", "删除");
        if (!hearts.isEmpty()) {
            for (String section : List.of("Image_Bg_248x98", "Image_Bg_Title_248x98", "Image_Bg_248x98_Ornament", "Image_TextureL_248x98", "Image_TextureR_248x98")) image(g, section);
            text(g, "Text_Title_0", "状态预设");text(g, "Text_State", "状态");
            for (int index = first; index < Math.min(hearts.size(), first + 4); index++) {
                var heart = hearts.get(index);var box = heartBox(index);SkillIcons.draw(g, heart, box.x(), box.y(), box.width());
                if (heart.id.equals(selected)) Jx3UiSkin.draw(g, "actionbar/slot_border", box.x(), box.y(), box.width(), box.height());
                if (contains(box, mx, my)) hovered = heart;
            }
            image(g, "Image_ShortcutsBg1");arrow = part("Image_Shortcuts2");
            Jx3UiSkin.draw(g, contains(part("Handle_Shortcuts2"), mx, my) ? "action_bind/image_shortcuts2_hover" : "action_bind/image_shortcuts2", arrow.x(), arrow.y(), arrow.width(), arrow.height());
            int page = hearts.stream().filter(heart -> heart.id.equals(selected)).findFirst().map(Jx3KungfuBars::page).orElse(0);
            text(g, "Text_ShortcutsClass2", Jx3CombatPresets.pageName(page));text(g, "Text_ShortcutsTitle2", "快捷栏");
        }
        button(g, "Btn_Close", mx, my, true);
        if (confirmation != null) confirmation.render(g, mx, my, partial);
        else if (menu != null) menu.render(g, mx, my);
        else if (hovered != null) Jx3Tooltip.skill(g, Jx3UiSkin.font(18), List.of(Component.literal(hovered.name)), mx, my, "bind-heart:" + hovered.id);
    }
    @Override protected boolean clickContents(double x, double y, int button) {
        if (confirmation != null) {confirmation.click(x, y, button);return true;}
        if (menu != null) {
            int row = menu.itemAt(x, y);menu = null;
            if (button == 0 && row >= 0) {
                int page = row < 5 ? row + 1 : 0;
                if (menuKind == 1) updateDraft(null, null, null, null, row);
                else if (menuKind == 2) updateDraft(null, null, null, page, null);
                else hearts.stream().filter(heart -> heart.id.equals(selected)).findFirst().ifPresent(heart -> Jx3KungfuBars.bind(heart, page));
            }
            return true;
        }
        if (button == 0 && contains(closeBox(), x, y)) {onClose();return true;}
        if (!contains(panel, x, y)) {if (button == 0) {onClose();return true;}return false;}
        if (button != 0) return true;
        for (int n = 1; n <= 6; n++) if (contains(planBox(n), x, y)) {selectPlan(n);return true;}
        if (contains(part("Btn_Save"), x, y)) {Jx3CombatPresets.save(selectedPlan, expectedRevision, draft);return true;}
        if (contains(part("Btn_Delete"), x, y) && !Jx3CombatPresets.preset(selectedPlan).empty()) {
            long revision = expectedRevision;int slot = selectedPlan;
            String message = Jx3UiSkin.presetText("ACTION_BAR_BING_CLEAR_SURE").replace("<D0>", Integer.toString(slot));
            confirmation = new Jx3ConfirmDialog(message, width, height, () -> {confirmation = null;Jx3CombatPresets.save(slot, revision, CombatPreset.EMPTY);}, () -> confirmation = null);return true;
        }
        if (contains(part("Handle_ItemChoiceName"), x, y)) {popup(1, "Handle_ItemChoiceName", IntStream.range(0,6).mapToObj(Jx3CombatPresets::name).toList());return true;}
        for (int index = heartFirst; index < Math.min(hearts.size(), heartFirst + 4); index++) if (contains(planHeartBox(index), x, y)) {updateDraft(hearts.get(index).id, null, null, null, null);return true;}
        if (hearts.size() > 4 && contains(part("Btn_Pre"), x, y)) {heartFirst = Math.max(0, heartFirst - 4);return true;}
        if (hearts.size() > 4 && contains(part("Btn_Next"), x, y)) {if (heartFirst + 4 < hearts.size()) heartFirst += 4;return true;}
        for (int index = 0; index < 6; index++) if (contains(talentBox(index), x, y)) {int n = index == 5 ? 0 : index + 1;if (talentAvailable(n)) updateDraft(null, null, n, null, null);return true;}
        for (int n : new int[]{1,2,3,4,0}) if (contains(part("CheckBox_PageNum" + n), x, y)) {updateDraft(null, n, null, null, null);return true;}
        if (contains(part("Handle_Shortcuts"), x, y) && !draft.heart().isEmpty()) {popup(2, "Handle_Shortcuts", pageNames());return true;}
        for (int index = first; index < Math.min(hearts.size(), first + 4); index++) if (contains(heartBox(index), x, y)) {selected = hearts.get(index).id;return true;}
        if (!selected.isEmpty() && contains(part("Handle_Shortcuts2"), x, y)) popup(3, "Handle_Shortcuts2", pageNames());
        return true;
    }
    @Override protected boolean releaseContents(double x, double y, int button) {if (confirmation != null) {confirmation.release(x,y,button);return true;}return super.releaseContents(x,y,button);}
    @Override protected boolean scrollContents(double x, double y, double amount) {
        if (menu != null || confirmation != null || hearts.isEmpty() || !contains(part("Wnd_State"), x, y)) return false;
        first = Math.max(0, Math.min(Math.max(0, hearts.size() - 4), first - (int) Math.signum(amount)));return true;
    }
    @Override public boolean keyPressed(int key, int scan, int mods) {if (confirmation != null) return confirmation.key(key);return super.keyPressed(key,scan,mods);}
    @Override public void tick() {
        if (!RpgClient.connected()) {onClose();return;}
        var ids = Jx3KungfuBars.learned().stream().map(heart -> heart.id).toList();
        if (libraryVersion != RpgClient.libraryChanges || !ids.equals(hearts.stream().map(heart -> heart.id).toList())) initContents();
        else if (Jx3CombatPresets.revision() != expectedRevision) selectPlan(selectedPlan);
    }
    @Override public boolean isPauseScreen() { return false; }
    Jx3Layout.Rect pageControlHit() { return screenRectangle(part("Handle_Shortcuts2")); }
    Jx3Layout.Rect closeHit() { return screenRectangle(closeBox()); }
    Jx3Layout.Rect pageChoiceHit(int row) {var g = menu.geometry();return screenRectangle(new Jx3Layout.Rect(g.x() + g.padding(), g.itemY(row), g.itemWidth(), g.rowHeight()));}
    Jx3Layout.Rect heartHit(String id) {return screenRectangle(heartBox(hearts.indexOf(hearts.stream().filter(heart -> heart.id.equals(id)).findFirst().orElseThrow())));}
    Jx3Layout.Rect planHit(int n) {return screenRectangle(planBox(n));}
    Jx3Layout.Rect planHeartHit(String id) {return screenRectangle(planHeartBox(hearts.indexOf(hearts.stream().filter(h -> h.id.equals(id)).findFirst().orElseThrow())));}
    Jx3Layout.Rect equipmentHit(int n) {return screenRectangle(part("CheckBox_PageNum" + n));}
    Jx3Layout.Rect talentHit(int n) {return screenRectangle(talentBox(n == 0 ? 5 : n - 1));}
    Jx3Layout.Rect nameHit() {return screenRectangle(part("Handle_ItemChoiceName"));}
    Jx3Layout.Rect presetPageHit() {return screenRectangle(part("Handle_Shortcuts"));}
    Jx3Layout.Rect saveHit() {return screenRectangle(part("Btn_Save"));}
    Jx3Layout.Rect deleteHit() {return screenRectangle(part("Btn_Delete"));}
    Jx3Layout.Rect confirmHit(boolean yes) {return screenRectangle(confirmation.button(yes));}
    CombatPreset draft() {return draft;}
}
