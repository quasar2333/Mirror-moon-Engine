package com.ultimate_kevin.mirror_moon_engine.rpg.client;

import com.ultimate_kevin.mirror_moon_engine.rpg.model.HudLayout;
import com.ultimate_kevin.mirror_moon_engine.rpg.model.Jx3Viewport;
import com.ultimate_kevin.mirror_moon_engine.rpg.model.Jx3CustomBarSettings;
import com.ultimate_kevin.mirror_moon_engine.rpg.model.SkillCodec;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractSliderButton;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/** UISetting.ini controls over saved client preferences, with explicit apply/cancel. */
public final class Jx3UiSettingsScreen extends Jx3ScaledScreen {
    private final Screen parent;
    private Jx3Layout original;
    private HudLayout draft;
    private int left, top;
    private boolean actionBarsPage;
    private boolean displayPage;
    private boolean interfacePage;
    private boolean headTopPage;
    private boolean buffPage;
    private Jx3BuffSettingsPage buffControls;
    private Jx3ColorTablePopup colorPopup;

    public Jx3UiSettingsScreen(Screen parent) { this(parent,false); }
    public Jx3UiSettingsScreen(Screen parent,boolean actionBarsPage) {
        super(Component.literal("界面设置"));
        this.parent = parent;
        this.actionBarsPage = actionBarsPage;
        original = Jx3UiSkin.layout("settings");
        draft = SkillCodec.GSON.fromJson(SkillCodec.GSON.toJson(HudSettings.get()), HudLayout.class);
    }

    public static boolean ready() {
        return Jx3UiSkin.layout("settings") != null && Jx3UiSkin.has("settings/image_bg1")
                && Jx3UiSkin.has("settings/btn_spliteuis_0_normal");
    }

    private static int half(int pixels) { return (int) Math.round(pixels * .5); }
    @Override protected int minimumCanvasWidth() { return half(original.width()) + 4; }
    @Override protected int minimumCanvasHeight() { return half(original.height()) + 4; }

    private void flowContainer(String parent,java.util.List<String> names){
        var flow=Jx3ControlLayout.horizontal(original.number(parent,"Width",530),
                names.stream().map(n->new Jx3ControlLayout.Box(0,0,original.number(n,"Width",0),original.number(n,"Height",0))).toList());
        var changes=new java.util.LinkedHashMap<String,java.util.Map<String,Integer>>();
        for(int i=0;i<names.size();i++){
            var at=flow.items().get(i);changes.put(names.get(i),java.util.Map.of("Left",(int)at.x(),"Top",(int)at.y()));
        }
        original=original.withNumbers(changes);
    }

