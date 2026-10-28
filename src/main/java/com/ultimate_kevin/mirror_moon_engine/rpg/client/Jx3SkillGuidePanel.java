package com.ultimate_kevin.mirror_moon_engine.rpg.client;

import com.ultimate_kevin.mirror_moon_engine.rpg.model.Jx3GuideText;
import com.ultimate_kevin.mirror_moon_engine.rpg.model.Jx3ScrollGeometry;
import com.ultimate_kevin.mirror_moon_engine.rpg.model.Jx3SkillGuideCatalog;
import com.ultimate_kevin.mirror_moon_engine.rpg.model.SkillDefinition;
import com.ultimate_kevin.mirror_moon_engine.rpg.model.TalentRecommendation;
import com.ultimate_kevin.mirror_moon_engine.rpg.network.RpgNetwork;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import java.util.*;

/** Original SkillIntroduce window and teaching data, in the parent's half-source canvas. */
final class Jx3SkillGuidePanel {
    record Rect(float x, float y, float width, float height) {
        boolean contains(double px, double py) { return px >= x && py >= y && px < x + width && py < y + height; }
    }
    private record Tab(String title, Jx3SkillGuideCatalog.Lesson lesson, Jx3SkillGuideCatalog.Recommendations recommendations) {}
    private record Icon(Rect bounds, int originalId, SkillDefinition linked) {}
    private record Resolved(List<String> ids,Map<String,Integer> revisions,long cost,String failure) {
        boolean valid(){return failure.isEmpty();}
    }
    private record ApplyHit(Rect bounds,List<List<Integer>> talents,Resolved resolved) {}
    private final Jx3Layout source = Jx3UiSkin.layout("skill_guide");
    private final Jx3SkillGuideCatalog catalog = Jx3UiSkin.skillGuide();
    private final Runnable close;
    private final List<Icon> icons = new ArrayList<>();
    private final List<ApplyHit> applyHits = new ArrayList<>();
    private ApplyHit pressedApply;
    private Jx3MessageDialog confirmation;
    private UUID pending;
    private List<Tab> tabs = List.of();
    private float x, y, bodyHeight;
    private int canvasWidth, canvasHeight, heart, level, selected, scroll;
    private boolean detached, moving, scrolling, closePressed;
    private Rect monitorHit;
    private double grabX, grabY, thumbGrab;
    private final java.util.Map<String, Jx3GuideText.Flow> textFlows = new java.util.HashMap<>();
    private final Jx3GuideText.Metrics metrics = new Jx3GuideText.Metrics() {
        public double width(int scheme, String text) { return Jx3UiSkin.font(scheme).getSplitter().stringWidth(text); }
        public double height(int scheme) { return Jx3UiSkin.fontHeight(scheme); }
    };

