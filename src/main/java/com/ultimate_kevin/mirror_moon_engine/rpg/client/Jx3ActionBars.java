package com.ultimate_kevin.mirror_moon_engine.rpg.client;

import com.ultimate_kevin.mirror_moon_engine.rpg.model.HudLayout;
import com.ultimate_kevin.mirror_moon_engine.rpg.model.Jx3ActionBarSlots;
import com.ultimate_kevin.mirror_moon_engine.rpg.model.Jx3ActionBarGeometry;
import com.ultimate_kevin.mirror_moon_engine.rpg.model.Jx3Viewport;
import com.ultimate_kevin.mirror_moon_engine.mod.Mod;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import java.util.List;
import java.util.Locale;
import static com.ultimate_kevin.mirror_moon_engine.rpg.model.HudLayout.Part.*;

/** ActionBar.lua anchors/spacing and MainBarPanel.ini's original controls. */
public final class Jx3ActionBars {
    public static final int CELL = 24;
    public static final int STEP = Jx3ActionBoxLayout.STEP; // Original44px Box plus2px horizontal gap.
    private Jx3ActionBars() {}
    private static int half(int value) { return (int) Math.round(value * .5); }
    public static boolean expanded() {
        return RpgClient.state.has("slots") && RpgClient.state.getAsJsonArray("slots").size() >= Jx3ActionBarSlots.TOTAL;
    }
    public static int count() { return expanded() ? Jx3ActionBarSlots.SLOTS_PER_BAR : 8; }
    public static com.ultimate_kevin.mirror_moon_engine.rpg.model.Jx3ActionBarGrid grid(HudLayout layout,HudLayout.Part part) {
        return switch(part){
            case CUSTOM1->layout.customBar1.grid();
            case CUSTOM2->layout.customBar2.grid();
            default->new com.ultimate_kevin.mirror_moon_engine.rpg.model.Jx3ActionBarGrid(count(),1);
        };
    }
    public static int gridWidth() { return Jx3ActionBarGeometry.width(count()); }
    public static int mainWidth() { var source=Jx3UiSkin.layout("mainbar");return source==null?gridWidth():half(source.width()); }
    public static int mainHeight() { var source=Jx3UiSkin.layout("mainbar");return source==null?CELL:half(source.height()); }
    public static float originX(HudLayout.Part part) { return part==PRIMARY?(float)Jx3ActionBarGeometry.primaryX(mainWidth(),count()):0; }
    public static float originY(HudLayout.Part part) { return originY(HudSettings.get(),part); }
    public static float originY(HudLayout layout,HudLayout.Part part) { return part==PRIMARY?(float)Jx3ActionBarGeometry.primaryY(mainHeight(),Jx3ActionBarGeometry.top(layout)):0; }
    public static List<HudLayout.Part> parts() { return List.of(PRIMARY,SECONDARY,CUSTOM1,CUSTOM2); }
    public static boolean shown(HudLayout layout,HudLayout.Part part) {
        return layout.parts.get(part).visible && (part!=SECONDARY||layout.showSecondBar);
    }
    public static boolean background(HudLayout layout,HudLayout.Part part) {
        var mc=Minecraft.getInstance();
        return layout.actionBarBackground.contains(part)||mc.screen instanceof Jx3HudLayoutScreen
                ||mc.screen instanceof Jx3SkillScreen||Jx3ActionBarDragging.carrying()
                ||mc.player!=null&&!mc.player.containerMenu.getCarried().isEmpty()
                ||mc.screen instanceof Jx3DesktopScreen<?> desktop&&(desktop.window(com.ultimate_kevin.mirror_moon_engine.rpg.runtime.RpgDesktopMenu.SKILLS) instanceof Jx3SkillScreen
                ||desktop.window(com.ultimate_kevin.mirror_moon_engine.rpg.runtime.RpgDesktopMenu.LIFE_CRAFT) instanceof Jx3LifeCraftScreen life&&life.draggingCraft());
    }
    static boolean occupied(int slot){return RpgClient.slot(slot)!=null||!item(slot).isEmpty()||lifeCraft(slot)!=null;}
    static Jx3LifeCraftCatalog.Entry lifeCraft(int slot) {
        if(!RpgClient.state.has("slots")||slot<0||slot>=RpgClient.state.getAsJsonArray("slots").size())return null;
        var data=RpgClient.state.getAsJsonArray("slots").get(slot).getAsJsonObject();
        return data.has("lifeCraft")?Jx3LifeCraftCatalog.entry(data.get("lifeCraft").getAsInt()):null;
    }
    public static int offset(HudLayout layout,HudLayout.Part part) {
        return switch(part) {
            case PRIMARY -> expanded()?Jx3ActionBarSlots.main(layout.actionBarPage,0):0;
            case SECONDARY -> expanded()?Jx3ActionBarSlots.SECONDARY:8;
            case CUSTOM1 -> Jx3ActionBarSlots.CUSTOM_ONE;
            case CUSTOM2 -> Jx3ActionBarSlots.CUSTOM_TWO;
            default -> -1;
        };
    }
    public static int boundSlot(int key) {
        if(!expanded()||!Jx3UiSkin.hudReady())return key<16?key:-1;
        return key<16?Jx3ActionBarSlots.main(HudSettings.get().actionBarPage,key):Jx3ActionBarSlots.SECONDARY+key-16;
    }
    public static boolean acceptsDrop(int slot,boolean shift) {
        if(!HudSettings.get().actionBarLocked||shift)return true;
        return !occupied(slot);
    }
    public static net.minecraft.world.item.ItemStack item(int slot) {
        var mc=Minecraft.getInstance();
        if(mc.player==null||!RpgClient.state.has("slots")||slot<0||slot>=RpgClient.state.getAsJsonArray("slots").size())return net.minecraft.world.item.ItemStack.EMPTY;
        var data=RpgClient.state.getAsJsonArray("slots").get(slot).getAsJsonObject();
        if(!data.has("item"))return net.minecraft.world.item.ItemStack.EMPTY;
        var reference=new com.ultimate_kevin.mirror_moon_engine.rpg.model.Jx3ItemShortcut(data.get("item").getAsString(),data.get("fingerprint").getAsString(),data.get("name").getAsString());
        for(int i=0;i<36;i++)if(reference.matches(mc.player.getInventory().getItem(i)))return mc.player.getInventory().getItem(i);
        var type=net.minecraftforge.registries.ForgeRegistries.ITEMS.getValue(new net.minecraft.resources.ResourceLocation(reference.item()));
        return type==null?net.minecraft.world.item.ItemStack.EMPTY:new net.minecraft.world.item.ItemStack(type);
    }

