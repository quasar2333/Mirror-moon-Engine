package com.ultimate_kevin.mirror_moon_engine.rpg.client;

import com.ultimate_kevin.mirror_moon_engine.rpg.model.HudLayout;
import com.ultimate_kevin.mirror_moon_engine.rpg.model.SkillDefinition;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import java.util.ArrayList;
import java.util.List;

/** KungFuPanel.ini's school groups and two-column Handle_Box list. */
public final class Jx3KungfuPopupScreen extends Jx3ScaledScreen {
    private record Group(String title, int y) {}
    private record Cell(SkillDefinition heart, Jx3Layout.Rect box, Jx3Layout.Rect icon) {}
    private final List<Group> groups = new ArrayList<>();
    private final List<Cell> cells = new ArrayList<>();
    private Jx3Layout.Rect panel;
    private int contentHeight, scroll;
    private long libraryVersion;
    private List<String> identities = List.of();
    private List<Integer> plans = List.of();
    private long presetRevision;

    public Jx3KungfuPopupScreen() { super(Component.literal("心法")); }
    public static boolean ready() { return Jx3UiSkin.layout("kungfu_popup") != null; }
    private static Jx3Layout source() { return Jx3UiSkin.layout("kungfu_popup"); }
    private static int half(int value) { return (int) Math.round(value * .5); }
    private static boolean contains(Jx3Layout.Rect r, double x, double y) {
        return x >= r.x() && x < r.x() + r.width() && y >= r.y() && y < r.y() + r.height();
    }

    @Override protected void initContents() {
        groups.clear();cells.clear();
        libraryVersion=RpgClient.libraryChanges;
        var learned = Jx3KungfuBars.learned();
        plans=Jx3CombatPresets.available();presetRevision=Jx3CombatPresets.revision();
        identities = learned.stream().map(heart -> heart.id).toList();
        int panelWidth = half(plans.isEmpty()?source().number("WndFlexContainer_Total", "Width", 131):source().number("WndFlex_PlanList","Width",135));
        int cellWidth = half(source().number("Handle_Box", "Width", 62));
        int cellHeight = half(source().number("Handle_Box", "Height", 67));
        int columns = Math.max(1, half(source().number("FlexHandle_Kungfu", "Width", 130)) / cellWidth);
        int headerHeight = half(source().number("WndTitle", "Height", 27));
        int padding = half(source().number("FlexHandle_Kungfu", "FlexPaddingLeft", 2));
        int cursor = half(source().number("WndFlexContainer_KfModeList", "FlexPaddingTop", 4));
        if(!plans.isEmpty())cursor+=half(source().number("WndFlex_PlanList","Height",35));
        var icon = source().rectangle("Box_Kf", 46, 46);
        for (boolean school : List.of(true, false)) {
            var members = learned.stream().filter(heart -> (heart.ui.schoolId > 0 && heart.ui.schoolId != 999) == school).toList();
            if (members.isEmpty()) continue;
            groups.add(new Group(school ? "门派" : "江湖", cursor));
            cursor += headerHeight;
            for (int index = 0; index < members.size(); index++) {
                int x = padding + index % columns * cellWidth;
                int y = cursor + index / columns * cellHeight;
                cells.add(new Cell(members.get(index), new Jx3Layout.Rect(x, y, cellWidth, cellHeight),
                        new Jx3Layout.Rect(x + half(icon.x()), y + half(icon.y()), half(icon.width()), half(icon.height()))));
            }
            cursor += ((members.size() + columns - 1) / columns) * cellHeight;
        }
        contentHeight = cursor + half(10);
        int h = Math.min(Math.max(1, height - 8), contentHeight);
        var frame = Jx3Hud.rectangleDesign(HudSettings.get(), HudLayout.Part.PRIMARY, width, height);
        boolean top = com.ultimate_kevin.mirror_moon_engine.rpg.model.Jx3ActionBarGeometry.top(HudSettings.get());
        int y = top ? frame.y() + half(75) : frame.y() + frame.height() - half(65) - h;
        panel = new Jx3Layout.Rect(Math.max(0, Math.min(width - panelWidth, frame.x())),
                Math.max(0, Math.min(height - h, y)), panelWidth, h);
        scroll = Math.max(0, Math.min(scroll, Math.max(0, contentHeight - panel.height())));
    }

