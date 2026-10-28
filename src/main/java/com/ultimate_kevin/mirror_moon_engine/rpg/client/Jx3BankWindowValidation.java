package com.ultimate_kevin.mirror_moon_engine.rpg.client;

import com.ultimate_kevin.mirror_moon_engine.rpg.model.*;
import com.ultimate_kevin.mirror_moon_engine.rpg.runtime.*;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.function.Consumer;

/** Opt-in original bank geometry, window input, overlap and fresh-JVM persistence checks. */
public final class Jx3BankWindowValidation {
    private static volatile boolean reopened;
    private static volatile String failure="";
    private static int container;
    private static Jx3Layout.Rect original;
    private static com.google.gson.JsonObject bookmark;
    private static Path root(){return Minecraft.getInstance().gameDirectory.toPath().toAbsolutePath().normalize().getParent();}
    private static Path bookmarkFile(){return root().resolve("build/ui-port/bank-window-restart.json");}
    private static Jx3PersonalBankScreen screen(){return (Jx3PersonalBankScreen)Minecraft.getInstance().screen;}
    private static RpgBankMenu menu(){return screen().getMenu();}
    private static void check(boolean value,String message){if(!value)throw new IllegalStateException(message);}
    private static void click(double x,double y){var s=screen();x=s.screenCoordinate(x);y=s.screenCoordinate(y);check(s.mouseClicked(x,y,0),"Window callback rejected");s.mouseReleased(x,y,0);}
    private static void drag(double x,double y,double endX,double endY){
        var s=screen();x=s.screenCoordinate(x);y=s.screenCoordinate(y);endX=s.screenCoordinate(endX);endY=s.screenCoordinate(endY);
        check(s.mouseClicked(x,y,0),"Drag start rejected");check(s.mouseDragged(endX,endY,0,endX-x,endY-y),"Drag callback rejected");s.mouseReleased(endX,endY,0);
    }
    private static void moveBank(int x,int y){var r=screen().bankBounds();drag(r.x()+130,r.y()+8,x+130,y+8);}
    private static void invariant(){
        check(menu().containerId==container&&menu().getCarried().isEmpty(),"Window operation changed menu/cursor");
        check(menu().bank().getItem(0).getCount()==64&&menu().storage().getItem(0).getCount()==9,"Window operation changed actual stored items");
        check(menu().purchased()==5&&RpgClient.state.get("copper").getAsLong()==50000,"Window operation purchased/spent money");
    }
    private static void open(BlockPos pos){
        var mc=Minecraft.getInstance();var id=mc.player.getUUID();reopened=false;
        mc.getSingleplayerServer().execute(()->{
            try{var p=mc.getSingleplayerServer().getPlayerList().getPlayer(id);
                if(pos==null)Jx3PersonalBankValidation.open(p);
                else {p.serverLevel().getBlockState(pos).use(p.serverLevel(),p,InteractionHand.MAIN_HAND,new BlockHitResult(Vec3.atCenterOf(pos),net.minecraft.core.Direction.UP,pos,false));check(p.containerMenu instanceof RpgBankMenu,"Saved ender block did not open bank");}
                reopened=true;
            }catch(Throwable problem){failure=problem.toString();}
        });
    }
    public static boolean tick(int tick,Consumer<String> shot)throws Exception {
        if(Boolean.getBoolean("mirrorMoon.jx3BankWindowRestart"))return restart(tick,shot);
        if(tick==20){
            var h=HudSettings.get();h.bankWidth=594;h.bankHeight=624;h.bankPositioned=false;h.bankCompact=false;
            h.bankOpen=new ArrayList<>(Collections.nCopies(6,true));h.backpackCompact=false;
            h.backpackOpen=new ArrayList<>(Collections.nCopies(6,true));h.backpackWidth=594;h.backpackHeight=624;h.backpackX=.75;h.backpackY=.3;
            check(HudSettings.save(),"Could not save native test layout");Files.deleteIfExists(root().resolve("build/jx3-bank-window-client-result.txt"));
        }
        if(tick<=590){Jx3PersonalBankValidation.tick(tick,shot);return false;}
        if(tick==610)open(null);
        if(tick==630){
            check(reopened&&failure.isEmpty()&&Minecraft.getInstance().screen instanceof Jx3PersonalBankScreen,"Window fixture did not reopen: "+failure);
            container=menu().containerId;original=screen().bankBounds();invariant();
            check(original.width()==297&&original.height()==312,"INI editor size replaced original runtime limits");
            var icon=Jx3UiSkin.sprite("bank/base_icon");check(icon!=null&&icon.texture.equals(Jx3UiSkin.sprite("backpack/bag_icon_base").texture),"Original icon374 missing");
            click(original.x()+original.width()-40,original.y()+49);check(screen().bankFilterPopup()!=null,"Original selector did not open");
        }
        if(tick==640){var r=screen().bankFilterPopup().geometry();click(r.x()+r.padding()+3,r.itemY(1)+3);check(screen().bankExtraFilter()==2,"Original popup selection missed 限时");shot.accept("jx3-bank-original-filter.png");}
        if(tick==650){var r=screen().bankBounds();click(r.x()+r.width()-5,r.y()+49);check(screen().bankExtraFilter()==0,"Original clear-filter callback failed");click(r.x()+15,r.y()+31);check(HudSettings.get().bankCompact,"Compact checkbox did not save");}
        if(tick==660){var r=screen().bankBounds();click(r.x()+15,r.y()+51);check(!HudSettings.get().bankOpen.get(0)&&menu().slots.get(RpgBankMenu.BANK).x<-9000,"Closed base group stayed visible in compact mode");invariant();}
        if(tick==670){var r=screen().bankBounds();click(r.x()+15,r.y()+97);check(!HudSettings.get().bankOpen.get(2)&&menu().slots.get(RpgBankMenu.BANK+RpgBagStorage.address(2,0)).x<-9000,"Closed extra group stayed visible in compact mode");shot.accept("jx3-bank-compact-original-groups.png");}
        if(tick==680){var r=screen().bankBounds();click(r.x()+15,r.y()+51);click(r.x()+15,r.y()+31);moveBank(20,30);var after=screen().bankBounds();check(after.x()==20&&after.y()==30,"Independent bank title drag failed");invariant();}
        if(tick==690){var r=screen().bankBounds();drag(r.x()+r.width()-3,r.y()+r.height()-3,r.x()+420-3,r.y()+380-3);var after=screen().bankBounds();check(after.width()==420&&after.height()==380&&HudSettings.get().bankWidth==840&&HudSettings.get().bankHeight==760,"Native resize did not save original dimensions");invariant();shot.accept("jx3-bank-independent-resize.png");}
        if(tick==700){moveBank(screen().getGuiLeft()-30,screen().getGuiTop()+30);check(screen().bankInFront()&&menu().slots.get(0).x<-9000,"Covered backpack slot still accepts clicks");invariant();}
        if(tick==710){
            click(screen().getGuiLeft()+130,screen().getGuiTop()+5);check(!screen().bankInFront()&&menu().slots.get(0).x>-9000&&menu().slots.get(RpgBankMenu.BANK).x<-9000,"Exposed backpack title did not raise its native items");invariant();
            var r=screen().bankBounds();click(r.x()+r.width()-45,r.y()+8);check(screen().bankInFront(),"Exposed bank title did not raise bank");invariant();shot.accept("jx3-bank-overlap-native-items.png");
        }
        if(tick==720){
            moveBank(20,30);var r=screen().bankBounds();click(r.x()+15,r.y()+31);check(HudSettings.get().bankCompact&&!HudSettings.get().bankOpen.get(2),"Saved compact groups changed");
            invariant();bookmark=new com.google.gson.JsonObject();bookmark.addProperty("pid",ProcessHandle.current().pid());bookmark.add("layout",SkillCodec.GSON.toJsonTree(HudSettings.get()));
            var mc=Minecraft.getInstance();var p=mc.player.blockPosition().offset(2,0,1);bookmark.addProperty("x",p.getX());bookmark.addProperty("y",p.getY());bookmark.addProperty("z",p.getZ());Files.writeString(bookmarkFile(),SkillCodec.GSON.toJson(bookmark));
            screen().onClose();
        }
        if(tick==740)open(null);
        if(tick==760){check(reopened&&failure.isEmpty(),"Same-JVM window reload failed: "+failure);container=menu().containerId;verifySavedLayout();invariant();shot.accept("jx3-bank-layout-restored.png");screen().onClose();}
        if(tick==790){Files.writeString(root().resolve("build/jx3-bank-window-client-result.txt"),"PASS\nProtocol32 personal-bank baseline and existing item skill shortcut; actual source icon374; runtime default297x312; original popup selection/clear; compact base/extra switches hide native item slots and preserve data; independent title dragging and resizing420x380; window overlap masks underlying native slots and raises exposed titles; same-JVM close/reopen restores compact groups and dimensions. Fresh-JVM persistence is a separate check.\n");return true;}
        return false;
    }
    private static void verifySavedLayout(){
        var h=HudSettings.get();var saved=SkillCodec.GSON.fromJson(bookmark.get("layout"),HudLayout.class);saved.validate();
        check(h.bankWidth==saved.bankWidth&&h.bankHeight==saved.bankHeight&&h.bankOpen.equals(saved.bankOpen)&&h.bankCompact==saved.bankCompact&&h.bankPositioned,"Bank layout fields did not persist");
        check(Math.abs(h.bankX-saved.bankX)<1e-9&&Math.abs(h.bankY-saved.bankY)<1e-9,"Bank position did not persist");
        var expected=Jx3BankLayout.place(screen().width,screen().height,h.bankWidth,h.bankHeight,h.bankCompact,0,0);
        int x=(int)Math.round((screen().width-expected.width())*h.bankX),y=(int)Math.round((screen().height-expected.height())*h.bankY);var actual=screen().bankBounds();
        check(actual.x()==x&&actual.y()==y&&actual.width()==expected.width()&&actual.height()==expected.height(),"Saved geometry did not adapt to real viewport");
        check(menu().slots.get(RpgBankMenu.BANK+RpgBagStorage.address(2,0)).x<-9000,"Saved compact group reopened its cells");
    }
    private static boolean restart(int tick,Consumer<String> shot)throws Exception {
        if(tick==20){
            var mc=Minecraft.getInstance();check(mc.getSingleplayerServer().getWorldData().getLevelName().equals("MirrorMoon-JX3-Backpack-Validation"),"Restart driver requires disposable world");
            bookmark=SkillCodec.GSON.fromJson(Files.readString(bookmarkFile()),com.google.gson.JsonObject.class);check(bookmark.get("pid").getAsLong()!=ProcessHandle.current().pid(),"Persistence check reused the same JVM");
            Files.deleteIfExists(root().resolve("build/jx3-bank-window-restart-client-result.txt"));open(new BlockPos(bookmark.get("x").getAsInt(),bookmark.get("y").getAsInt(),bookmark.get("z").getAsInt()));
        }
        if(tick==50){check(reopened&&failure.isEmpty()&&Minecraft.getInstance().screen instanceof Jx3PersonalBankScreen,"Fresh JVM failed to open saved bank: "+failure);container=menu().containerId;verifySavedLayout();invariant();shot.accept("jx3-bank-layout-fresh-jvm.png");}
        if(tick==60){
            var s=screen();click(s.getGuiLeft()+15,s.getGuiTop()+31);check(HudSettings.get().backpackCompact,"Backpack compact checkbox did not save");
            click(s.getGuiLeft()+15,s.getGuiTop()+51);check(!HudSettings.get().backpackOpen.get(0)&&menu().slots.get(0).x<-9000,"Backpack compact base switch left native cells visible");
            invariant();shot.accept("jx3-backpack-compact-closed-original.png");
        }
        if(tick==70){
            var s=screen();click(s.getGuiLeft()+15,s.getGuiTop()+51);click(s.getGuiLeft()+15,s.getGuiTop()+31);
            check(!HudSettings.get().backpackCompact&&HudSettings.get().backpackOpen.get(0)&&menu().slots.get(0).x>-9000,"Backpack compact switch did not restore its native items");invariant();
        }
        if(tick==80)screen().onClose();
        if(tick==100){Files.writeString(root().resolve("build/jx3-bank-window-restart-client-result.txt"),"PASS\nFresh process and actual HUD JSON loaded; saved independent bank position840x760 dimensions, compact switch and closed extra group restored in real native menu; native backpack compact/base switch hides and restores its cells with unchanged menu/content; stored64 bank/9 backpack diamonds, five purchased groups and50000 copper survived world/process restart.\n");return true;}
        return false;
    }
}
