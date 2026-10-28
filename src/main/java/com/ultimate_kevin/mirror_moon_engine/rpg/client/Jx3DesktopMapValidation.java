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
public final class Jx3DesktopMapValidation {
    private static final String ID="mirror_moon_engine:jx3_desktop_map_validation";
    private static int phase,entered,menuId,capturedPhase=-1;
    private static float cameraYaw;
    private static double mapCenter,span;
    private static int opacity;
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
        var s=new SkillDefinition();s.id=ID;s.name="地图多窗口运功";s.category="多窗口验证";s.ui.iconId=632;
        s.castMode=SkillDefinition.CastMode.CAST;s.castTicks=1200;s.targetMode=SkillDefinition.TargetMode.SELF;s.costs.clear();s.cooldownTicks=0;s.participatesInGcd=false;
        var fx=s.effects.get(0);fx.type=SkillDefinition.EffectType.HEAL;fx.recipient=SkillDefinition.Recipient.CASTER;fx.amount=1;fx.coefficient=0;
        try{r.library.publish(s,r.library.revision(ID));}catch(Exception ex){throw new IllegalStateException(ex);}
        c.skillRanks.put(ID,1);c.loadout.set(0,ID);c.itemShortcuts.remove(0);
        var storage=r.bags.initialize(p);storage.clearContent();storage.setItem(0,new ItemStack(Items.DIAMOND,17));storage.setItem(1,new ItemStack(Items.DIAMOND_HELMET));
        r.trainingReset(p);check(r.reload(),"Fixture reload failed");r.syncProgress(p);
    }
    public static boolean tick(int tick,Consumer<String> shot)throws Exception{
        check(tick<1100,"Desktop map timed out at phase "+phase);var mc=Minecraft.getInstance();
        if(phase>0&&tick-entered<18)return false;
        switch(phase){
            case 0->{if(tick<10)return false;server(Jx3DesktopMapValidation::prepare);mc.options.guiScale().set(2);HudSettings.get().uiScale=.9;HudSettings.get().mapOpacity=255;HudSettings.get().characterX=0;HudSettings.get().backpackX=1;mc.resizeDisplay();next(tick);}
            case 1->{Jx3MiddleMapScreen.open();next(tick);}
            case 2->{if(!(mc.screen instanceof Jx3DesktopScreen<?>))return false;check(desktop().window(MAP)!=null&&desktop().openWindows().size()==1,"World map entry not on shared desktop");menuId=desktop().getMenu().containerId;if(!capture(tick,shot,"jx3-desktop-map-alone.png"))return false;key(ClientInit.backpack);key(ClientInit.character);key(ClientInit.skillBook);originalBag=(Jx3BackpackScreen<?>)desktop().window(BAG);next(tick);}
            case 3->{
                check(desktop().openWindows().size()==4&&desktop().getMenu().containerId==menuId,"Opening windows under map replaced shared menu");
                if(!capture(tick,shot,"jx3-desktop-map-four-windows.png"))return false;
                var map=(Jx3MiddleMapScreen)desktop().window(MAP);var r=map.mapBounds();double x=r.x()+r.width()*.5,y=r.y()+r.height()*.5;
                span=map.visibleSpan();mapCenter=map.centerX();desktop().mouseScrolled(x,y,1);check(map.visibleSpan()<span,"Map zoom routed to underlying window");
                desktop().mouseClicked(x,y,0);desktop().mouseDragged(x+35,y+20,0,35,20);desktop().mouseReleased(x+35,y+20,0);check(map.centerX()!=mapCenter,"Map pan did not change center");
                var slider=map.opacityHit();double sx=slider.x()+slider.width()*.3,sy=slider.y()+slider.height()/2d;pointer(sx,sy);desktop().mouseClicked(sx,sy,0);desktop().mouseReleased(sx,sy,0);
                opacity=HudSettings.get().mapOpacity;check(opacity>20&&opacity<150,"Map opacity input not routed");RpgNetwork.CHANNEL.sendToServer(new RpgNetwork.Cast(0,-1,0,0,0));next(tick);
            }
            case 4->{if(!RpgClient.state.getAsJsonObject("cast").has("total"))return false;check(Jx3Hud.castPasses().equals(java.util.List.of("screen")),"Normal windows and map lost or duplicated cast");if(!capture(tick,shot,"jx3-desktop-map-opacity-cast.png"))return false;RpgNetwork.CHANNEL.sendToServer(new RpgNetwork.CancelCast());key(ClientInit.map);key(ClientInit.character);key(ClientInit.skillBook);next(tick);}
            case 5->{
                check(desktop().openWindows().size()==1&&desktop().window(BAG)==originalBag,"Map close discarded underlying bag");
                var from=desktop().slotHit(BAG,0);double x=from.x()+from.width()/2d,y=from.y()+from.height()/2d;pointer(x,y);desktop().mouseClicked(x,y,0);
                check(desktop().getMenu().getCarried().getCount()==17,"Bag pickup failed");key(ClientInit.map);next(tick);
            }
            case 6->{var map=(Jx3MiddleMapScreen)desktop().window(MAP);var r=map.mapBounds();double x=r.x()+r.width()/2d,y=r.y()+r.height()/2d;pointer(x,y);desktop().mouseReleased(x,y,0);check(desktop().getMenu().getCarried().getCount()==17,"Release over map dropped carried items");next(tick);}
            case 7->{server(p->check(p.containerMenu.getCarried().is(Items.DIAMOND)&&p.containerMenu.getCarried().getCount()==17,"Server cursor lost items when released over map"));if(!capture(tick,shot,"jx3-desktop-map-carried.png"))return false;key(ClientInit.map);check(desktop().getMenu().getCarried().getCount()==17,"Map close cleared cursor");slot(BAG,0);key(ClientInit.map);key(ClientInit.character);key(ClientInit.skillBook);mc.options.guiScale().set(4);HudSettings.get().uiScale=1.25;mc.resizeDisplay();next(tick);}
            case 8->{check(desktop().openWindows().size()==4&&desktop().getMenu().containerId==menuId,"Resize replaced map or menu");check(HudSettings.get().mapOpacity==opacity,"Map reopen lost transparency");if(!capture(tick,shot,"jx3-desktop-map-gui4.png"))return false;beforeMove=mc.player.position();Jx3ScreenMovement.key(GLFW.GLFW_KEY_W,0,GLFW.GLFW_PRESS);next(tick);}
            case 9->{
                Jx3ScreenMovement.key(GLFW.GLFW_KEY_W,0,GLFW.GLFW_RELEASE);check(mc.player.position().distanceToSqr(beforeMove)>.01,"Map blocked player movement");double x=-1,y=-1;
                for(int py=4;py<mc.getWindow().getGuiScaledHeight()-4&&x<0;py+=8)for(int px=4;px<mc.getWindow().getGuiScaledWidth()-4;px+=8)if(desktop().cameraBackground(px,py)){x=px;y=py;break;}
                check(x>=0,"No world background in map fixture");cameraYaw=com.ultimate_kevin.mirror_moon_engine.mod.Mod.yaw;pointer(x,y);pointer(x,y);((MouseInputAccessor)mc.mouseHandler).mirrorMoon$onPress(mc.getWindow().getWindow(),1,GLFW.GLFW_PRESS,0);pointer(x+24,y-12);check(Jx3ScreenCamera.dragging(),"Map blocked background camera drag");next(tick);
            }
            case 10->{check(Math.abs(net.minecraft.util.Mth.wrapDegrees(com.ultimate_kevin.mirror_moon_engine.mod.Mod.yaw-cameraYaw))>.1,"Map camera yaw did not change");((MouseInputAccessor)mc.mouseHandler).mirrorMoon$onPress(mc.getWindow().getWindow(),1,GLFW.GLFW_RELEASE,0);check(!Jx3ScreenCamera.dragging(),"Map camera release stuck");key(ClientInit.map);check(desktop().window(MAP)==null&&desktop().openWindows().size()==3,"Map toggle closed other windows");desktop().onClose();next(tick);}
            case 11->{check(mc.screen==null&&mc.player.containerMenu==mc.player.inventoryMenu,"Close left shared menu active");server(p->{var bag=RpgServer.get(p.server).bags.get(p);check(RpgBagStorage.itemAddresses().stream().map(bag::getItem).filter(s->s.is(Items.DIAMOND)).mapToInt(ItemStack::getCount).sum()==17,"Map workflow lost or duplicated diamonds");});Jx3MiddleMapScreen.open();next(tick);}
            case 12->{if(!(mc.screen instanceof Jx3DesktopScreen<?>))return false;check(desktop().openWindows().size()==1&&desktop().window(MAP)!=null,"Map-only reopening failed");check(HudSettings.get().mapOpacity==opacity,"Final map reopening lost opacity");desktop().keyPressed(GLFW.GLFW_KEY_ESCAPE,0,0);next(tick);}
            case 13->{check(mc.screen==null&&mc.player.containerMenu==mc.player.inventoryMenu,"Last map close did not release menu");Files.writeString(mc.gameDirectory.toPath().getParent().resolve("build/jx3-desktop-map-client-result.txt"),"PASS\nMap world entry; four windows/shared menu; original upper layer; map pan/zoom/opacity; one cast layer; cursor conservation on map release/close; GUI2/4 resize; movement; background camera drag/release; final map close.\n");return true;}
        }
        return false;
    }
}
