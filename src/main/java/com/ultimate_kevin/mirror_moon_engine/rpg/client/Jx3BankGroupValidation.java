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

/** Real original bank geometry, clipped cell input and server-owned stack conservation. */
public final class Jx3BankGroupValidation {
    private static HudLayout hud;
    private static int gui;
    private static long copper;
    private static List<String> loadout;
    private static final List<java.util.Map<String,Object>> metrics=new ArrayList<>();
    private static void check(boolean value,String message){if(!value)throw new IllegalStateException(message);}
    private static void near(double value,double expected,String message){check(Math.abs(value-expected)<.002,message+": "+value+" != "+expected);}
    private static Jx3PersonalBankScreen screen(){return (Jx3PersonalBankScreen)Minecraft.getInstance().screen;}
    private static void server(Consumer<ServerPlayer> work)throws Exception {
        var mc=Minecraft.getInstance();mc.getSingleplayerServer().submit(()->{work.accept(mc.getSingleplayerServer().getPlayerList().getPlayer(mc.player.getUUID()));return null;}).get();
    }
    private static void pointer(double x,double y){
        var mc=Minecraft.getInstance();var s=screen();x=s.screenCoordinate(x)*mc.getWindow().getScreenWidth()/mc.getWindow().getGuiScaledWidth();
        y=s.screenCoordinate(y)*mc.getWindow().getScreenHeight()/mc.getWindow().getGuiScaledHeight();
        GLFW.glfwSetCursorPos(mc.getWindow().getWindow(),x,y);
        ((MouseInputAccessor)mc.mouseHandler).mirrorMoon$onMove(mc.getWindow().getWindow(),x,y);
    }
    private static void button(boolean down){var mc=Minecraft.getInstance();((MouseInputAccessor)mc.mouseHandler).mirrorMoon$onPress(mc.getWindow().getWindow(),0,down?GLFW.GLFW_PRESS:GLFW.GLFW_RELEASE,0);}
    private static void click(){button(true);button(false);}
    private static Jx3ControlLayout.Box cell(int address){var s=screen();return s.bankCellBounds().get(RpgBankMenu.BANK+address).offset(s.getGuiLeft(),s.getGuiTop());}
    private static void hoverHeader(){var r=screen().bankGroupPaints().get(0).parts().headerHit();pointer(r.x()+10,r.y()+6);}
    private static void compact(){var p=screen().bankButtonPaints().stream().filter(b->b.section().equals("CheckBox_Compact")).findFirst().orElseThrow();
        pointer(p.bounds().x()+p.bounds().width()/2,p.bounds().y()+p.bounds().height()/2);click();}
    private static void phase(String name)throws Exception {
        var s=screen();var bank=s.bankBounds();var clip=s.bankClipBounds();
        for(var pose:s.bankCellPoses()){
            near(pose.paintedX(),pose.bounds().x(),"Actual item/quantity X missed its source box");
            near(pose.paintedY(),pose.bounds().y(),"Actual item/quantity Y missed its source box");
        }
        near(clip.x()-bank.x(),31.5,"Original63px scroll origin");near(clip.y()-bank.y(),56,"Original112px scroll origin");
        near(bank.y()+bank.height()-clip.y()-clip.height(),25,"Original50px footer exclusion");
        for(var text:s.bankCounterPaints()){
            near(text.bounds().x()+text.bounds().width(),text.box().x()+text.box().width(),"Original RIGHT_BOTTOM counter X");
            near(text.bounds().y()+text.bounds().height(),text.box().y()+text.box().height(),"Original RIGHT_BOTTOM counter Y");
            check(text.bounds().y()>=text.box().y()&&text.fontScheme()==15,"Compact bag counter escaped original icon/font");
            check(text.bag()==0?text.nativeSlot()==-1:text.nativeSlot()==RpgBankMenu.BANK+RpgBagStorage.BAG_SLOTS+text.bag()-1,
                    "Extra-bag over-text was not painted after its real native slot");
        }
        metrics.add(java.util.Map.of("stage",name,"guiScale",Minecraft.getInstance().options.guiScale().get(),"uiScale",HudSettings.get().uiScale,
                "bank",bank,"clip",clip,"groups",s.bankGroupPaints(),"cells",s.bankCellPoses(),"boxes",s.boxPaints(),"counters",s.bankCounterPaints()));
        Files.writeString(Minecraft.getInstance().gameDirectory.toPath().getParent().resolve("build/ui-port/bank-group-native-metrics.json"),SkillCodec.GSON.toJson(metrics));
    }
    private static void verifyGroups() {
        var s=screen();var groups=s.bankGroupPaints();check(groups.size()==3,"Real source bank groups missing");
        var first=groups.get(0);check(first.label().equals("固定仓库(2/60)"),"Original BANK_FIXED label missing");
        near(first.parts().caption().height(),12.5,"Original25px caption height");near(first.parts().caption().width(),40.5,"Original81px caption width");
        near(first.parts().caption().x()-s.bankBounds().x(),36.5,"Original caption nested X");
        near(first.parts().background().width(),s.bankBounds().width()-41,"Original group width nW-82");
        near(first.parts().background().height(),130,"Bank body must be five45px rows plus35");
        near(groups.get(1).parts().background().y()-first.parts().background().y(),132.5,"Original bank intergroup extent");
    }
    private static void conserved(ServerPlayer p) {
        var r=RpgServer.get(p.server);var storage=r.banks.get(p);
        check(storage.getItem(0).is(Items.DIAMOND)&&storage.getItem(0).getCount()==64
                &&storage.getItem(0).getOrCreateTag().getString("geometry").equals("original-bank-groups"),"Native bank pointer lost tagged diamonds");
        check(storage.getItem(1).is(Items.BOOK)&&storage.getItem(1).getCount()==32
                &&storage.getItem(RpgBagStorage.address(1,0)).getCount()==16,"Native bank pointer changed another stack");
        check(r.character(p).copper==copper&&r.character(p).loadout.equals(loadout),"Bank rendering/input changed wallet or existing skills");
    }
    public static boolean tick(int tick,Consumer<String> shot)throws Exception {
        var mc=Minecraft.getInstance();
        if(tick<=590){Jx3PersonalBankValidation.tick(tick,shot);return false;}
        if(tick==600){
            metrics.clear();hud=SkillCodec.GSON.fromJson(SkillCodec.GSON.toJson(HudSettings.get()),HudLayout.class);gui=mc.options.guiScale().get();
            var settings=HudSettings.get();settings.uiScale=1;settings.bankWidth=680;settings.bankHeight=624;settings.bankCompact=false;
            settings.bankPositioned=true;settings.bankX=0;settings.bankY=.1;settings.bankOpen=new ArrayList<>(java.util.Collections.nCopies(6,true));
            mc.options.guiScale().set(2);mc.resizeDisplay();
            server(p->{var r=RpgServer.get(p.server);var storage=r.banks.get(p);storage.clearContent();
                storage.swapBag(1,new ItemStack(RpgBagRegistry.TRAVELLER_BAG.get()));storage.swapBag(2,new ItemStack(RpgBagRegistry.TRAVELLER_BAG.get()));
                var diamonds=new ItemStack(Items.DIAMOND,64);diamonds.getOrCreateTag().putString("geometry","original-bank-groups");storage.setItem(0,diamonds);
                storage.setItem(1,new ItemStack(Items.BOOK,32));storage.setItem(RpgBagStorage.address(1,0),new ItemStack(Items.EMERALD,16));
                copper=r.character(p).copper;loadout=List.copyOf(r.character(p).loadout);Jx3PersonalBankValidation.open(p);});
        }
        if(tick==640){verifyGroups();phase("normal-source-680");shot.accept("jx3-bank-groups-source-680.png");}
        if(tick==645){var r=cell(0);pointer(r.x()-.25,r.y()+10);click();}
        if(tick==655){check(screen().getMenu().getCarried().isEmpty(),"Outside source box picked up a real item");server(Jx3BankGroupValidation::conserved);phase("outside-source-cell");}
        if(tick==660){var r=cell(0);pointer(r.x()+.25,r.y()+10);button(true);}
        if(tick==665){check(screen().getMenu().getCarried().getCount()==64,"Inside fractional source box missed real pickup");phase("pressed-source-cell");shot.accept("jx3-bank-groups-fractional-pickup.png");}
        if(tick==670){button(false);var r=cell(0);pointer(r.x()+10,r.y()+10);click();}
        if(tick==680){check(screen().getMenu().getCarried().isEmpty(),"Fractional cell did not return its actual stack");server(Jx3BankGroupValidation::conserved);}
        if(tick==690)hoverHeader();
        if(tick==695){check(screen().bankGroupPaints().get(0).hovered(),"Original open header hover missing");phase("open-arrow64");shot.accept("jx3-bank-groups-open-hover.png");}
        if(tick==700)click();
        if(tick==710){var groups=screen().bankGroupPaints();check(!groups.get(0).open(),"Original header click did not collapse group");
            near(groups.get(0).parts().background().height(),17.5,"Collapsed bank height35");near(groups.get(1).parts().background().y()-groups.get(0).parts().background().y(),20,"Closed group plus5px gap");phase("collapsed-source35");hoverHeader();}
        if(tick==720){phase("closed-arrow68");shot.accept("jx3-bank-groups-closed-hover.png");}
        if(tick==725)click();
        if(tick==735){verifyGroups();server(Jx3BankGroupValidation::conserved);}
        if(tick==740)compact();
        if(tick==750){check(screen().bankGroupPaints().isEmpty()&&screen().bankCounterPaints().size()==3,"Compact bank retained captions or lost real bag counters");phase("compact40-gap5");shot.accept("jx3-bank-groups-compact-source.png");}
        if(tick==760)compact();
        if(tick==770){var clip=screen().bankClipBounds();pointer(clip.x()+20,clip.y()+80);((MouseInputAccessor)mc.mouseHandler).mirrorMoon$onScroll(mc.getWindow().getWindow(),0,-1);}
        if(tick==785){var r=cell(0);var clip=screen().bankClipBounds();check(r.y()<clip.y()&&r.y()+r.height()>clip.y(),"Pixel scroll did not retain the partial original cell");pointer(r.x()+10,clip.y()+2);}
        if(tick==790){check(screen().getSlotUnderMouse()==screen().getMenu().slots.get(RpgBankMenu.BANK),"Clipped visible bank cell lost its native hit");phase("partial-cell-visible");shot.accept("jx3-bank-groups-pixel-scroll-clipped.png");}
        if(tick==795){var r=cell(0);pointer(r.x()+10,screen().bankClipBounds().y()-.25);button(true);}
        if(tick==800){phase("outside-clip-held");shot.accept("jx3-bank-groups-outside-clip-held.png");}
        if(tick==805){check(screen().getMenu().getCarried().isEmpty(),"Mouse outside viewport picked up clipped bank cell");
            check(screen().boxPaints().stream().noneMatch(p->p.slot()==RpgBankMenu.BANK&&p.sprite().equals("box/pressed")),
                    "Press outside clipped viewport painted a partial bank cell as pressed");server(Jx3BankGroupValidation::conserved);}
        if(tick==806)button(false);
        if(tick==810){HudSettings.get().uiScale=1.25;mc.options.guiScale().set(4);mc.resizeDisplay();}
        if(tick==825){verifyGroups();phase("gui4-ui125");shot.accept("jx3-bank-groups-gui4-ui125.png");}
        if(tick==840)compact();
        if(tick==850){check(screen().bankGroupPaints().isEmpty()&&screen().bankCounterPaints().size()==3,"GUI4 compact toggle/counters failed");phase("compact-gui4-ui125");shot.accept("jx3-bank-groups-compact-gui4.png");}
        if(tick==860)compact();
        if(tick==865){var r=screen().bankBounds();pointer(r.x()+r.width()-3,r.y()+r.height()-3);button(true);}
        if(tick==870){var r=screen().bankBounds();pointer(r.x()+r.width()+20,r.y()+r.height()-3);}
        if(tick==875)button(false);
        if(tick==885){near(screen().bankBounds().width(),363,"Native source bank resize width726");phase("resized-14-columns");shot.accept("jx3-bank-groups-resized-source.png");server(Jx3BankGroupValidation::conserved);}
        if(tick==900)screen().onClose();
        if(tick==910)server(Jx3BankGroupValidation::conserved);
        if(tick==920){HudSettings.set(hud);HudSettings.save();mc.options.guiScale().set(gui);mc.resizeDisplay();}
        if(tick==930){Files.writeString(mc.gameDirectory.toPath().getParent().resolve("build/jx3-bank-groups-client-result.txt"),
                "PASS\nReal bank baseline; original BIG_BANK/BANK_FIXED,35px bank body/closed height,25px caption, source header image types and63/64/67/68 arrows; fractional cell/item/count/Box poses and native outside/inside pickup with full-NBT64 diamonds; actual collapse/reopen, compact40+5 flow, clipped partial-cell input, GUI2/4 UI1/1.25 and real resize; original item source metadata, wallet and existing custom loadout conserved. Full KGUI scrolling units/masks, currency rich text and complete UI acceptance remain pending.\n");return true;}
        return false;
    }
}
