package com.ultimate_kevin.mirror_moon_engine.rpg.client;

import com.ultimate_kevin.mirror_moon_engine.client.ControlMode;
import com.ultimate_kevin.mirror_moon_engine.config.Config;
import com.ultimate_kevin.mirror_moon_engine.mixin.MouseInputAccessor;
import com.ultimate_kevin.mirror_moon_engine.mod.Mod;
import com.ultimate_kevin.mirror_moon_engine.rpg.model.*;
import com.ultimate_kevin.mirror_moon_engine.rpg.runtime.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.server.level.ServerPlayer;
import org.lwjgl.glfw.GLFW;
import java.nio.file.Files;
import java.util.*;
import java.util.function.Consumer;
import static com.ultimate_kevin.mirror_moon_engine.rpg.model.HudLayout.Part.*;

/** One native workflow for original upper/lower action layout and popup origin; excluded from releases. */
public final class Jx3ActionDockValidation {
    private static int phase,entered,gui;
    private static HudLayout saved;
    private static ControlMode mode;
    private static boolean camera;
    private static final List<Map<String,Object>> metrics=new ArrayList<>();
    private static void check(boolean ok,String why){if(!ok)throw new IllegalStateException(why);}
    private static void next(int tick){phase++;entered=tick;}
    private static void server(Consumer<ServerPlayer> action)throws Exception{var mc=Minecraft.getInstance();mc.getSingleplayerServer().submit(()->{action.accept(mc.getSingleplayerServer().getPlayerList().getPlayer(mc.player.getUUID()));return null;}).get();}
    private static void pointer(double x,double y){var mc=Minecraft.getInstance();var w=mc.getWindow();((MouseInputAccessor)mc.mouseHandler).mirrorMoon$onMove(w.getWindow(),x*w.getScreenWidth()/w.getGuiScaledWidth(),y*w.getScreenHeight()/w.getGuiScaledHeight());}
    private static void mouse(boolean down){var mc=Minecraft.getInstance();((MouseInputAccessor)mc.mouseHandler).mirrorMoon$onPress(mc.getWindow().getWindow(),0,down?GLFW.GLFW_PRESS:GLFW.GLFW_RELEASE,0);}
    private static HudLayout.Rect slot(HudLayout.Part part,int index){var mc=Minecraft.getInstance();return Jx3Hud.slotRectangle(HudSettings.get(),part,index,mc.getWindow().getGuiScaledWidth(),mc.getWindow().getGuiScaledHeight());}
    private static void at(HudLayout.Rect r){pointer(r.x()+r.width()*.5,r.y()+r.height()*.5);}
    private static void button(String label){var screen=(Jx3ScaledScreen)Minecraft.getInstance().screen;var widget=screen.children().stream().filter(c->c instanceof AbstractWidget w&&w.getMessage().getString().equals(label)).map(c->(AbstractWidget)c).findFirst().orElseThrow();pointer(screen.uiViewport().screen(widget.getX()+widget.getWidth()*.5),screen.uiViewport().screen(widget.getY()+widget.getHeight()*.5));mouse(true);mouse(false);}
    private static void control(String section){
        var mc=Minecraft.getInstance();var w=mc.getWindow();var hud=HudSettings.get();var view=Jx3UiMetrics.viewport(w.getGuiScaledWidth(),w.getGuiScaledHeight(),hud.uiScale);
        var frame=Jx3Hud.rectangleDesign(hud,PRIMARY,view.width(),view.height());var r=Jx3ActionBars.control(section);
        pointer(view.screen(frame.x()+(r.x()+r.width()*.5)*frame.scale()),view.screen(frame.y()+(r.y()+r.height()*.5)*frame.scale()));mouse(true);mouse(false);
    }
    private static void dragMain(boolean top){
        var mc=Minecraft.getInstance();var w=mc.getWindow();var r=Jx3Hud.rectangle(HudSettings.get(),PRIMARY,w.getGuiScaledWidth(),w.getGuiScaledHeight());
        double x=r.x()+r.width()-3,y=r.y()+r.height()-3,target=top?28:w.getGuiScaledHeight()-r.height()-12;
        pointer(x,y);mouse(true);pointer(x,y+target-r.y());mouse(false);
    }
    private static void paints(boolean top){
        var a=Jx3Hud.actionPaints().stream().filter(p->p.slot()==0).findFirst().orElseThrow();var b=Jx3Hud.actionPaints().stream().filter(p->p.slot()==80).findFirst().orElseThrow();
        double scale=a.height()/22,step=24*scale;
        check(Math.abs(a.x()-b.x())<=scale+.01,"Docked rows no longer share horizontal anchor");
        check(Math.abs((top?b.y()-a.y():a.y()-b.y())-step)<=scale+.01,"Main/secondary order or gap wrong: "+top+" / "+a+" / "+b);
        check(Jx3Hud.actionPaints().size()==32,"Editor or normal HUD drew duplicate/ghost rows");
    }
    private static void hits(){var mc=Minecraft.getInstance();var w=mc.getWindow();for(var part:List.of(PRIMARY,SECONDARY))for(int i=0;i<16;i++){
        var r=slot(part,i);check(Jx3Hud.slotAt(HudSettings.get(),r.x()+r.width()*.5,r.y()+r.height()*.5,w.getGuiScaledWidth(),w.getGuiScaledHeight())==Jx3ActionBars.offset(HudSettings.get(),part)+i,"Old row position still intercepts: "+part+"/"+i);}}
    private static Jx3Layout.Rect popup()throws Exception{var field=Jx3KungfuBindingScreen.class.getDeclaredField("panel");field.setAccessible(true);return (Jx3Layout.Rect)field.get(Minecraft.getInstance().screen);}
    private static void popupPosition(boolean top)throws Exception{
        check(Minecraft.getInstance().screen instanceof Jx3KungfuBindingScreen,"Gear did not open original preset window");
        var mc=Minecraft.getInstance();var screen=(Jx3ScaledScreen)mc.screen;var panel=popup();var w=mc.getWindow();var hud=HudSettings.get();var view=Jx3UiMetrics.viewport(w.getGuiScaledWidth(),w.getGuiScaledHeight(),hud.uiScale);
        var frame=Jx3Hud.rectangleDesign(hud,PRIMARY,view.width(),view.height());var gear=Jx3ActionBars.control("Btn_setting");
        double y=screen.uiViewport().local(view.screen(frame.y()+gear.y()*frame.scale()))-(top?0:panel.height());
        check(Math.abs(panel.y()-Math.max(0,Math.min(screen.uiViewport().height()-panel.height(),y)))<=1,"Preset popup did not follow gear/edge");
    }
    private static void snapshot(String name)throws Exception{
        var mc=Minecraft.getInstance();var record=new LinkedHashMap<String,Object>();record.put("phase",name);record.put("gui",mc.options.guiScale().get());record.put("layout",SkillCodec.GSON.toJsonTree(HudSettings.get()));record.put("paints",Jx3Hud.actionPaints());
        if(mc.screen instanceof Jx3KungfuBindingScreen)record.put("popup",popup());metrics.add(record);
        Files.writeString(mc.gameDirectory.toPath().getParent().resolve("build/ui-port/action-dock-native-metrics.json"),SkillCodec.GSON.toJson(metrics));
        net.minecraft.client.Screenshot.grab(mc.gameDirectory,"jx3-action-dock-"+name+".png",mc.getMainRenderTarget(),ignored->{});
    }
    public static boolean tick(int tick,Consumer<String> shot)throws Exception{
        check(tick<1000,"Action dock workflow timed out at "+phase);var mc=Minecraft.getInstance();if(phase>0&&tick-entered<18)return false;
        switch(phase){
            case 0->{if(tick<10)return false;check(mc.getSingleplayerServer().getWorldData().getLevelName().equals("MirrorMoon-JX3-Backpack-Validation"),"Disposable world required");
                saved=SkillCodec.GSON.fromJson(SkillCodec.GSON.toJson(HudSettings.get()),HudLayout.class);gui=mc.options.guiScale().get();mode=Config.GSON.instance().controlMode;camera=Mod.enabled;
                Config.GSON.instance().controlMode=ControlMode.TRADITIONAL;Mod.enabled=true;mc.setScreen(null);HudSettings.set(new HudLayout());
                for(var part:HudLayout.Part.values())HudSettings.get().parts.get(part).visible=part==PRIMARY||part==SECONDARY;
                HudSettings.get().actionBarBackground.addAll(List.of(PRIMARY,SECONDARY));mc.options.guiScale().set(2);mc.resizeDisplay();
                server(p->{Jx3NativeEquipmentValidation.prepare(p);p.serverLevel().setWeatherParameters(6000,0,false,false);var r=RpgServer.get(p.server);r.character(p).loadout.set(80,Jx3NativeEquipmentValidation.SKILL);r.syncProgress(p);});next(tick);}
            case 1->{paints(false);snapshot("bottom-gui2");mc.setScreen(new Jx3HudLayoutScreen(null));next(tick);}
            case 2->{dragMain(true);next(tick);}
            case 3->{check(!Jx3ActionBarGeometry.top(HudSettings.get()),"Editor changed saved orientation before confirmation");paints(true);snapshot("editor-top");button("确定");next(tick);}
            case 4->{check(Jx3ActionBarGeometry.top(HudSettings.get()),"Editor did not save top placement");paints(true);hits();snapshot("top-gui2");
                control("Btn_PageUp");check(HudSettings.get().actionBarPage==5,"Top page-up hit failed");control("Btn_PageDown");check(HudSettings.get().actionBarPage==1,"Top page-down hit failed");
                control("CheckBox_Lock");check(HudSettings.get().actionBarLocked,"Top lock hit failed");control("CheckBox_Lock");
                control("CheckBox_UpDown");check(!HudSettings.get().showSecondBar,"Top expand hit failed");control("CheckBox_UpDown");
                at(slot(PRIMARY,1));mouse(true);at(slot(SECONDARY,3));next(tick);}
            case 5->{check(Jx3ActionBarDragging.carrying(),"Top shortcut drag failed");var source=Jx3Hud.actionPaints().stream().filter(p->p.slot()==1).findFirst().orElseThrow();check(Math.abs(source.width()-Jx3ActionBarDragging.previewBounds(mc).width())<=1,"Top preview changed icon size");mouse(false);next(tick);}
            case 6->{server(p->{var c=RpgServer.get(p.server).character(p);check(c.loadout.get(1).isEmpty()&&c.loadout.get(83).equals(Jx3NativeEquipmentValidation.THERAPY),"Top drag missed server binding");check(c.copper==777,"Top controls changed wallet");});control("Btn_setting");next(tick);}
            case 7->{popupPosition(true);snapshot("preset-top");mc.screen.onClose();mc.options.guiScale().set(4);HudSettings.get().uiScale=1.25;mc.resizeDisplay();next(tick);}
            case 8->{paints(true);hits();snapshot("top-gui4-ui125");mc.setScreen(new Jx3HudLayoutScreen(null));next(tick);}
            case 9->{dragMain(false);next(tick);}
            case 10->{paints(false);mc.screen.onClose();check(Jx3ActionBarGeometry.top(HudSettings.get()),"Cancel saved draft bottom edge");mc.setScreen(new Jx3HudLayoutScreen(null));dragMain(false);button("确定");next(tick);}
            case 11->{check(!Jx3ActionBarGeometry.top(HudSettings.get()),"Editor did not save bottom placement");paints(false);hits();
                var restored=HudLayoutMigration.read(Files.readString(WorkshopFiles.ROOT.resolve("hud-layout.json")));check(!Jx3ActionBarGeometry.top(restored)&&!restored.parts.get(PRIMARY).originalAnchor,"Reload lost moved position/edge");
                control("Btn_setting");next(tick);}
            case 12->{popupPosition(false);snapshot("preset-bottom-gui4-ui125");mc.screen.onClose();
                HudSettings.set(saved);HudSettings.save();mc.options.guiScale().set(gui);mc.resizeDisplay();Config.GSON.instance().controlMode=mode;Mod.enabled=camera;
                Files.writeString(mc.gameDirectory.toPath().getParent().resolve("build/jx3-action-dock-client-result.txt"),"PASS\nNative editor move bottom-to-top with live draft rendering, confirm/cancel and saved position; original up/down row anchors at GUI2/GUI4 UI1.25, all32 cell hits, top page/lock/expand controls, top authoritative cross-row skill drag with stable preview size, original preset-popup origins in both orientations. Six current-frame screenshots. Controlled callbacks, not physical mouse/IME.\n");return true;}
        }
        return false;
    }
}
