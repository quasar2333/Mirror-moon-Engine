package com.ultimate_kevin.mirror_moon_engine.rpg.client;

import com.ultimate_kevin.mirror_moon_engine.ClientInit;
import com.ultimate_kevin.mirror_moon_engine.mixin.MouseInputAccessor;
import com.ultimate_kevin.mirror_moon_engine.rpg.model.*;
import com.ultimate_kevin.mirror_moon_engine.rpg.network.RpgNetwork;
import com.ultimate_kevin.mirror_moon_engine.rpg.runtime.*;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.*;
import net.minecraft.world.level.block.Blocks;
import java.nio.file.Files;
import java.util.List;
import java.util.function.Consumer;
import static com.ultimate_kevin.mirror_moon_engine.rpg.runtime.RpgDesktopMenu.*;

/** Focused native shared-window refinement and actual guarded material transactions. */
public final class Jx3DesktopRefiningValidation {
    private static int phase,entered,captured=-1,menuId;
    private static Jx3RefiningMath.Quote quote;
    private static String oldSkills;
    private static double dragX,dragY,savedX,savedY;
    private static void check(boolean value,String message){if(!value)throw new IllegalStateException(message);}
    private static void server(Consumer<ServerPlayer> work)throws Exception{
        var mc=Minecraft.getInstance();mc.getSingleplayerServer().submit(()->{work.accept(mc.getSingleplayerServer().getPlayerList().getPlayer(mc.player.getUUID()));return null;}).get();
    }
    private static Jx3DesktopScreen<?> desktop(){return (Jx3DesktopScreen<?>)Minecraft.getInstance().screen;}
    private static RpgCharacterMenu menu(){return desktop().getMenu();}
    private static Jx3RefiningScreen refine(){return (Jx3RefiningScreen)desktop().window(REFINING);}
    private static void next(int tick){phase++;entered=tick;}
    private static boolean shot(int tick,Consumer<String> shot,String name){if(captured==phase)return true;captured=phase;entered=tick;shot.accept(name);return false;}
    private static void point(double x,double y){var mc=Minecraft.getInstance();var w=mc.getWindow();((MouseInputAccessor)mc.mouseHandler).mirrorMoon$onMove(w.getWindow(),x*w.getScreenWidth()/w.getGuiScaledWidth(),y*w.getScreenHeight()/w.getGuiScaledHeight());}
    private static void click(Jx3Layout.Rect r,int button){double x=r.x()+r.width()/2d,y=r.y()+r.height()/2d;point(x,y);desktop().mouseClicked(x,y,button);desktop().mouseReleased(x,y,button);}
    private static void slot(int window,int index,int button){desktop().show(window);click(desktop().slotHit(window,index),button);}
    private static void key(net.minecraft.client.KeyMapping key){desktop().keyPressed(key.getKey().getValue(),0,0);}
    private static void strengthen(){
        desktop().show(CHARACTER);var c=(Jx3CharacterScreen<?>)desktop().window(CHARACTER);var r=Jx3UiSkin.layout("character").rectangle("CheckBox_StrengthenPage",48,24);var v=c.uiViewport();
        click(new Jx3Layout.Rect(v.pixel(c.getGuiLeft()+Math.round(r.x()/2f)),v.pixel(c.getGuiTop()+Math.round(r.y()/2f)),v.pixel(24),v.pixel(12)),0);
    }
    private static void prepare(ServerPlayer p){
        check(p.server.getWorldData().getLevelName().equals("MirrorMoon-JX3-Backpack-Validation"),"Disposable world required");p.closeContainer();p.removeAllEffects();p.serverLevel().setWeatherParameters(6000,0,false,false);
        var r=RpgServer.get(p.server);r.trainingReset(p);var c=r.character(p);c.enabled=true;c.stats.level=130;c.role="天策";c.lockedInventory.clear();c.refining=new Jx3RefiningState();c.refining.initializeVigor(3000);c.sockets=new Jx3SocketState();c.coloredStones=new Jx3ColoredStoneState();c.copper=100_000_000;c.cultivation=1_000_000;
        for(var position:Jx3EquipmentSlot.values())RpgEquipmentSets.set(p,position,ItemStack.EMPTY);
        var bag=r.bags.initialize(p);bag.clearContent();
        try{
            RpgEquipmentSets.set(p,Jx3EquipmentSlot.PANTS,RpgNativeEquipment.create(7,111020));
            bag.setItem(0,RpgNativeStone.create(24430,10));bag.setItem(1,RpgNativeStone.create(24423,20));bag.setItem(2,new ItemStack(Items.EMERALD,9));bag.setItem(3,new ItemStack(Items.DIAMOND_HELMET));var weapon=RpgNativeEquipment.create(6,613);weapon.setDamageValue(0);bag.setItem(4,weapon);
            quote=new Jx3RefiningMath(Jx3RefiningRules.bundled()).quote(Jx3EquipmentSlot.PANTS,c.refining.progress(Jx3EquipmentSlot.PANTS),List.of(new Jx3RefiningMath.Stone(8,1)),false);
            check(quote.chance()==Jx3RefiningRules.PROBABILITY_SCALE,"Fixture must use real guaranteed quote");
        }catch(Exception e){throw new IllegalStateException(e);}
        oldSkills=SkillCodec.GSON.toJson(c.loadout);r.syncProgress(p);r.openDesktop(p,BAG|CHARACTER|SKILLS);
    }
    private static void conserved(ServerPlayer p){
        var r=RpgServer.get(p.server);var c=r.character(p);check(c.copper==100_000_000-quote.copper()&&c.cultivation==1_000_000-quote.training()&&c.refining.vigor==3000-quote.vigor(),"Unexpected resource deduction");check(oldSkills.equals(SkillCodec.GSON.toJson(c.loadout)),"Authored skill bindings changed");
    }
    private static void rejectClosed(ServerPlayer p){
        var m=(RpgCharacterMenu)p.containerMenu;check(!m.refiningOpen()&&m.stillValid(p)&&m.getCarried().isEmpty(),"Closed refinement precondition missing");var r=RpgServer.get(p.server);var c=r.character(p);var bag=r.bags.get(p);String before=SkillCodec.GSON.toJson(c)+bag.save();int fingerprint=bag.getItem(0).save(new CompoundTag()).hashCode();
        check(!RpgRefining.attempt(r,p,new RpgNetwork.RefineAttempt(m.containerId,Jx3EquipmentSlot.PANTS,c.refining.revision,List.of(new RpgNetwork.RefineMaterial(0,1,fingerprint)))).accepted(),"Closed refine accepted request");
        check(!RpgRefining.extract(r,p,new RpgNetwork.RefineExtract(m.containerId,Jx3EquipmentSlot.PANTS,c.refining.revision)).accepted(),"Closed refine accepted extraction");
        check(!RpgSocketing.attempt(r,p,new RpgNetwork.SocketAttempt(m.containerId,Jx3EquipmentSlot.PANTS,c.sockets.revision,List.of(new RpgNetwork.SocketMaterial(0,0,fingerprint)))).accepted(),"Closed refine accepted socket");
        check(!RpgColoredStones.bind(r,p,new RpgNetwork.ColoredBind(m.containerId,c.coloredStones.revision,1,0,0,0,-2,0,Jx3EquipmentSlot.MELEE_WEAPON)).accepted(),"Closed refine accepted binding");
        check(before.equals(SkillCodec.GSON.toJson(c)+bag.save()),"Closed refinement changed saved state");
    }
    public static boolean tick(int tick,Consumer<String> screenshot)throws Exception{
        check(tick<1800,"Desktop refining timeout at phase "+phase);var mc=Minecraft.getInstance();if(phase>0&&tick-entered<14)return false;
        switch(phase){
            case 0->{if(tick<10)return false;server(Jx3DesktopRefiningValidation::prepare);mc.options.guiScale().set(2);var hud=HudSettings.get();hud.uiScale=.9;hud.backpackX=1;hud.backpackY=.1;hud.refiningPositioned=false;hud.characterX=.05;mc.resizeDisplay();next(tick);}
            case 1->{menuId=menu().containerId;strengthen();next(tick);}
            case 2->{check(refine()!=null&&menu().containerId==menuId&&desktop().openWindows().size()==4,"Strengthen replaced shared menu/windows");click(refine().positionHit(Jx3EquipmentSlot.PANTS),0);check(refine().selectedPosition()==Jx3EquipmentSlot.PANTS&&menu().getCarried().isEmpty(),"Selector picked up worn equipment");key(ClientInit.character);key(ClientInit.skillBook);next(tick);}
            case 3->{if(!shot(tick,screenshot,"jx3-refining-desktop-open.png"))return false;slot(BAG,0,0);check(refine().selectedCount()==1&&menu().getCarried().isEmpty(),"Independent bag did not select material draft");next(tick);}
            case 4->{if(refine().confirmationOptions()==0){click(refine().refineButton(),0);entered=tick;return false;}check(refine().confirmationOptions()==2,"Refine confirmation missing");if(!shot(tick,screenshot,"jx3-refining-desktop-confirm.png"))return false;click(refine().confirmButton(true),0);next(tick);}
            case 5->{server(p->{conserved(p);var r=RpgServer.get(p.server);check(r.character(p).refining.progress(Jx3EquipmentSlot.PANTS).level()==1&&r.bags.get(p).getItem(0).getCount()==9,"Real refinement did not commit exactly once");});key(ClientInit.backpack);check(desktop().window(BAG)==null&&refine()!=null,"Bag close removed refinement");next(tick);}
            case 6->{if(!shot(tick,screenshot,"jx3-refining-desktop-bag-closed.png"))return false;key(ClientInit.backpack);key(ClientInit.character);slot(BAG,3,0);next(tick);}
            case 7->{slot(CHARACTER,menu().equipmentStart()+Jx3EquipmentSlot.HELM.ordinal(),0);next(tick);}
            case 8->{server(p->check(p.getItemBySlot(net.minecraft.world.entity.EquipmentSlot.HEAD).is(Items.DIAMOND_HELMET),"Character equip blocked by refinement"));key(ClientInit.character);desktop().show(REFINING);var h=refine().headerHit();double x=h.x()+h.width()/2d,y=h.y()+h.height()/2d;var before=refine().desktopBounds();point(x,y);desktop().mouseClicked(x,y,0);desktop().mouseDragged(x+30,y+15,0,30,15);desktop().mouseReleased(x+30,y+15,0);check(refine().desktopBounds().x()!=before.x(),"Title did not drag");savedX=HudSettings.get().refiningX;savedY=HudSettings.get().refiningY;mc.options.guiScale().set(4);HudSettings.get().uiScale=1.25;mc.resizeDisplay();next(tick);}
            case 9->{if(!shot(tick,screenshot,"jx3-refining-desktop-gui4.png"))return false;slot(BAG,2,0);Jx3DesktopScreen.closeWindow(refine());next(tick);}
            case 10->{check(refine()==null&&desktop().window(BAG)!=null&&menu().getCarried().getCount()==9,"Refine close discarded cursor or bag");if(!shot(tick,screenshot,"jx3-refining-desktop-closed.png"))return false;slot(BAG,2,0);next(tick);}
            case 11->{server(Jx3DesktopRefiningValidation::rejectClosed);Jx3DesktopScreen.openRefining(Jx3EquipmentSlot.PANTS);next(tick);}
            case 12->{check(refine()!=null&&menu().containerId==menuId&&HudSettings.get().refiningX==savedX&&HudSettings.get().refiningY==savedY,"Reopen replaced menu or saved position");click(refine().socketTabHit(),0);next(tick);}
            case 13->{desktop().show(BAG);var from=desktop().slotHit(BAG,1);var to=refine().socketHoleHit(0);double x=from.x()+from.width()/2d,y=from.y()+from.height()/2d;dragX=to.x()+to.width()/2d;dragY=to.y()+to.height()/2d;point(x,y);desktop().mouseClicked(x,y,0);point(dragX,dragY);desktop().mouseDragged(dragX,dragY,0,dragX-x,dragY-y);check(refine().stoneDragging()&&menu().getCarried().isEmpty(),"Cross-window stone gesture did not start");next(tick);}
            case 14->{if(!shot(tick,screenshot,"jx3-refining-desktop-stone-drag.png"))return false;desktop().mouseReleased(dragX,dragY,0);check(refine().socketDraftCount()==1,"Stone did not enter target socket draft");next(tick);}
            case 15->{if(refine().confirmationOptions()==0){click(refine().socketApplyHit(),0);entered=tick;return false;}check(refine().confirmationOptions()==2,"Socket confirmation missing");click(refine().confirmButton(true),0);next(tick);}
            case 16->{server(p->{conserved(p);var r=RpgServer.get(p.server);check(r.character(p).sockets.revision==1&&r.bags.get(p).getItem(1).getCount()==19,"Real socket transaction failed");});click(refine().positionHit(Jx3EquipmentSlot.MELEE_WEAPON),0);click(refine().weaponBindingToggleHit(),0);next(tick);}
            case 17->{slot(BAG,4,0);next(tick);}
            case 18->{desktop().show(REFINING);click(refine().weaponBindingHit(1),0);next(tick);}
            case 19->{server(p->{var r=RpgServer.get(p.server);check(r.character(p).coloredStones.binding(1)!=null&&r.bags.get(p).getItem(4).getCount()==1&&p.containerMenu.getCarried().isEmpty(),"Independent bag weapon binding lost source or cursor");conserved(p);});if(!shot(tick,screenshot,"jx3-refining-desktop-weapon-bound.png"))return false;key(ClientInit.character);key(ClientInit.skillBook);key(ClientInit.map);next(tick);}
            case 20->{check(desktop().openWindows().size()==5&&menu().containerId==menuId,"Refine coexistence lost shared container");if(!shot(tick,screenshot,"jx3-refining-desktop-five-windows.png"))return false;key(ClientInit.map);key(ClientInit.skillBook);Jx3DesktopScreen.closeWindow(refine());server(p->{var r=RpgServer.get(p.server);var bank=r.banks.initialize(p);bank.clearContent();bank.setItem(0,new ItemStack(Items.GOLD_INGOT,5));var chest=p.blockPosition().offset(2,0,1);p.serverLevel().setBlock(chest,Blocks.ENDER_CHEST.defaultBlockState(),3);p.serverLevel().setBlock(chest.above(),Blocks.AIR.defaultBlockState(),3);p.serverLevel().getBlockState(chest).use(p.serverLevel(),p,net.minecraft.world.InteractionHand.MAIN_HAND,new net.minecraft.world.phys.BlockHitResult(net.minecraft.world.phys.Vec3.atCenterOf(chest),net.minecraft.core.Direction.UP,chest,false));check(p.containerMenu instanceof RpgBankMenu,"Real bank entry missing");});next(tick);}
            case 21->{menuId=menu().containerId;strengthen();next(tick);}
            case 22->{check(refine()!=null&&desktop().window(BANK)!=null&&menu().containerId==menuId,"Refine replaced bank");check(menu().slots.get(menu().equipmentStart()+Jx3EquipmentSlot.PANTS.ordinal()).getItem().is(RpgBagRegistry.NATIVE_EQUIPMENT.get()),"Bank-offset worn item missing");click(refine().positionHit(Jx3EquipmentSlot.PANTS),0);if(!shot(tick,screenshot,"jx3-refining-desktop-bank.png"))return false;slot(BANK,RpgBankMenu.BANK,0);next(tick);}
            case 23->{slot(BAG,6,0);next(tick);}
            case 24->{server(p->check(RpgServer.get(p.server).bags.get(p).getItem(6).getCount()==5,"Bank transfer stopped while refining"));Jx3DesktopScreen.closeWindow(refine());next(tick);}
            case 25->{check(refine()==null&&desktop().window(BANK)!=null,"Refine close removed bank");server(Jx3DesktopRefiningValidation::rejectClosed);Jx3DesktopScreen.openRefining(Jx3EquipmentSlot.PANTS);next(tick);}
            case 26->{check(refine()!=null,"Refine did not reopen in bank session");Jx3DesktopScreen.closeWindow(desktop().window(BANK));next(tick);}
            case 27->{check(refine()!=null&&desktop().window(BANK)==null&&menu().refiningOpen(),"Bank close invalidated personal refinement");server(Jx3DesktopRefiningValidation::conserved);if(!shot(tick,screenshot,"jx3-refining-desktop-bank-closed.png"))return false;server(p->{var r=RpgServer.get(p.server);r.character(p).role="藏剑";r.syncProgress(p);});next(tick);}
            case 28->{click(refine().positionHit(Jx3EquipmentSlot.LEFT_RING),0);check(refine().selectedPosition()==Jx3EquipmentSlot.LEFT_RING&&menu().getCarried().isEmpty(),"Left-ring selector changed worn stack");next(tick);}
            case 29->{if(!shot(tick,screenshot,"jx3-strengthen-cangjian-left-ring.png"))return false;click(refine().positionHit(Jx3EquipmentSlot.BIG_SWORD),0);check(refine().selectedPosition()==Jx3EquipmentSlot.BIG_SWORD&&menu().getCarried().isEmpty(),"Cangjian heavy-sword selector collided");next(tick);}
            case 30->{if(!shot(tick,screenshot,"jx3-strengthen-cangjian-heavy-sword.png"))return false;click(refine().positionHit(Jx3EquipmentSlot.HELM),0);check(refine().selectedPosition()==Jx3EquipmentSlot.HELM,"Original equipment preview selection missing");next(tick);}
            case 31->{if(!shot(tick,screenshot,"jx3-strengthen-vanilla-equipment-preview.png"))return false;desktop().onClose();next(tick);}
            case 32->{check(mc.screen==null,"Final close left desktop");server(p->{conserved(p);var bag=RpgServer.get(p.server).bags.get(p);check(bag.getItem(2).getCount()==9&&bag.getItem(4).getCount()==1&&bag.getItem(6).getCount()==5,"Final item conservation failed");});Files.writeString(mc.gameDirectory.toPath().getParent().resolve("build/jx3-desktop-refining-client-result.txt"),"PASS\nOriginal strengthen entry shares menu; material selection, real refinement and socket deduction, worn equipment, independent close and retained cursor, persisted title drag, GUI2/4, stone cross-window drag, held native weapon binding, five windows, real bank and shifted equipment addresses, stale closed-operation rejection and final conservation; additional Cangjian left-ring/heavy-sword selection and unmapped vanilla helmet preview.\n");return true;}
        }
        return false;
    }
}