    Jx3SkillGuidePanel(int width, int height, float parentRight, float parentTop, Runnable close) {
        if (source == null || catalog == null) throw new IllegalStateException("原武学指导资源尚未加载");
        this.close = close; resize(width, height, parentRight, parentTop); refresh();
    }
    Rect bounds() { return new Rect(x, y, source.width() * .5f, source.height() * .5f); }
    Rect rect(String section) { return placed(source.rectangle(section, 0, 0), x, y); }
    private Rect placed(Jx3Layout.Rect r, float ox, float oy) { return new Rect(ox + r.x() * .5f, oy + r.y() * .5f, r.width() * .5f, r.height() * .5f); }
    private Rect part(String section, String ancestor, float ox, float oy) {
        var sprite = Jx3UiSkin.sprite("skill_guide/" + section.toLowerCase(Locale.ROOT));
        return placed(source.within(section, ancestor, sprite == null ? 0 : sprite.width, sprite == null ? 0 : sprite.height), ox, oy);
    }
    boolean contains(double px, double py) { return bounds().contains(px, py); }
    boolean busy() { return moving || scrolling || pressedApply!=null || confirmation!=null; }
    int activeHeart() { return heart; }
    int tabCount() { return tabs.size(); }
    int selectedTab() { return selected; }
    int scrollPosition() { return scroll; }
    Rect monitorHit() { return monitorHit; }
    Jx3ScrollGeometry scrollGeometry() { return scrollbar(); }
    Jx3MessageDialog confirmation(){return confirmation;}
    Rect applyHit(int index){return applyHits.get(index).bounds();}
    boolean pending(){return pending!=null;}
    int scrollMaximum() { return Math.max(0, (int) Math.ceil((bodyHeight - rect("Wnd_Content").height()) / step())); }
    private float step() { return source.number("Wnd_Content", "SetpSize", 10) * .5f; }
    private static int level() { var stats = RpgClient.state.getAsJsonObject("stats"); return stats == null ? 1 : stats.get("level").getAsInt(); }
    private static SkillDefinition mounted() {
        var kungfu = RpgClient.state.getAsJsonObject("kungfu");
        return kungfu == null || !kungfu.has("active") ? null : RpgClient.LIBRARY.get(kungfu.get("active").getAsString());
    }
    void refresh() {
        var mounted = mounted(); int nextHeart = mounted == null || !mounted.kungfu.heart() ? 0 : mounted.kungfu.mountId;
        int nextLevel = level(); if (heart == nextHeart && level == nextLevel) return;
        heart = nextHeart; level = nextLevel; selected = 0; scroll = 0; textFlows.clear(); confirmation=null;pressedApply=null;
        var next = new ArrayList<Tab>();
        for (var lesson : catalog.forHeart(heart, level)) next.add(new Tab(lesson.title(), lesson, null));
        for (var recommendation : catalog.recommendationsForHeart(heart, level)) next.add(new Tab(recommendation.title(), null, recommendation));
        tabs = List.copyOf(next);
    }
    void resize(int width, int height, float parentRight, float parentTop) {
        canvasWidth = width; canvasHeight = height;
        if (!detached) { x = parentRight - 1; y = parentTop; }
        clamp(); textFlows.clear(); moving = false; scrolling = false;confirmation=null;pressedApply=null;
    }
    private void clamp() { x = Math.max(0, Math.min(canvasWidth - bounds().width(), x)); y = Math.max(0, Math.min(canvasHeight - bounds().height(), y)); }
    private void image(GuiGraphics g, String section, Rect r, boolean force) {
        if (!force && source.number(section, "LockShowAndHide", 0) != 0) return;
        Jx3OriginalImage.draw(g, "skill_guide/" + section.toLowerCase(Locale.ROOT), source.number(section, "ImageType", 0),
                source.number(section, "Alpha", 255), r.x(), r.y(), r.width(), r.height(), .5f);
    }
    private void image(GuiGraphics g, String section) { image(g, section, rect(section), false); }
    private void image(GuiGraphics g, String section, String ancestor, float ox, float oy, boolean force) { image(g, section, part(section, ancestor, ox, oy), force); }
    private void text(GuiGraphics g, String section, String value, Rect r) {
        Jx3OriginalText.drawBox(g, source, section, value, r.x(), r.y(), r.width(), r.height(), 0xFFFFFFFF);
    }
    private void text(GuiGraphics g, String section, String ancestor, String value, float ox, float oy) { text(g, section, value, part(section, ancestor, ox, oy)); }
    private void name(GuiGraphics g, String section, String ancestor, String value, int scheme, float ox, float oy) {
        var r = part(section, ancestor, ox, oy); var font = Jx3UiSkin.font(scheme);
        String fitted = font.plainSubstrByWidth(value, (int) r.width());
        g.drawString(font, fitted, Jx3TextLine.origin(r.x(), r.width(), font.getSplitter().stringWidth(fitted), source.number(section, "HAlign", 0)),
                Jx3TextLine.origin(r.y(), r.height(), Jx3UiSkin.fontHeight(scheme), source.number(section, "VAlign", 0)),
                Jx3UiSkin.textColor(scheme, "", 0xFFFFFFFF), false);
    }
    private float rich(GuiGraphics g, String markup, String section, float ox, float oy) {
        var flow = textFlows.computeIfAbsent(section + ":" + markup,
                unused -> Jx3GuideText.flow(Jx3GuideText.parse(markup), source.number(section, "Width", 305) * .5f, metrics));
        for (var run : flow.runs()) g.drawString(Jx3UiSkin.font(run.font()), run.text(), ox + run.x(), oy + run.y(),
                Jx3UiSkin.textColor(run.font(), "", 0xFFFFFFFF), false);
        return flow.height();
    }
    Rect tab(int index) {
        var at = rect("Handle_buttonlList"); float w = source.number("Handle_button", "Width", 124) * .5f, h = source.number("Handle_button", "Height", 30) * .5f;
        int columns = Math.max(1, (int) (at.width() / w));
        return new Rect(at.x() + index % columns * w, at.y() + index / columns * h, w, h);
    }
    private SkillDefinition linked(int originalId) {
        var found = RpgClient.LIBRARY.values().stream().filter(skill -> skill.ui.originalSkillId == originalId
                && skill.ui.mountKungfuId == heart).toList();
        return found.size() == 1 ? found.get(0) : null;
    }
    private static Map<String,String> selections(){
        var result=new LinkedHashMap<String,String>();var source=RpgClient.state.getAsJsonObject("talentSelections");
        if(source!=null)source.entrySet().forEach(e->result.put(e.getKey(),e.getValue().getAsString()));return result;
    }
    private Resolved resolve(List<List<Integer>> talents){
        var ids=new ArrayList<String>();var revisions=new LinkedHashMap<String,Integer>();long cost=0;
        var mounted=mounted();String failure="";
        if(talents.isEmpty()||talents.size()>TalentRecommendation.MAX_CHOICES)failure="当前指导没有可应用的奇穴推荐";
        else if(mounted==null||!RpgClient.connected())failure="请先启用心法";
        else if(RpgClient.inCombat()||RpgClient.state.has("cast")&&RpgClient.state.getAsJsonObject("cast").has("id"))failure="当前状态不能改变武学方案";
        else{
            revisions.put(mounted.id,RpgClient.REVISIONS.getOrDefault(mounted.id,0));
            var pools=new LinkedHashMap<String,List<SkillDefinition>>();
            for(var triple:talents){
                var skill=linked(triple.get(2));
                if(skill==null||skill.kungfu.heart()||skill.growth.talentGroup.isEmpty()){
                    failure="当前心法尚未配置这套推荐奇穴";break;
                }
                if(ids.contains(skill.id)||skill.growth.minimumLevel>level){failure="尚未达到推荐奇穴的学习条件";break;}
                ids.add(skill.id);revisions.put(skill.id,RpgClient.REVISIONS.getOrDefault(skill.id,0));
                pools.computeIfAbsent(skill.growth.talentKey(),unused->new ArrayList<>()).add(skill);
                if(SkillBookScreen.rank(skill)==0){
                    var learning=SkillBookScreen.learning(skill);
                    if(!learning.has("learnFailure")||!learning.get("learnFailure").getAsString().isEmpty()){
                        failure=learning.has("learnFailure")?learning.get("learnFailure").getAsString():"武学资料尚未就绪";break;
                    }
                    cost+=skill.growth.costFor(1);
                }
            }
            if(failure.isEmpty())for(var pool:pools.values())if(pool.size()!=pool.get(0).growth.talentChoices){failure="推荐奇穴池尚未完整配置";break;}
            if(failure.isEmpty())try{cost=Math.addExact(cost,Jx3TalentPrices.change(ids));}
            catch(IllegalArgumentException|IllegalStateException invalid){failure=invalid.getMessage();}
            if(failure.isEmpty()&&(!RpgClient.state.has("cultivation")||cost>RpgClient.state.get("cultivation").getAsLong()))failure="修为不足以学习并应用推荐奇穴";
        }
        return new Resolved(List.copyOf(ids),Map.copyOf(revisions),cost,failure);
    }
    private void confirm(List<List<Integer>> talents){
        var resolved=resolve(talents);if(!resolved.valid()){RpgClient.notify(resolved.failure(),false);return;}
        var quote=new TalentRecommendation(UUID.randomUUID(),mounted().id,RpgClient.state.get("talentPlan").getAsInt(),
                TalentRecommendation.fingerprint(selections()),resolved.cost(),resolved.ids(),resolved.revisions(),false);
        String message=Jx3UiSkin.originalText("SKILL_TEACH_CONFIRM_QIXUE","").replace("<D0>",Long.toString(quote.cost()));
        confirmation=new Jx3MessageDialog(message,Jx3UiSkin.originalText("STR_HOTKEY_SURE","确定"),Jx3UiSkin.originalText("STR_HOTKEY_CANCEL","取消"),canvasWidth,canvasHeight,()->{
            confirmation=null;pending=quote.requestId();
            RpgNetwork.CHANNEL.sendToServer(new TalentRecommendation(quote.requestId(),quote.heart(),quote.plan(),quote.selections(),quote.cost(),quote.chosen(),quote.revisions(),PlayerCastSettings.get().autoReplaceTalents));
        },()->confirmation=null,new Jx3MessageDialog.CheckOption(Jx3UiSkin.originalText("NEW_SKILL_SELECT_AUTO_REPLACE_TALENT",""),
                ()->PlayerCastSettings.get().autoReplaceTalents,PlayerCastSettings::autoReplaceTalents));
        Jx3Tooltip.dismiss();
    }
    private void icon(GuiGraphics g, int originalId, String section, String ancestor, float ox, float oy, boolean circle) {
        var skill = catalog.skills.get(originalId); if (skill == null) return;
        var at = part(section, ancestor, ox, oy); String sprite = "guide_icon/" + skill.iconId();
        if (circle) {
            var mask = part("Handle_GatherIcon", "Handle_Skill_Qixue_Mod", ox, oy);
            float[] clip = Jx3MaskedSprite.bounds(g, mask.x(), mask.y(), mask.width(), mask.height());
            Jx3MaskedSprite.draw(g, sprite, "skill_guide/icon_mask", at.x(), at.y(), at.width(), at.height(), clip);
        } else Jx3OriginalImage.draw(g, sprite, 0, 255, at.x(), at.y(), at.width(), at.height(), .5f);
        icons.add(new Icon(at, originalId, linked(originalId)));
    }
    private float talentGroup(GuiGraphics g, List<List<Integer>> talents, String title, float ox, float oy, boolean pvp, int mx, int my) {
        String header = pvp ? "Handle_PVPlTitle" : "Handle_pointlTitle";
        image(g, pvp ? "Image_PVPPonit" : "Image_bgPonit", header, ox, oy, false);
        text(g, pvp ? "Text_PVPponit" : "Text_ponit", header, title, ox, oy);
        String button = pvp ? "Handle_PVPConfirm" : "Handle_Confirm";
        var apply = part(button, header, ox, oy);
        var resolved=resolve(talents);boolean enabled=resolved.valid()&&pending==null;
        String state=enabled&&pressedApply!=null&&pressedApply.talents().equals(talents)?"Down":enabled&&apply.contains(mx,my)?"On":"Normal";
        image(g, (pvp ? "Image_PVPConfirm" : "Image_Confirm")+state, button, apply.x(), apply.y(), true);
        name(g, pvp ? "Text_PVPConfirm" : "Text_Confirm", button,
                Jx3UiSkin.originalText("STR_NEWSKILL_YINGYONGPEIZHI", ""), enabled?162:161, apply.x(), apply.y());
        applyHits.add(new ApplyHit(apply,talents,resolved));
        float titleHeight = source.number(header, "Height", 36) * .5f;
        if (!pvp) {
            var toggle = part("Handle_SkillMonitor", header, ox, oy);
            monitorHit = toggle;
            if (PlayerCastSettings.get().teachingMonitor) image(g, toggle.contains(mx, my) ? "Image_SelectecHover" : "Image_SelectecNormal", "Handle_SkillMonitor", toggle.x(), toggle.y(), true);
            else image(g, "Image_Hover", "Handle_SkillMonitor", toggle.x(), toggle.y(), true);
            text(g, "Text_SkillMonitor", "Handle_SkillMonitor", Jx3UiSkin.originalText("STR_WUXUEJIANCE", ""), toggle.x(), toggle.y());
        }
        float diagramY = oy + titleHeight;
        image(g, "Image_Line2", "Handle_QiXueTotal", ox, diagramY, false);
        for (int index = 0; index < Math.min(9, talents.size()); index++) {
            String container = index < 6 ? "Handle_NormalQiXue" : "Handle_MixQiXue";
            var origin = part(container, "Handle_QiXueTotal", ox, diagramY);
            int local = index < 6 ? index : index - 6;
            float cx = origin.x() + local % 3 * source.number("Handle_Skill_Qixue_Mod", "Width", 77) * .5f;
            float cy = origin.y() + local / 3 * source.number("Handle_Skill_Qixue_Mod", "Height", 73) * .5f;
            int id = talents.get(index).get(2); var skill = catalog.skills.get(id); var custom = linked(id);
            boolean passive = custom != null && custom.ui.passiveIcon;
            if (custom != null && custom.ui.talentColor > 0) {
                var frame = part("Image_TaoLuBg", "Handle_Skill_Qixue_Mod", cx, cy);
                Jx3OriginalImage.draw(g, "skills/talent_color_" + custom.ui.talentColor, 0, 255, frame.x(), frame.y(), frame.width(), frame.height(), .5f);
            }
            icon(g, id, "Box_SkillIcon_Qixue", "Handle_Skill_Qixue_Mod", cx, cy, passive);
            if (passive) image(g, "Image_BeiDBg", "Handle_Skill_Qixue_Mod", cx, cy, false);
            var hit = part("Box_SkillIcon_Qixue", "Handle_Skill_Qixue_Mod", cx, cy);
            if (hit.contains(mx, my)) image(g, "Image_QixueHover", "Handle_Skill_Qixue_Mod", cx, cy, true);
            boolean locked = custom != null && level < custom.growth.minimumLevel;
            String label = locked ? Jx3UiSkin.originalText("OPEN_QIXUE_SKILL_LEVEL", "").replace("<D0>", Integer.toString(custom.growth.minimumLevel)) : skill.name();
            name(g, "Text_SkillName_Qixue", "Handle_Skill_Qixue_Mod", label, locked ? 161 : 162, cx, cy);
        }
        return titleHeight + source.number("Handle_QiXueTotal", "Height", 324) * .5f;
    }
    private void content(GuiGraphics g, int mx, int my) {
        if (tabs.isEmpty()) { bodyHeight = 0; return; }
        var viewport = rect("Wnd_Content"); var content = rect("Handle_introduce");
        float ox = content.x(), oy = content.y() - scroll * step(), start = oy;
        var tab = tabs.get(selected);
        Jx3GuiGraphics.localScissor(g, viewport.x(), viewport.y(), viewport.x() + viewport.width(), viewport.y() + viewport.height());
        try {
            if (tab.lesson() != null) {
                var lesson = tab.lesson();
                image(g, "Image_New_0", "Handle_Title", ox, oy, false);
                text(g, "Text_skill", "Handle_Title", lesson.skillTitle(), ox, oy);
                oy += source.number("Handle_Title", "Height", 36) * .5f;
                oy += rich(g, lesson.skillDescription(), "Handle_discrible", ox, oy);
                image(g, "Image_comboBreak1", "Handle_skillBreak", ox, oy, false);
                oy += source.number("Handle_skillBreak", "Height", 16) * .5f;
                oy += talentGroup(g, lesson.talents(), lesson.talentTitle(), ox, oy, false, mx, my);
                image(g, "Image_bgPonit_MiJi", "Handle_pointlTitle_MiJi", ox, oy, false);
                text(g, "Text_ponit_MiJi", "Handle_pointlTitle_MiJi", Jx3UiSkin.originalText("STR_SKILL_MIJITUIJIAN", ""), ox, oy);
                oy += source.number("Handle_pointlTitle_MiJi", "Height", 50) * .5f;
                int columns = Math.max(1, source.number("Handle_QixueList", "Width", 310) / source.number("Handle_Skill_Mod", "Width", 75));
                for (int index = 0; index < lesson.recipes().size(); index++) {
                    int id = lesson.recipes().get(index); var skill = catalog.skills.get(id);
                    float cx = ox + index % columns * source.number("Handle_Skill_Mod", "Width", 75) * .5f;
                    float cy = oy + index / columns * source.number("Handle_Skill_Mod", "Height", 76) * .5f;
                    icon(g, id, "Box_SkillIcon_Mod", "Handle_Skill_Mod", cx, cy, false);
                    name(g, "Text_SkillName_Skill_Mod", "Handle_Skill_Mod", skill.name(), 162, cx, cy);
                }
                oy += (lesson.recipes().size() + columns - 1) / columns * source.number("Handle_Skill_Mod", "Height", 76) * .5f;
                oy += rich(g, lesson.talentDescription(), "Handle_pointdiscrible", ox, oy);
                image(g, "Image_comboBreak2", "Handle_PonitBreak", ox, oy, false);
                oy += source.number("Handle_PonitBreak", "Height", 16) * .5f;
            } else {
                for (var choice : tab.recommendations().choices())
                    oy += talentGroup(g, choice.talents(), choice.title(), ox, oy, true, mx, my);
            }
            bodyHeight = oy - start;
        } finally { g.disableScissor(); }
        scroll = Math.min(scroll, scrollMaximum());
    }
    private Jx3ScrollGeometry scrollbar() {
        var r = rect("Scroll_List"); int page = source.number("Scroll_List", "PageStepCount", 8);
        return Jx3ScrollGeometry.vertical(r.x(), r.y(), r.width(), r.height(), scrollMaximum(), page, scroll, true,
                source.number("Scroll_List", "AutoResizeSlideButton", 1) != 0, source.number("Btn_Split", "Height", 60) * .5);
    }
    void render(GuiGraphics g, int mx, int my, float partial) {
        refresh(); icons.clear();applyHits.clear(); monitorHit = null;
        if(pending!=null&&RpgClient.talentResult.has("request")&&pending.toString().equals(RpgClient.talentResult.get("request").getAsString()))pending=null;
        g.flush(); g.pose().pushPose(); g.pose().translate(0, 0, 650);
        try {
            for (String section : List.of("Image_Bg_Title_340x624", "Image_Bg_340x624", "Image_Bg_340x624_Ornament")) image(g, section);
            text(g, "Text_TitleS", Jx3UiSkin.originalText("STR_SKILL_WUXUEZHIDAO", ""), rect("Text_TitleS"));
            for (int index = 0; index < tabs.size(); index++) {
                var r = tab(index); image(g, index == selected ? "Image_buttonSelect" : r.contains(mx, my) ? "Image_buttonOver" : "Image_buttonNomarl", "Handle_button", r.x(), r.y(), true);
                text(g, "Text_button", "Handle_button", tabs.get(index).title(), r.x(), r.y());
            }
            var closeBox = rect("Btn_Close");
            String closeState = closePressed ? "pressed" : closeBox.contains(mx, my) ? "hover" : "normal";
            Jx3OriginalImage.draw(g, "skill_guide/btn_close_" + closeState, 0, 255, closeBox.x(), closeBox.y(), closeBox.width(), closeBox.height(), .5f);
            content(g, mx, my);
            var thumb = scrollbar().thumb();
            if (thumb != null) Jx3OriginalImage.draw(g, "skill_guide/btn_split_" + (scrolling ? "pressed" : thumb.contains(mx, my) ? "hover" : "normal"), 0, 255,
                    (float) thumb.x(), (float) thumb.y(), (float) thumb.width(), (float) thumb.height(), .5f);
            if (!busy() && rect("Wnd_Content").contains(mx, my)) {
                for(var hit:applyHits)if(hit.bounds().contains(mx,my)&&!hit.resolved().valid()){
                    Jx3Tooltip.skill(g,Jx3UiSkin.font(18),List.of(Component.literal(hit.resolved().failure())),mx,my,"guide:apply");break;
                }
                for (var icon : icons) if (icon.bounds().contains(mx, my)) {
                    List<Component> lines = icon.linked() == null ? List.of(Component.literal(catalog.skills.get(icon.originalId()).name()))
                            : com.ultimate_kevin.mirror_moon_engine.rpg.model.SkillTooltipText.basic(icon.linked(), SkillBookScreen.rank(icon.linked()), RpgClient.rules.resources).stream().<Component>map(Component::literal).toList();
                    Jx3Tooltip.skill(g, Jx3UiSkin.font(18), lines, mx, my, "guide:" + icon.originalId()); break;
                }
            }
        } finally { g.flush(); g.pose().popPose(); }
        if(confirmation!=null)confirmation.render(g,mx,my,partial);
    }
    boolean click(double px, double py, int button) {
        if(confirmation!=null){if(!confirmation.contains(px,py))return false;confirmation.click(px,py,button);return true;}
        if (!contains(px, py)) return false;
        if (button != 0) return true;
        if (rect("Btn_Close").contains(px, py)) { closePressed = true; close.run(); return true; }
        for (int index = 0; index < tabs.size(); index++) if (tab(index).contains(px, py)) { selected = index; scroll = 0; Jx3Tooltip.dismiss(); return true; }
        if(rect("Wnd_Content").contains(px,py))for(var hit:applyHits)if(hit.bounds().contains(px,py)){
            if(pending==null&&hit.resolved().valid())pressedApply=hit;return true;
        }
        if (monitorHit != null && rect("Wnd_Content").contains(px, py) && monitorHit.contains(px, py)) {
            PlayerCastSettings.teachingMonitor(!PlayerCastSettings.get().teachingMonitor); return true;
        }
        var bar = scrollbar();
        if (bar.thumb() != null && bar.track().contains(px, py)) {
            if (bar.thumb().contains(px, py)) { scrolling = true; thumbGrab = py - bar.thumb().y(); }
            else scroll = bar.pagedPosition(py);
            return true;
        }
        if (py < y + source.number(source.root(), "DragAreaHeight", 40) * .5) {
            detached = true; moving = true; grabX = px - x; grabY = py - y;
        }
        return true;
    }
    boolean drag(double px, double py, int button) {
        if(confirmation!=null||pressedApply!=null)return true;
        if (button != 0) return false;
        if (moving) { x = (float) (px - grabX); y = (float) (py - grabY); clamp(); return true; }
        if (scrolling) { scroll = scrollbar().draggedPosition(py, thumbGrab); return true; }
        return false;
    }
    boolean release(double px,double py,int button) {
        if(confirmation!=null){confirmation.release(px,py,button);return true;}
        boolean captured=busy()||closePressed;
        if(button==0){
            var pressed=pressedApply;pressedApply=null;moving=false;scrolling=false;closePressed=false;
            if(pressed!=null&&rect("Wnd_Content").contains(px,py)&&pressed.bounds().contains(px,py))confirm(pressed.talents());
        }
        return captured;
    }
    boolean key(int key){
        if(confirmation!=null)return confirmation.key(key);
        if(key==org.lwjgl.glfw.GLFW.GLFW_KEY_ESCAPE){close.run();return true;}return false;
    }
    boolean scroll(double px, double py, double amount) {
        if(confirmation!=null)return true;
        if (!contains(px, py)) return false;
        if (rect("Wnd_Content").contains(px, py)) scroll = Math.max(0, Math.min(scrollMaximum(), scroll + (amount < 0 ? 1 : amount > 0 ? -1 : 0)));
        return true;
    }
}
