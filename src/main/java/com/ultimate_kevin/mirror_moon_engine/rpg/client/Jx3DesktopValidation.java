package com.ultimate_kevin.mirror_moon_engine.rpg.client;

import com.ultimate_kevin.mirror_moon_engine.ClientInit;
import com.ultimate_kevin.mirror_moon_engine.mixin.MouseInputAccessor;
import com.ultimate_kevin.mirror_moon_engine.rpg.model.*;
import com.ultimate_kevin.mirror_moon_engine.rpg.network.RpgNetwork;
import com.ultimate_kevin.mirror_moon_engine.rpg.runtime.*;
import net.minecraft.client.Minecraft;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.*;
import org.lwjgl.glfw.GLFW;
import java.nio.file.Files;
import java.util.function.Consumer;
import static com.ultimate_kevin.mirror_moon_engine.rpg.runtime.RpgDesktopMenu.*;

/** Real shared-menu transactions and independent normal-window input, in the disposable world only. */
public final class Jx3DesktopValidation {
    private static final String ID="mirror_moon_engine:jx3_desktop_validation";
    private static int phase,entered,menuId,capturedPhase=-1;
    private static float cameraYaw;
    private static Jx3BackpackScreen<?> originalBag;
    private static net.minecraft.world.phys.Vec3 beforeMove;
    private static void check(boolean ok,String message){if(!ok)throw new IllegalStateException(message);}
    private static void server(Consumer<ServerPlayer> work)throws Exception{
        var mc=Minecraft.getInstance();mc.getSingleplayerServer().submit(()->{work.accept(mc.getSingleplayerServer().getPlayerList().getPlayer(mc.player.getUUID()));return null;}).get();
    }
    private static boolean capture(int tick,Consumer<String> shot,String name){if(capturedPhase==phase)return true;capturedPhase=phase;entered=tick;shot.accept(name);return false;}
    private static void next(int tick){phase++;entered=tick;}
    private static Jx3DesktopScreen<?> desktop(){return (Jx3DesktopScreen<?>)Minecraft.getInstance().screen;}
    private static void key(net.minecraft.client.KeyMapping key){desktop().keyPressed(key.getKey().getValue(),0,0);}
    private static void pointer(double x,double y){var mc=Minecraft.getInstance();var w=mc.getWindow();((MouseInputAccessor)mc.mouseHandler).mirrorMoon$onMove(w.getWindow(),x*w.getScreenWidth()/w.getGuiScaledWidth(),y*w.getScreenHeight()/w.getGuiScaledHeight());}
    private static void click(Jx3Layout.Rect r){double x=r.x()+r.width()/2d,y=r.y()+r.height()/2d;pointer(x,y);desktop().mouseClicked(x,y,0);desktop().mouseReleased(x,y,0);}
    private static void slot(int window,int index){click(desktop().slotHit(window,index));}
    private static void prepare(ServerPlayer p){
        check(p.server.getWorldData().getLevelName().equals("MirrorMoon-JX3-Backpack-Validation"),"Requires disposable world");
        p.removeAllEffects();p.setItemSlot(net.minecraft.world.entity.EquipmentSlot.HEAD,ItemStack.EMPTY);
        p.serverLevel().setWeatherParameters(6000,0,false,false);
        var r=RpgServer.get(p.server);var c=r.character(p);c.enabled=true;c.stats.level=130;
        var s=new SkillDefinition();s.id=ID;s.name="多窗口运功";s.category="多窗口验证";s.ui.iconId=632;
        s.castMode=SkillDefinition.CastMode.CAST;s.castTicks=1200;s.targetMode=SkillDefinition.TargetMode.SELF;s.costs.clear();s.cooldownTicks=0;s.participatesInGcd=false;
        var fx=s.effects.get(0);fx.type=SkillDefinition.EffectType.HEAL;fx.recipient=SkillDefinition.Recipient.CASTER;fx.amount=1;fx.coefficient=0;
        try{r.library.publish(s,r.library.revision(ID));}catch(Exception ex){throw new IllegalStateException(ex);}
        c.skillRanks.put(ID,1);c.loadout.set(0,ID);c.itemShortcuts.remove(0);
        var storage=r.bags.initialize(p);storage.clearContent();storage.setItem(0,new ItemStack(Items.DIAMOND,17));storage.setItem(1,new ItemStack(Items.DIAMOND_HELMET));
        r.trainingReset(p);check(r.reload(),"Fixture reload failed");r.syncProgress(p);
    }
    public static boolean tick(int tick,Consumer<String> shot)throws Exception{
        check(tick<1400,"Desktop timed out at phase "+phase);var mc=Minecraft.getInstance();
        if(phase>0&&tick-entered<14)return false;
        switch(phase){
            case 0->{if(tick<10)return false;server(Jx3DesktopValidation::prepare);mc.options.guiScale().set(2);HudSettings.get().uiScale=.9;HudSettings.get().characterX=0;HudSettings.get().backpackX=1;mc.resizeDisplay();next(tick);}
            case 1->{Jx3DesktopScreen.open(BAG);next(tick);}
            case 2->{if(!(mc.screen instanceof Jx3DesktopScreen<?>))return false;originalBag=(Jx3BackpackScreen<?>)desktop().window(BAG);check(originalBag!=null,"Bag missing");menuId=desktop().getMenu().containerId;key(ClientInit.character);next(tick);}
            case 3->{check(desktop().openWindows().size()==2&&desktop().window(BAG)==originalBag,"Opening character discarded bag");check(desktop().getMenu().containerId==menuId,"Character reopened server menu");if(!capture(tick,shot,"jx3-desktop-bag-character.png"))return false;key(ClientInit.skillBook);next(tick);}
            case 4->{check(desktop().openWindows().size()==3,"Three normal windows not open");if(!capture(tick,shot,"jx3-desktop-three-windows.png"))return false;key(ClientInit.skillBook);next(tick);}
            case 5->{
                var from=desktop().slotHit(BAG,1);var to=desktop().slotHit(CHARACTER,RpgCharacterMenu.EQUIPMENT+Jx3EquipmentSlot.HELM.ordinal());
                double x=from.x()+from.width()/2d,y=from.y()+from.height()/2d,tx=to.x()+to.width()/2d,ty=to.y()+to.height()/2d;
                pointer(x,y);desktop().mouseClicked(x,y,0);check(desktop().getMenu().getCarried().is(Items.DIAMOND_HELMET),"Bag pickup failed");
                pointer(tx,ty);desktop().mouseDragged(tx,ty,0,tx-x,ty-y);desktop().mouseReleased(tx,ty,0);next(tick);
            }
            case 6->{server(p->{check(p.getItemBySlot(net.minecraft.world.entity.EquipmentSlot.HEAD).is(Items.DIAMOND_HELMET),"Cross-window equipment drop not authoritative");check(((RpgDesktopMenu)p.containerMenu).storage().getItem(1).isEmpty(),"Cross-window item duplicated");});if(!capture(tick,shot,"jx3-desktop-equipped.png"))return false;slot(CHARACTER,RpgCharacterMenu.EQUIPMENT+Jx3EquipmentSlot.HELM.ordinal());key(ClientInit.character);next(tick);}
            case 7->{check(desktop().window(CHARACTER)==null&&desktop().window(BAG)==originalBag,"Close one removed other window");check(desktop().getMenu().getCarried().is(Items.DIAMOND_HELMET),"Close character lost cursor item");slot(BAG,1);next(tick);}
            case 8->{check(desktop().getMenu().getCarried().isEmpty(),"Return helmet failed");slot(BAG,0);key(ClientInit.skillBook);next(tick);}
            case 9->{check(desktop().getMenu().getCarried().getCount()==17,"Opening martial lost carried stack");key(ClientInit.backpack);pointer(20,mc.getWindow().getGuiScaledHeight()/2d);next(tick);}
            case 10->{check(desktop().openWindows().size()==1&&desktop().window(SKILLS)!=null,"Closing bag discarded skills");check(desktop().getMenu().getCarried().getCount()==17,"Closing bag lost carried stack");if(!capture(tick,shot,"jx3-desktop-cursor-retained.png"))return false;desktop().keyPressed(GLFW.GLFW_KEY_ESCAPE,0,0);next(tick);}
            case 11->{check(mc.screen==null,"Final Escape left desktop");server(p->{check(p.containerMenu==p.inventoryMenu,"Final close left server menu open");var bag=RpgServer.get(p.server).bags.get(p);check(RpgBagStorage.itemAddresses().stream().map(bag::getItem).filter(s->s.is(Items.DIAMOND)).mapToInt(ItemStack::getCount).sum()==17,"Final close did not return all diamonds");});Jx3DesktopScreen.open(BAG|CHARACTER);next(tick);}
            case 12->{if(!(mc.screen instanceof Jx3DesktopScreen<?>))return false;var r=desktop().windowBounds(BAG);double x=r.x()+r.width()*.65,y=r.y()+5;desktop().mouseClicked(x,y,0);desktop().mouseDragged(x-12,y+12,0,-12,12);desktop().mouseReleased(x-12,y+12,0);check(desktop().windowBounds(BAG).y()!=r.y(),"Bag title drag did not move");click(((Jx3BackpackScreen<?>)desktop().window(BAG)).searchHit());desktop().charTyped('钻',0);next(tick);}
            case 13->{var b=(Jx3BackpackScreen<?>)desktop().window(BAG);check(b.searchText().equals("钻")&&Jx3ScreenMovement.typing(desktop()),"Search focus/input not routed");if(!capture(tick,shot,"jx3-desktop-search.png"))return false;b.selectSearchAll();desktop().keyPressed(GLFW.GLFW_KEY_BACKSPACE,0,0);desktop().keyPressed(GLFW.GLFW_KEY_ENTER,0,0);key(ClientInit.skillBook);mc.options.guiScale().set(4);HudSettings.get().uiScale=1.25;mc.resizeDisplay();next(tick);}
            case 14->{check(desktop().openWindows().size()==3&&desktop().getMenu().getCarried().isEmpty(),"Resize discarded shared windows");if(!capture(tick,shot,"jx3-desktop-gui4.png"))return false;RpgNetwork.CHANNEL.sendToServer(new RpgNetwork.Cast(0,-1,0,0,0));next(tick);}
            case 15->{if(!RpgClient.state.getAsJsonObject("cast").has("total"))return false;check(Jx3Hud.castPasses().equals(java.util.List.of("screen")),"Desktop cast drawn more than once or hidden");if(!capture(tick,shot,"jx3-desktop-cast.png"))return false;RpgNetwork.CHANNEL.sendToServer(new RpgNetwork.CancelCast());beforeMove=mc.player.position();Jx3ScreenMovement.key(GLFW.GLFW_KEY_W,0,GLFW.GLFW_PRESS);next(tick);}
            case 16->{Jx3ScreenMovement.key(GLFW.GLFW_KEY_W,0,GLFW.GLFW_RELEASE);check(mc.player.position().distanceToSqr(beforeMove)>.01,"Desktop blocked player movement");
                double cameraX=-1,cameraY=-1;
                for(int y=20;y<mc.getWindow().getGuiScaledHeight()-20&&cameraX<0;y+=20)for(int x=20;x<mc.getWindow().getGuiScaledWidth()-20;x+=20)if(desktop().cameraBackground(x,y)){cameraX=x;cameraY=y;break;}
                check(cameraX>=0,"No free desktop background for camera fixture");cameraYaw=com.ultimate_kevin.mirror_moon_engine.mod.Mod.yaw;
                pointer(cameraX,cameraY);pointer(cameraX,cameraY);((MouseInputAccessor)mc.mouseHandler).mirrorMoon$onPress(mc.getWindow().getWindow(),1,GLFW.GLFW_PRESS,0);pointer(cameraX+24,cameraY-12);
                check(Jx3ScreenCamera.dragging(),"Desktop background did not capture camera");next(tick);
            }
            case 17->{check(Math.abs(net.minecraft.util.Mth.wrapDegrees(com.ultimate_kevin.mirror_moon_engine.mod.Mod.yaw-cameraYaw))>.1,"Desktop blocked camera yaw");((MouseInputAccessor)mc.mouseHandler).mirrorMoon$onPress(mc.getWindow().getWindow(),1,GLFW.GLFW_RELEASE,0);check(!Jx3ScreenCamera.dragging(),"Desktop camera release stuck");desktop().show(BAG);next(tick);}
            case 18->{var slot=desktop().slotHit(BAG,8);double x=slot.x()+slot.width()/2d,y=slot.y()+slot.height()/2d;cameraYaw=com.ultimate_kevin.mirror_moon_engine.mod.Mod.yaw;pointer(x,y);pointer(x,y);((MouseInputAccessor)mc.mouseHandler).mirrorMoon$onPress(mc.getWindow().getWindow(),1,GLFW.GLFW_PRESS,0);pointer(x+24,y-12);check(Jx3ScreenCamera.dragging(),"Empty bag area no longer permits right-drag camera");next(tick);}
            case 19->{check(Math.abs(net.minecraft.util.Mth.wrapDegrees(com.ultimate_kevin.mirror_moon_engine.mod.Mod.yaw-cameraYaw))>.1,"Inside bag camera yaw unchanged");((MouseInputAccessor)mc.mouseHandler).mirrorMoon$onPress(mc.getWindow().getWindow(),1,GLFW.GLFW_RELEASE,0);check(!Jx3ScreenCamera.dragging(),"Inside bag release stuck");desktop().onClose();next(tick);}
            case 20->{check(mc.screen==null&&mc.player.containerMenu==mc.player.inventoryMenu,"Desktop did not release menu");Files.writeString(mc.gameDirectory.toPath().getParent().resolve("build/jx3-desktop-client-result.txt"),"PASS\nThree independent windows; shared menu identity; cross-window equip; cursor conservation during individual/final close; search routing; title drag; GUI2/4 resize; one cast layer; movement; background and empty-bag camera drag/release.\n");return true;}
        }
        return false;
    }
}