    private Jx3Layout.Rect placed(Jx3Layout.Rect box) {
        return new Jx3Layout.Rect(panel.x() + box.x(), panel.y() + box.y() - scroll, box.width(), box.height());
    }
    private Jx3Layout.Rect planBox(int index){return placed(new Jx3Layout.Rect(half(source().number("WndFlex_PlanList","FlexPaddingLeft",4))+half(index*source().number("Button_Plan","Width",21)),0,
            half(source().number("Button_Plan","Width",21)),half(source().number("Button_Plan","Height",19))));}

    @Override protected void renderContents(GuiGraphics g, int mx, int my, float partial) {
        g.pose().pushPose();g.pose().translate(0, 0, 500);
        Jx3UiSkin.draw(g, "kungfu_popup/image_kfbg", panel.x(), panel.y(), panel.width(), panel.height());
        Jx3GuiGraphics.localScissor(g,panel.x(),panel.y(),panel.x()+panel.width(),panel.y()+panel.height());
        int hoveredPlan=0;
        for(int index=0;index<plans.size();index++){
            var box=planBox(index);boolean over=contains(panel,mx,my)&&contains(box,mx,my);
            int imageSize=half(source().number("Button_Plan","ImageWidth",18));
            Jx3UiSkin.drawState(g,"kungfu_popup/button_plan",!Jx3CombatPresets.talentFailure(plans.get(index)).isEmpty()?"disabled":over?"hover":"normal",box.x(),box.y(),imageSize,imageSize);
            Jx3OriginalText.drawBox(g,source(),"Text_Plan",Integer.toString(plans.get(index)),box.x(),box.y(),imageSize,imageSize,0xFFE4DEC9);
            if(over)hoveredPlan=plans.get(index);
        }
        for (var group : groups) {
            int y = panel.y() + group.y() - scroll;
            Jx3OriginalText.drawBox(g, source(), "Text_School", group.title(), panel.x(), y,
                    half(source().number("Text_School", "Width", 132)), half(source().number("Text_School", "Height", 27)), 0xFFE4DEC9);
            for (String section : List.of("Image_LineR", "Image_LineR_1")) {
                var line = source().rectangle(section, 38, 7);
                Jx3UiSkin.draw(g, "kungfu_popup/" + section.toLowerCase(java.util.Locale.ROOT),
                        panel.x() + half(line.x()), y + half(line.y()), half(line.width()), half(line.height()));
            }
        }
        Cell hovered = null;
        for (var cell : cells) {
            var icon = placed(cell.icon());
            if (icon.y() + icon.height() < panel.y() || icon.y() >= panel.y() + panel.height()) continue;
            SkillIcons.draw(g, cell.heart(), icon.x(), icon.y(), icon.width());
            var status = Jx3KungfuBars.state(cell.heart());
            if (status != null) {
                double cooldown = Math.max(0, status.get("cooldown").getAsDouble()
                        - (System.nanoTime() - RpgClient.stateReceived) / 50_000_000d);
                if (cooldown > 0) RpgHud.radial(g, icon.x(), icon.y(), icon.width(),
                        cooldown / Math.max(1, cell.heart().cooldownTicks), 0xBB000000);
            }
            if (!cell.heart().id.equals(Jx3KungfuBars.currentId()) && !Jx3KungfuBars.failure(cell.heart()).isEmpty())
                g.fill(icon.x(), icon.y(), icon.x() + icon.width(), icon.y() + icon.height(), 0x88000000);
            if (RpgClient.state.getAsJsonObject("stats").get("level").getAsInt() < cell.heart().growth.minimumLevel) {
                var lock=source().rectangle("Image_lock",60,60);var box=placed(cell.box());
                Jx3UiSkin.draw(g,"kungfu_popup/image_lock",box.x()+half(lock.x()),box.y()+half(lock.y()),half(lock.width()),half(lock.height()));
            }
            if (contains(panel, mx, my) && contains(icon, mx, my)) hovered = cell;
        }
        g.disableScissor();g.pose().popPose();
        if(hoveredPlan>0){var preset=Jx3CombatPresets.preset(hoveredPlan);var heart=RpgClient.LIBRARY.get(preset.heart());
            var lines=new ArrayList<Component>();lines.add(Component.literal(Jx3CombatPresets.name(preset.name())));lines.add(Component.literal(heart==null?preset.heart():heart.name));
            if(Jx3CombatPresets.talentCost(hoveredPlan)>0)lines.add(Component.literal("修为 "+Jx3CombatPresets.talentCost(hoveredPlan)));
            if(!Jx3CombatPresets.talentFailure(hoveredPlan).isEmpty())lines.add(Component.literal(Jx3CombatPresets.talentFailure(hoveredPlan)));
            Jx3Tooltip.skill(g,Jx3UiSkin.font(18),lines,mx,my,"combat-preset:"+hoveredPlan);
        }else if (hovered != null) {
            var lines = new ArrayList<Component>();lines.add(Component.literal(hovered.heart().name));
            String failure = Jx3KungfuBars.failure(hovered.heart());
            if (!failure.isEmpty()) lines.add(Component.literal(failure));
            Jx3Tooltip.skill(g, Jx3UiSkin.font(18), lines, mx, my, "mainbar-heart:" + hovered.heart().id);
        }
    }