    @Override protected void initContents() {
        colorPopup=null;buffControls=null;
        original=Jx3UiSkin.layout("settings");
        if(actionBarsPage){
            // KWndContainer's horizontal flow replaces the INI's stale authored Top values.
            flowContainer("WndContainer_ActionBar",java.util.List.of("CheckBox_AL","WndContainer_A1","WndContainer_A2","WndContainer_A3","WndContainer_A4","Wnd_tips"));
            for(int i=3;i<=4;i++)flowContainer("WndContainer_A"+i,java.util.List.of("Wnd_A"+i,"CheckBox_A"+i,"CheckBox_ShowA"+i+"Bg","Wnd_A"+i+"Raw","Wnd_A"+i+"Box"));
        }
        if(headTopPage)original=original.withNumbers(java.util.Map.of("Wnd_PH",java.util.Map.of("Top",96)));
        if (interfacePage) {
            // Keep source controls/child offsets together; place the two groups
            // inside this adapter's visible page instead of its native scroller.
            original = original.withNumbers(java.util.Map.of(
                    "WndContainer_Face", java.util.Map.of("Top", 36),
                    "WndContainer_Faces", java.util.Map.of("Top", 150)));
        }
        if(displayPage){
            for(var entry:java.util.Map.of("CheckBox_NB",72,"CheckBox_DisTance",108,"CheckBox_PlayerStr",144,"CheckBox_GCD",180,"CheckBox_PHPercent",216).entrySet()){
                var r=original.rectangle(entry.getKey(),0,0);
                original=original.withNumbers(java.util.Map.of(entry.getKey(),java.util.Map.of("Left",original.number(entry.getKey(),"Left",0)+195-r.x(),"Top",original.number(entry.getKey(),"Top",0)+81+entry.getValue()-r.y())));
            }
        }
        font = Jx3UiSkin.font(18);
        left = Math.max(0, (width - half(original.width())) / 2);
        top = Math.max(0, (height - half(original.height())) / 2);
        button("Btn_Sure", "确定", () -> apply(true));
        button("Btn_Apply", "应用", () -> apply(false));
        button("Btn_Cancel", "取消", this::onClose);
        button("Btn_Close", "", this::onClose);
        button("Btn_Default", "恢复默认", () -> { if(buffPage){draft.buffs=new com.ultimate_kevin.mirror_moon_engine.rpg.model.Jx3BuffSettings();}else if(headTopPage){restoreHeadTopDefaults();}else if(interfacePage){draft.targetMarkerNpc=true;draft.targetMarkerPlayer=true;draft.targetFacingEnemy=true;draft.targetFacingOther=true;}else if(displayPage){draft.nameplates=true;draft.targetLine=true;draft.targetDistance=true;draft.nameplatePercent=true;draft.parts.get(HudLayout.Part.GCD).visible=true;}else if(actionBarsPage){draft.customBar1=new Jx3CustomBarSettings();draft.customBar2=new Jx3CustomBarSettings();draft.actionBarBackground.clear();draft.actionBarLocked=false;draft.parts.get(HudLayout.Part.PRIMARY).visible=true;draft.showSecondBar=true;draft.parts.get(HudLayout.Part.CUSTOM1).visible=false;draft.parts.get(HudLayout.Part.CUSTOM2).visible=false;}else draft.uiScale = Jx3Viewport.DEFAULT_UI_SCALE; rebuildWidgets(); });
        var list=original.rectangle("WndScroll_List",194,430);
        int row=half(original.number("HI_Comprehensive","Height",30)+original.number("Handle_List","RowSpacing",10));
        addRenderableWidget(new Jx3OriginalButton(left+half(list.x()),top+half(list.y()),half(180),half(30),"settings/tn_basicsetting_0","综合",3,()->{buffPage=false;headTopPage=false;actionBarsPage=false;displayPage=false;interfacePage=false;rebuildWidgets();}));
        addRenderableWidget(new Jx3OriginalButton(left+half(list.x()),top+half(list.y())+row,half(180),half(30),"settings/tn_actionbar","快捷栏",3,()->{buffPage=false;headTopPage=false;actionBarsPage=true;displayPage=false;interfacePage=false;rebuildWidgets();}));
        addRenderableWidget(new Jx3OriginalButton(left+half(list.x()),top+half(list.y())+row*2,half(180),half(30),"settings/tn_display","显示",3,()->{buffPage=false;headTopPage=false;actionBarsPage=false;displayPage=true;interfacePage=false;rebuildWidgets();}));
        addRenderableWidget(new Jx3OriginalButton(left+half(list.x()),top+half(list.y())+row*3,half(180),half(30),"settings/tn_basicsetting_0","界面开关",3,()->{buffPage=false;headTopPage=false;actionBarsPage=false;displayPage=false;interfacePage=true;rebuildWidgets();}));
        if(Jx3HeadTopSupport.ready())addRenderableWidget(new Jx3OriginalButton(left+half(list.x()),top+half(list.y())+row*4,half(180),half(30),"headtop/tn_hatred_0",Jx3HeadTopSupport.label("Text_HeadTop"),3,()->{buffPage=false;headTopPage=false;actionBarsPage=false;displayPage=false;interfacePage=false;headTopPage=true;rebuildWidgets();}));
        if(Jx3BuffSettingsPage.ready())addRenderableWidget(new Jx3OriginalButton(left+half(list.x()),top+half(list.y())+row*5,half(180),half(30),"buff_settings/tn_buff","增减益效果",3,()->{headTopPage=false;actionBarsPage=false;displayPage=false;interfacePage=false;buffPage=true;rebuildWidgets();}));
        if(buffPage){buffControls=new Jx3BuffSettingsPage(draft,left,top);return;}
        if(headTopPage){
            headSlider("Scroll_Size","Image_Water_0_0","Btn_SplitWater_0_0",()->draft.headTop.size,v->draft.headTop.size=v);
            headSlider("Scroll_Boder","Image_B","Btn_B",()->draft.headTop.border,v->draft.headTop.border=v);
            headSlider("Scroll_Span","Image_Water_0","Btn_SplitWater_0",()->draft.headTop.span,v->draft.headTop.span=v);
            headSlider("Scroll_PHHeight","Image_PHHeight","Btn_PHHeight",()->draft.headTop.height,v->draft.headTop.height=v);
            headSlider("Scroll_PHWidth","Image_PHWidth","Btn_PHWidth",()->draft.headTop.width,v->draft.headTop.width=v);
            headSlider("Scroll_PH","Image_PH","Btn_SplitPH",()->draft.headTop.barBorder,v->draft.headTop.barBorder=v);
            checkBox("CheckBox_PHPercent",()->draft.nameplatePercent,()->{draft.nameplatePercent=!draft.nameplatePercent;draft.headTop.preset="CheckBox_Custom";});
            return;
        }
        if (interfacePage) {
            checkBox("CheckBox_Str", () -> draft.targetMarkerNpc, () -> draft.targetMarkerNpc = !draft.targetMarkerNpc);
            checkBox("CheckBox_PlayerStr", () -> draft.targetMarkerPlayer, () -> draft.targetMarkerPlayer = !draft.targetMarkerPlayer);
            checkBox("CheckBox_FaceEnemy", () -> draft.targetFacingEnemy, () -> draft.targetFacingEnemy = !draft.targetFacingEnemy);
            checkBox("CheckBox_FaceNotEnemy", () -> draft.targetFacingOther, () -> draft.targetFacingOther = !draft.targetFacingOther);
            if (Jx3TargetFaceScreen.ready()) {
                var image = Jx3UiSkin.sprite("settings/image_face");
                var r = original.rectangle("Image_Face", image.width, image.height);
                addRenderableWidget(new net.minecraft.client.gui.components.AbstractButton(left + half(r.x()), top + half(r.y()),
                        half(r.width()), half(r.height()), Component.literal("面向设置")) {
                    @Override public void onPress() { minecraft.setScreen(new Jx3TargetFaceScreen(Jx3UiSettingsScreen.this, draft)); }
                    @Override protected void renderWidget(GuiGraphics g, int x, int y, float partial) {
                        Jx3UiSkin.draw(g, "settings/image_face", getX(), getY(), getWidth(), getHeight());
                    }
                    @Override protected void updateWidgetNarration(net.minecraft.client.gui.narration.NarrationElementOutput output) { defaultButtonNarrationText(output); }
                });
            }
            return;
        }
        if(displayPage){
            checkBox("CheckBox_NB",()->draft.nameplates,()->draft.nameplates=!draft.nameplates);
            checkBox("CheckBox_DisTance",()->draft.targetDistance,()->draft.targetDistance=!draft.targetDistance);
            checkBox("CheckBox_PlayerStr",()->draft.targetLine,()->draft.targetLine=!draft.targetLine);
            checkBox("CheckBox_GCD",()->draft.parts.get(HudLayout.Part.GCD).visible,()->draft.parts.get(HudLayout.Part.GCD).visible=!draft.parts.get(HudLayout.Part.GCD).visible);
            checkBox("CheckBox_PHPercent",()->draft.nameplatePercent,()->draft.nameplatePercent=!draft.nameplatePercent);
            return;
        }
        if(actionBarsPage){
            checkBox("CheckBox_AL",()->draft.actionBarLocked,()->draft.actionBarLocked=!draft.actionBarLocked);
            checkBox("CheckBox_A1",()->draft.parts.get(HudLayout.Part.PRIMARY).visible,()->draft.parts.get(HudLayout.Part.PRIMARY).visible=!draft.parts.get(HudLayout.Part.PRIMARY).visible);
            checkBox("CheckBox_A2",()->draft.showSecondBar,()->draft.showSecondBar=!draft.showSecondBar);
            checkBox("CheckBox_A3",()->draft.parts.get(HudLayout.Part.CUSTOM1).visible,()->draft.parts.get(HudLayout.Part.CUSTOM1).visible=!draft.parts.get(HudLayout.Part.CUSTOM1).visible);
            checkBox("CheckBox_A4",()->draft.parts.get(HudLayout.Part.CUSTOM2).visible,()->draft.parts.get(HudLayout.Part.CUSTOM2).visible=!draft.parts.get(HudLayout.Part.CUSTOM2).visible);
            for(int i=0;i<4;i++){
                var part=Jx3ActionBars.parts().get(i);
                checkBox("CheckBox_ShowA"+(i+1)+"Bg",()->draft.actionBarBackground.contains(part),()->{if(!draft.actionBarBackground.remove(part))draft.actionBarBackground.add(part);});
            }
            for(int i=3;i<=4;i++){
                var shape=i==3?draft.customBar1:draft.customBar2;
                actionBarSlider("A"+i+"Raw",()->shape.lines,v->shape.lines=v);
                actionBarSlider("A"+i+"Box",()->shape.count,v->shape.count=v);
            }
            return;
        }
        var track = original.rectangle("Image_UIS_0_0_0", 180, 12);
        addRenderableWidget(new AbstractSliderButton(left + half(track.x()), top + half(track.y()),
                half(track.width()), half(track.height()), Component.empty(), ratio(draft.uiScale)) {
            @Override protected void updateMessage() {}
            @Override protected void applyValue() {
                draft.uiScale = Jx3Viewport.MIN_UI_SCALE
                        + value * (Jx3Viewport.MAX_UI_SCALE - Jx3Viewport.MIN_UI_SCALE);
            }
            @Override public void renderWidget(GuiGraphics graphics, int mouseX, int mouseY, float partial) {
                Jx3UiSkin.draw(graphics, "settings/image_uis_0_0_0", getX(), getY(), getWidth(), getHeight());
                int thumbWidth = half(original.number("Btn_SpliteUIS_0", "Width", 40));
                Jx3UiSkin.drawState(graphics, "settings/btn_spliteuis_0",
                        isHoveredOrFocused() ? "hover" : "normal", getX() + (int) Math.round(value * (getWidth() - thumbWidth)),
                        getY(), thumbWidth, getHeight());
            }
        });
    }

