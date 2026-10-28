package com.ultimate_kevin.mirror_moon_engine.rpg.client;

import com.ultimate_kevin.mirror_moon_engine.client.ControlMode;
import com.ultimate_kevin.mirror_moon_engine.config.Config;
import com.ultimate_kevin.mirror_moon_engine.mixin.KeyboardInputAccessor;
import com.ultimate_kevin.mirror_moon_engine.mixin.MouseInputAccessor;
import com.ultimate_kevin.mirror_moon_engine.mod.Mod;
import com.ultimate_kevin.mirror_moon_engine.rpg.model.*;
import com.ultimate_kevin.mirror_moon_engine.rpg.runtime.*;
import net.minecraft.client.Minecraft;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import org.lwjgl.glfw.GLFW;
import java.nio.file.Files;
import java.util.*;
import java.util.function.Consumer;

/** Actual menu29 equipment/cursor drawing and pointer transactions; never shipped. */
public final class Jx3CharacterBoxValidation {
    private static HudLayout saved;
    private static ControlMode mode;
    private static boolean camera;
    private static int gui;
    private static ItemStack ring,ammo;
    private static final List<Map<String,Object>> metrics=new ArrayList<>();
    private static void check(boolean value,String message){if(!value)throw new IllegalStateException(message);}
    private static void server(Consumer<ServerPlayer> action)throws Exception{
        var mc=Minecraft.getInstance();mc.getSingleplayerServer().submit(()->{action.accept(mc.getSingleplayerServer().getPlayerList().getPlayer(mc.player.getUUID()));return null;}).get();
    }
    private static Jx3CharacterScreen<?> screen(){check(Minecraft.getInstance().screen instanceof Jx3CharacterScreen<?>,"Actual original character screen missing");return (Jx3CharacterScreen<?>)Minecraft.getInstance().screen;}
    private static Slot slot(Jx3EquipmentSlot position){return screen().getMenu().slots.get(RpgCharacterMenu.EQUIPMENT+position.ordinal());}
    private static void pointer(double x,double y){var mc=Minecraft.getInstance();((MouseInputAccessor)mc.mouseHandler).mirrorMoon$onMove(mc.getWindow().getWindow(),x*mc.getWindow().getScreenWidth()/mc.getWindow().getGuiScaledWidth(),y*mc.getWindow().getScreenHeight()/mc.getWindow().getGuiScaledHeight());}
    private static void at(Jx3EquipmentSlot position,double inset){var s=screen();var b=s.originalSlotBounds(slot(position));pointer((s.getGuiLeft()+b.x()+inset)*s.uiViewport().scale(),(s.getGuiTop()+b.y()+b.height()*.5)*s.uiViewport().scale());}
    private static void outside(){var s=screen();pointer((s.getGuiLeft()+120)*s.uiViewport().scale(),(s.getGuiTop()+150)*s.uiViewport().scale());}
    private static void mouse(boolean down){var mc=Minecraft.getInstance();((MouseInputAccessor)mc.mouseHandler).mirrorMoon$onPress(mc.getWindow().getWindow(),0,down?GLFW.GLFW_PRESS:GLFW.GLFW_RELEASE,0);}
    private static void key(int key,boolean down){var mc=Minecraft.getInstance();((KeyboardInputAccessor)mc.keyboardHandler).mirrorMoon$keyPress(mc.getWindow().getWindow(),key,0,down?GLFW.GLFW_PRESS:GLFW.GLFW_RELEASE,0);}
    private static void snapshot(String phase,Consumer<String> shot)throws Exception{
        var mc=Minecraft.getInstance();var s=screen();metrics.add(Map.of("phase",phase,"gui",mc.options.guiScale().get(),"uiScale",HudSettings.get().uiScale,
                "viewport",s.uiViewport(),"boxes",s.boxPaints(),"icons",s.iconPaints(),"carried",s.getMenu().getCarried().getCount(),"nativeHoverCalls",s.suppressedNativeHoverFills()));
        Files.writeString(mc.gameDirectory.toPath().getParent().resolve("build/ui-port/character-box-native-metrics.json"),SkillCodec.GSON.toJson(metrics));shot.accept("jx3-character-box-"+phase+".png");
    }
    private static void allIcons(){
        var s=screen();check(s.getMenu() instanceof RpgCharacterMenu,"Character source fixture did not open server menu29");
        for(var position:Jx3EquipmentSlot.values()){
            var slot=slot(position);var expected=Jx3EquipmentBoxLayout.bounds(Jx3UiSkin.layout("character"),position.box(true));
            check(expected.equals(s.originalSlotBounds(slot)),"Equipment bounds differ from original control: "+position);
            var p=s.iconPaints().stream().filter(i->i.slot()==slot.index).findFirst().orElseThrow();
            double scale=s.uiViewport().scale();
            check(Math.abs(p.width()-expected.width()*scale)<.002&&Math.abs(p.height()-expected.height()*scale)<.002,"Equipment icon has native Minecraft size: "+position);
            check(Math.abs(p.x()-(s.getGuiLeft()+expected.x())*scale)<.002&&Math.abs(p.y()-(s.getGuiTop()+expected.y())*scale)<.002,"Equipment icon lost its fractional original origin: "+position);
            check(Objects.equals(p.sprite(),Jx3UiSkin.itemSprite(slot.getItem())),"Original equipment art changed");
        }
    }
    private static void state(Jx3EquipmentSlot position,String sprite,boolean pressed,boolean hovered){
        var s=screen();var slot=slot(position);var paints=s.boxPaints().stream().filter(p->p.slot()==slot.index).toList();
        check(paints.stream().anyMatch(p->p.sprite().equals(sprite)),"Original "+sprite+" was not painted on "+position);
        check(paints.stream().allMatch(p->p.bounds().equals(s.originalSlotBounds(slot).offset(s.getGuiLeft(),s.getGuiTop()))),"Equipment state escaped original Box bounds");
        check(paints.stream().anyMatch(p->p.sprite().equals("box/pressed"))==pressed,"Original pressed lifetime changed");
        check(paints.stream().anyMatch(p->p.sprite().contains("mouse_over"))==hovered,"Original hover lifetime changed");
        if(pressed&&hovered)check(paints.get(0).order()==0&&paints.get(1).order()==1,"Pressed/mouse-over source order changed");
        check(s.getSlotColor(slot.index)==0,"Native white equipment hover survived");
    }
    private static void carried(ItemStack expected,double sourceSize){
        var s=screen();check(ItemStack.matches(expected,s.getMenu().getCarried()),"Actual carried equipment NBT/count changed");
        var p=s.iconPaints().stream().filter(i->i.slot()==-1).findFirst().orElseThrow();
        check(Math.abs(p.width()-sourceSize*s.uiViewport().scale())<.002&&Math.abs(p.height()-sourceSize*s.uiViewport().scale())<.002,"Carried equipment resized relative to original source control");
    }
    private static void restoredEquipment()throws Exception{
        check(screen().getMenu().getCarried().isEmpty(),"Equipment cursor did not return to its actual slot");
        server(p->{check(ItemStack.matches(ring,RpgEquipmentSets.get(p,Jx3EquipmentSlot.LEFT_RING))&&ItemStack.matches(ammo,RpgEquipmentSets.get(p,Jx3EquipmentSlot.ARROW)),"Actual server equipment changed after return");
            var c=RpgServer.get(p.server).character(p);check(c.copper==777&&c.coin==42&&c.loadout.get(0).equals(Jx3NativeEquipmentValidation.SKILL),"Equipment pointer UI changed wallet/custom skill binding");});
    }
    public static boolean tick(int tick,Consumer<String> shot)throws Exception{
        var mc=Minecraft.getInstance();
        if(tick==20){check(mc.getSingleplayerServer()!=null&&mc.getSingleplayerServer().getWorldData().getLevelName().equals("MirrorMoon-JX3-Backpack-Validation"),"Requires owned disposable world");
            saved=SkillCodec.GSON.fromJson(SkillCodec.GSON.toJson(HudSettings.get()),HudLayout.class);gui=mc.options.guiScale().get();mode=Config.GSON.instance().controlMode;camera=Mod.enabled;
            Config.GSON.instance().controlMode=ControlMode.TRADITIONAL;Mod.enabled=true;HudSettings.get().uiScale=1;mc.options.guiScale().set(2);mc.resizeDisplay();
            server(p->{Jx3NativeEquipmentValidation.prepare(p);ring=RpgEquipmentSets.get(p,Jx3EquipmentSlot.LEFT_RING).copy();ammo=RpgEquipmentSets.get(p,Jx3EquipmentSlot.ARROW).copy();});}
        if(tick==40)key(GLFW.GLFW_KEY_C,true);if(tick==41)key(GLFW.GLFW_KEY_C,false);
        if(tick==70){allIcons();snapshot("all-fourteen-gui2",shot);}
        if(tick==80)at(Jx3EquipmentSlot.LEFT_RING,.1);
        if(tick==85){state(Jx3EquipmentSlot.LEFT_RING,"box/mouse_over",false,true);snapshot("ring-edge-hover",shot);}
        if(tick==90)mouse(true);
        if(tick==100){state(Jx3EquipmentSlot.LEFT_RING,"box/pressed",true,true);carried(ring,22);snapshot("ring-pressed",shot);outside();}
        if(tick==105){state(Jx3EquipmentSlot.LEFT_RING,"box/pressed",true,false);carried(ring,22);snapshot("ring-pressed-outside",shot);}
        if(tick==110)mouse(false);
        if(tick==120){check(screen().boxPaints().stream().noneMatch(p->p.slot()==slot(Jx3EquipmentSlot.LEFT_RING).index),"Released equipment retained old state");carried(ring,22);snapshot("ring-held-release",shot);}
        if(tick==130){mc.options.guiScale().set(4);mc.resizeDisplay();}
        if(tick==145){carried(ring,22);snapshot("ring-held-gui4",shot);}
        if(tick==160){HudSettings.get().uiScale=1.25;mc.resizeDisplay();}
        if(tick==175){carried(ring,22);snapshot("ring-held-ui125",shot);}
        if(tick==180){at(Jx3EquipmentSlot.LEFT_RING,.1);mouse(true);mouse(false);}
        if(tick==200){restoredEquipment();allIcons();snapshot("ring-returned",shot);}
        if(tick==210)at(Jx3EquipmentSlot.ARROW,.1);
        if(tick==225){state(Jx3EquipmentSlot.ARROW,"box/mouse_over",false,true);snapshot("ammo-hover-original17",shot);}
        if(tick==230)mouse(true);
        if(tick==240){state(Jx3EquipmentSlot.ARROW,"box/pressed",true,true);carried(ammo,17);snapshot("ammo-pressed-original17",shot);outside();}
        if(tick==250)mouse(false);
        if(tick==260){HudSettings.get().uiScale=1;mc.options.guiScale().set(2);mc.resizeDisplay();}
        if(tick==275){carried(ammo,17);snapshot("ammo-held-resize-original17",shot);}
        if(tick==280){at(Jx3EquipmentSlot.ARROW,.1);mouse(true);mouse(false);}
        if(tick==300){restoredEquipment();allIcons();snapshot("ammo-returned",shot);at(Jx3EquipmentSlot.ARROW,-.1);}
        if(tick==310){check(screen().boxPaints().stream().noneMatch(p->p.slot()==slot(Jx3EquipmentSlot.ARROW).index),"Source box outside edge is still hovered");snapshot("ammo-outside-edge",shot);}
        if(tick==320){var r=screen().moreHit();pointer(r.x()+r.width()*.5,r.y()+r.height()*.5);mouse(true);mouse(false);}
        if(tick==335){allIcons();restoredEquipment();snapshot("details-retain-original-boxes",shot);}
        if(tick==350){screen().onClose();HudSettings.set(saved);HudSettings.save();mc.options.guiScale().set(gui);mc.resizeDisplay();Config.GSON.instance().controlMode=mode;Mod.enabled=camera;}
        if(tick==365){Files.writeString(mc.gameDirectory.toPath().getParent().resolve("build/jx3-character-box-client-result.txt"),"PASS\nActual server menu29 uses original44/34 equipment/ammo controls at fractional origins;original pressed/hover/empty-hover and outside-edge hit/lifetimes verified. Actual carried ring22 and ammo17 sizes survive GUI2/4,UI1/1.25 and resize;server NBT/count/wallet/custom skill bindings preserved after return. Original over-text font15/right-bottom pinned separately. Native white equipment hover removed. Controlled callbacks and selected visual samples;physical input/IME,TCP,full Hand/durability/cooldown/Box states and fullUI remain pending.\n");return true;}
        return false;
    }
}
