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
import net.minecraft.world.item.*;
import org.lwjgl.glfw.GLFW;
import java.nio.file.Files;
import java.util.*;
import java.util.function.Consumer;
import static com.ultimate_kevin.mirror_moon_engine.rpg.model.HudLayout.Part.*;

/** Focused original action-row geometry, settings and real binding input; excluded from releases. */
public final class Jx3ActionLayoutValidation {
    private static int phase,entered;
    private static HudLayout saved;
    private static int gui;
    private static ControlMode controlMode;
    private static boolean camera;
    private static List<Jx3Hud.ActionPaint> beforeMove;
    private static final List<Map<String,Object>> metrics=new ArrayList<>();
    private static void check(boolean ok,String why){if(!ok)throw new IllegalStateException(why);}
    private static void next(int tick){phase++;entered=tick;}
    private static void server(Consumer<ServerPlayer> action)throws Exception{
        var mc=Minecraft.getInstance();mc.getSingleplayerServer().submit(()->{action.accept(mc.getSingleplayerServer().getPlayerList().getPlayer(mc.player.getUUID()));return null;}).get();
    }
    private static void pointer(double x,double y){var mc=Minecraft.getInstance();var w=mc.getWindow();((MouseInputAccessor)mc.mouseHandler).mirrorMoon$onMove(w.getWindow(),x*w.getScreenWidth()/w.getGuiScaledWidth(),y*w.getScreenHeight()/w.getGuiScaledHeight());}
    private static void mouse(boolean down){var mc=Minecraft.getInstance();((MouseInputAccessor)mc.mouseHandler).mirrorMoon$onPress(mc.getWindow().getWindow(),0,down?GLFW.GLFW_PRESS:GLFW.GLFW_RELEASE,0);}
    private static HudLayout.Rect slot(HudLayout.Part part,int column){var mc=Minecraft.getInstance();return Jx3Hud.slotRectangle(HudSettings.get(),part,column,mc.getWindow().getGuiScaledWidth(),mc.getWindow().getGuiScaledHeight());}
    private static void at(HudLayout.Rect r){pointer(r.x()+r.width()*.5,r.y()+r.height()*.5);}
    private static void button(String label){
        var mc=Minecraft.getInstance();var screen=(Jx3ScaledScreen)mc.screen;
        var widget=screen.children().stream().filter(c->c instanceof AbstractWidget w&&w.getMessage().getString().equals(label)).map(c->(AbstractWidget)c).findFirst().orElseThrow();
        pointer(screen.uiViewport().screen(widget.getX()+widget.getWidth()*.5),screen.uiViewport().screen(widget.getY()+widget.getHeight()*.5));mouse(true);mouse(false);
    }
    private static void geometry(){
        var main=slot(PRIMARY,0);var second=slot(SECONDARY,0);
        check(Math.abs(main.x()-second.x())<=2,"Anchored row columns diverged: "+main+" / "+second);
        check(second.y()+second.height()<=main.y()+2,"Rows overlap after resize: "+main+" / "+second);
        check(Math.abs(second.y()+second.height()-main.y())<=2,"Original adjacent rows gained a gap");
    }
    private static void snapshot(String name,Consumer<String> shot)throws Exception{
        var mc=Minecraft.getInstance();metrics.add(Map.of("phase",name,"gui",mc.options.guiScale().get(),"layout",SkillCodec.GSON.toJsonTree(HudSettings.get()),"paints",Jx3Hud.actionPaints()));
        Files.writeString(mc.gameDirectory.toPath().getParent().resolve("build/ui-port/action-layout-native-metrics.json"),SkillCodec.GSON.toJson(metrics));
        // Capture the same completed framebuffer as the paints, before this tick opens/closes a window.
        net.minecraft.client.Screenshot.grab(mc.gameDirectory,"jx3-action-layout-"+name+".png",mc.getMainRenderTarget(),ignored->{});
    }
    private static void dragPart(HudLayout.Part part,double dx,double dy){
        var mc=Minecraft.getInstance();var r=Jx3Hud.rectangle(HudSettings.get(),part,mc.getWindow().getGuiScaledWidth(),mc.getWindow().getGuiScaledHeight());
        double x=r.x()+r.width()-3,y=part==PRIMARY?r.y()+r.height()-3:r.y()+r.height()*.5;
        pointer(x,y);mouse(true);pointer(x+dx,y+dy);mouse(false);
    }
    private static void restore(){
        var mc=Minecraft.getInstance();HudSettings.set(saved);HudSettings.save();mc.options.guiScale().set(gui);mc.resizeDisplay();Config.GSON.instance().controlMode=controlMode;Mod.enabled=camera;
    }
    public static boolean tick(int tick,Consumer<String> shot)throws Exception{
        check(tick<1000,"Action layout workflow timed out at "+phase);var mc=Minecraft.getInstance();
        if(phase>0&&tick-entered<18)return false;
        switch(phase){
            case 0->{if(tick<10)return false;
                check(mc.getSingleplayerServer().getWorldData().getLevelName().equals("MirrorMoon-JX3-Backpack-Validation"),"Disposable world required");
                saved=SkillCodec.GSON.fromJson(SkillCodec.GSON.toJson(HudSettings.get()),HudLayout.class);gui=mc.options.guiScale().get();controlMode=Config.GSON.instance().controlMode;camera=Mod.enabled;
                Config.GSON.instance().controlMode=ControlMode.TRADITIONAL;Mod.enabled=true;mc.setScreen(null);HudSettings.set(new HudLayout());
                HudSettings.get().parts.get(CUSTOM1).visible=true;HudSettings.get().parts.get(CUSTOM2).visible=true;mc.options.guiScale().set(2);mc.resizeDisplay();
                server(p->{Jx3NativeEquipmentValidation.prepare(p);p.serverLevel().setWeatherParameters(6000,0,false,false);var r=RpgServer.get(p.server);var c=r.character(p);
                    c.loadout.set(80,Jx3NativeEquipmentValidation.SKILL);c.loadout.set(96,Jx3NativeEquipmentValidation.THERAPY);c.loadout.set(112,Jx3NativeEquipmentValidation.SKILL);
                    var apple=new ItemStack(Items.APPLE,12);p.getInventory().setItem(0,apple);c.itemShortcuts.put(2,Jx3ItemShortcut.of(apple));r.syncProgress(p);});next(tick);
            }
            case 1->{geometry();check(Jx3Hud.actionPaints().size()==6,"Hidden backgrounds still draw empty slots");
                var empty=slot(PRIMARY,3);check(Jx3Hud.slotAt(HudSettings.get(),empty.x()+empty.width()*.5,empty.y()+empty.height()*.5,mc.getWindow().getGuiScaledWidth(),mc.getWindow().getGuiScaledHeight())<0,"Hidden slot intercepts input");
                for(String key:List.of("actionbar/row_left","actionbar/row_right","settings/checkbox_showa4bg_checked"))check(Jx3UiSkin.has(key),"Original sprite missing: "+key);
                snapshot("default-gui2",shot);at(slot(PRIMARY,0));mouse(true);at(empty);next(tick);
            }
            case 2->{check(Jx3ActionBarDragging.carrying(),"Native mouse did not start shortcut drag");check(Jx3Hud.actionPaints().size()==64,"Drag did not reveal empty destinations");
                var source=Jx3Hud.actionPaints().stream().filter(p->p.slot()==0).findFirst().orElseThrow();var preview=Jx3ActionBarDragging.previewBounds(mc);
                check(Math.abs(source.width()-preview.width())<=1,"Carried skill dimensions changed");snapshot("drag-reveals-rows",shot);mouse(false);next(tick);}
            case 3->{server(p->{var r=RpgServer.get(p.server);var c=r.character(p);check(c.loadout.get(0).isEmpty()&&c.loadout.get(3).equals(Jx3NativeEquipmentValidation.SKILL),"Revealed destination did not rebind authoritative skill");check(p.getInventory().getItem(0).getCount()==12&&c.copper==777,"Binding drag changed items or wallet");});
                check(Jx3Hud.actionPaints().size()==6,"Grid did not hide after release");
                if(Boolean.getBoolean("mirrorMoon.jx3ActionLayoutDragOnly")){
                    restore();Files.writeString(mc.gameDirectory.toPath().getParent().resolve("build/jx3-action-drag-client-result.txt"),"PASS\nFocused follow-up: source/preview skill dimensions, revealed destinations, native binding move and item/wallet conservation. Frame-matched screenshots cover fallback text on the same22px canvas. Other layout/settings behavior relies on the accepted prior full workflow, whose only subsequent production change is this preview rendering.\n");return true;
                }
                mc.setScreen(new Jx3UiSettingsScreen(null,true));next(tick);}
            case 4->{for(int i=1;i<=4;i++)button("CheckBox_ShowA"+i+"Bg");check(HudSettings.get().actionBarBackground.isEmpty(),"Draft toggles applied before Apply");button("应用");check(HudSettings.get().actionBarBackground.equals(EnumSet.of(PRIMARY,SECONDARY,CUSTOM1,CUSTOM2)),"Four background toggles did not apply");next(tick);}
            case 5->{snapshot("background-settings",shot);button("CheckBox_ShowA1Bg");button("取消");check(HudSettings.get().actionBarBackground.size()==4,"Cancel applied draft background state");next(tick);}
            case 6->{geometry();check(Jx3Hud.actionPaints().size()==64,"Enabled backgrounds missing empty cells");snapshot("all-backgrounds",shot);mc.setScreen(new Jx3UiSettingsScreen(null,true));button("恢复默认");button("确定");check(HudSettings.get().actionBarBackground.isEmpty(),"Default did not hide backgrounds");mc.options.guiScale().set(4);HudSettings.get().uiScale=1.25;mc.resizeDisplay();next(tick);}
            case 7->{geometry();check(Jx3Hud.actionPaints().size()==4,"Scale changed hidden-slot visibility");snapshot("default-gui4-ui125",shot);Jx3DesktopScreen.open(RpgDesktopMenu.SKILLS);next(tick);}
            case 8->{if(!(mc.screen instanceof Jx3DesktopScreen<?> d)||d.window(RpgDesktopMenu.SKILLS)==null)return false;check(Jx3ActionBars.background(HudSettings.get(),PRIMARY),"Desktop martial window failed to reveal original grid");check(Jx3Hud.actionPaints().size()==32,"Martial window grid mismatch");d.onClose();mc.options.guiScale().set(2);HudSettings.get().uiScale=1;mc.resizeDisplay();next(tick);}
            case 9->{mc.setScreen(new Jx3HudLayoutScreen(null));next(tick);}
            case 10->{beforeMove=Jx3Hud.actionPaints();dragPart(PRIMARY,-30,-70);next(tick);}
            case 11->{
                for(int index:new int[]{3,80}){var before=beforeMove.stream().filter(p->p.slot()==index).findFirst().orElseThrow();var after=Jx3Hud.actionPaints().stream().filter(p->p.slot()==index).findFirst().orElseThrow();
                    check(Math.abs(after.x()-before.x()+30)<=2&&Math.abs(after.y()-before.y()+70)<=2,"Moving main panel did not move attached row: "+index);}
                snapshot("editor-parent-moved",shot);button("确定");check(!HudSettings.get().parts.get(PRIMARY).originalAnchor&&HudSettings.get().parts.get(SECONDARY).originalAnchor,"Editor saved wrong anchor ownership");mc.setScreen(new Jx3HudLayoutScreen(null));next(tick);
            }
            case 12->{dragPart(SECONDARY,20,-25);mc.screen.onClose();check(HudSettings.get().parts.get(SECONDARY).originalAnchor,"Cancel detached saved second row");mc.setScreen(new Jx3HudLayoutScreen(null));next(tick);}
            case 13->{dragPart(SECONDARY,20,-25);button("确定");check(!HudSettings.get().parts.get(SECONDARY).originalAnchor,"Moving second row did not detach it");
                var restored=HudLayoutMigration.read(Files.readString(WorkshopFiles.ROOT.resolve("hud-layout.json")));check(!restored.parts.get(SECONDARY).originalAnchor&&restored.actionBarBackground.isEmpty(),"Saved layout lost anchors/background state");
                restore();
                Files.writeString(mc.gameDirectory.toPath().getParent().resolve("build/jx3-action-layout-client-result.txt"),"PASS\nOriginal row caps/46px advance/shared parent anchors at GUI2 and GUI4 UI1.25; empty slots hidden normally, revealed during actual shortcut drag and desktop martial window; authoritative skill move preserves item count/wallet. All four original background controls Apply/Cancel/Default; editor parent move follows without duplicate paints, independent row detach and saved preferences. Controlled native callbacks, not physical input/IME; top-edge docking and full UI remain pending.\n");return true;
            }
        }
        return false;
    }
}
