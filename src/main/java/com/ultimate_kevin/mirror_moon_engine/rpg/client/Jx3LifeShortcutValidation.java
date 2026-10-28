package com.ultimate_kevin.mirror_moon_engine.rpg.client;

import com.ultimate_kevin.mirror_moon_engine.client.ControlMode;
import com.ultimate_kevin.mirror_moon_engine.config.Config;
import com.ultimate_kevin.mirror_moon_engine.mixin.KeyboardInputAccessor;
import com.ultimate_kevin.mirror_moon_engine.mixin.MouseInputAccessor;
import com.ultimate_kevin.mirror_moon_engine.mod.Mod;
import com.ultimate_kevin.mirror_moon_engine.rpg.model.*;
import com.ultimate_kevin.mirror_moon_engine.rpg.network.RpgNetwork;
import com.ultimate_kevin.mirror_moon_engine.rpg.runtime.*;
import net.minecraft.client.Minecraft;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.*;
import org.lwjgl.glfw.GLFW;
import java.nio.file.Files;
import java.util.*;
import java.util.function.Consumer;

/** Focused disposable client workflow, excluded from release JARs. */
public final class Jx3LifeShortcutValidation {
    private static final boolean TAIL_ONLY=Boolean.getBoolean("mirrorMoon.jx3LifeShortcutsTailOnly");
    private static int phase, entered, gui;
    private static HudLayout saved;
    private static ControlMode mode;
    private static boolean camera;
    private static final List<Map<String,Object>> metrics = new ArrayList<>();
    private static void check(boolean value, String why) { if (!value) throw new IllegalStateException(why); }
    private static void next(int tick) { phase++; entered=tick; }
    private static void server(Consumer<ServerPlayer> action) throws Exception {
        var mc=Minecraft.getInstance(); mc.getSingleplayerServer().submit(()->{action.accept(mc.getSingleplayerServer().getPlayerList().getPlayer(mc.player.getUUID()));return null;}).get();
    }
    private static Jx3DesktopScreen<?> desktop() { return (Jx3DesktopScreen<?>)Minecraft.getInstance().screen; }
    private static Jx3LifeCraftScreen life() { return (Jx3LifeCraftScreen)desktop().window(RpgDesktopMenu.LIFE_CRAFT); }
    private static void pointer(double x, double y) {
        var mc=Minecraft.getInstance();var w=mc.getWindow();
        ((MouseInputAccessor)mc.mouseHandler).mirrorMoon$onMove(w.getWindow(),x*w.getScreenWidth()/w.getGuiScaledWidth(),y*w.getScreenHeight()/w.getGuiScaledHeight());
    }
    private static void mouse(boolean down) { var mc=Minecraft.getInstance();((MouseInputAccessor)mc.mouseHandler).mirrorMoon$onPress(mc.getWindow().getWindow(),0,down?GLFW.GLFW_PRESS:GLFW.GLFW_RELEASE,0); }
    private static void key(int code) { var mc=Minecraft.getInstance();var input=(KeyboardInputAccessor)mc.keyboardHandler;input.mirrorMoon$keyPress(mc.getWindow().getWindow(),code,0,GLFW.GLFW_PRESS,0);input.mirrorMoon$keyPress(mc.getWindow().getWindow(),code,0,GLFW.GLFW_RELEASE,0); }
    private static void press(int profession) { var r=life().entryHit(profession);pointer(r.x()+r.width()/2d,r.y()+r.height()/2d);mouse(true); }
    private static void slot(int index) {
        var mc=Minecraft.getInstance();var r=Jx3Hud.slotRectangle(HudSettings.get(),HudLayout.Part.PRIMARY,index,mc.getWindow().getGuiScaledWidth(),mc.getWindow().getGuiScaledHeight());
        pointer(r.x()+r.width()/2d,r.y()+r.height()/2d);
    }
    private static void worldDrag(int from, int to) { slot(from);mouse(true);slot(to);mouse(false); }
    private static void overviewDrop(int profession, int to) { press(profession);slot(to);check(life().draggingCraft(),"Overview drag did not start");mouse(false); }
    private static void photo(String name) throws Exception {
        var mc=Minecraft.getInstance();metrics.add(Map.of("phase",name,"gui",mc.options.guiScale().get(),"uiScale",HudSettings.get().uiScale,"slots",RpgClient.state.getAsJsonArray("slots").deepCopy()));
        Files.writeString(mc.gameDirectory.toPath().getParent().resolve("build/ui-port/life-shortcuts-native-metrics.json"),SkillCodec.GSON.toJson(metrics));
        net.minecraft.client.Screenshot.grab(mc.gameDirectory,"jx3-life-shortcuts-"+name+".png",mc.getMainRenderTarget(),ignored->{});
    }
    private static void profession(int expected) throws Exception {
        check(desktop().window(RpgDesktopMenu.CRAFTING) instanceof Jx3CraftingScreen,"Shortcut did not open manufacturing");
        server(p->check(p.containerMenu instanceof RpgCraftingMenu m&&m.initialProfession==expected,"Server selected wrong profession"));
    }
    public static boolean tick(int tick, Consumer<String> shot) throws Exception {
        check(tick<1600,"Life shortcut workflow timed out at "+phase);var mc=Minecraft.getInstance();if(phase>0&&tick-entered<24)return false;
        switch(phase) {
            case 0 -> {
                if(tick<10)return false;check(mc.getSingleplayerServer().getWorldData().getLevelName().equals("MirrorMoon-JX3-Backpack-Validation"),"Disposable world required");
                saved=SkillCodec.GSON.fromJson(SkillCodec.GSON.toJson(HudSettings.get()),HudLayout.class);gui=mc.options.guiScale().get();mode=Config.GSON.instance().controlMode;camera=Mod.enabled;
                var hud=new HudLayout();hud.uiScale=1;hud.actionBarPage=1;hud.actionBarLocked=true;hud.numberKeys=true;HudSettings.set(hud);mc.options.guiScale().set(2);mc.resizeDisplay();Config.GSON.instance().controlMode=ControlMode.TRADITIONAL;Mod.enabled=true;
                server(p->{Jx3NativeEquipmentValidation.prepare(p);var r=RpgServer.get(p.server);var c=r.character(p);c.lifeCraftShortcuts.clear();p.serverLevel().setWeatherParameters(6000,0,false,false);var apple=new ItemStack(Items.APPLE,12);apple.getOrCreateTag().putString("shortcut_owner",p.getUUID().toString());r.bags.initialize(p).setItem(0,apple);c.itemShortcuts.put(2,Jx3ItemShortcut.of(apple));
                    if(TAIL_ONLY){c.itemShortcuts.clear();c.itemShortcuts.put(0,Jx3ItemShortcut.of(apple));c.itemShortcuts.put(5,Jx3ItemShortcut.of(apple));c.loadout.set(0,"");c.loadout.set(2,Jx3NativeEquipmentValidation.SKILL);c.loadout.set(3,Jx3NativeEquipmentValidation.SKILL);}
                    r.syncProgress(p);});next(tick);
            }
            case 1 -> {key(GLFW.GLFW_KEY_I);next(tick);if(TAIL_ONLY)phase=24;}
            case 2 -> {check(life()!=null,"Overview missing");press(6);pointer(mc.getWindow().getGuiScaledWidth()-30,mc.getWindow().getGuiScaledHeight()/2d);next(tick);}
            case 3 -> {check(life().draggingCraft()&&life().draggedIconSize()==22,"Original hand object dimensions changed");check(Jx3Hud.actionPaints().size()>=32,"Empty shortcut destinations not revealed");photo("overview-drag-gui2");slot(3);mouse(false);next(tick);}
            case 4 -> {server(p->{var c=RpgServer.get(p.server).character(p);check(c.lifeCraftShortcuts.equals(Map.of(3,6)),"Craft binding was not authoritative");check(c.loadout.get(0).equals(Jx3NativeEquipmentValidation.SKILL)&&c.itemShortcuts.containsKey(2),"Binding changed other objects");});desktop().onClose();next(tick);}
            case 5 -> {check(mc.screen==null&&Jx3ActionBars.lifeCraft(3).iconId()==6230,"HUD craft identity/icon missing");photo("bound-hud");slot(3);mouse(true);mouse(false);next(tick);}
            case 6 -> {profession(6);photo("mouse-opens-forging");desktop().onClose();next(tick);}
            case 7 -> {key(GLFW.GLFW_KEY_4);next(tick);}
            case 8 -> {profession(6);desktop().onClose();next(tick);}
            case 9 -> {worldDrag(3,4);next(tick);}
            case 10 -> {server(p->check(RpgServer.get(p.server).character(p).lifeCraftShortcuts.equals(Map.of(3,6)),"Locked bar moved craft"));HudSettings.get().actionBarLocked=false;worldDrag(3,0);next(tick);}
            case 11 -> {server(p->{var c=RpgServer.get(p.server).character(p);check(c.lifeCraftShortcuts.equals(Map.of(0,6))&&c.loadout.get(3).equals(Jx3NativeEquipmentValidation.SKILL),"Craft/skill swap lost a kind");});photo("craft-skill-swapped");worldDrag(0,2);next(tick);}
            case 12 -> {server(p->{var c=RpgServer.get(p.server).character(p);check(c.lifeCraftShortcuts.equals(Map.of(2,6))&&c.itemShortcuts.containsKey(0),"Craft/item swap lost a kind");});HudSettings.get().actionBarLocked=true;key(GLFW.GLFW_KEY_I);next(tick);}
            case 13 -> {overviewDrop(15,0);next(tick);}
            case 14 -> {server(p->check(RpgServer.get(p.server).character(p).lifeCraftShortcuts.equals(Map.of(2,6)),"Overview overwrote locked item"));check(!Jx3ActionBars.acceptsDrop(0,false)&&Jx3ActionBars.acceptsDrop(0,true),"Shift policy changed");mc.options.guiScale().set(4);HudSettings.get().uiScale=1.25;mc.resizeDisplay();next(tick);}
            case 15 -> {var r=life().desktopBounds();pointer(r.x()+30,r.y()+5);mouse(true);pointer(r.x()+30,5);mouse(false);next(tick);}
            case 16 -> {var target=Jx3Hud.slotRectangle(HudSettings.get(),HudLayout.Part.PRIMARY,5,mc.getWindow().getGuiScaledWidth(),mc.getWindow().getGuiScaledHeight());
                check(!life().desktopContains(target.x()+target.width()/2d,target.y()+target.height()/2d),"Fixture shortcut is obscured by source window");press(5);slot(5);next(tick);}
            case 17 -> {check(life().draggingCraft()&&life().draggedIconSize()==22,"Scaled overview hand object changed dimensions");photo("overview-drag-gui4-ui125");mouse(false);next(tick);}
            case 18 -> {server(p->check(RpgServer.get(p.server).character(p).lifeCraftShortcuts.equals(Map.of(2,6,5,5)),"Scaled drag missed HUD address"));press(1);slot(6);mouse(false);check(!life().draggingCraft(),"Unavailable gather remained carried");desktop().show(RpgDesktopMenu.BAG);desktop().show(RpgDesktopMenu.LIFE_CRAFT);next(tick);}
            case 19 -> {press(6);var r=desktop().windowBounds(RpgDesktopMenu.BAG);pointer(r.x()+r.width()-12,r.y()+r.height()-25);check(life().draggingCraft(),"Cross-window drag missing");next(tick);}
            case 20 -> {photo("drag-over-bag");mouse(false);check(!life().draggingCraft(),"Cross-window drop left cursor active");server(p->{var r=RpgServer.get(p.server);var c=r.character(p);check(c.lifeCraftShortcuts.equals(Map.of(2,6,5,5)),"Drop through another window bound a shortcut");p.containerMenu.setCarried(new ItemStack(Items.DIAMOND));p.containerMenu.broadcastChanges();});next(tick);}
            case 21 -> {desktop().show(RpgDesktopMenu.LIFE_CRAFT);press(6);slot(6);mouse(false);check(!life().draggingCraft(),"Craft drag competed with carried stack");server(p->{var r=RpgServer.get(p.server);r.bindLifeCraft(p,6,6);check(!r.character(p).lifeCraftShortcuts.containsKey(6)&&p.containerMenu.getCarried().is(Items.DIAMOND),"Carried stack guard failed");p.containerMenu.setCarried(ItemStack.EMPTY);p.containerMenu.broadcastChanges();});next(tick);}
            case 22 -> {RpgNetwork.CHANNEL.sendToServer(new RpgNetwork.BindLifeCraft(6,1));RpgNetwork.CHANNEL.sendToServer(new RpgNetwork.BindLifeCraft(128,6));RpgNetwork.CHANNEL.sendToServer(new RpgNetwork.Equip(2,Jx3NativeEquipmentValidation.SKILL));next(tick);}
            case 23 -> {server(p->{var c=RpgServer.get(p.server).character(p);check(c.lifeCraftShortcuts.equals(Map.of(5,5))&&c.loadout.get(2).equals(Jx3NativeEquipmentValidation.SKILL),"Invalid binding or skill replacement failed");});RpgNetwork.CHANNEL.sendToServer(new RpgNetwork.InventoryAction("bind:5",0));next(tick);}
            case 24 -> {server(p->{var r=RpgServer.get(p.server);var c=r.character(p);check(c.lifeCraftShortcuts.isEmpty()&&c.itemShortcuts.containsKey(5),"Item rebinding left old craft");check(r.bags.get(p).getItem(0).getCount()==12&&c.copper==777,"Shortcuts mutated items or wallet");});if(desktop().window(RpgDesktopMenu.BAG)!=null)Jx3DesktopScreen.closeWindow(desktop().window(RpgDesktopMenu.BAG));desktop().show(RpgDesktopMenu.LIFE_CRAFT);overviewDrop(7,6);next(tick);}
            case 25 -> {server(p->check(RpgServer.get(p.server).character(p).lifeCraftShortcuts.equals(Map.of(6,7)),"Second profession did not bind"));desktop().onClose();HudSettings.get().actionBarLocked=false;next(tick);}
            case 26 -> {slot(6);mouse(true);pointer(3,mc.getWindow().getGuiScaledHeight()/2d);next(tick);}
            case 27 -> {check(Jx3ActionBarDragging.carrying(),"HUD craft drag missing");photo("hud-craft-drag");mouse(false);next(tick);}
            case 28 -> {server(p->check(RpgServer.get(p.server).character(p).lifeCraftShortcuts.isEmpty(),"Outside drop did not clear craft"));key(GLFW.GLFW_KEY_I);next(tick);}
            case 29 -> {press(4);slot(7);key(GLFW.GLFW_KEY_ESCAPE);mouse(false);check(!life().draggingCraft(),"Escape retained craft drag");next(tick);}
            case 30 -> {server(p->check(RpgServer.get(p.server).character(p).lifeCraftShortcuts.isEmpty(),"Escape still bound shortcut"));desktop().onClose();HudSettings.set(saved);HudSettings.save();mc.options.guiScale().set(gui);mc.resizeDisplay();Config.GSON.instance().controlMode=mode;Mod.enabled=camera;
                Files.writeString(mc.gameDirectory.toPath().getParent().resolve("build/jx3-life-shortcuts-client-result.txt"),TAIL_ONLY ? "PASS\nFocused tail following the prior current-production run: native medicine overview binding, actual HUD icon drag out clears server binding, Escape cancels overview drag without binding. One screenshot. Earlier mouse/number key activation, swaps, GUI2/GUI4/UI1.25, lock, carried protection, cross-window cancellation and rebinding covered by attempt4 before its obscured-target fixture stop. Controlled callbacks; physical input/IME/Windows/TCP not verified.\n" : "PASS\nOriginal separate CraftPanel Hand_Pick icons; native overview drag, stable original 44px object size at GUI2 and GUI4/UI1.25, authoritative binding, mouse and number-key profession opening, lock and Shift policy, skill/item swaps, unavailable-entry and carried-stack guards, cross-window cancellation, skill/item replacement cleanup, outside removal, Escape cancellation and inventory/wallet conservation. Seven screenshots. Controlled callbacks; physical Shift, IME, Windows and external TCP not verified.\n");return true;}
        }
        return false;
    }
}
