package com.ultimate_kevin.mirror_moon_engine.rpg.client;

import com.ultimate_kevin.mirror_moon_engine.config.Config;
import com.ultimate_kevin.mirror_moon_engine.mod.Mod;
import com.ultimate_kevin.mirror_moon_engine.rpg.model.*;
import com.ultimate_kevin.mirror_moon_engine.rpg.network.RpgNetwork;
import com.ultimate_kevin.mirror_moon_engine.rpg.runtime.*;
import net.minecraft.client.Minecraft;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.item.*;
import java.nio.file.Files;
import java.util.function.Consumer;
import org.lwjgl.glfw.GLFW;

/** Installed original popup/preview and real packet31. Shift dispatch is controlled, not physical. */
public final class Jx3ItemMenuValidation {
    private static Consumer<String> networkRequest;
    static void startNetwork(Consumer<String> request){networkRequest=request;}
    private static HudLayout oldHud;
    private static com.ultimate_kevin.mirror_moon_engine.client.ControlMode oldMode;
    private static int oldGui,menuId,oldFingerprint;
    private static ItemStack originalHead,originalHand,helmet;
    private static double walkX,walkZ;
    private static float worldYaw,previewYaw;
    private static void check(boolean b,String message){if(!b)throw new IllegalStateException(message);}
    private static void server(Consumer<ServerPlayer> action)throws Exception{var mc=Minecraft.getInstance();mc.getSingleplayerServer().submit(()->{action.accept(mc.getSingleplayerServer().getPlayerList().getPlayer(mc.player.getUUID()));return null;}).get();}
    private static Jx3BackpackScreen<?> screen(){var mc=Minecraft.getInstance();check(mc.screen instanceof Jx3BackpackScreen<?>,"Original bag did not open");return (Jx3BackpackScreen<?>)mc.screen;}
    private static Jx3ExteriorPreview preview(){var p=screen().exteriorPreview();check(p!=null,"Original preview did not open");return p;}
    private static void pointer(double x,double y){var mc=Minecraft.getInstance();var w=mc.getWindow();var m=(com.ultimate_kevin.mirror_moon_engine.mixin.MouseInputAccessor)mc.mouseHandler;for(int i=0;i<2;i++)m.mirrorMoon$onMove(w.getWindow(),x*w.getScreenWidth()/w.getGuiScaledWidth(),y*w.getScreenHeight()/w.getGuiScaledHeight());}
    private static void mouse(int button,boolean down){var mc=Minecraft.getInstance();((com.ultimate_kevin.mirror_moon_engine.mixin.MouseInputAccessor)mc.mouseHandler).mirrorMoon$onPress(mc.getWindow().getWindow(),button,down?GLFW.GLFW_PRESS:GLFW.GLFW_RELEASE,0);}
    private static Jx3Layout.Rect gui(Jx3Layout.Rect r){var s=screen();return new Jx3Layout.Rect((int)s.screenCoordinate(r.x()),(int)s.screenCoordinate(r.y()),(int)s.screenCoordinate(r.width()),(int)s.screenCoordinate(r.height()));}
    private static void click(Jx3Layout.Rect r){check(r!=null,"Original item menu/control missing");Jx3MainbarValidation.click(r,0);}
    private static void open(int source){var s=screen();var slot=s.getMenu().slots.get(source);pointer(s.screenCoordinate(s.getGuiLeft()+slot.x+8),s.screenCoordinate(s.getGuiTop()+slot.y+8));s.slotClicked(slot,source,1,ClickType.QUICK_MOVE);check(s.itemMenuHit("使用")!=null,"Shift-right native dispatch missed original item menu");}
    private static void openTool(){var s=screen();var r=s.toolButtonHit();var button=s.children().stream().filter(w->w instanceof net.minecraft.client.gui.components.AbstractButton b&&r.contains(s.screenCoordinate(b.getX()+b.getWidth()/2d),s.screenCoordinate(b.getY()+b.getHeight()/2d))).map(w->(net.minecraft.client.gui.components.AbstractButton)w).findFirst().orElseThrow();button.onPress();check(s.bagModalOpen(),"Original tool control callback did not open popup");}
    private static void unchanged(){var mc=Minecraft.getInstance();check(mc.player.containerMenu.containerId==menuId&&mc.player.containerMenu.getCarried().isEmpty(),"Preview replaced menu or carried an item");check(ItemStack.matches(mc.player.getMainHandItem(),originalHand)&&ItemStack.matches(mc.player.getItemBySlot(EquipmentSlot.HEAD),helmet),"Try-on mutated actual player equipment");}
    private static ItemStack helmet(java.util.UUID owner){var item=new ItemStack(Items.IRON_HELMET);item.getOrCreateTag().putString("menu_owner",owner.toString());item.setDamageValue(7);return item;}
    static void seed(ServerPlayer p){Jx3NativeEquipmentValidation.prepare(p);var r=RpgServer.get(p.server);originalHead=p.getItemBySlot(EquipmentSlot.HEAD).copy();originalHand=p.getMainHandItem().copy();helmet=helmet(p.getUUID());r.bags.get(p).setItem(0,helmet.copy());try{var weapon=RpgNativeEquipment.create(6,613);weapon.getOrCreateTag().putString("menu_owner",p.getUUID().toString());r.bags.get(p).setItem(1,weapon);r.bags.get(p).setItem(2,new ItemStack(Items.APPLE,8));}catch(Exception e){throw new IllegalStateException(e);}r.syncProgress(p);p.inventoryMenu.broadcastFullState();}
    static void mutate(ServerPlayer p){var r=RpgServer.get(p.server);r.bags.get(p).getItem(1).getOrCreateTag().putBoolean("source_changed",true);RpgInventoryAccess.changed(p);}
    static void verify(ServerPlayer p){var r=RpgServer.get(p.server);check(ItemStack.matches(p.getItemBySlot(EquipmentSlot.HEAD),helmet)&&ItemStack.matches(p.getMainHandItem(),originalHand),"Client preview changed authoritative equipment");check(ItemStack.matches(r.bags.get(p).getItem(0),originalHead)&&r.character(p).copper==777&&r.character(p).coin==42,"Popup changed wallet or lost swapped NBT");check(r.bags.get(p).getItem(1).getTag().getBoolean("source_changed")&&r.bags.get(p).getItem(2).getCount()==8,"Stale-source or modal gesture changed conserved bag");check(p.getHealth()==13,"Authoritative custom heal did not finish10to13");}
    public static boolean tick(int tick,Consumer<String> shot)throws Exception{
        var mc=Minecraft.getInstance();mc.setWindowActive(true);
        if(tick==20){
            check(RpgNetwork.protocolVersion().equals("32")&&Jx3UiSkin.layout("exterior_view")!=null,"Wrong protocol/embedded original preview");
            oldHud=SkillCodec.GSON.fromJson(SkillCodec.GSON.toJson(HudSettings.get()),HudLayout.class);oldMode=Config.GSON.instance().controlMode;oldGui=mc.options.guiScale().get();
            Config.GSON.instance().controlMode=com.ultimate_kevin.mirror_moon_engine.client.ControlMode.TRADITIONAL;mc.options.guiScale().set(2);mc.resizeDisplay();
            HudSettings.get().actionBarPage=1;HudSettings.get().numberKeys=true;
            if(networkRequest==null)server(Jx3ItemMenuValidation::seed);
            else{originalHead=mc.player.getItemBySlot(EquipmentSlot.HEAD).copy();originalHand=mc.player.getMainHandItem().copy();helmet=helmet(mc.player.getUUID());}
            if(networkRequest==null)Files.deleteIfExists(mc.gameDirectory.toPath().getParent().resolve("build/jx3-item-menu-client-result.txt"));
        }
        if(tick==50)mc.setScreen(new net.minecraft.client.gui.screens.inventory.InventoryScreen(mc.player));
        if(tick==70){menuId=mc.player.containerMenu.containerId;open(0);oldFingerprint=screen().getMenu().slots.get(0).getItem().save(new CompoundTag()).hashCode();shot.accept("jx3-item-menu51-use-gui2.png");}
        if(tick==80)click(screen().itemMenuHit("使用"));
        if(tick==100){check(ItemStack.matches(mc.player.getItemBySlot(EquipmentSlot.HEAD),helmet)&&ItemStack.matches(screen().getMenu().slots.get(0).getItem(),originalHead),"Real popup use did not swap exact helmet/old native gear: head="+mc.player.getItemBySlot(EquipmentSlot.HEAD).save(new CompoundTag())+" expected="+helmet.save(new CompoundTag())+" source="+screen().getMenu().slots.get(0).getItem().save(new CompoundTag())+" expectedOld="+originalHead.save(new CompoundTag()));RpgNetwork.CHANNEL.sendToServer(new RpgNetwork.InventoryContextUse(menuId,0,oldFingerprint));}
        if(tick==115){unchanged();check(ItemStack.matches(screen().getMenu().slots.get(0).getItem(),originalHead),"Stale real packet used replacement source");open(1);shot.accept("jx3-item-menu51-native-preview-entry-gui2.png");}
        if(tick==125)click(screen().itemMenuHit("装备预览"));
        if(tick==140){check(preview().equipment(EquipmentSlot.MAINHAND).getTag().getInt("Jx3ItemID")==613,"Preview did not use selected original identity");unchanged();shot.accept("jx3-item-menu51-original-preview-gui2.png");previewYaw=preview().angle();}
        if(tick==145)click(gui(preview().hit("Btn_TurnLeft")));
        if(tick==152){var s=screen();s.slotClicked(s.getMenu().slots.get(2),2,0,ClickType.QUICK_MOVE);check(s.quantityInput()!=null,"Preview blocked original split dialog");shot.accept("jx3-item-menu51-preview-split-modal.png");}
        if(tick==154){Jx3PresetValidation.key(GLFW.GLFW_KEY_ESCAPE,true);Jx3PresetValidation.key(GLFW.GLFW_KEY_ESCAPE,false);check(screen().quantityInput()==null&&screen().exteriorPreview()!=null,"Modal Escape closed preview before quantity");}
        if(tick==155){check(preview().angle()!=previewYaw,"Original preview turn button did not rotate actor");unchanged();shot.accept("jx3-item-menu51-preview-rotated-gui2.png");}
        if(tick==156){openTool();shot.accept("jx3-item-menu51-preview-tool-modal.png");}
        if(tick==160){var scene=gui(preview().hit("Scene_Role"));click(new Jx3Layout.Rect(scene.x()+scene.width()/2,scene.y()+scene.height()/2,2,2));check(!screen().bagModalOpen()&&screen().exteriorPreview()!=null,"Preview consumed click before tool popup dismissal");}
        if(tick==165)openTool();
        if(tick==170){Jx3PresetValidation.key(GLFW.GLFW_KEY_ESCAPE,true);Jx3PresetValidation.key(GLFW.GLFW_KEY_ESCAPE,false);check(!screen().bagModalOpen()&&screen().exteriorPreview()!=null,"Preview Escape preceded original tool menu");}
        if(tick==180){worldYaw=Mod.yaw;previewYaw=preview().angle();var scene=gui(preview().hit("Scene_Role"));pointer(scene.x()+scene.width()/2d,scene.y()+scene.height()/2d);mouse(0,true);pointer(scene.x()+scene.width()/2d+24,scene.y()+scene.height()/2d);mouse(0,false);}
        if(tick==190){check(preview().angle()!=previewYaw&&Mod.yaw==worldYaw,"Preview drag changed world camera or failed to rotate actor");walkX=mc.player.getX();walkZ=mc.player.getZ();Jx3PresetValidation.key(GLFW.GLFW_KEY_W,true);}
        if(tick==202){Jx3PresetValidation.key(GLFW.GLFW_KEY_W,false);check(Math.hypot(mc.player.getX()-walkX,mc.player.getZ()-walkZ)>.1,"Try-on blocked movement");worldYaw=Mod.yaw;pointer(3,mc.getWindow().getGuiScaledHeight()*.3);mouse(1,true);pointer(29,mc.getWindow().getGuiScaledHeight()*.3-12);check(Jx3ScreenCamera.dragging(),"Try-on blocked background camera capture");mouse(1,false);check(Mod.yaw!=worldYaw&&!Jx3ScreenCamera.dragging(),"Try-on camera did not rotate/release");}
        if(tick==210){mc.options.guiScale().set(4);mc.resizeDisplay();}
        if(tick==225){unchanged();shot.accept("jx3-item-menu51-original-preview-gui4.png");click(gui(preview().hit("Btn_ReSet")));}
        if(tick==235){check(ItemStack.matches(preview().equipment(EquipmentSlot.MAINHAND),originalHand),"Original reset did not restore isolated actor equipment");unchanged();shot.accept("jx3-item-menu51-preview-reset-gui4.png");Jx3PresetValidation.key(GLFW.GLFW_KEY_ESCAPE,true);Jx3PresetValidation.key(GLFW.GLFW_KEY_ESCAPE,false);}
        if(tick==245){check(screen().exteriorPreview()==null,"Escape did not close only try-on window");open(1);shot.accept("jx3-item-menu51-popup-gui4.png");}
        if(tick==255){Jx3PresetValidation.key(GLFW.GLFW_KEY_ESCAPE,true);Jx3PresetValidation.key(GLFW.GLFW_KEY_ESCAPE,false);check(screen().itemMenuHit("使用")==null,"Popup Escape closed bag or retained popup");open(1);}
        if(tick==260){if(networkRequest==null)server(Jx3ItemMenuValidation::mutate);else networkRequest.accept("item_menu_mutate");}
        if(tick==275){check(screen().itemMenuHit("使用")==null,"Source NBT update left stale menu alive");unchanged();Jx3PresetValidation.key(GLFW.GLFW_KEY_1,true);Jx3PresetValidation.key(GLFW.GLFW_KEY_1,false);}
        if(tick==284){check(RpgClient.state.getAsJsonObject("cast").has("id"),"Original skill input did not cast with bag open after item popup");shot.accept("jx3-item-menu51-existing-custom-readbar.png");}
        if(tick==315){check(mc.player.getHealth()==13,"Existing custom healing did not finish10to13");if(networkRequest==null)server(Jx3ItemMenuValidation::verify);else networkRequest.accept("item_menu_verify");mc.screen.onClose();mc.options.guiScale().set(oldGui);mc.resizeDisplay();HudSettings.set(oldHud);HudSettings.save();Config.GSON.instance().controlMode=oldMode;
            if(networkRequest==null)Files.writeString(mc.gameDirectory.toPath().getParent().resolve("build/jx3-item-menu-client-result.txt"),"PASS\nProtocol32 actual packet31 popup-use/stack fingerprint, exact real helmet swap/NBT, rejected stale source; original source Use/Preview labels and popup controls atGUI2/4. Original ExteriorView art/labels/turn/reset/escape and separate actor; menu/cursor/current equipment/wallet preserved, simultaneous movement and background camera, preview-only rotation; tool/quantity modal priority retained; source changes close popup; existing custom readbar/heal10to13 retained. Shift path uses native QUICK_MOVE dispatch, not physical Shift state. Preview actor is the MC adapter; original JX3 meshes, exact native eligibility, collection/purchase/NPC backend, stones/refining/addon workflows and full fidelity remain pending.\n");return true;}
        return false;
    }
}