    private static Jx3Layout mainSource,bottomLayout,topLayout;
    private static Jx3Layout mainLayout(HudLayout layout){
        var source=Jx3UiSkin.layout("mainbar");
        if(source!=mainSource){
            mainSource=source;
            bottomLayout=source==null?null:source.withNumbers(java.util.Map.ofEntries(
                    java.util.Map.entry("Handle_MainBarPanel",java.util.Map.of("Top",52)),
                    java.util.Map.entry("CheckBox_Lock",java.util.Map.of("Left",86,"Top",82)),
                    java.util.Map.entry("CheckBox_UpDown",java.util.Map.of("Left",97,"Top",60)),
                    java.util.Map.entry("Btn_PageUp",java.util.Map.of("Left",853,"Top",66)),
                    java.util.Map.entry("Btn_PageDown",java.util.Map.of("Left",853,"Top",92)),
                    java.util.Map.entry("Btn_setting",java.util.Map.of("Left",884,"Top",82)),
                    java.util.Map.entry("Animate_KfAni",java.util.Map.of("Left",43,"Top",4)),
                    java.util.Map.entry("Box_Kungfu",java.util.Map.of("Left",43,"Top",4)),
                    java.util.Map.entry("Text_Kungfu",java.util.Map.of("Left",44,"Top",3)),
                    java.util.Map.entry("Image_CD",java.util.Map.of("Left",44,"Top",4)),
                    java.util.Map.entry("Image_KFBright",java.util.Map.of("Left",42,"Top",7)),
                    java.util.Map.entry("Text_Page",java.util.Map.of("Left",857,"Top",28))));
            topLayout=source==null?null:source.withNumbers(java.util.Map.ofEntries(
                    java.util.Map.entry("Handle_MainBarPanel",java.util.Map.of("Top",0)),
                    java.util.Map.entry("CheckBox_Lock",java.util.Map.of("Left",80,"Top",0)),
                    java.util.Map.entry("CheckBox_UpDown",java.util.Map.of("Left",97,"Top",37)),
                    java.util.Map.entry("Btn_PageUp",java.util.Map.of("Left",850,"Top",7)),
                    java.util.Map.entry("Btn_PageDown",java.util.Map.of("Left",850,"Top",30)),
                    java.util.Map.entry("Btn_setting",java.util.Map.of("Left",884,"Top",7)),
                    java.util.Map.entry("Animate_KfAni",java.util.Map.of("Left",42,"Top",12)),
                    java.util.Map.entry("Box_Kungfu",java.util.Map.of("Left",42,"Top",13)),
                    java.util.Map.entry("Text_Kungfu",java.util.Map.of("Left",44,"Top",12)),
                    java.util.Map.entry("Image_CD",java.util.Map.of("Left",44,"Top",13)),
                    java.util.Map.entry("Image_KFBright",java.util.Map.of("Left",41,"Top",12)),
                    java.util.Map.entry("Text_Page",java.util.Map.of("Left",857,"Top",21))));
        }
        return Jx3ActionBarGeometry.top(layout)?topLayout:bottomLayout;
    }
    static Jx3Layout.Rect control(String section) { return control(section,HudSettings.get()); }
    static Jx3Layout.Rect control(String section,HudLayout layout) {
        var source=mainLayout(layout);
        var sprite=Jx3UiSkin.sprite("mainbar/"+section.toLowerCase(Locale.ROOT));
        var r=source.rectangle(section,sprite==null?0:sprite.width,sprite==null?0:sprite.height);
        return new Jx3Layout.Rect(half(r.x()),half(r.y()),half(r.width()),half(r.height()));
    }
    private static boolean inside(Jx3Layout.Rect r,double x,double y) {
        return x>=r.x()&&x<r.x()+r.width()&&y>=r.y()&&y<r.y()+r.height();
    }
    private static void control(GuiGraphics graphics,HudLayout layout,String section,String state) {
        var r=control(section,layout);
        if(section.equals("CheckBox_UpDown")&&Jx3ActionBarGeometry.top(layout))state=switch(state){case "normal"->"checked";case "checked"->"normal";case "hover"->"checked_hover";case "checked_hover"->"hover";default->state;};
        Jx3UiSkin.drawState(graphics,"mainbar/"+section.toLowerCase(Locale.ROOT),state,r.x(),r.y(),r.width(),r.height());
    }
    public static void renderMain(GuiGraphics graphics,HudLayout layout) {
        var source=mainLayout(layout);
        if(source==null)return;
        int x=0;float y=source.number("Handle_MainBarPanel","Top",52)*.5f;
        // PosType=8 lays these original INI siblings out successively.
        for(int i=1;i<=16;i++) {
            String key="mainbar/image_bg"+i;var sprite=Jx3UiSkin.sprite(key);if(sprite==null)continue;
            int rawWidth=source.number("Image_Bg"+i,"Width",sprite.width);
            if(Jx3ActionBarGeometry.top(layout))Jx3OriginalImage.flipVertical(graphics,key,x*.5f,y,rawWidth*.5f,sprite.height*.5f);
            else Jx3OriginalImage.draw(graphics,key,0,255,x*.5f,y,rawWidth*.5f,sprite.height*.5f,.5f);
            x+=rawWidth;
        }
        var mc=Minecraft.getInstance();
        var heart=Jx3KungfuBars.current();var heartBox=control("Box_Kungfu",layout);
        if(heart!=null){
            SkillIcons.draw(graphics,heart,heartBox.x(),heartBox.y(),heartBox.width());
            var status=Jx3KungfuBars.state(heart);
            if(status!=null){double cooldown=Math.max(0,status.get("cooldown").getAsDouble()-(System.nanoTime()-RpgClient.stateReceived)/50_000_000d);
                if(cooldown>0)RpgHud.radial(graphics,heartBox.x(),heartBox.y(),heartBox.width(),cooldown/Math.max(1,heart.cooldownTicks),0xBB000000);}
        }
        else Jx3OriginalText.draw(graphics,source,"Text_Kungfu","心法",0,0,0xFFFFFFFF);
        double gx=mc.mouseHandler.xpos()*mc.getWindow().getGuiScaledWidth()/mc.getWindow().getScreenWidth();
        double gy=mc.mouseHandler.ypos()*mc.getWindow().getGuiScaledHeight()/mc.getWindow().getScreenHeight();
        var pointer=new org.joml.Matrix4f(graphics.pose().last().pose()).invert().transformPosition(new org.joml.Vector3f((float)gx,(float)gy,0));
        control(graphics,layout,"CheckBox_Lock",layout.actionBarLocked?(inside(control("CheckBox_Lock",layout),pointer.x,pointer.y)?"checked_hover":"checked"):
                inside(control("CheckBox_Lock",layout),pointer.x,pointer.y)?"hover":"normal");
        control(graphics,layout,"CheckBox_UpDown",layout.showSecondBar?(inside(control("CheckBox_UpDown",layout),pointer.x,pointer.y)?"checked_hover":"checked"):
                inside(control("CheckBox_UpDown",layout),pointer.x,pointer.y)?"hover":"normal");
        var assistant=source.rectangle("CheckBox_Assisant",0,0);
        boolean assistantHover=pointer.x>=assistant.x()*.5&&pointer.x<(assistant.x()+assistant.width())*.5
                &&pointer.y>=assistant.y()*.5&&pointer.y<(assistant.y()+assistant.height())*.5;
        String assistantState=Jx3SkillAssistant.enabled()?"checked":assistantHover?"hover":"normal";
        Jx3OriginalImage.draw(graphics,"mainbar/checkbox_assisant_"+assistantState,0,255,
                (assistant.x()+source.number("CheckBox_Assisant","ImageRelX",0))*.5f,assistant.y()*.5f,
                source.number("CheckBox_Assisant","ImageWidth",28)*.5f,source.number("CheckBox_Assisant","ImageHeight",28)*.5f,.5f);
        if(Jx3SkillAssistant.enabled()){
            String frame=Jx3UiSkin.animationFrame("mainbar/assistant_gear",Jx3SkillAssistant.elapsedMillis());
            var gear=source.rectangle("Animate_Gear",0,0);
            if(frame!=null)Jx3OriginalImage.draw(graphics,frame,0,255,gear.x()*.5f,gear.y()*.5f,gear.width()*.5f,gear.height()*.5f,.5f);
        }
        var key=com.ultimate_kevin.mirror_moon_engine.ClientInit.skillAssistant;
        Jx3OriginalText.draw(graphics,source,"Text_Num",key==null||key.isUnbound()?"":key.getTranslatedKeyMessage().getString(),0,0,0xFFFFFFFF);
        for(String button:List.of("Btn_PageUp","Btn_PageDown","Btn_setting"))
            control(graphics,layout,button,button.startsWith("Btn_Page")&&!expanded()?"disabled":inside(control(button,layout),pointer.x,pointer.y)?"hover":"normal");
        Jx3OriginalText.draw(graphics,source,"Text_Page",Integer.toString(expanded()?layout.actionBarPage:1),0,0,0xFFFFFFFF);
    }
    public static boolean clickControls(Minecraft mc,double x,double y) {
        return clickControls(mc,x,y,0);
    }
    public static boolean clickControls(Minecraft mc,double x,double y,int button) {
        if(button!=0&&button!=1)return false;
        var layout=HudSettings.get();if(!shown(layout,PRIMARY)||Jx3UiSkin.layout("mainbar")==null)return false;
        var view=Jx3UiMetrics.viewport(mc.getWindow().getGuiScaledWidth(),mc.getWindow().getGuiScaledHeight(),layout.uiScale);
        var frame=Jx3Hud.rectangleDesign(layout,PRIMARY,view.width(),view.height());
        x=(view.local(x)-frame.x())/frame.scale();y=(view.local(y)-frame.y())/frame.scale();
        if(inside(control("Box_Kungfu",layout),x,y)){
            if(Jx3KungfuBars.learned().isEmpty())RpgClient.notify("尚未习得心法",false);
            else if(Jx3KungfuPopupScreen.ready())mc.setScreen(new Jx3KungfuPopupScreen());
            return true;
        }
        if(button!=0)return false;
        if(inside(control("CheckBox_Assisant",layout),x,y)){Jx3SkillAssistant.toggle();return true;}
        if(inside(control("CheckBox_Lock",layout),x,y)){layout.actionBarLocked=!layout.actionBarLocked;HudSettings.save();return true;}
        if(inside(control("CheckBox_UpDown",layout),x,y)){layout.showSecondBar=!layout.showSecondBar;HudSettings.save();return true;}
        if(inside(control("Btn_setting",layout),x,y)){if(Jx3KungfuBindingScreen.ready())mc.setScreen(new Jx3KungfuBindingScreen(true));return true;}
        if(inside(control("Btn_PageUp",layout),x,y)||inside(control("Btn_PageDown",layout),x,y)) {
            if(expanded()){layout.actionBarPage=Jx3ActionBarSlots.page(layout.actionBarPage,inside(control("Btn_PageUp",layout),x,y)?-1:1);HudSettings.save();}
            return true;
        }
        return false;
    }
    static boolean heartTooltip(GuiGraphics graphics,HudLayout layout,double x,double y){
        if(!shown(layout,PRIMARY)||Mod.isCameraControlHeld())return false;
        var frame=Jx3Hud.rectangleDesign(layout,PRIMARY,graphics.guiWidth(),graphics.guiHeight());
        double localX=(x-frame.x())/frame.scale(),localY=(y-frame.y())/frame.scale();
        if(!inside(control("Box_Kungfu",layout),localX,localY))return false;
        var heart=Jx3KungfuBars.current();
        Jx3Tooltip.skill(graphics,Jx3UiSkin.font(18),List.of(net.minecraft.network.chat.Component.literal(heart==null?"心法":heart.name),
                net.minecraft.network.chat.Component.literal("左/右键选择心法")),(int)x,(int)y,"mainbar-heart");return true;
    }
}