    private void restoreHeadTopDefaults(){
        var defaults=Jx3HeadTopSupport.table("scrolls");
        draft.headTop.size=defaults.getAsJsonObject("Scroll_Size").get("default").getAsInt();
        draft.headTop.border=defaults.getAsJsonObject("Scroll_Boder").get("default").getAsInt();
        draft.headTop.span=defaults.getAsJsonObject("Scroll_Span").get("default").getAsInt();
        draft.headTop.height=defaults.getAsJsonObject("Scroll_PHHeight").get("default").getAsInt();
        draft.headTop.width=defaults.getAsJsonObject("Scroll_PHWidth").get("default").getAsInt();
        draft.headTop.barBorder=defaults.getAsJsonObject("Scroll_PH").get("default").getAsInt();
        draft.nameplatePercent=Jx3HeadTopSupport.table("checks").getAsJsonObject("CheckBox_PHPercent").get("default").getAsBoolean();
        draft.headTop.preset="CheckBox_Custom";
        if(Jx3HeadTopSupport.colorReady()){
            var color=Jx3HeadTopSupport.table("shadows").getAsJsonObject("Shadow_Color").getAsJsonObject("default");
            draft.headTop.color=color.get("r").getAsInt()<<16|color.get("g").getAsInt()<<8|color.get("b").getAsInt();
        }
    }

