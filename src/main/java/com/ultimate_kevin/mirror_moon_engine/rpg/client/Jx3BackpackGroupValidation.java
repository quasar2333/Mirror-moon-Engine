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
import java.util.function.Consumer;
import org.lwjgl.glfw.GLFW;

/** Real bank regression followed by original backpack grouping, quantity poses and clipping. */
public final class Jx3BackpackGroupValidation {
    private static HudLayout hud;
    private static int gui;
    private static long copper;
    private static List<String> loadout;
    private static final List<java.util.Map<String,Object>> metrics=new ArrayList<>();
    private static void check(boolean value,String message){if(!value)throw new IllegalStateException(message);}
    private static void near(double a,double b,String field){check(Math.abs(a-b)<.002,field+": "+a+" != "+b);}
    private static Jx3BackpackScreen<?> screen(){return (Jx3BackpackScreen<?>)Minecraft.getInstance().screen;}
    private static void server(Consumer<ServerPlayer> work)throws Exception {
        var mc=Minecraft.getInstance();mc.getSingleplayerServer().submit(()->{work.accept(mc.getSingleplayerServer().getPlayerList().getPlayer(mc.player.getUUID()));return null;}).get();
    }
    private static void pointer(double x,double y){
        var mc=Minecraft.getInstance();var s=screen();x=s.screenCoordinate(x)*mc.getWindow().getScreenWidth()/mc.getWindow().getGuiScaledWidth();
        y=s.screenCoordinate(y)*mc.getWindow().getScreenHeight()/mc.getWindow().getGuiScaledHeight();
        GLFW.glfwSetCursorPos(mc.getWindow().getWindow(),x,y);((MouseInputAccessor)mc.mouseHandler).mirrorMoon$onMove(mc.getWindow().getWindow(),x,y);
    }
    private static void button(boolean down){var mc=Minecraft.getInstance();((MouseInputAccessor)mc.mouseHandler).mirrorMoon$onPress(mc.getWindow().getWindow(),0,down?GLFW.GLFW_PRESS:GLFW.GLFW_RELEASE,0);}
    private static void click(){button(true);button(false);}
    private static Jx3ControlLayout.Box cell(){var s=screen();return s.bagCellBounds().get(0).offset(s.getGuiLeft(),s.getGuiTop());}
    private static void compact(){var s=screen();pointer(s.getGuiLeft()+14.5,s.getGuiTop()+30.5);click();}
    private static void hoverHeader(){var p=screen().bagGroupPaints().get(0).parts().headerHit();pointer(p.x()+10,p.y()+6);}
    private static void phase(String name)throws Exception {
        var s=screen();var clip=s.bagClipBounds();near(clip.x()-s.getGuiLeft(),31.5,"Original scroll63 X");
        near(clip.y()-s.getGuiTop(),56,"Original scroll112 Y");near(s.getGuiTop()+s.getYSize()-clip.y()-clip.height(),30,"Original60px footer");
        for(var p:s.bagCellPoses()){near(p.paintedX(),p.bounds().x(),"Actual backpack item/count X");near(p.paintedY(),p.bounds().y(),"Actual backpack item/count Y");}
        for(var p:s.bagCounterPaints()){
            check(p.fontScheme()==213,"Backpack capacity counter must use original213");
            near(p.bounds().x()+p.bounds().width(),p.box().x()+p.box().width(),"Capacity right edge");
            near(p.bounds().y()+p.bounds().height(),p.box().y()+p.box().height(),"Capacity bottom edge");
            check(p.bag()==0?p.nativeSlot()==-1:p.nativeSlot()==RpgBagStorage.BAG_SLOTS+p.bag()-1,"Capacity did not paint after actual bag slot");
        }
        metrics.add(java.util.Map.of("stage",name,"guiScale",Minecraft.getInstance().options.guiScale().get(),"uiScale",HudSettings.get().uiScale,
                "clip",clip,"groups",s.bagGroupPaints(),"cells",s.bagCellPoses(),"counters",s.bagCounterPaints(),"boxes",s.boxPaints()));
        Files.writeString(Minecraft.getInstance().gameDirectory.toPath().getParent().resolve("build/ui-port/backpack-group-native-metrics.json"),SkillCodec.GSON.toJson(metrics));
    }
    private static void normal(){
        var groups=screen().bagGroupPaints();check(groups.size()==3,"Real backpack source groups missing");var first=groups.get(0);
        check(first.label().equals(Jx3UiSkin.originalText("BAG1","行囊")+"(2/60)"),"Original BAG1/count label missing");
        near(first.parts().caption().width(),40.5,"Original81px title width");near(first.parts().caption().height(),12.5,"Original25px title height");
        near(first.parts().background().height(),134,"Five45px rows plus43px backdrop");
        near(groups.get(1).parts().background().y()-first.parts().background().y(),136.5,"Group backdrop plus5px gap");
        near(first.parts().arrow().y()-first.parts().background().y(),1.5,"Runtime arrow sourceTop3");
    }
    private static void conserved(ServerPlayer p){
        var r=RpgServer.get(p.server);var b=r.bags.get(p);
        check(b.getItem(0).is(Items.DIAMOND)&&b.getItem(0).getCount()==64&&b.getItem(0).getOrCreateTag().getString("geometry").equals("source-backpack"),"Backpack input changed actual tagged64 diamonds");
        check(b.getItem(1).is(Items.BOOK)&&b.getItem(1).getCount()==32&&b.getItem(RpgBagStorage.address(1,0)).getCount()==16,"Backpack input changed other groups/items");
        check(r.character(p).copper==copper&&r.character(p).loadout.equals(loadout),"Backpack UI changed wallet/skill backend");
    }
    public static boolean tick(int tick,Consumer<String> shot)throws Exception {
        var mc=Minecraft.getInstance();
        if(tick<=930){Jx3BankGroupValidation.tick(tick,shot);return false;}
        if(tick==950){
            metrics.clear();hud=SkillCodec.GSON.fromJson(SkillCodec.GSON.toJson(HudSettings.get()),HudLayout.class);gui=mc.options.guiScale().get();
            var h=HudSettings.get();h.uiScale=1;h.backpackWidth=680;h.backpackHeight=624;h.backpackCompact=false;h.backpackX=0;h.backpackY=.1;
            h.backpackOpen=new ArrayList<>(java.util.Collections.nCopies(6,true));mc.options.guiScale().set(2);mc.resizeDisplay();
            server(p->{p.closeContainer();var r=RpgServer.get(p.server);var b=r.bags.get(p);b.clearContent();
                b.swapBag(1,new ItemStack(RpgBagRegistry.TRAVELLER_BAG.get()));b.swapBag(2,new ItemStack(RpgBagRegistry.TRAVELLER_BAG.get()));
                var diamonds=new ItemStack(Items.DIAMOND,64);diamonds.getOrCreateTag().putString("geometry","source-backpack");b.setItem(0,diamonds);
                b.setItem(1,new ItemStack(Items.BOOK,32));b.setItem(RpgBagStorage.address(1,0),new ItemStack(Items.EMERALD,16));
                copper=r.character(p).copper;loadout=List.copyOf(r.character(p).loadout);r.bags.open(p);});
        }
        if(tick==980){normal();phase("normal-source-680");shot.accept("jx3-backpack-groups-source-680.png");}
        if(tick==985){var r=cell();pointer(r.x()-.25,r.y()+10);click();}
        if(tick==990)check(screen().getMenu().getCarried().isEmpty(),"Outside source backpack box picked up item");
        if(tick==995){var r=cell();pointer(r.x()+.25,r.y()+10);button(true);}
        if(tick==1000){check(screen().getMenu().getCarried().getCount()==64,"Fractional backpack box missed real pickup");phase("fractional-pickup");shot.accept("jx3-backpack-groups-fractional-pickup.png");}
        if(tick==1005){button(false);var r=cell();pointer(r.x()+10,r.y()+10);click();}
        if(tick==1015){check(screen().getMenu().getCarried().isEmpty(),"Backpack did not return stack");server(Jx3BackpackGroupValidation::conserved);}
        if(tick==1020)hoverHeader();
        if(tick==1025){check(screen().bagGroupPaints().get(0).hovered(),"Source header hover missing");phase("source-open-hover");shot.accept("jx3-backpack-groups-header-hover.png");}
        if(tick==1030)click();
        if(tick==1040){var g=screen().bagGroupPaints();check(!g.get(0).open(),"Original bag header did not collapse");near(g.get(0).parts().background().height(),20,"Closed backpack40");near(g.get(1).parts().background().y()-g.get(0).parts().background().y(),22.5,"Closed40 plus5 gap");phase("source-closed");shot.accept("jx3-backpack-groups-closed.png");}
        if(tick==1045)click();
        if(tick==1050)compact();
        if(tick==1060){check(screen().compact()&&screen().bagGroupPaints().isEmpty()&&screen().bagCounterPaints().size()==3,"Source compact counters missing");phase("source-compact");shot.accept("jx3-backpack-groups-compact.png");}
        if(tick==1070)compact();
        if(tick==1080){var c=screen().bagClipBounds();pointer(c.x()+20,c.y()+80);((MouseInputAccessor)mc.mouseHandler).mirrorMoon$onScroll(mc.getWindow().getWindow(),0,-1);}
        if(tick==1090){var r=cell();var c=screen().bagClipBounds();check(r.y()<c.y()&&r.y()+r.height()>c.y(),"Partially visible backpack cell disappeared");pointer(r.x()+10,c.y()+2);}
        if(tick==1095){check(screen().getSlotUnderMouse()==screen().getMenu().slots.get(0),"Actual partial backpack hover missed cell");phase("partial-cell");shot.accept("jx3-backpack-groups-partial-cell.png");}
        if(tick==1100){var r=cell();pointer(r.x()+10,screen().bagClipBounds().y()-.25);button(true);}
        if(tick==1105){check(screen().getMenu().getCarried().isEmpty()&&screen().boxPaints().stream().noneMatch(p->p.slot()==0&&p.sprite().equals("box/pressed")),"Outside viewport held press reached backpack cell");phase("outside-clip-held");shot.accept("jx3-backpack-groups-outside-held.png");}
        if(tick==1106)button(false);
        if(tick==1110){HudSettings.get().uiScale=1.25;mc.options.guiScale().set(4);mc.resizeDisplay();}
        if(tick==1120){normal();phase("gui4-ui125");shot.accept("jx3-backpack-groups-gui4-ui125.png");}
        if(tick==1130)compact();
        if(tick==1140){check(screen().compact()&&screen().bagCounterPaints().size()==3,"GUI4 backpack capacity text missing");phase("compact-gui4-ui125");shot.accept("jx3-backpack-groups-compact-gui4.png");server(Jx3BackpackGroupValidation::conserved);}
        if(tick==1150)screen().onClose();
        if(tick==1160)server(Jx3BackpackGroupValidation::conserved);
        if(tick==1170){HudSettings.set(hud);HudSettings.save();mc.options.guiScale().set(gui);mc.resizeDisplay();}
        if(tick==1180){Files.writeString(mc.gameDirectory.toPath().getParent().resolve("build/jx3-backpack-groups-client-result.txt"),
                "PASS\nWrapped actual bank groups including outside-clipped held press;real backpack source43/40 heights,45px compact flow,42px background/40px box,81x25 captions,63px origin/60px footer,original BAG1/arrow hover and213 capacity font;fractional item/count/hit poses,real tagged64 diamond pickup/return,clipped partial cell and outside held press,GUI2/4 UI1/1.25;wallet,other groups and existing custom loadout conserved. Full masks/scroll units,Hand/DPI/fonts,currency and complete UI remain pending.\n");return true;}
        return false;
    }
}