    @Override protected boolean clickContents(double x, double y, int button) {
        if (!contains(panel, x, y)) {
            if (button == 0) { onClose(); return true; }
            return false;
        }
        if(button==0)for(int index=0;index<plans.size();index++)if(contains(planBox(index),x,y)){Jx3CombatPresets.apply(plans.get(index));onClose();return true;}
        if (button == 0) for (var cell : cells) if (contains(placed(cell.icon()), x, y)) {
            if (cell.heart().id.equals(Jx3KungfuBars.currentId())) onClose();
            else if (Jx3KungfuBars.failure(cell.heart()).isEmpty()) { Jx3KungfuBars.activate(cell.heart());onClose(); }
            return true;
        }
        return true;
    }

    @Override protected boolean scrollContents(double x, double y, double amount) {
        if (!contains(panel, x, y)) return false;
        scroll = Math.max(0, Math.min(Math.max(0, contentHeight - panel.height()), scroll - (int) Math.round(amount * half(67))));
        return true;
    }

    @Override public void tick() {
        if (!RpgClient.connected()) { onClose();return; }
        var current = Jx3KungfuBars.learned().stream().map(heart -> heart.id).toList();
        if (current.isEmpty()) onClose();
        else if (libraryVersion!=RpgClient.libraryChanges || !current.equals(identities)||presetRevision!=Jx3CombatPresets.revision()) initContents();
    }
    @Override public boolean isPauseScreen() { return false; }
    Jx3Layout.Rect heartHit(String id) { return screenRectangle(placed(cells.stream().filter(cell -> cell.heart().id.equals(id)).findFirst().orElseThrow().icon())); }
    Jx3Layout.Rect renderedIcon(String id) { return placed(cells.stream().filter(cell -> cell.heart().id.equals(id)).findFirst().orElseThrow().icon()); }
    Jx3Layout.Rect bounds() { return screenRectangle(panel); }
    Jx3Layout.Rect presetHit(int slot){return screenRectangle(planBox(plans.indexOf(slot)));}
}