    com.ultimate_kevin.mirror_moon_engine.rpg.model.Jx3ColorTableGeometry.Rect colorControl(){
        var r=original.rectangle("Shadow_Color",15,15);
        return new com.ultimate_kevin.mirror_moon_engine.rpg.model.Jx3ColorTableGeometry.Rect(left+r.x()*.5,top+r.y()*.5,r.width()*.5,r.height()*.5);
    }
    Jx3ColorTablePopup colorPopup(){return colorPopup;}
    @Override protected boolean clickContents(double x,double y,int button){
        if(buffControls!=null&&buffControls.click(x,y,button))return true;
        if(colorPopup!=null){if(!colorPopup.geometry().bounds().contains(x,y)||colorPopup.choose(x,y,button))colorPopup=null;return true;}
        if(headTopPage&&Jx3HeadTopSupport.colorReady()&&button==0&&colorControl().contains(x,y)){
            Jx3Tooltip.dismiss();var at=colorControl();colorPopup=new Jx3ColorTablePopup(at.x()+at.width(),at.y()+at.height(),width,height,Jx3HeadTopSupport.colorColumns(),Jx3HeadTopSupport.colorPalette(),
                    value->{draft.headTop.color=value;draft.headTop.preset="CheckBox_Custom";});return true;
        }
        return super.clickContents(x,y,button);
    }
    @Override public boolean keyPressed(int key,int scan,int modifiers){
        if(colorPopup!=null){if(key==org.lwjgl.glfw.GLFW.GLFW_KEY_ESCAPE)colorPopup=null;return true;}
        if(buffControls!=null&&buffControls.key(key,scan,modifiers))return true;
        return super.keyPressed(key,scan,modifiers);
    }

