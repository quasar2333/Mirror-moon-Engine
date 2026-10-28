package com.ultimate_kevin.mirror_moon_engine.rpg.client;

import com.ultimate_kevin.mirror_moon_engine.ClientInit;
import com.ultimate_kevin.mirror_moon_engine.mixin.MouseInputAccessor;
import com.ultimate_kevin.mirror_moon_engine.rpg.model.Jx3EquipmentSlot;
import com.ultimate_kevin.mirror_moon_engine.rpg.runtime.*;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.*;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.level.block.Blocks;
import org.lwjgl.glfw.GLFW;
import java.nio.file.Files;
import java.util.function.Consumer;
import static com.ultimate_kevin.mirror_moon_engine.rpg.runtime.RpgDesktopMenu.*;

/** One actual bank session, including server authority after its child window closes. */
public final class Jx3DesktopBankValidation {
    private static int phase,entered,captured=-1,menuId;
    private static BlockPos chest;
    private static void check(boolean value,String message){if(!value)throw new IllegalStateException(message);}
    private static void server(Consumer<ServerPlayer> work)throws Exception{
        var mc=Minecraft.getInstance();mc.getSingleplayerServer().submit(()->{work.accept(mc.getSingleplayerServer().getPlayerList().getPlayer(mc.player.getUUID()));return null;}).get();
    }
    private static Jx3DesktopScreen<?> desktop(){return (Jx3DesktopScreen<?>)Minecraft.getInstance().screen;}
    private static RpgBankMenu menu(){return (RpgBankMenu)desktop().getMenu();}
    private static Jx3PersonalBankScreen bank(){return (Jx3PersonalBankScreen)desktop().window(BANK);}
    private static void next(int tick){phase++;entered=tick;}
    private static boolean shot(int tick,Consumer<String> shot,String name){if(captured==phase)return true;captured=phase;entered=tick;shot.accept(name);return false;}
    private static void point(double x,double y){var mc=Minecraft.getInstance();var w=mc.getWindow();((MouseInputAccessor)mc.mouseHandler).mirrorMoon$onMove(w.getWindow(),x*w.getScreenWidth()/w.getGuiScaledWidth(),y*w.getScreenHeight()/w.getGuiScaledHeight());}
    private static void click(Jx3Layout.Rect r,int button){double x=r.x()+r.width()/2d,y=r.y()+r.height()/2d;point(x,y);desktop().mouseClicked(x,y,button);desktop().mouseReleased(x,y,button);}
    private static void slot(int window,int index,int button){desktop().show(window);click(desktop().slotHit(window,index),button);}
    private static void key(net.minecraft.client.KeyMapping key){desktop().keyPressed(key.getKey().getValue(),0,0);}
    private static void open(ServerPlayer p){
        p.teleportTo(chest.getX()-1.5,chest.getY(),chest.getZ()+.5);
        p.serverLevel().getBlockState(chest).use(p.serverLevel(),p,net.minecraft.world.InteractionHand.MAIN_HAND,
                new net.minecraft.world.phys.BlockHitResult(net.minecraft.world.phys.Vec3.atCenterOf(chest),net.minecraft.core.Direction.UP,chest,false));
        check(p.containerMenu instanceof RpgBankMenu,"Actual ender chest did not create bank menu");
    }
    private static void prepare(ServerPlayer p){
        check(p.server.getWorldData().getLevelName().equals("MirrorMoon-JX3-Backpack-Validation"),"Disposable world required");
        p.closeContainer();p.removeAllEffects();p.setItemSlot(net.minecraft.world.entity.EquipmentSlot.HEAD,ItemStack.EMPTY);
        p.serverLevel().setWeatherParameters(6000,0,false,false);
        var r=RpgServer.get(p.server);var c=r.character(p);c.enabled=true;c.stats.level=130;c.bankPackages=0;
        r.trainingReset(p);var bag=r.bags.initialize(p);bag.clearContent();bag.setItem(0,new ItemStack(Items.DIAMOND,17));
        var bank=r.banks.initialize(p);bank.clearContent();bank.setItem(1,new ItemStack(Items.DIAMOND_HELMET));bank.setItem(2,new ItemStack(Items.EMERALD,9));bank.setItem(3,new ItemStack(Items.GOLD_INGOT,11));
        chest=p.blockPosition().offset(2,0,1);p.serverLevel().setBlock(chest,Blocks.ENDER_CHEST.defaultBlockState(),3);p.serverLevel().setBlock(chest.above(),Blocks.AIR.defaultBlockState(),3);r.syncProgress(p);r.openDesktop(p,BAG|SKILLS);
    }
    private static void rejectedBank(ServerPlayer p){
        var menu=(RpgBankMenu)p.containerMenu;check(!menu.bankOpen()&&menu.stillValid(p),"Closing service also closed personal windows");
        var before=menu.bank().getItem(3).copy();
        menu.clicked(RpgBankMenu.BANK+3,0,ClickType.PICKUP,p);
        check(menu.quickMoveStack(p,RpgBankMenu.BANK+3).isEmpty(),"Closed bank accepted quick move");
        check(!menu.split(p,RpgBankMenu.BANK+3,1,before.save(new net.minecraft.nbt.CompoundTag()).hashCode()),"Closed bank accepted split");
        check(!menu.clickMenuButton(p,60)&&!menu.clickMenuButton(p,100),"Closed bank accepted purchase/sort");
        check(ItemStack.matches(before,menu.bank().getItem(3)),"Closed bank changed its contents");
    }
    public static boolean tick(int tick,Consumer<String> screenshot)throws Exception{
        check(tick<1200,"Bank desktop timed out at phase "+phase);var mc=Minecraft.getInstance();
        if(phase>0&&tick-entered<14)return false;
        switch(phase){
            case 0->{if(tick<10)return false;server(Jx3DesktopBankValidation::prepare);mc.options.guiScale().set(2);HudSettings.get().uiScale=.9;HudSettings.get().backpackX=1;HudSettings.get().backpackY=.15;HudSettings.get().bankPositioned=true;HudSettings.get().bankX=.02;HudSettings.get().bankY=.1;HudSettings.get().bankWidth=750;HudSettings.get().bankHeight=884;HudSettings.get().bankCompact=false;HudSettings.get().characterX=.5;mc.resizeDisplay();next(tick);}
            case 1->{server(Jx3DesktopBankValidation::open);next(tick);}
            case 2->{if(!(mc.screen instanceof Jx3DesktopScreen<?>))return false;check(bank()!=null&&desktop().window(BAG)!=null,"Bank and backpack are not independent windows");check(desktop().window(SKILLS)!=null,"Opening bank discarded existing martial window");key(ClientInit.skillBook);menuId=menu().containerId;
                var edit=bank().bankSearch();var v=bank().uiViewport();click(new Jx3Layout.Rect(v.pixel(edit.getX()),v.pixel(edit.getY()),v.pixel(edit.getWidth()),v.pixel(edit.getHeight())),0);desktop().charTyped('钻',0);desktop().charTyped('石',0);check(edit.getValue().equals("钻石")&&Jx3ScreenMovement.typing(desktop()),"Bank search lost desktop typing focus");edit.setValue("");desktop().keyPressed(GLFW.GLFW_KEY_ENTER,0,0);next(tick);}
            case 3->{if(!shot(tick,screenshot,"jx3-bank-desktop-open.png"))return false;slot(BAG,0,1);next(tick);}
            case 4->{server(p->check(((RpgBankMenu)p.containerMenu).bank().getItem(0).getCount()==17,"Backpack right click did not deposit on server"));slot(BANK,RpgBankMenu.BANK,0);key(ClientInit.backpack);check(desktop().window(BAG)==null&&bank()!=null&&menu().getCarried().getCount()==17,"Closing backpack closed bank or lost cursor");next(tick);}
            case 5->{if(!shot(tick,screenshot,"jx3-bank-desktop-bag-closed.png"))return false;key(ClientInit.backpack);slot(BAG,0,0);next(tick);}
            case 6->{server(p->check(RpgServer.get(p.server).bags.get(p).getItem(0).getCount()==17,"Reopened backpack did not accept cursor"));slot(BANK,RpgBankMenu.BANK+1,0);key(ClientInit.character);next(tick);}
            case 7->{slot(CHARACTER,menu().equipmentStart()+Jx3EquipmentSlot.HELM.ordinal(),0);next(tick);}
            case 8->{server(p->check(p.getItemBySlot(net.minecraft.world.entity.EquipmentSlot.HEAD).is(Items.DIAMOND_HELMET)&&RpgServer.get(p.server).banks.get(p).getItem(1).isEmpty(),"Bank to character equipment transfer failed"));key(ClientInit.skillBook);key(ClientInit.map);check(menu().containerId==menuId&&desktop().openWindows().size()==5,"Opening skill/map replaced bank transaction");next(tick);}
            case 9->{if(!shot(tick,screenshot,"jx3-bank-desktop-five-windows.png"))return false;key(ClientInit.map);key(ClientInit.skillBook);key(ClientInit.character);desktop().show(BANK);var r=desktop().windowBounds(BANK);double x=r.x()+r.width()*.6,y=r.y()+r.height()*.025;point(x,y);desktop().mouseClicked(x,y,0);desktop().mouseDragged(x+20,y+14,0,20,14);desktop().mouseReleased(x+20,y+14,0);check(desktop().windowBounds(BANK).x()!=r.x(),"Bank title did not drag independently");mc.options.guiScale().set(4);HudSettings.get().uiScale=1.25;mc.resizeDisplay();next(tick);}
            case 10->{if(!shot(tick,screenshot,"jx3-bank-desktop-gui4.png"))return false;slot(BANK,RpgBankMenu.BANK+2,0);Jx3DesktopScreen.closeWindow(bank());next(tick);}
            case 11->{check(bank()==null&&desktop().window(BAG)!=null&&menu().getCarried().getCount()==9,"Bank close discarded other window or cursor");server(Jx3DesktopBankValidation::rejectedBank);if(!shot(tick,screenshot,"jx3-bank-desktop-bank-closed.png"))return false;desktop().onClose();next(tick);}
            case 12->{check(mc.screen==null,"Final close retained desktop");server(p->{var b=RpgServer.get(p.server).bags.get(p);check(RpgBagStorage.itemAddresses().stream().map(b::getItem).filter(s->s.is(Items.EMERALD)).mapToInt(ItemStack::getCount).sum()==9,"Close did not return bank cursor to backpack");open(p);});next(tick);}
            case 13->{check(bank()!=null&&menu().bankOpen(),"Real chest reopen did not renew bank session");server(p->p.teleportTo(chest.getX()+20.5,chest.getY(),chest.getZ()+.5));next(tick);}
            case 14->{check(bank()==null&&desktop().window(BAG)!=null,"Walking away did not close only bank");server(Jx3DesktopBankValidation::rejectedBank);key(ClientInit.character);key(ClientInit.skillBook);next(tick);}
            case 15->{if(!shot(tick,screenshot,"jx3-bank-desktop-out-of-range.png"))return false;desktop().onClose();next(tick);}
            case 16->{server(p->{var r=RpgServer.get(p.server);var b=r.bags.get(p);check(RpgBagStorage.itemAddresses().stream().map(b::getItem).filter(s->s.is(Items.DIAMOND)).mapToInt(ItemStack::getCount).sum()==17,"Diamond conservation failed");check(p.getItemBySlot(net.minecraft.world.entity.EquipmentSlot.HEAD).is(Items.DIAMOND_HELMET),"Equipment was lost");});Files.writeString(mc.gameDirectory.toPath().getParent().resolve("build/jx3-desktop-bank-client-result.txt"),"PASS\nIndependent bank/backpack close and reopen, Chinese search, server deposit/equipment/cursor conservation, five windows, drag and GUI2/4, stale bank access rejection, range expiry preserves other windows.\n");return true;}
        }
        return false;
    }
}
