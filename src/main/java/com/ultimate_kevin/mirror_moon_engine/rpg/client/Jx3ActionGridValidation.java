package com.ultimate_kevin.mirror_moon_engine.rpg.client;

import com.ultimate_kevin.mirror_moon_engine.client.ControlMode;
import com.ultimate_kevin.mirror_moon_engine.config.Config;
import com.ultimate_kevin.mirror_moon_engine.mixin.MouseInputAccessor;
import com.ultimate_kevin.mirror_moon_engine.mixin.KeyboardInputAccessor;
import com.ultimate_kevin.mirror_moon_engine.mod.Mod;
import com.ultimate_kevin.mirror_moon_engine.rpg.model.*;
import com.ultimate_kevin.mirror_moon_engine.rpg.runtime.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.*;
import org.lwjgl.glfw.GLFW;
import java.nio.file.Files;
import java.util.*;
import java.util.function.Consumer;
import static com.ultimate_kevin.mirror_moon_engine.rpg.model.HudLayout.Part.*;

/** Focused count/line controls, multiline hits and server binding preservation; excluded from releases. */
public final class Jx3ActionGridValidation {
    private static int phase,entered,gui;
    private static HudLayout saved;
    private static ControlMode controlMode;
    private static boolean camera;
    private static final List<Map<String,Object>> metrics=new ArrayList<>();
    private static void check(boolean ok,String why){if(!ok)throw new IllegalStateException(why);}
    private static void next(int tick){phase++;entered=tick;}
    private static void server(Consumer<ServerPlayer> action)throws Exception{
        var mc=Minecraft.getInstance();mc.getSingleplayerServer().submit(()->{action.accept(mc.getSingleplayerServer().getPlayerList().getPlayer(mc.player.getUUID()));return null;}).get();
    }
    private static void pointer(double x,double y){var mc=Minecraft.getInstance();var w=mc.getWindow();((MouseInputAccessor)mc.mouseHandler).mirrorMoon$onMove(w.getWindow(),x*w.getScreenWidth()/w.getGuiScaledWidth(),y*w.getScreenHeight()/w.getGuiScaledHeight());}
    private static void mouse(boolean down){var mc=Minecraft.getInstance();((MouseInputAccessor)mc.mouseHandler).mirrorMoon$onPress(mc.getWindow().getWindow(),0,down?GLFW.GLFW_PRESS:GLFW.GLFW_RELEASE,0);}
    private static void key(int key){var mc=Minecraft.getInstance();var input=(KeyboardInputAccessor)mc.keyboardHandler;input.mirrorMoon$keyPress(mc.getWindow().getWindow(),key,0,GLFW.GLFW_PRESS,0);input.mirrorMoon$keyPress(mc.getWindow().getWindow(),key,0,GLFW.GLFW_RELEASE,0);}
    private static HudLayout.Rect slot(HudLayout.Part part,int index){var mc=Minecraft.getInstance();return Jx3Hud.slotRectangle(HudSettings.get(),part,index,mc.getWindow().getGuiScaledWidth(),mc.getWindow().getGuiScaledHeight());}
    private static void at(HudLayout.Rect r){pointer(r.x()+r.width()*.5,r.y()+r.height()*.5);}
    private static void button(String label){
        var mc=Minecraft.getInstance();check(mc.screen instanceof Jx3ScaledScreen,"Settings screen closed before "+label);var screen=(Jx3ScaledScreen)mc.screen;
        var widget=screen.children().stream().filter(c->c instanceof AbstractWidget w&&w.getMessage().getString().equals(label)).map(c->(AbstractWidget)c).findFirst().orElseThrow();
        pointer(screen.uiViewport().screen(widget.getX()+widget.getWidth()*.5),screen.uiViewport().screen(widget.getY()+widget.getHeight()*.5));mouse(true);mouse(false);
    }
    private static void value(String suffix,int value){button("Scroll_"+suffix);key(GLFW.GLFW_KEY_HOME);for(int i=1;i<value;i++)key(GLFW.GLFW_KEY_RIGHT);}
    private static void shape(HudLayout.Part part){
        var mc=Minecraft.getInstance();var w=mc.getWindow();var layout=HudSettings.get();var grid=Jx3ActionBars.grid(layout,part);int offset=Jx3ActionBars.offset(layout,part);
        for(int i=0;i<grid.count();i++){var r=slot(part,i);check(Jx3Hud.slotAt(layout,r.x()+r.width()*.5,r.y()+r.height()*.5,w.getGuiScaledWidth(),w.getGuiScaledHeight())==offset+i,"Wrong multiline hit: "+part+"/"+i);}
        check(Jx3Hud.actionPaints().stream().filter(p->p.slot()>=offset&&p.slot()<offset+16).count()==grid.count(),"Hidden count still painted: "+part);
        if(grid.rowCount(grid.rows()-1)<grid.columns()){
            var last=slot(part,grid.count()-1);double x=last.x()+last.width()*1.5,y=last.y()+last.height()*.5;
            check(Jx3Hud.slotAt(layout,x,y,w.getGuiScaledWidth(),w.getGuiScaledHeight())<0,"Partial-row tail accepts phantom drop");
        }
    }
    private static void snapshot(String name)throws Exception{
        var mc=Minecraft.getInstance();metrics.add(Map.of("phase",name,"gui",mc.options.guiScale().get(),"layout",SkillCodec.GSON.toJsonTree(HudSettings.get()),"paints",Jx3Hud.actionPaints()));
        Files.writeString(mc.gameDirectory.toPath().getParent().resolve("build/ui-port/action-grid-native-metrics.json"),SkillCodec.GSON.toJson(metrics));
        net.minecraft.client.Screenshot.grab(mc.gameDirectory,"jx3-action-grid-"+name+".png",mc.getMainRenderTarget(),ignored->{});
    }
    public static boolean tick(int tick,Consumer<String> shot)throws Exception{
        check(tick<850,"Action grid workflow timed out at "+phase);var mc=Minecraft.getInstance();
        if(phase>0&&tick-entered<18)return false;
        switch(phase){
            case 0->{if(tick<10)return false;
                check(mc.getSingleplayerServer().getWorldData().getLevelName().equals("MirrorMoon-JX3-Backpack-Validation"),"Disposable world required");
                saved=SkillCodec.GSON.fromJson(SkillCodec.GSON.toJson(HudSettings.get()),HudLayout.class);gui=mc.options.guiScale().get();controlMode=Config.GSON.instance().controlMode;camera=Mod.enabled;
                Config.GSON.instance().controlMode=ControlMode.TRADITIONAL;Mod.enabled=true;mc.setScreen(null);HudSettings.set(new HudLayout());
                for(var part:List.of(CUSTOM1,CUSTOM2)){var p=HudSettings.get().parts.get(part);p.visible=true;p.originalAnchor=false;p.x=part==CUSTOM1?.85:.45;p.y=part==CUSTOM1?.4:.65;HudSettings.get().actionBarBackground.add(part);}
                mc.options.guiScale().set(2);mc.resizeDisplay();
                server(p->{Jx3NativeEquipmentValidation.prepare(p);p.serverLevel().setWeatherParameters(6000,0,false,false);var r=RpgServer.get(p.server);var c=r.character(p);
                    for(int i=96;i<112;i++)c.loadout.set(i,Jx3NativeEquipmentValidation.SKILL);
                    for(int i=112;i<122;i++)c.loadout.set(i,Jx3NativeEquipmentValidation.THERAPY);
                    var apple=new ItemStack(Items.APPLE,12);p.getInventory().setItem(0,apple);c.loadout.set(99,"");c.itemShortcuts.put(99,Jx3ItemShortcut.of(apple));r.syncProgress(p);});
                next(tick);
            }
            case 1->{mc.setScreen(new Jx3UiSettingsScreen(null,true));value("A3Raw",3);value("A3Box",16);value("A4Raw",2);value("A4Box",11);
                check(HudSettings.get().customBar1.lines==1&&HudSettings.get().customBar2.count==16,"Draft applied before Apply");button("应用");
                check(HudSettings.get().customBar1.grid().equals(new Jx3ActionBarGrid(16,3))&&HudSettings.get().customBar2.grid().equals(new Jx3ActionBarGrid(11,2)),"Independent original controls did not apply");next(tick);}
            case 2->{snapshot("settings");button("确定");next(tick);}
            case 3->{shape(CUSTOM1);shape(CUSTOM2);snapshot("multiline");at(slot(CUSTOM1,15));mouse(true);at(slot(CUSTOM2,10));next(tick);}
            case 4->{check(Jx3ActionBarDragging.carrying(),"Native drag did not pick multiline slot");
                var source=Jx3Hud.actionPaints().stream().filter(p->p.slot()==111).findFirst().orElseThrow();var preview=Jx3ActionBarDragging.previewBounds(mc);
                check(Math.abs(source.width()-preview.width())<=1,"Multiline drag changed icon dimensions");snapshot("drag-last-row");mouse(false);next(tick);}
            case 5->{server(p->{var c=RpgServer.get(p.server).character(p);check(c.loadout.get(111).isEmpty()&&c.loadout.get(122).equals(Jx3NativeEquipmentValidation.SKILL),"Multiline native drop missed authoritative binding");check(p.getInventory().getItem(0).getCount()==12&&c.copper==777,"Shortcut drag changed item count or wallet");});
                mc.setScreen(new Jx3UiSettingsScreen(null,true));value("A3Box",5);button("确定");next(tick);}
            case 6->{shape(CUSTOM1);check(HudSettings.get().customBar1.grid().equals(new Jx3ActionBarGrid(5,3)),"Count did not shrink");
                server(p->check(RpgServer.get(p.server).character(p).loadout.get(110).equals(Jx3NativeEquipmentValidation.SKILL),"Hiding cells deleted binding"));
                snapshot("count-five");mc.setScreen(new Jx3UiSettingsScreen(null,true));value("A3Box",16);value("A3Raw",16);button("确定");mc.options.guiScale().set(4);HudSettings.get().uiScale=1.25;mc.resizeDisplay();next(tick);}
            case 7->{shape(CUSTOM1);shape(CUSTOM2);check(Jx3ActionBars.grid(HudSettings.get(),CUSTOM1).rows()==16,"Vertical layout lost rows");snapshot("vertical-gui4-ui125");
                HudSettings.save();var restored=HudLayoutMigration.read(Files.readString(WorkshopFiles.ROOT.resolve("hud-layout.json")));check(restored.customBar1.grid().equals(new Jx3ActionBarGrid(16,16))&&restored.customBar2.grid().equals(new Jx3ActionBarGrid(11,2)),"Saved preferences lost independent shapes");
                mc.setScreen(new Jx3UiSettingsScreen(null,true));value("A3Raw",4);button("取消");check(HudSettings.get().customBar1.lines==16,"Cancel applied draft shape");
                mc.setScreen(new Jx3UiSettingsScreen(null,true));button("恢复默认");button("确定");
                check(HudSettings.get().customBar1.grid().equals(new Jx3ActionBarGrid(16,1))&&HudSettings.get().customBar2.grid().equals(new Jx3ActionBarGrid(16,1)),"Default did not reset both shapes");
                server(p->check(RpgServer.get(p.server).character(p).loadout.get(122).equals(Jx3NativeEquipmentValidation.SKILL),"UI defaults erased bindings"));
                HudSettings.set(saved);HudSettings.save();mc.options.guiScale().set(gui);mc.resizeDisplay();Config.GSON.instance().controlMode=controlMode;Mod.enabled=camera;
                Files.writeString(mc.gameDirectory.toPath().getParent().resolve("build/jx3-action-grid-client-result.txt"),"PASS\nOriginal independent 1..16 line/count settings Apply/Cancel/Default; 16/3 and 11/2 partial rows, every visible native hit and absent-tail exclusion; native last-row binding drag with constant preview dimensions, item/wallet conservation; hiding/revealing preserves server bindings; saved preferences and GUI4 UI1.25 vertical16-row layout. Five frame-matched screenshots. Controlled native callbacks, not physical input or IME.\n");return true;
            }
        }
        return false;
    }
}