    @Override protected boolean dragContents(double x,double y,int button,double dx,double dy){
        return buffControls!=null&&buffControls.drag(x,y,button,dx,dy)||super.dragContents(x,y,button,dx,dy);
    }
    @Override protected boolean releaseContents(double x,double y,int button){
        return buffControls!=null&&buffControls.release(x,y,button)||super.releaseContents(x,y,button);
    }
    @Override protected boolean scrollContents(double x,double y,double delta){
        return buffControls!=null&&buffControls.scroll(x,y,delta)||super.scrollContents(x,y,delta);
    }

    private void headSlider(String control,String track,String thumb,java.util.function.IntSupplier read,java.util.function.IntConsumer write){
        var r=original.rectangle(track,153,12);
        int minimum=Jx3HeadTopSupport.minimum(control),maximum=Jx3HeadTopSupport.maximum(control);
        int thumbWidth=half(original.number(thumb,"Width",40));
        addRenderableWidget(new AbstractSliderButton(left+half(r.x()),top+half(r.y()),half(r.width()),half(r.height()),Component.literal(control),(read.getAsInt()-minimum)/(double)(maximum-minimum)){
            private boolean pressed;
            @Override protected void updateMessage(){}
            @Override protected void applyValue(){
                int selected=minimum+(int)Math.round(value*(maximum-minimum));
                value=(selected-minimum)/(double)(maximum-minimum);write.accept(selected);draft.headTop.preset="CheckBox_Custom";
            }
            private void at(double x){value=Math.max(0,Math.min(1,(x-getX()-thumbWidth/2d)/Math.max(1,getWidth()-thumbWidth)));applyValue();}
            @Override public boolean mouseClicked(double x,double y,int button){boolean handled=super.mouseClicked(x,y,button);if(handled){pressed=true;at(x);}return handled;}
            @Override public boolean mouseReleased(double x,double y,int button){pressed=false;return super.mouseReleased(x,y,button);}
            @Override protected void onDrag(double x,double y,double dx,double dy){at(x);}
            @Override public boolean keyPressed(int key,int scan,int modifiers){
                if(key==org.lwjgl.glfw.GLFW.GLFW_KEY_LEFT||key==org.lwjgl.glfw.GLFW.GLFW_KEY_RIGHT){
                    value=Math.max(0,Math.min(1,value+(key==org.lwjgl.glfw.GLFW.GLFW_KEY_LEFT?-1:1d)/(maximum-minimum)));applyValue();return true;
                }
                return super.keyPressed(key,scan,modifiers);
            }
            @Override public void renderWidget(GuiGraphics g,int x,int y,float partial){
                Jx3OriginalImage.draw(g,"headtop/"+track.toLowerCase(java.util.Locale.ROOT),original.number(track,"ImageType",0),original.number(track,"Alpha",255),getX(),getY(),getWidth(),getHeight(),.5f);
                Jx3UiSkin.drawState(g,"headtop/"+thumb.toLowerCase(java.util.Locale.ROOT),pressed?"pressed":isHoveredOrFocused()?"hover":"normal",getX()+(int)Math.round(value*(getWidth()-thumbWidth)),getY(),thumbWidth,getHeight());
            }
        });
    }

