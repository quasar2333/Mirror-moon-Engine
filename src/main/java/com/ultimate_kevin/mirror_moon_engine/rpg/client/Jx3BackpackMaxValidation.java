package com.ultimate_kevin.mirror_moon_engine.rpg.client;

import com.ultimate_kevin.mirror_moon_engine.mixin.MouseInputAccessor;
import com.ultimate_kevin.mirror_moon_engine.rpg.model.HudLayout;
import com.ultimate_kevin.mirror_moon_engine.rpg.model.SkillCodec;
import com.ultimate_kevin.mirror_moon_engine.rpg.runtime.*;
import net.minecraft.client.Minecraft;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;
import org.lwjgl.glfw.GLFW;

/** Installed-client callbacks for BigBagPanel's maximum, restore and fold lifecycle. */
public final class Jx3BackpackMaxValidation {
    private static HudLayout hud;
    private static int gui,level,startWidth,startHeight,maxWidth,maxHeight;
    private static long copper;
    private static List<String> loadout;
    private static final List<Map<String,Object>> metrics=new ArrayList<>();
    private static void check(boolean value,String message){if(!value)throw new IllegalStateException(message);}
    private static Jx3BackpackScreen<?> panel(){return (Jx3BackpackScreen<?>)Minecraft.getInstance().screen;}
    private static void server(Consumer<ServerPlayer> work)throws Exception {
        var mc=Minecraft.getInstance();mc.getSingleplayerServer().submit(()->{work.accept(mc.getSingleplayerServer().getPlayerList().getPlayer(mc.player.getUUID()));return null;}).get();
    }
    private static void pointer(double x,double y){
        var mc=Minecraft.getInstance();var s=panel();x=s.screenCoordinate(x)*mc.getWindow().getScreenWidth()/mc.getWindow().getGuiScaledWidth();
        y=s.screenCoordinate(y)*mc.getWindow().getScreenHeight()/mc.getWindow().getGuiScaledHeight();
        GLFW.glfwSetCursorPos(mc.getWindow().getWindow(),x,y);((MouseInputAccessor)mc.mouseHandler).mirrorMoon$onMove(mc.getWindow().getWindow(),x,y);
    }
    private static void button(boolean down){var mc=Minecraft.getInstance();((MouseInputAccessor)mc.mouseHandler).mirrorMoon$onPress(mc.getWindow().getWindow(),0,down?GLFW.GLFW_PRESS:GLFW.GLFW_RELEASE,0);}
    private static void click(){button(true);button(false);}
    private static void maxPointer(){var b=panel().maxButtonPaint().bounds();pointer(b.x()+5.5,b.y()+5.5);}
    private static void compact(){var s=panel();pointer(s.getGuiLeft()+14.5,s.getGuiTop()+30.5);click();}
    private static void sample(String phase,Consumer<String> shot)throws Exception {
        var s=panel();var p=s.maxButtonPaint();
        check(p!=null&&Math.abs(p.bounds().x()-(s.getGuiLeft()+s.getXSize()-33))<.001&&Math.abs(p.bounds().y()-s.getGuiTop()-7.5)<.001,"Original runtime maximum button position changed");
        check(p.bounds().width()==11&&p.bounds().height()==11,"Original22px maximum button extent changed");
        metrics.add(Map.of("phase",phase,"width",s.getXSize(),"height",s.getYSize(),"scroll",s.scrollOffset(),"restore",s.hasRestoreSize(),"button",p,"open",List.copyOf(HudSettings.get().backpackOpen),"gui",Minecraft.getInstance().options.guiScale().get(),"ui",HudSettings.get().uiScale));
        Files.writeString(Minecraft.getInstance().gameDirectory.toPath().getParent().resolve("build/ui-port/backpack-max-native-metrics.json"),SkillCodec.GSON.toJson(metrics));
        shot.accept("jx3-backpack-max-"+phase+".png");
    }
    private static void conserved(ServerPlayer p){
        var r=RpgServer.get(p.server);var b=r.bags.get(p);
        check(b.getItem(0).is(Items.DIAMOND)&&b.getItem(0).getCount()==64&&b.getItem(0).getOrCreateTag().getString("sizing").equals("original-backpack"),"Sizing changed tagged source items");
        check(b.getItem(1).is(Items.BOOK)&&b.getItem(1).getCount()==32,"Sizing changed other source items");
        check(r.character(p).copper==copper&&r.character(p).loadout.equals(loadout),"Sizing changed wallet or existing skill backend");
    }
    public static boolean tick(int tick,Consumer<String> shot)throws Exception {
        var mc=Minecraft.getInstance();
        if(tick==20){
            hud=SkillCodec.GSON.fromJson(SkillCodec.GSON.toJson(HudSettings.get()),HudLayout.class);gui=mc.options.guiScale().get();
            var h=HudSettings.get();h.uiScale=1;h.backpackWidth=594;h.backpackHeight=624;h.backpackCompact=false;h.backpackX=0;h.backpackY=0;h.backpackOpen=new ArrayList<>(java.util.Collections.nCopies(6,true));
            mc.options.guiScale().set(2);mc.resizeDisplay();
            server(p->{p.closeContainer();var r=RpgServer.get(p.server);var c=r.character(p);level=c.stats.level;c.stats.level=29;r.syncProgress(p);copper=c.copper;loadout=List.copyOf(c.loadout);
                var b=r.bags.get(p);b.clearContent();for(int i=1;i<=5;i++)b.swapBag(i,new ItemStack(RpgBagRegistry.TRAVELLER_BAG.get()));
                var d=new ItemStack(Items.DIAMOND,64);d.getOrCreateTag().putString("sizing","original-backpack");b.setItem(0,d);b.setItem(1,new ItemStack(Items.BOOK,32));r.bags.open(p);});
        }
        if(tick==35){var p=panel().bagGroupPaints().get(0).parts().headerHit();pointer(p.x()+10,p.y()+6);click();}
        if(tick==40){check(HudSettings.get().backpackOpen.get(0),"Below original level30 gate the normal group folded");sample("level29-locked",shot);server(p->{var r=RpgServer.get(p.server);r.character(p).stats.level=30;r.syncProgress(p);});}
        if(tick==50){startWidth=panel().getXSize();startHeight=panel().getYSize();sample("normal",shot);maxPointer();}
        if(tick==55)button(true);
        if(tick==60){check(panel().maxButtonPaint().sourceGroup()==30&&!panel().hasRestoreSize(),"Maximum pressed state ran action before release");sample("pressed",shot);}
        if(tick==65)button(false);
        if(tick==75){check(panel().hasRestoreSize(),"Maximum did not remember source dimensions");check(panel().getXSize()!=startWidth||panel().getYSize()!=startHeight,"Maximum did not fit real six-bag content");maxWidth=panel().getXSize();maxHeight=panel().getYSize();sample("fitted",shot);maxPointer();}
        if(tick==80)click();
        if(tick==90){check(!panel().hasRestoreSize()&&panel().getXSize()==startWidth&&panel().getYSize()==startHeight,"Restore did not return original size");sample("restored",shot);maxPointer();button(true);}
        if(tick==95){pointer(panel().getGuiLeft()+2,panel().getGuiTop()+25);button(false);}
        if(tick==98){var c=panel().bagClipBounds();pointer(c.x()+20,c.y()+80);((MouseInputAccessor)mc.mouseHandler).mirrorMoon$onScroll(mc.getWindow().getWindow(),0,-999);}
        if(tick==100){
            var s=panel();check(s.scrollOffset()==388,"Six-group bottom scroll must use the actual226-unit viewport,not the stale230-unit height");
            var last=s.bagCellBounds().get(RpgBagStorage.address(5,31));check(last!=null,"Last source cell is unreachable at bottom scroll");
            check(last.y()+last.height()<=s.bagClipBounds().y()-s.getGuiTop()+s.bagClipBounds().height(),"Last source cell is still clipped at maximum scroll");sample("scroll-bottom",shot);
        }
        if(tick==102){var c=panel().bagClipBounds();pointer(c.x()+20,c.y()+80);((MouseInputAccessor)mc.mouseHandler).mirrorMoon$onScroll(mc.getWindow().getWindow(),0,999);}
        if(tick==105){check(!panel().hasRestoreSize()&&panel().getXSize()==startWidth,"Outside release incorrectly maximized");sample("outside-cancel",shot);var p=panel().bagGroupPaints().get(0).parts().headerHit();pointer(p.x()+10,p.y()+6);click();}
        if(tick==115){check(!HudSettings.get().backpackOpen.get(0),"Normal group did not fold");sample("folded",shot);maxPointer();click();}
        if(tick==125){check(HudSettings.get().backpackOpen.stream().allMatch(Boolean::booleanValue)&&!panel().hasRestoreSize(),"Normal folded maximum should expand without restore memory");sample("expanded-first",shot);maxPointer();click();}
        if(tick==135){check(panel().hasRestoreSize(),"Second expanded maximum did not remember dimensions");panel().onClose();}
        if(tick==140)server(p->{var r=RpgServer.get(p.server);r.character(p).stats.level=29;r.syncProgress(p);r.bags.open(p);});
        if(tick==155){check(panel().hasRestoreSize(),"Closing backpack lost same-connection restore memory");sample("reopened-restore",shot);compact();}
        if(tick==165){check(panel().compact()&&!panel().hasRestoreSize(),"Compact mode did not clear restore memory");var s=panel();pointer(s.getGuiLeft()+10,s.getGuiTop()+50);click();}
        if(tick==175){check(!HudSettings.get().backpackOpen.get(0),"Compact bag icon did not fold source group");maxPointer();click();}
        if(tick==185){check(RpgClient.state.getAsJsonObject("stats").get("level").getAsInt()==29,"Real lowered level did not synchronize");check(panel().hasRestoreSize()&&!HudSettings.get().backpackOpen.get(0),"Compact maximum must keep folded group,latched unlock and remember dimensions");sample("compact-folded",shot);}
        if(tick==190){var s=panel();pointer(s.getGuiLeft()+s.getXSize()-3,s.getGuiTop()+s.getYSize()-3);button(true);}
        if(tick==195){var s=panel();pointer(s.getGuiLeft()+s.getXSize()-18,s.getGuiTop()+s.getYSize()-18);button(false);}
        if(tick==205){check(!panel().hasRestoreSize(),"Manual resize retained stale restore dimensions");sample("manual-resize",shot);HudSettings.get().uiScale=1.25;mc.options.guiScale().set(4);mc.resizeDisplay();}
        if(tick==220){sample("gui4",shot);maxPointer();button(true);}
        if(tick==225){check(panel().maxButtonPaint().sourceGroup()==30,"GUI4 source pressed frame missing");sample("pressed-gui4",shot);button(false);}
        if(tick==235){check(panel().hasRestoreSize(),"GUI4 maximum button missed real input");sample("fitted-gui4",shot);maxPointer();click();}
        if(tick==245){check(!panel().hasRestoreSize(),"GUI4 restore failed");server(Jx3BackpackMaxValidation::conserved);panel().onClose();}
        if(tick==255){server(p->{conserved(p);var r=RpgServer.get(p.server);r.character(p).stats.level=level;r.syncProgress(p);});HudSettings.set(hud);HudSettings.save();mc.options.guiScale().set(gui);mc.resizeDisplay();}
        if(tick==265){Files.writeString(mc.gameDirectory.toPath().getParent().resolve("build/jx3-backpack-max-client-result.txt"),"PASS\nOriginal runtime22px max/restore button, normal/hover/pressed frames;real release action and outside cancellation;six-bag fit,source-size restore,normal-folded expand-first without memory,compact-folded preservation,same-connection close/reopen memory,manual resize/compact reset,GUI2/4 UI1/1.25;actual226-unit viewport bottom388 and last source cell reachable,server-level29 fold denied/30 unlocked/29 retained latch;actual tagged items,books,wallet and existing custom skills conserved. Outer half-pixel window quantization,small mode/full scroll engine,DPI/fonts and complete UI remain pending.\n");return true;}
        return false;
    }
}
