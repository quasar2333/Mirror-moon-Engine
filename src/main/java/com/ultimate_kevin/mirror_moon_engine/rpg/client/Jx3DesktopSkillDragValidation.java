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
public final class Jx3DesktopSkillDragValidation {
    private static final String ID="mirror_moon_engine:jx3_desktop_skill_drag_validation";
    private static int phase,entered,menuId,capturedPhase=-1;
    private static double dragX,dragY,sourceSize,barX,barY;
    private static float healthBefore;
    private static java.util.List<String> loadoutBefore;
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
        var s=new SkillDefinition();s.id=ID;s.name="跨窗治疗";s.category="多窗口验证";s.ui.iconId=632;
        s.castMode=SkillDefinition.CastMode.INSTANT;s.castTicks=0;s.targetMode=SkillDefinition.TargetMode.SELF;s.costs.clear();s.cooldownTicks=0;s.participatesInGcd=false;
        var fx=s.effects.get(0);fx.type=SkillDefinition.EffectType.HEAL;fx.recipient=SkillDefinition.Recipient.CASTER;fx.amount=4;fx.coefficient=0;
        var heart=r.library.all().stream().filter(v->v.kungfu.heart()&&v.ui.schoolId==1&&v.kungfu.mountId==10026).findFirst().orElseThrow();
        c.activeKungfu=heart.id;c.skillRanks.put(heart.id,1);c.kungfuBarPages.put(heart.id,1);
        s.ui.schoolId=1;s.ui.mountKungfuId=10026;s.ui.kungfuId=10017;s.ui.order=0;s.category="0跨窗验证";s.kungfu.required=heart.id;
        try{r.library.publish(s,r.library.revision(ID));}catch(Exception ex){throw new IllegalStateException(ex);}
        c.skillRanks.put(ID,1);c.loadout.set(0,ID);c.loadout.set(5,"");c.itemShortcuts.remove(0);c.itemShortcuts.remove(5);loadoutBefore=java.util.List.copyOf(c.loadout);
        var storage=r.bags.initialize(p);storage.clearContent();storage.setItem(0,new ItemStack(Items.DIAMOND,17));storage.setItem(1,new ItemStack(Items.DIAMOND_HELMET));
        r.trainingReset(p);check(r.reload(),"Fixture reload failed");r.syncProgress(p);
    }
    private static Jx3SkillScreen skills(){return (Jx3SkillScreen)desktop().window(SKILLS);}
    private static void beginDrag(){
        var from=skills().skillHit(ID);dragX=from.x()+from.width()/2d;dragY=from.y()+from.height()/2d;sourceSize=from.width();
        pointer(dragX,dragY);desktop().mouseClicked(dragX,dragY,0);check(skills().draggingSkill(),"Martial press did not start skill drag");
        check(Math.abs(skills().draggedIconSize()*skills().uiViewport().scale()-sourceSize)<=1,"Drag size differs from source icon");
    }
    private static void move(double x,double y){pointer(x,y);desktop().mouseDragged(x,y,0,x-dragX,y-dragY);dragX=x;dragY=y;}
    private static void release(){desktop().mouseReleased(dragX,dragY,0);}
    public static boolean tick(int tick,Consumer<String> shot)throws Exception{
        check(tick<1000,"Skill drag timed out at phase "+phase);var mc=Minecraft.getInstance();
        if(phase>0&&tick-entered<16)return false;
        switch(phase){
            case 0->{if(tick<10)return false;server(Jx3DesktopSkillDragValidation::prepare);mc.options.guiScale().set(2);HudSettings.get().uiScale=.9;HudSettings.get().backpackX=1;HudSettings.get().actionBarPage=1;HudSettings.get().actionBarLocked=false;barX=HudSettings.get().parts.get(HudLayout.Part.PRIMARY).x;barY=HudSettings.get().parts.get(HudLayout.Part.PRIMARY).y;mc.resizeDisplay();next(tick);}
            case 1->{Jx3DesktopScreen.open(BAG|SKILLS);next(tick);}
            case 2->{if(!(mc.screen instanceof Jx3DesktopScreen<?>))return false;beginDrag();move(20,mc.getWindow().getGuiScaledHeight()*.5);next(tick);}
            case 3->{check(skills().draggingSkill(),"Dragging outside lost skill");if(!capture(tick,shot,"jx3-skill-drag-outside.png"))return false;key(ClientInit.map);HudSettings.get().parts.get(HudLayout.Part.PRIMARY).x=.5;HudSettings.get().parts.get(HudLayout.Part.PRIMARY).y=.5;
                var r=Jx3Hud.slotRectangle(HudSettings.get(),HudLayout.Part.PRIMARY,5,mc.getWindow().getGuiScaledWidth(),mc.getWindow().getGuiScaledHeight());
                double x=r.x()+r.width()/2d,y=r.y()+r.height()/2d;check(((Jx3MiddleMapScreen)desktop().window(MAP)).desktopContains(x,y),"Map does not cover fixture shortcut");move(x,y);next(tick);}
            case 4->{if(!capture(tick,shot,"jx3-skill-drag-map.png"))return false;release();check(!skills().draggingSkill(),"Release on map left cursor active");next(tick);}
            case 5->{server(p->check(RpgServer.get(p.server).character(p).loadout.equals(loadoutBefore),"Drop on map changed an obscured shortcut"));key(ClientInit.map);HudSettings.get().parts.get(HudLayout.Part.PRIMARY).x=barX;HudSettings.get().parts.get(HudLayout.Part.PRIMARY).y=barY;desktop().show(SKILLS);beginDrag();var bar=Jx3Hud.slotRectangle(HudSettings.get(),HudLayout.Part.PRIMARY,5,mc.getWindow().getGuiScaledWidth(),mc.getWindow().getGuiScaledHeight());move(bar.x()+bar.width()/2d,bar.y()+bar.height()/2d);next(tick);}
            case 6->{if(!capture(tick,shot,"jx3-skill-drag-shortcut.png"))return false;release();next(tick);}
            case 7->{server(p->{check(RpgServer.get(p.server).character(p).loadout.get(5).equals(ID),"Exposed shortcut did not bind on server");p.setHealth(8);healthBefore=p.getHealth();});RpgNetwork.CHANNEL.sendToServer(new RpgNetwork.Cast(5,-1,0,0,0));next(tick);}
            case 8->{server(p->check(p.getHealth()>healthBefore,"New binding did not execute existing skill backend"));key(ClientInit.character);mc.options.guiScale().set(4);HudSettings.get().uiScale=1.25;mc.resizeDisplay();desktop().show(SKILLS);next(tick);}
            case 9->{beginDrag();move(sourceSize+4,mc.getWindow().getGuiScaledHeight()*.5);next(tick);}
            case 10->{if(!capture(tick,shot,"jx3-skill-drag-gui4.png"))return false;key(ClientInit.skillBook);check(desktop().window(SKILLS)==null,"Source window did not close during drag");desktop().show(BAG);next(tick);}
            case 11->{if(!capture(tick,shot,"jx3-skill-drag-closed.png"))return false;slot(BAG,0);check(desktop().getMenu().getCarried().getCount()==17,"Item cursor fixture failed");key(ClientInit.skillBook);next(tick);}
            case 12->{var r=skills().skillHit(ID);double x=r.x()+r.width()/2d,y=r.y()+r.height()/2d;pointer(x,y);desktop().mouseClicked(x,y,0);desktop().mouseReleased(x,y,0);check(!skills().draggingSkill()&&desktop().getMenu().getCarried().getCount()==17,"Skill drag competed with carried items");desktop().onClose();next(tick);}
            case 13->{check(mc.screen==null&&mc.player.containerMenu==mc.player.inventoryMenu,"Final close left menu active");server(p->{var bag=RpgServer.get(p.server).bags.get(p);check(RpgBagStorage.itemAddresses().stream().map(bag::getItem).filter(s->s.is(Items.DIAMOND)).mapToInt(ItemStack::getCount).sum()==17,"Drag flow lost items");});Files.writeString(mc.gameDirectory.toPath().getParent().resolve("build/jx3-desktop-skill-drag-client-result.txt"),"PASS\nSkill drag outside/over map and shortcut; source size GUI2/4; covered drop cancels; authoritative binding and real heal; close source clears cursor; carried item exclusion and conservation.\n");return true;}
        }
        return false;
    }
}