    private void actionBarSlider(String suffix,java.util.function.IntSupplier read,java.util.function.IntConsumer write){
        String control="Scroll_"+suffix,track="Image_"+suffix,thumb="Btn_"+suffix;
        var bar=original.rectangle(track,180,12);var knob=original.rectangle(thumb,40,12);
        int thumbWidth=half(knob.width()),thumbHeight=half(knob.height());
        int y=Math.min(half(bar.y()),half(knob.y()));
        int height=Math.max(half(bar.y()+bar.height()),half(knob.y()+knob.height()))-y;
        int thumbY=half(knob.y())-y;
        float trackY=bar.y()*.5f-y;
        int steps=original.number(control,"StepCount",16),page=original.number(control,"PageStepCount",2);
        addRenderableWidget(new AbstractSliderButton(left+half(bar.x()),top+y,half(bar.width()),height,Component.literal(control),(read.getAsInt()-1)/(double)(steps-1)){
            private boolean pressed,dragging;private double grab;
            @Override protected void updateMessage(){}
            @Override protected void applyValue(){int selected=1+(int)Math.round(value*(steps-1));value=(selected-1)/(double)(steps-1);write.accept(selected);}
            private int thumbX(){return getX()+(int)Math.round(value*(getWidth()-thumbWidth));}
            private void select(int n){value=(Math.max(1,Math.min(steps,n))-1)/(double)(steps-1);applyValue();}
            @Override public boolean mouseClicked(double x,double y,int button){
                if(button!=0||!active||!visible||!isMouseOver(x,y))return false;
                pressed=true;dragging=x>=thumbX()&&x<thumbX()+thumbWidth;
                if(dragging)grab=x-thumbX();else select(read.getAsInt()+(x<thumbX()?-page:page));
                return true;
            }
            @Override public boolean mouseDragged(double x,double y,int button,double dx,double dy){
                if(!pressed||button!=0)return false;
                if(dragging){value=Math.max(0,Math.min(1,(x-getX()-grab)/Math.max(1,getWidth()-thumbWidth)));applyValue();}
                return true;
            }
            @Override public boolean mouseReleased(double x,double y,int button){boolean handled=pressed&&button==0;pressed=false;dragging=false;return handled;}
            @Override public boolean keyPressed(int key,int scan,int modifiers){
                int amount=switch(key){case org.lwjgl.glfw.GLFW.GLFW_KEY_LEFT->-1;case org.lwjgl.glfw.GLFW.GLFW_KEY_RIGHT->1;case org.lwjgl.glfw.GLFW.GLFW_KEY_PAGE_UP->-page;case org.lwjgl.glfw.GLFW.GLFW_KEY_PAGE_DOWN->page;default->0;};
                if(amount!=0){select(read.getAsInt()+amount);return true;}
                if(key==org.lwjgl.glfw.GLFW.GLFW_KEY_HOME||key==org.lwjgl.glfw.GLFW.GLFW_KEY_END){select(key==org.lwjgl.glfw.GLFW.GLFW_KEY_HOME?1:steps);return true;}
                return super.keyPressed(key,scan,modifiers);
            }
            @Override public void renderWidget(GuiGraphics g,int x,int y,float partial){
                Jx3OriginalImage.draw(g,"settings/"+track.toLowerCase(java.util.Locale.ROOT),original.number(track,"ImageType",11),original.number(track,"Alpha",255),getX(),getY()+trackY,getWidth(),half(bar.height()),.5f);
                Jx3UiSkin.drawState(g,"settings/"+thumb.toLowerCase(java.util.Locale.ROOT),pressed?"pressed":isHoveredOrFocused()?"hover":"normal",thumbX(),getY()+thumbY,thumbWidth,thumbHeight);
            }
        });
    }

