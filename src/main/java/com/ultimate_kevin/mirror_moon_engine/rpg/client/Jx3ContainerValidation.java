package com.ultimate_kevin.mirror_moon_engine.rpg.client;

import com.ultimate_kevin.mirror_moon_engine.ClientInit;
import com.ultimate_kevin.mirror_moon_engine.mixin.MouseInputAccessor;
import com.ultimate_kevin.mirror_moon_engine.rpg.model.Jx3EquipmentSlot;
import com.ultimate_kevin.mirror_moon_engine.rpg.model.Jx3ItemShortcut;
import com.ultimate_kevin.mirror_moon_engine.rpg.runtime.*;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.item.*;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.BarrelBlock;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import java.nio.file.Files;
import java.util.function.Consumer;
import org.lwjgl.glfw.GLFW;
import static com.ultimate_kevin.mirror_moon_engine.rpg.runtime.RpgDesktopMenu.*;

/** Actual storage opening packets, shared-window callbacks and server lifecycle in a disposable world. */
public final class Jx3ContainerValidation {
    private static int phase,entered,captured=-1,menuId;
    private static BlockPos chest,barrel,shulker,hopper,dispenser;
    private static void check(boolean value,String message){if(!value)throw new IllegalStateException(message);}
    private static void server(Consumer<ServerPlayer> work)throws Exception{
        var mc=Minecraft.getInstance();mc.getSingleplayerServer().submit(()->{work.accept(mc.getSingleplayerServer().getPlayerList().getPlayer(mc.player.getUUID()));return null;}).get();
    }
    private static Jx3DesktopScreen<?> desktop(){return (Jx3DesktopScreen<?>)Minecraft.getInstance().screen;}
    private static RpgContainerMenu menu(){return (RpgContainerMenu)desktop().getMenu();}
    private static Jx3ContainerScreen storage(){return (Jx3ContainerScreen)desktop().window(STORAGE);}
    private static void next(int tick){phase++;entered=tick;}
    private static boolean shot(int tick,Consumer<String> shot,String name){if(captured==phase)return true;captured=phase;entered=tick;shot.accept(name);return false;}
    private static void point(double x,double y){var mc=Minecraft.getInstance();var w=mc.getWindow();((MouseInputAccessor)mc.mouseHandler).mirrorMoon$onMove(w.getWindow(),x*w.getScreenWidth()/w.getGuiScaledWidth(),y*w.getScreenHeight()/w.getGuiScaledHeight());}
    private static void click(Jx3Layout.Rect r,int button){double x=r.x()+r.width()/2d,y=r.y()+r.height()/2d;point(x,y);desktop().mouseClicked(x,y,button);desktop().mouseReleased(x,y,button);}
    private static void slot(int window,int index,int button){desktop().show(window);var r=desktop().slotHit(window,index);check(r.x()>-9000&&r.y()>-9000,"Invisible slot "+index);click(r,button);}
    private static void key(net.minecraft.client.KeyMapping key){desktop().keyPressed(key.getKey().getValue(),0,0);}
    private static void open(ServerPlayer p,BlockPos pos){
        p.teleportTo(pos.getX()-1.5,pos.getY(),pos.getZ()+.5);
        p.serverLevel().getBlockState(pos).use(p.serverLevel(),p,net.minecraft.world.InteractionHand.MAIN_HAND,
                new net.minecraft.world.phys.BlockHitResult(net.minecraft.world.phys.Vec3.atCenterOf(pos),net.minecraft.core.Direction.UP,pos,false));
        check(p.containerMenu instanceof RpgContainerMenu,"Actual block did not open wrapped storage: "+pos);
    }
    private static void prepare(ServerPlayer p){
        check(p.server.getWorldData().getLevelName().equals("MirrorMoon-JX3-Backpack-Validation"),"Disposable world required");
        p.closeContainer();p.removeAllEffects();p.setItemSlot(net.minecraft.world.entity.EquipmentSlot.HEAD,ItemStack.EMPTY);
        p.serverLevel().setWeatherParameters(6000,0,false,false);
        var r=RpgServer.get(p.server);var c=r.character(p);c.enabled=true;c.stats.level=130;r.trainingReset(p);
        var bag=r.bags.initialize(p);bag.clearContent();bag.setItem(0,new ItemStack(Items.DIAMOND,17));bag.setItem(1,new ItemStack(Items.APPLE,12));bag.setItem(2,new ItemStack(Items.SHULKER_BOX));
        c.itemShortcuts.put(0,Jx3ItemShortcut.of(bag.getItem(1)));c.loadout.set(0,"");
        chest=p.blockPosition().offset(2,0,1);barrel=chest.offset(3,0,0);shulker=chest.offset(6,0,0);hopper=chest.offset(9,0,0);dispenser=chest.offset(12,0,0);
        BlockPos[] positions={chest,barrel,shulker,hopper,dispenser};var blocks=new net.minecraft.world.level.block.Block[]{Blocks.CHEST,Blocks.BARREL,Blocks.SHULKER_BOX,Blocks.HOPPER,Blocks.DISPENSER};
        for(int i=0;i<positions.length;i++){p.serverLevel().setBlock(positions[i],blocks[i].defaultBlockState(),3);p.serverLevel().setBlock(positions[i].above(),Blocks.AIR.defaultBlockState(),3);((net.minecraft.world.Container)p.serverLevel().getBlockEntity(positions[i])).clearContent();}
        var external=(ChestBlockEntity)p.serverLevel().getBlockEntity(chest);external.setItem(1,new ItemStack(Items.DIAMOND_HELMET));external.setItem(2,new ItemStack(Items.EMERALD,9));external.setItem(3,new ItemStack(Items.GOLD_INGOT,11));
        var tagged=new ItemStack(Items.DIAMOND,31);tagged.getOrCreateTag().putString("identity","storage source");external.setItem(4,tagged);
        r.syncProgress(p);r.openDesktop(p,BAG|SKILLS);
    }
    private static void rejectedStorage(ServerPlayer p){
        var menu=(RpgContainerMenu)p.containerMenu;check(!menu.storageOpen()&&menu.stillValid(p)&&menu.originalMenu()==null,"Closing storage invalidated personal windows or retained native opener");
        var before=menu.external().getItem(3).copy();var cursor=menu.getCarried().copy();
        menu.clicked(RpgContainerMenu.EXTERNAL+3,0,ClickType.PICKUP,p);
        check(menu.quickMoveStack(p,RpgContainerMenu.EXTERNAL+3).isEmpty(),"Closed storage accepted quick move");
        check(!menu.split(p,RpgContainerMenu.EXTERNAL+3,1,before.save(new net.minecraft.nbt.CompoundTag()).hashCode()),"Closed storage accepted split");
        check(!menu.clickMenuButton(p,100)&&!menu.clickMenuButton(p,101),"Closed storage accepted sort/stack");
        check(ItemStack.matches(before,menu.external().getItem(3))&&ItemStack.matches(cursor,menu.getCarried()),"Rejected access changed items/cursor");
        var block=(ChestBlockEntity)p.serverLevel().getBlockEntity(chest);block.recheckOpen();check(ChestBlockEntity.getOpenCount(p.level(),chest)==0,"Closed storage counted as an opener again");
    }
    public static boolean tick(int tick,Consumer<String> screenshot)throws Exception{
        check(tick<1500,"Storage desktop timed out at phase "+phase);var mc=Minecraft.getInstance();
        if(phase>0&&tick-entered<14)return false;
        switch(phase){
            case 0->{if(tick<10)return false;server(Jx3ContainerValidation::prepare);mc.options.guiScale().set(2);var h=HudSettings.get();h.uiScale=.9;h.backpackX=1;h.backpackY=.15;h.storageX=.02;h.storageY=.12;h.characterX=.5;mc.resizeDisplay();next(tick);}
            case 1->{server(p->open(p,chest));next(tick);}
            case 2->{check(storage()!=null&&desktop().window(BAG)!=null&&desktop().window(SKILLS)!=null,"Storage opening lost personal windows");check(menu().externalSlots()==27&&menu().equipmentStart()==RpgContainerMenu.EXTERNAL+54,"Storage/gear address contract changed");key(ClientInit.skillBook);menuId=menu().containerId;
                server(p->{((ChestBlockEntity)p.serverLevel().getBlockEntity(chest)).recheckOpen();check(ChestBlockEntity.getOpenCount(p.level(),chest)==1,"Native chest lost its opener");});
                var edit=storage().bankSearch();var v=storage().uiViewport();click(new Jx3Layout.Rect(v.pixel(edit.getX()),v.pixel(edit.getY()),v.pixel(edit.getWidth()),v.pixel(edit.getHeight())),0);desktop().charTyped('钻',0);desktop().charTyped('石',0);check(edit.getValue().equals("钻石")&&Jx3ScreenMovement.typing(desktop()),"Chinese storage search lost focus");next(tick);}
            case 3->{if(!shot(tick,screenshot,"jx3-storage-desktop-search.png"))return false;storage().bankSearch().setValue("");desktop().keyPressed(GLFW.GLFW_KEY_ENTER,0,0);click(storage().buttonHit("装备"),0);next(tick);}
            case 4->{if(!shot(tick,screenshot,"jx3-storage-desktop-category.png"))return false;click(storage().buttonHit("全部"),0);slot(BAG,0,1);next(tick);}
            case 5->{server(p->check(((RpgContainerMenu)p.containerMenu).external().getItem(0).getCount()==17,"Backpack right-click deposit failed"));slot(STORAGE,RpgContainerMenu.EXTERNAL,1);next(tick);}
            case 6->{server(p->check(RpgServer.get(p.server).bags.get(p).getItem(0).getCount()==17,"Storage right-click withdrawal failed"));slot(STORAGE,RpgContainerMenu.EXTERNAL+1,0);key(ClientInit.backpack);check(desktop().window(BAG)==null&&storage()!=null&&menu().getCarried().is(Items.DIAMOND_HELMET),"Closing backpack lost storage/cursor");key(ClientInit.character);next(tick);}
            case 7->{slot(CHARACTER,menu().equipmentStart()+Jx3EquipmentSlot.HELM.ordinal(),0);next(tick);}
            case 8->{server(p->check(p.getItemBySlot(net.minecraft.world.entity.EquipmentSlot.HEAD).is(Items.DIAMOND_HELMET)&&((RpgContainerMenu)p.containerMenu).external().getItem(1).isEmpty(),"Storage-to-character equipment failed"));key(ClientInit.backpack);key(ClientInit.skillBook);key(ClientInit.map);check(menu().containerId==menuId&&desktop().openWindows().size()==5,"Five windows replaced storage menu");next(tick);}
            case 9->{if(!shot(tick,screenshot,"jx3-storage-desktop-five-windows.png"))return false;key(ClientInit.map);key(ClientInit.skillBook);key(ClientInit.character);desktop().show(STORAGE);var before=storage().desktopBounds();var header=storage().headerHit();double x=header.x()+header.width()/2d,y=header.y()+header.height()/2d;point(x,y);desktop().mouseClicked(x,y,0);desktop().mouseDragged(x+25,y+14,0,25,14);desktop().mouseReleased(x+25,y+14,0);check(storage().desktopBounds().x()!=before.x(),"Storage title cannot drag independently");mc.options.guiScale().set(4);HudSettings.get().uiScale=1.25;mc.resizeDisplay();next(tick);}
            case 10->{if(!shot(tick,screenshot,"jx3-storage-desktop-gui4.png"))return false;
                // QUICK_MOVE is the native dispatch after the Shift test; this is not physical-key simulation.
                storage().slotClicked(menu().slots.get(RpgContainerMenu.EXTERNAL+4),RpgContainerMenu.EXTERNAL+4,0,ClickType.QUICK_MOVE);check(storage().quantityInput()!=null,"Shift-left external split dialog absent");storage().quantityInput().setValue("7");next(tick);}
            case 11->{if(!shot(tick,screenshot,"jx3-storage-desktop-split.png"))return false;desktop().keyPressed(GLFW.GLFW_KEY_ENTER,0,0);next(tick);}
            case 12->{check(menu().getCarried().getCount()==7&&menu().slots.get(RpgContainerMenu.EXTERNAL+4).getItem().getCount()==24,"Split address/quantity wrong");check(menu().getCarried().getTag().getString("identity").equals("storage source"),"Split lost source NBT");slot(STORAGE,RpgContainerMenu.EXTERNAL+4,0);next(tick);}
            case 13->{check(menu().getCarried().isEmpty()&&menu().slots.get(RpgContainerMenu.EXTERNAL+4).getItem().getCount()==31,"Split merge lost count");slot(STORAGE,RpgContainerMenu.EXTERNAL+2,0);Jx3DesktopScreen.closeWindow(storage());next(tick);}
            case 14->{check(storage()==null&&desktop().window(BAG)!=null&&menu().getCarried().getCount()==9,"Storage close discarded backpack/cursor");server(Jx3ContainerValidation::rejectedStorage);key(ClientInit.character);key(ClientInit.skillBook);next(tick);}
            case 15->{if(!shot(tick,screenshot,"jx3-storage-desktop-closed.png"))return false;desktop().onClose();next(tick);}
            case 16->{check(mc.screen==null,"Final close retained desktop");server(p->{var b=RpgServer.get(p.server).bags.get(p);check(RpgBagStorage.itemAddresses().stream().map(b::getItem).filter(s->s.is(Items.EMERALD)).mapToInt(ItemStack::getCount).sum()==9,"Final close lost cursor");open(p,chest);});next(tick);}
            case 17->{check(storage()!=null&&menu().storageOpen(),"Real chest reopen failed");server(p->p.teleportTo(chest.getX()+20.5,chest.getY(),chest.getZ()+.5));next(tick);}
            case 18->{check(storage()==null&&desktop().window(BAG)!=null,"Range expiry did not close only storage");server(Jx3ContainerValidation::rejectedStorage);if(!shot(tick,screenshot,"jx3-storage-desktop-range.png"))return false;desktop().onClose();next(tick);}
            case 19->{server(p->open(p,barrel));next(tick);}
            case 20->{check(storage()!=null&&menu().externalSlots()==27,"Barrel opening failed");server(p->check(p.serverLevel().getBlockState(barrel).getValue(BarrelBlock.OPEN),"Barrel did not open"));Jx3DesktopScreen.closeWindow(storage());next(tick);}
            case 21->{server(p->{((net.minecraft.world.level.block.entity.BarrelBlockEntity)p.serverLevel().getBlockEntity(barrel)).recheckOpen();check(!p.serverLevel().getBlockState(barrel).getValue(BarrelBlock.OPEN),"Closed barrel retained an opener");open(p,shulker);});next(tick);}
            case 22->{check(storage()!=null&&menu().externalSlots()==27,"Shulker opening failed");slot(BAG,2,1);next(tick);}
            case 23->{server(p->check(RpgServer.get(p.server).bags.get(p).getItem(2).is(Items.SHULKER_BOX)&&((RpgContainerMenu)p.containerMenu).external().isEmpty(),"Nested shulker rule bypassed"));slot(BAG,0,1);next(tick);}
            case 24->{server(p->check(((RpgContainerMenu)p.containerMenu).external().getItem(0).getCount()==17,"Shulker rejected valid deposit"));if(!shot(tick,screenshot,"jx3-storage-desktop-shulker.png"))return false;desktop().onClose();server(p->open(p,hopper));next(tick);}
            case 25->{check(storage()!=null&&menu().externalSlots()==5,"Hopper actual slots wrong");desktop().onClose();server(p->open(p,dispenser));next(tick);}
            case 26->{check(storage()!=null&&menu().externalSlots()==9,"Dispenser actual slots wrong");if(!shot(tick,screenshot,"jx3-storage-desktop-dispenser.png"))return false;desktop().onClose();next(tick);}
            case 27->{server(p->{var block=(ChestBlockEntity)p.serverLevel().getBlockEntity(chest);var saved=block.saveWithoutMetadata();var loaded=new ChestBlockEntity(chest,Blocks.CHEST.defaultBlockState());loaded.load(saved);check(loaded.getItem(4).getCount()==31&&loaded.getItem(4).getTag().getString("identity").equals("storage source"),"Native chest persistence lost tagged item");check(((net.minecraft.world.Container)p.serverLevel().getBlockEntity(shulker)).getItem(0).getCount()==17,"Transferred diamonds lost");check(p.getItemBySlot(net.minecraft.world.entity.EquipmentSlot.HEAD).is(Items.DIAMOND_HELMET),"Equipped helmet lost");});RpgClient.castSlot(0);next(tick);}
            case 28->{if(tick-entered<45)return false;server(p->check(RpgServer.get(p.server).bags.get(p).getItem(1).getCount()==11,"Existing skill shortcut stopped consuming real bag item"));Files.writeString(mc.gameDirectory.toPath().getParent().resolve("build/jx3-bank-client-result.txt"),"PASS\nProtocol "+com.ultimate_kevin.mirror_moon_engine.rpg.network.RpgNetwork.protocolVersion()+". Shared storage/backpack/character/skills/map; Chinese search and categories; independent drag and GUI2/4; actual deposit, withdrawal, equipment, tagged split/merge; close/range expiry preserves personal windows/cursor; stale access rejected; chest/barrel opener lifecycle; shulker nesting restrictions; hopper/dispenser sizes; native block persistence; existing shortcut consumption.\n");return true;}
        }
        return false;
    }
}
