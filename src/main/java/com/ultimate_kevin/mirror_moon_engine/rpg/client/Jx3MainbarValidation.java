package com.ultimate_kevin.mirror_moon_engine.rpg.client;

import com.ultimate_kevin.mirror_moon_engine.client.ControlMode;
import com.ultimate_kevin.mirror_moon_engine.config.Config;
import com.ultimate_kevin.mirror_moon_engine.mixin.KeyboardInputAccessor;
import com.ultimate_kevin.mirror_moon_engine.mixin.MouseInputAccessor;
import com.ultimate_kevin.mirror_moon_engine.mod.Mod;
import com.ultimate_kevin.mirror_moon_engine.rpg.model.*;
import com.ultimate_kevin.mirror_moon_engine.rpg.runtime.*;
import net.minecraft.client.Minecraft;
import org.lwjgl.glfw.GLFW;
import java.nio.file.Files;
import java.util.UUID;
import java.util.function.Consumer;
import static com.ultimate_kevin.mirror_moon_engine.rpg.client.Jx3KungfuValidation.*;

/** Native main-bar/gear controls and actual authoritative page changes; excluded from releases. */
public final class Jx3MainbarValidation {
    private static HudLayout saved;
    private static int oldScale;
    private static ControlMode oldMode;
    private static double walkX,walkZ;
    private static float yaw;
    private static UUID selected;
    private static long memberReady;
    private static void check(boolean value,String message){if(!value)throw new IllegalStateException(message);}
    private static void server(Consumer<net.minecraft.server.level.ServerPlayer> action)throws Exception{
        var mc=Minecraft.getInstance();mc.getSingleplayerServer().submit(()->{action.accept(mc.getSingleplayerServer().getPlayerList().getPlayer(mc.player.getUUID()));return null;}).get();
    }
    private static void pointer(double x,double y){var mc=Minecraft.getInstance();var mouse=(MouseInputAccessor)mc.mouseHandler;double px=x*mc.getWindow().getScreenWidth()/mc.getWindow().getGuiScaledWidth(),py=y*mc.getWindow().getScreenHeight()/mc.getWindow().getGuiScaledHeight();mouse.mirrorMoon$onMove(mc.getWindow().getWindow(),px,py);mouse.mirrorMoon$onMove(mc.getWindow().getWindow(),px,py);}
    private static void mouse(int button,boolean down){var mc=Minecraft.getInstance();((MouseInputAccessor)mc.mouseHandler).mirrorMoon$onPress(mc.getWindow().getWindow(),button,down?GLFW.GLFW_PRESS:GLFW.GLFW_RELEASE,0);}
    private static void key(int key,boolean down){var mc=Minecraft.getInstance();((KeyboardInputAccessor)mc.keyboardHandler).mirrorMoon$keyPress(mc.getWindow().getWindow(),key,0,down?GLFW.GLFW_PRESS:GLFW.GLFW_RELEASE,0);}
    static void click(Jx3Layout.Rect r,int button){pointer(r.x()+r.width()/2d,r.y()+r.height()/2d);mouse(button,true);mouse(button,false);}
    static Jx3Layout.Rect control(String name){
        var mc=Minecraft.getInstance();var view=Jx3UiMetrics.viewport(mc.getWindow().getGuiScaledWidth(),mc.getWindow().getGuiScaledHeight(),HudSettings.get().uiScale);
        var frame=Jx3Hud.rectangleDesign(HudSettings.get(),HudLayout.Part.PRIMARY,view.width(),view.height());var r=Jx3ActionBars.control(name);
        return new Jx3Layout.Rect(view.pixel(frame.x()+r.x()*frame.scale()),view.pixel(frame.y()+r.y()*frame.scale()),view.pixel(r.width()*frame.scale()),view.pixel(r.height()*frame.scale()));
    }
    private static Jx3KungfuPopupScreen popup(){check(Minecraft.getInstance().screen instanceof Jx3KungfuPopupScreen,"Main-bar sphere did not open original KungFuPanel");return (Jx3KungfuPopupScreen)Minecraft.getInstance().screen;}
    private static Jx3KungfuBindingScreen binding(){check(Minecraft.getInstance().screen instanceof Jx3KungfuBindingScreen,"Gear did not open original binding component");return (Jx3KungfuBindingScreen)Minecraft.getInstance().screen;}
    private static void popupPixels(String scale)throws Exception{
        var mc=Minecraft.getInstance();var s=popup();var rows=new com.google.gson.JsonArray();
        for(String id:java.util.List.of(A,B)){
            var heart=RpgClient.LIBRARY.get(id);var r=s.renderedIcon(id);var row=new com.google.gson.JsonObject();
            row.addProperty("skill",id);row.addProperty("sprite","icon/"+heart.ui.iconId);
            row.addProperty("x",s.screenCoordinate(r.x())*mc.getWindow().getGuiScale());row.addProperty("y",s.screenCoordinate(r.y())*mc.getWindow().getGuiScale());
            row.addProperty("size",s.screenCoordinate(r.width())*mc.getWindow().getGuiScale());
            row.addProperty("cooldown",Jx3KungfuBars.state(heart).get("cooldown").getAsDouble());rows.add(row);
        }
        Files.writeString(mc.gameDirectory.toPath().getParent().resolve("build/jx3-mainbar-"+scale+"-metrics.json"),SkillCodec.GSON.toJson(rows));
    }
    public static boolean tick(int tick,Consumer<String> shot)throws Exception{
        var mc=Minecraft.getInstance();
        if(tick==20){
            saved=SkillCodec.GSON.fromJson(SkillCodec.GSON.toJson(HudSettings.get()),HudLayout.class);oldScale=mc.options.guiScale().get();oldMode=Config.GSON.instance().controlMode;
            Config.GSON.instance().controlMode=ControlMode.TRADITIONAL;if(mc.screen!=null)mc.screen.onClose();mc.options.guiScale().set(2);mc.resizeDisplay();
            server(p->{prepare(p);var r=RpgServer.get(p.server);var c=r.character(p);c.skillRanks.put(B,1);c.loadout.set(Jx3ActionBarSlots.main(5,0),MEMBER);r.syncProgress(p);});
            Files.deleteIfExists(mc.gameDirectory.toPath().getParent().resolve("build/jx3-mainbar-client-result.txt"));
        }
        if(tick==50){check(Jx3KungfuBars.learned().size()==2&&Jx3KungfuBars.current()==null,"Fixture hearts not synchronized");HudSettings.get().actionBarPage=1;HudSettings.get().numberKeys=true;selected=Mod.lockOnTarget==null?null:Mod.lockOnTarget.getUUID();shot.accept("jx3-mainbar-no-heart-gui2.png");}
        if(tick==55)click(control("Box_Kungfu"),1);
        if(tick==60){popup();popupPixels("gui2");shot.accept("jx3-mainbar-heart-popup-gui2.png");}
        if(tick==65){walkX=mc.player.getX();walkZ=mc.player.getZ();key(GLFW.GLFW_KEY_W,true);}
        if(tick==75){key(GLFW.GLFW_KEY_W,false);check(Math.hypot(mc.player.getX()-walkX,mc.player.getZ()-walkZ)>.1,"Heart popup blocked movement");yaw=Mod.yaw;pointer(2,mc.getWindow().getGuiScaledHeight()/2d);mouse(1,true);pointer(30,mc.getWindow().getGuiScaledHeight()/2d-18);check(Jx3ScreenCamera.dragging(),"Heart popup blocked background camera capture");}
        if(tick==80){mouse(1,false);check(!Jx3ScreenCamera.dragging()&&Math.abs(net.minecraft.util.Mth.wrapDegrees(Mod.yaw-yaw))>.1,"Heart popup camera did not rotate/release");}
        if(tick==85)click(popup().heartHit(A),0);
        if(tick==105){check(mc.screen==null&&Jx3KungfuBars.currentId().equals(A)&&HudSettings.get().actionBarPage==1,"Actual sphere activation/unbound page failed");shot.accept("jx3-mainbar-active-a-gui2.png");}
        if(tick==110)click(control("Btn_setting"),0);
        if(tick==115){binding();shot.accept("jx3-mainbar-heart-page-binding-gui2.png");}
        if(tick==120)click(binding().pageControlHit(),0);
        if(tick==125)shot.accept("jx3-mainbar-five-pages-and-unbind.png");
        if(tick==130)click(binding().pageChoiceHit(4),0);
        if(tick==150){check(Jx3KungfuBars.page(RpgClient.LIBRARY.get(A))==5&&HudSettings.get().actionBarPage==5&&Jx3ActionBars.boundSlot(0)==64,"Real page5 binding did not select existing page");}
        if(tick==155)click(binding().closeHit(),0);
        if(tick==160){check(mc.screen==null,"Binding close did not release world controls");key(GLFW.GLFW_KEY_1,true);key(GLFW.GLFW_KEY_1,false);}
        if(tick==165){check(RpgClient.state.getAsJsonObject("cast").has("id"),"Actual key1 did not cast the existing page5 custom member");shot.accept("jx3-mainbar-page-five-custom-readbar.png");}
        if(tick==190){check(mc.player.getHealth()==13,"Page5 custom cast did not heal exactly once");server(p->{var c=RpgServer.get(p.server).character(p);memberReady=c.clock.recovery().get(MEMBER).get(0);check(c.loadout.get(0).equals(MEMBER)&&c.loadout.get(64).equals(MEMBER),"Page binding rewrote slots");});}
        if(tick==200)click(control("Box_Kungfu"),0);
        if(tick==210)click(popup().heartHit(B),0);
        if(tick==230){check(Jx3KungfuBars.currentId().equals(B)&&HudSettings.get().actionBarPage==5,"Unbound second heart changed manual page");server(p->check(RpgServer.get(p.server).character(p).clock.recovery().get(MEMBER).get(0)==memberReady,"Heart/page switch reset member cooldown"));}
        if(tick==235)click(control("Btn_setting"),0);
        if(tick==240)click(binding().pageControlHit(),0);
        if(tick==245)click(binding().pageChoiceHit(1),0);
        if(tick==250)server(p->check(RpgServer.get(p.server).character(p).clock.recovery().get(MEMBER).get(0)==memberReady,"Default-page binding reset member cooldown"));
        if(tick==265){check(Jx3KungfuBars.page(RpgClient.LIBRARY.get(B))==2&&HudSettings.get().actionBarPage==2,"Second heart did not bind independently");shot.accept("jx3-mainbar-second-heart-page-two.png");}
        if(tick==270)click(binding().closeHit(),0);
        if(tick==275)click(control("Btn_PageDown"),0);
        if(tick==290){check(HudSettings.get().actionBarPage==3,"Periodic server state overrode manual paging");click(control("Box_Kungfu"),1);}
        if(tick==305)click(popup().heartHit(A),0);
        if(tick==325)check(Jx3KungfuBars.currentId().equals(A)&&HudSettings.get().actionBarPage==5,"Switching back did not restore heart default page");
        // Let the real activation cooldown expire before comparing the source icon pixels.
        if(tick==425){mc.options.guiScale().set(4);mc.resizeDisplay();}
        if(tick==435)click(control("Box_Kungfu"),0);
        if(tick==445){popup();popupPixels("gui4");shot.accept("jx3-mainbar-heart-popup-gui4.png");}
        if(tick==450)click(popup().heartHit(B),0);
        if(tick==470){check(Jx3KungfuBars.currentId().equals(B)&&HudSettings.get().actionBarPage==2,"GUI4 native sphere selection missed default page");click(control("Btn_setting"),0);}
        if(tick==475){binding();shot.accept("jx3-mainbar-heart-page-binding-gui4.png");}
        if(tick==480)click(binding().pageControlHit(),0);
        if(tick==485)click(binding().pageChoiceHit(5),0);
        if(tick==500){check(Jx3KungfuBars.page(RpgClient.LIBRARY.get(B))==0&&HudSettings.get().actionBarPage==2,"Unbinding changed selected page or was not acknowledged");}
        if(tick==505){
            server(p->{var r=RpgServer.get(p.server);var c=r.character(p);var data=p.server.overworld().getDataStorage().computeIfAbsent(PlayerProgress::load,PlayerProgress::new,PlayerProgress.KEY);var restored=PlayerProgress.load(data.save(new net.minecraft.nbt.CompoundTag())).character(p.getUUID(),r.rules);
                check(restored.kungfuBarPages.equals(java.util.Map.of(A,5))&&restored.activeKungfu.equals(B),"Actual heart default pages did not survive SavedData");
                check(c.copper==987&&c.coin==42&&c.cultivation==777&&r.bags.get(p).getItem(0).getCount()==7&&r.bags.get(p).getItem(0).getTag().getString("heart_owner").equals(p.getUUID().toString()),"Native main-bar flow changed wallets or bag NBT");});
            check(java.util.Objects.equals(selected,Mod.lockOnTarget==null?null:Mod.lockOnTarget.getUUID()),"Sphere/popup/gear changed selected target");mc.screen.onClose();HudSettings.set(saved);HudSettings.save();Config.GSON.instance().controlMode=oldMode;mc.options.guiScale().set(oldScale);mc.resizeDisplay();
            Files.writeString(mc.gameDirectory.toPath().getParent().resolve("build/jx3-mainbar-client-result.txt"),"PASS\nProtocol32 native MouseHandler left/right sphere and original KungFuPanel school/two-column icons atGUI2/4. Current heart/empty label, popup movement+camera capture/release, gear's original ActionBarBind state component, pages1-5/unbind, actual server message25 and SavedData ownership; page5 key1 casts real custom member/readbar/heal10->13; existing slots/cooldown/currencies/7UUID-tagged apples/selected target conserved. Manual paging survives periodic state, heart switch restores own default, zero binding preserves current page. Full combat/equipment preset portion, original passives/casting and physical hardware input are not claimed.\n");return true;
        }
        return false;
    }
}