    private void checkBox(String section,java.util.function.BooleanSupplier checked,Runnable toggle) {
        var r=original.rectangle(section,100,36);
        addRenderableWidget(new net.minecraft.client.gui.components.AbstractButton(left+half(r.x()),top+half(r.y()),half(r.width()),half(r.height()),Component.literal(section)) {
            @Override public void onPress(){toggle.run();}
            @Override protected void renderWidget(GuiGraphics graphics,int mx,int my,float partial){
                String state=checked.getAsBoolean()?(isHoveredOrFocused()?"checked_hover":"checked"):(isHoveredOrFocused()?"hover":"normal");
                Jx3UiSkin.drawState(graphics,(headTopPage?"headtop/":"settings/")+section.toLowerCase(java.util.Locale.ROOT),state,
                        getX()+half(original.number(section,"ImageRelX",0)),getY()+half(original.number(section,"ImageRelY",0)),
                        half(original.number(section,"ImageWidth",20)),half(original.number(section,"ImageHeight",20)));
            }
            @Override protected void updateWidgetNarration(net.minecraft.client.gui.narration.NarrationElementOutput output){defaultButtonNarrationText(output);}
        });
    }

    private static double ratio(double scale) {
        return (scale - Jx3Viewport.MIN_UI_SCALE) / (Jx3Viewport.MAX_UI_SCALE - Jx3Viewport.MIN_UI_SCALE);
    }

    private void button(String section, String label, Runnable action) {
        var rect = original.rectangle(section, 88, 28);
        addRenderableWidget(new Jx3OriginalButton(left + half(rect.x()), top + half(rect.y()),
                half(rect.width()), half(rect.height()), "settings/" + section.toLowerCase(java.util.Locale.ROOT), label, original.number(section,"NormalFont",18), action));
    }

    private void apply(boolean close) {
        HudSettings.set(SkillCodec.GSON.fromJson(SkillCodec.GSON.toJson(draft), HudLayout.class));
        if (!HudSettings.save()) return;
        if (close) minecraft.setScreen(parent);
        else init(minecraft, minecraft.getWindow().getGuiScaledWidth(), minecraft.getWindow().getGuiScaledHeight());
    }

    @Override protected void renderContents(GuiGraphics graphics, int mouseX, int mouseY, float partial) {
        for (String section : new String[]{"Image_Bg1", "Image_Bg2", "Image_Bg3", "Image_Bg4", "Image_Bg5"}) {
            var rect = original.rectangle(section, 0, 0);
            Jx3UiSkin.draw(graphics, "settings/" + section.toLowerCase(java.util.Locale.ROOT),
                    left + half(rect.x()), top + half(rect.y()), half(rect.width()), half(rect.height()));
        }
        Jx3OriginalText.draw(graphics, original, "Image_Bg6", "界面设置", left, top, 0xFFFFFFFF);
        if(buffControls!=null){
            buffControls.render(graphics,mouseX,mouseY,partial);
        }else if(headTopPage){
            for(String section:new String[]{"Text_CaptionTitle","Text_Size","Text_B","Text_SpanT","Text_CaptionTitle3","Text_PHHeightT","Text_PHWidthT","Text_ph","Text_PHPercent"})
                Jx3OriginalText.draw(graphics,original,section,Jx3HeadTopSupport.label(section),left,top,0xFFFFFFFF);
            if(Jx3HeadTopSupport.colorReady())Jx3OriginalText.draw(graphics,original,"Text_Color",Jx3HeadTopSupport.label("Text_Color"),left,top,0xFFFFFFFF);
            var values=java.util.Map.of("Scroll_Size",draft.headTop.size,"Scroll_Boder",draft.headTop.border,"Scroll_Span",draft.headTop.span,"Scroll_PHHeight",draft.headTop.height,"Scroll_PHWidth",draft.headTop.width,"Scroll_PH",draft.headTop.barBorder);
            values.forEach((control,value)->Jx3OriginalText.draw(graphics,original,Jx3HeadTopSupport.valueLabel(control),Integer.toString(value),left,top,0xFFFFFFFF));
        }else if(interfacePage){
            Jx3OriginalText.draw(graphics,original,"Text_Resolution_4_1","目标方位增强",left,top,0xFFFFFFFF);
            Jx3OriginalText.draw(graphics,original,"Text_Str","显示NPC方位",left,top,0xFFFFFFFF);
            Jx3OriginalText.draw(graphics,original,"Text_Str_0","显示玩家方位",left,top,0xFFFFFFFF);
            Jx3OriginalText.draw(graphics,original,"Text_Resolution_4_1_0","面向增强",left,top,0xFFFFFFFF);
            Jx3OriginalText.draw(graphics,original,"Text_Facem","敌对目标",left,top,0xFFFFFFFF);
            Jx3OriginalText.draw(graphics,original,"Text_Facem_0","非敌对目标",left,top,0xFFFFFFFF);
        }else if(displayPage){
            Jx3OriginalText.draw(graphics,original,"Text_NB","头顶血条",left,top,0xFFFFFFFF);
            Jx3OriginalText.draw(graphics,original,"Text_DisTance","显示目标距离",left,top,0xFFFFFFFF);
            Jx3OriginalText.draw(graphics,original,"Text_Str_0","目标连线",left,top,0xFFFFFFFF);
            Jx3OriginalText.draw(graphics,original,"Text_GCD","公共冷却条",left,top,0xFFFFFFFF);
            Jx3OriginalText.draw(graphics,original,"Text_PHPercent","血条百分比",left,top,0xFFFFFFFF);
        }else if(actionBarsPage){
            Jx3OriginalText.draw(graphics,original,"Text_AL","锁定快捷栏",left,top,0xFFFFFFFF);
            for(int i=1;i<=4;i++){
                Jx3OriginalText.draw(graphics,original,"Text_A"+i+"Title",new String[]{"主快捷栏","副快捷栏","自定义快捷栏一","自定义快捷栏二"}[i-1],left,top,0xFFFFFFFF);
                Jx3OriginalText.draw(graphics,original,"Text_A"+i,"开启",left,top,0xFFFFFFFF);
                Jx3OriginalText.draw(graphics,original,"Text_A"+i+"ShowBg","显示背景",left,top,0xFFFFFFFF);
                if(i>=3){
                    var shape=i==3?draft.customBar1:draft.customBar2;
                    Jx3OriginalText.draw(graphics,original,"Text_A"+i+"Raw","行数",left,top,0xFFFFFFFF);
                    Jx3OriginalText.draw(graphics,original,"Text_A"+i+"RawV",Integer.toString(shape.lines),left,top,0xFFFFFFFF);
                    Jx3OriginalText.draw(graphics,original,"Text_A"+i+"Box","格子数量",left,top,0xFFFFFFFF);
                    Jx3OriginalText.draw(graphics,original,"Text_A"+i+"BoxV",Integer.toString(shape.count),left,top,0xFFFFFFFF);
                }
            }
            Jx3OriginalText.draw(graphics,original,"Text_Tip","锁定后按住 Shift 可拖动，主快捷栏可切换五页。",left,top,0xFFFFFFFF);
        }else{
            Jx3OriginalText.draw(graphics, original, "Text_UI_zoom", "界面缩放", left, top, 0xFFEEDDA7);
            Jx3OriginalText.draw(graphics, original, "Text_UIScale_0_0_0", "整体缩放", left, top, 0xFFFFFFFF);
            Jx3OriginalText.draw(graphics, original, "Text_UIScaleV", String.format(java.util.Locale.ROOT, "%.2f", draft.uiScale), left, top, 0xFFFFFFFF);
        }
        super.renderContents(graphics, mouseX, mouseY, partial);
        if(headTopPage&&Jx3HeadTopSupport.colorReady()){
            var at=colorControl();Jx3OriginalShadow.draw(graphics,new Jx3OriginalShadow.Fill((float)at.x(),(float)at.y(),(float)at.width(),(float)at.height(),(original.number("Shadow_Color","Alpha",255)<<24)|draft.headTop.color));
            if(colorPopup==null&&at.contains(mouseX,mouseY)){
                int r=draft.headTop.color>>16&255,g=draft.headTop.color>>8&255,b=draft.headTop.color&255;
                graphics.renderTooltip(font,Component.literal(String.format(java.util.Locale.ROOT,"#%02X%02X%02X (%d, %d, %d)",r,g,b,r,g,b)),mouseX,mouseY);
            }
        }
        if(colorPopup!=null){graphics.pose().pushPose();graphics.pose().translate(0,0,400);colorPopup.render(graphics,mouseX,mouseY);graphics.pose().popPose();}
    }

    @Override public boolean isPauseScreen() { return false; }
    @Override public void onClose() { minecraft.setScreen(parent); }
}
