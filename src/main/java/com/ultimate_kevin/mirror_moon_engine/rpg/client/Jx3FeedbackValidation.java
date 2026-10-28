package com.ultimate_kevin.mirror_moon_engine.rpg.client;

import com.ultimate_kevin.mirror_moon_engine.mixin.KeyboardInputAccessor;
import com.ultimate_kevin.mirror_moon_engine.mixin.MouseInputAccessor;
import com.ultimate_kevin.mirror_moon_engine.rpg.model.*;
import com.ultimate_kevin.mirror_moon_engine.rpg.runtime.RpgServer;
import com.ultimate_kevin.mirror_moon_engine.rpg.runtime.SkillLearning;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.lwjgl.glfw.GLFW;
import java.nio.file.Files;
import java.util.function.Consumer;

/** Normal native input callbacks in the owned disposable world; excluded from release JARs. */
public final class Jx3FeedbackValidation {
    private static final String LEARN="mirror_moon_engine:jx3_martial_validation/learn";
    private static double startX,startZ,dragX,dragY,iconWidth,homeX,homeY,homeZ;
    private static float homeYaw,homePitch;
    private static long serverTime;
    private static HudLayout saved;
    private static int opacity;
    private static final java.util.List<java.util.Map<String,Object>> dragMetrics=new java.util.ArrayList<>();
    private static volatile boolean prepared;
    private static void check(boolean value,String message){if(!value)throw new IllegalStateException(message);}
    private static void key(int code,int action){var mc=Minecraft.getInstance();((KeyboardInputAccessor)mc.keyboardHandler).mirrorMoon$keyPress(mc.getWindow().getWindow(),code,0,action,0);}
    private static void up(boolean down){key(Minecraft.getInstance().options.keyUp.getKey().getValue(),down?GLFW.GLFW_PRESS:GLFW.GLFW_RELEASE);}
    private static void text(String value){var mc=Minecraft.getInstance();value.codePoints().forEach(c->((KeyboardInputAccessor)mc.keyboardHandler).mirrorMoon$charTyped(mc.getWindow().getWindow(),c,0));}
    private static void erase(){for(int i=0;i<20;i++){key(GLFW.GLFW_KEY_BACKSPACE,GLFW.GLFW_PRESS);key(GLFW.GLFW_KEY_BACKSPACE,GLFW.GLFW_RELEASE);}}
    private static void pointer(double x,double y){var mc=Minecraft.getInstance();((MouseInputAccessor)mc.mouseHandler).mirrorMoon$onMove(mc.getWindow().getWindow(),x*mc.getWindow().getScreenWidth()/mc.getWindow().getGuiScaledWidth(),y*mc.getWindow().getScreenHeight()/mc.getWindow().getGuiScaledHeight());}
    private static void mouse(int action){var mc=Minecraft.getInstance();((MouseInputAccessor)mc.mouseHandler).mirrorMoon$onPress(mc.getWindow().getWindow(),0,action,0);}
    private static void click(Jx3Layout.Rect r){pointer(r.x()+r.width()/2d,r.y()+r.height()/2d);mouse(GLFW.GLFW_PRESS);mouse(GLFW.GLFW_RELEASE);}
    private static void measure(){var mc=Minecraft.getInstance();startX=mc.player.getX();startZ=mc.player.getZ();serverTime=mc.getSingleplayerServer().overworld().getGameTime();}
    private static void moved(String window){var mc=Minecraft.getInstance();check(mc.screen!=null&&!mc.isPaused(),window+" paused the world");check(Math.hypot(mc.player.getX()-startX,mc.player.getZ()-startZ)>.1,window+" blocked movement: from="+startX+","+startZ+" to="+mc.player.getX()+","+mc.player.getZ()+" input="+mc.player.input.up+" binding="+mc.options.keyUp.isDown()+" typing="+Jx3ScreenMovement.typing(mc.screen)+" focused="+mc.isWindowActive()+" camera="+Jx3ScreenCamera.dragging());check(mc.getSingleplayerServer().overworld().getGameTime()>serverTime,window+" paused the server");up(false);}
    private static Jx3BackpackScreen<?> bag(){check(Minecraft.getInstance().screen instanceof Jx3BackpackScreen<?>,"Original bag missing");return (Jx3BackpackScreen<?>)Minecraft.getInstance().screen;}
    private static final java.util.List<java.util.Map<String,Object>> boxMetrics=new java.util.ArrayList<>();
    static void hoverSlot(Jx3BackpackScreen<?> screen,int id){
        var slot=screen.getMenu().slots.get(id);check(slot.x>-9000&&slot.y>-9000,"Box probe slot hidden");
        pointer(screen.screenCoordinate(screen.getGuiLeft()+slot.x+8),screen.screenCoordinate(screen.getGuiTop()+slot.y+8));
    }
    static void verifySlotBox(Jx3BackpackScreen<?> screen,int id,double width,String stage)throws Exception {
        var slot=screen.getMenu().slots.get(id);String sprite=slot.hasItem()?"box/mouse_over":"box/no_object_mouse_over";
        var paint=screen.boxPaints().stream().filter(p->p.slot()==id&&p.sprite().equals(sprite)).findFirst().orElseThrow(()->new IllegalStateException("Original box state not painted: "+stage));
        check(paint.bounds().width()==width&&paint.bounds().height()==width,"Box did not use its full source rectangle: "+stage);
        double offset=width==22?3:2;
        check(paint.bounds().x()==screen.getGuiLeft()+slot.x-offset+screen.originalSlotShiftX(slot)
                &&paint.bounds().y()==screen.getGuiTop()+slot.y-offset+screen.originalSlotShiftY(slot),"Box image origin changed: "+stage);
        check(screen.getSlotUnderMouse()==slot&&screen.suppressedNativeHoverFills()>0,"Native slot lookup/hover hook not exercised: "+stage);
        int nativeCalls=screen.suppressedNativeHoverFills();check(screen.getSlotColor(id)==0,"Native white hover remains active");
        boxMetrics.add(java.util.Map.of("stage",stage,"guiScale",Minecraft.getInstance().options.guiScale().get(),"uiScale",HudSettings.get().uiScale,
                "paint",screen.boxPaints(),"nativeHoverCalls",nativeCalls,"nativeDistributionCalls",screen.suppressedNativeDistributionFills()));
        saveBoxMetrics();
    }
    private static void saveBoxMetrics()throws Exception {
        Files.writeString(Minecraft.getInstance().gameDirectory.toPath().toAbsolutePath().normalize().getParent().resolve("build/ui-port/inventory-box-native-metrics.json"),SkillCodec.GSON.toJson(boxMetrics));
    }
    static boolean inventoryBoxesTick(int tick,Consumer<String> shot)throws Exception {return InventoryBoxesProbe.tick(tick,shot);}
    private static final class InventoryBoxesProbe {
        private static HudLayout hud;
        private static int gui;
        private static volatile boolean prepared,conserved;
        private static volatile String failure="";
        private static void press(){mouse(GLFW.GLFW_PRESS);}
        private static void release(){mouse(GLFW.GLFW_RELEASE);}
        private static void clickSlot(int id){hoverSlot(bag(),id);press();release();}
        private static long quantity(){return bag().getMenu().getCarried().getCount()+bag().getMenu().slots.stream().filter(s->s.hasItem()&&s.getItem().is(Items.BOOK)).mapToInt(s->s.getItem().getCount()).sum();}
        private static void phase(String name)throws Exception {
            boxMetrics.add(java.util.Map.of("stage",name,"paint",bag().boxPaints(),"carried",bag().getMenu().getCarried().getCount(),
                    "nativeDistributionCalls",bag().suppressedNativeDistributionFills()));saveBoxMetrics();
        }
        private static boolean tick(int tick,Consumer<String> shot)throws Exception {
            var mc=Minecraft.getInstance();
            if(tick==20){
                check(mc.getSingleplayerServer().getWorldData().getLevelName().equals("MirrorMoon-JX3-Backpack-Validation"),"Box probe requires owned disposable world");
                boxMetrics.clear();hud=SkillCodec.GSON.fromJson(SkillCodec.GSON.toJson(HudSettings.get()),HudLayout.class);gui=mc.options.guiScale().get();mc.setScreen(null);
                Files.deleteIfExists(mc.gameDirectory.toPath().getParent().resolve("build/jx3-inventory-box-client-result.txt"));
                mc.getSingleplayerServer().execute(()->{try{
                    var p=mc.getSingleplayerServer().getPlayerList().getPlayer(mc.player.getUUID());p.closeContainer();var r=RpgServer.get(p.server);var storage=r.bags.initialize(p);storage.clearContent();
                    storage.swapBag(1,new ItemStack(com.ultimate_kevin.mirror_moon_engine.rpg.runtime.RpgBagRegistry.TRAVELLER_BAG.get()));
                    storage.setItem(0,new ItemStack(Items.BOOK,64));storage.setItem(1,new ItemStack(Items.APPLE,12));storage.setItem(2,new ItemStack(Items.IRON_SWORD));
                    r.character(p).lockedInventory.clear();r.syncProgress(p);prepared=true;
                }catch(Throwable problem){failure=problem.toString();}});
            }
            if(tick==40){check(prepared&&failure.isEmpty(),"Box fixture failed: "+failure);HudSettings.get().uiScale=1;HudSettings.get().backpackCompact=false;
                HudSettings.get().backpackOpen=new java.util.ArrayList<>(java.util.Collections.nCopies(6,true));mc.options.guiScale().set(2);mc.resizeDisplay();mc.setScreen(new InventoryScreen(mc.player));}
            if(tick==45)hoverSlot(bag(),3);
            if(tick==46){var s=bag();var slot=s.getMenu().slots.get(3);var bounds=s.originalSlotBounds(slot).offset(s.getGuiLeft(),s.getGuiTop());
                double oldX=s.getGuiLeft()+slot.x-2.25;
                boxMetrics.add(java.util.Map.of("stage","actual-source-outside-probe","bounds",bounds,"oldIntegerPointerX",oldX,
                        "oldIntegerPointerInsideSourceBox",bounds.contains(oldX,bounds.y()+bounds.height()/2),"actualOutsidePointerX",bounds.x()-.25));saveBoxMetrics();
                pointer(s.screenCoordinate(bounds.x()-.25),s.screenCoordinate(bounds.y()+bounds.height()/2));}
            if(tick==48){check(bag().getSlotUnderMouse()!=bag().getMenu().slots.get(3)&&bag().boxPaints().stream().noneMatch(p->p.slot()==3),"Empty box retains native one-pixel outside padding");phase("outside-empty40");shot.accept("jx3-inventory-box-outside-empty40.png");}
            if(tick==49)hoverSlot(bag(),3);
            if(tick==50){verifySlotBox(bag(),3,20,"empty-gui2");shot.accept("jx3-inventory-box-empty-gui2.png");}
            if(tick==55)hoverSlot(bag(),0);
            if(tick==60){verifySlotBox(bag(),0,20,"occupied-gui2");check(quantity()==64,"Hover changed quantity");shot.accept("jx3-inventory-box-occupied-gui2.png");}
            if(tick==65)press();
            if(tick==70){check(bag().getMenu().getCarried().getCount()==64&&bag().boxPaints().stream().anyMatch(p->p.slot()==0&&p.sprite().equals("box/pressed")),"Native pickup did not retain original pressed frame");phase("pressed-origin");shot.accept("jx3-inventory-box-pressed-origin.png");}
            if(tick==75)pointer(1,1);
            if(tick==80){check(bag().boxPaints().stream().anyMatch(p->p.slot()==0&&p.sprite().equals("box/pressed"))&&bag().boxPaints().stream().noneMatch(p->p.sprite().contains("mouse_over")),"Mouse leave cleared press or retained hover");phase("pressed-after-leave");shot.accept("jx3-inventory-box-pressed-after-leave.png");}
            if(tick==85)release();
            if(tick==90){check(bag().boxPaints().stream().noneMatch(p->p.sprite().equals("box/pressed")),"Release left a stale pressed state");clickSlot(0);}
            if(tick==100){check(quantity()==64&&bag().getMenu().getCarried().isEmpty(),"Pickup/return changed quantity");clickSlot(0);}
            if(tick==110){hoverSlot(bag(),3);press();}
            if(tick==112){var s=bag();var slot=s.getMenu().slots.get(3);pointer(s.screenCoordinate(s.getGuiLeft()+slot.x+9),s.screenCoordinate(s.getGuiTop()+slot.y+8));}
            if(tick==114)hoverSlot(bag(),4);
            if(tick==116)hoverSlot(bag(),5);
            if(tick==120){check(bag().suppressedNativeDistributionFills()>0,"Actual drag distribution did not traverse the white-fill hook");
                check(bag().boxPaints().stream().filter(p->p.sprite().equals("box/pressed")).map(p->p.slot()).distinct().count()>=3,"Distribution lacks original target states");
                check(quantity()==64,"Held drag changed quantity before submission");phase("drag-distribution-held");shot.accept("jx3-inventory-box-distribution-held.png");}
            if(tick==125)release();
            if(tick==140){check(quantity()==64&&java.util.stream.IntStream.rangeClosed(3,5).allMatch(i->bag().getMenu().slots.get(i).hasItem()),"Native drag distribution did not conserve/place the real stack");check(bag().boxPaints().stream().noneMatch(p->p.sprite().equals("box/pressed")),"Distribution release left source states latched");phase("drag-distribution-applied");shot.accept("jx3-inventory-box-distribution-applied.png");}
            if(tick==145&&!bag().getMenu().getCarried().isEmpty())clickSlot(0);
            if(tick==150)hoverSlot(bag(),com.ultimate_kevin.mirror_moon_engine.rpg.runtime.RpgBagStorage.BAG_SLOTS);
            if(tick==151){var s=bag();var slot=s.getMenu().slots.get(com.ultimate_kevin.mirror_moon_engine.rpg.runtime.RpgBagStorage.BAG_SLOTS);var bounds=s.originalSlotBounds(slot).offset(s.getGuiLeft(),s.getGuiTop());
                pointer(s.screenCoordinate(bounds.x()-.25),s.screenCoordinate(bounds.y()+bounds.height()/2));press();release();}
            if(tick==153){int id=com.ultimate_kevin.mirror_moon_engine.rpg.runtime.RpgBagStorage.BAG_SLOTS;check(bag().getSlotUnderMouse()!=bag().getMenu().slots.get(id)&&bag().boxPaints().stream().noneMatch(p->p.slot()==id),"Bag icon retains native one-pixel outside padding");check(HudSettings.get().backpackOpen.get(1)&&bag().getMenu().getCarried().isEmpty()&&quantity()==64,"Outside icon click toggled a group or took its item");phase("outside-bag44");shot.accept("jx3-inventory-box-outside-bag44.png");}
            if(tick==154)hoverSlot(bag(),com.ultimate_kevin.mirror_moon_engine.rpg.runtime.RpgBagStorage.BAG_SLOTS);
            if(tick==155){verifySlotBox(bag(),com.ultimate_kevin.mirror_moon_engine.rpg.runtime.RpgBagStorage.BAG_SLOTS,22,"bag-icon44");shot.accept("jx3-inventory-box-bag-icon44.png");}
            if(tick==160){var s=bag();pointer(s.screenCoordinate(s.getGuiLeft()+15),s.screenCoordinate(s.getGuiTop()+51));}
            if(tick==165){check(bag().boxPaints().stream().anyMatch(p->p.slot()==-2&&p.bounds().width()==22),"Base bag icon lacks full original box state");phase("base-bag44");shot.accept("jx3-inventory-box-base-bag44.png");}
            if(tick==167)hoverSlot(bag(),3);
            if(tick==169){check(Jx3Tooltip.lastFrame()!=null&&Jx3Tooltip.lastFrame().item(),"Quantity item tooltip fixture missing");key(GLFW.GLFW_KEY_LEFT_SHIFT,GLFW.GLFW_PRESS);check(!Jx3Tooltip.staying(),"Item tooltip unexpectedly acquired skill-only ShiftStay");}
            if(tick==170){var s=bag();s.slotClicked(s.getMenu().slots.get(3),3,0,net.minecraft.world.inventory.ClickType.QUICK_MOVE);}
            if(tick==171){check(!Jx3Tooltip.staying()&&Jx3Tooltip.lastFrame()==null,"Quantity retained a prior item tooltip");key(GLFW.GLFW_KEY_LEFT_SHIFT,GLFW.GLFW_RELEASE);}
            if(tick==172)hoverSlot(bag(),4);
            if(tick==175){check(bag().quantityInput()!=null&&bag().boxPaints().isEmpty()&&Jx3Tooltip.lastFrame()==null,"Modal dialog retained underlying box/tooltip states");phase("modal-blocked");shot.accept("jx3-inventory-box-modal-blocked.png");}
            if(tick==180)bag().keyPressed(GLFW.GLFW_KEY_ESCAPE,0,0);
            if(tick==185){HudSettings.get().uiScale=1.25;mc.options.guiScale().set(4);mc.resizeDisplay();}
            if(tick==190)hoverSlot(bag(),3);
            if(tick==200){verifySlotBox(bag(),3,20,"occupied-125-gui4");shot.accept("jx3-inventory-box-occupied-125-gui4.png");}
            if(tick==205)press();
            if(tick==210){mc.options.guiScale().set(2);mc.resizeDisplay();}
            if(tick==215){check(quantity()==64&&bag().boxPaints().stream().noneMatch(p->p.sprite().equals("box/pressed")),"Resize retained stale pressed coordinates or changed items");phase("held-resize-cleared");pointer(1,1);}
            if(tick==220)release();
            if(tick==225){bag().onClose();mc.options.guiScale().set(gui);mc.resizeDisplay();HudSettings.set(hud);HudSettings.save();}
            if(tick==245)mc.getSingleplayerServer().execute(()->{try{var p=mc.getSingleplayerServer().getPlayerList().getPlayer(mc.player.getUUID());var storage=RpgServer.get(p.server).bags.get(p);
                check(com.ultimate_kevin.mirror_moon_engine.rpg.runtime.RpgBagStorage.itemAddresses().stream().map(storage::getItem).filter(i->i.is(Items.BOOK)).mapToInt(ItemStack::getCount).sum()==64,"Close/resize lost or duplicated book stack");conserved=true;
            }catch(Throwable problem){failure=problem.toString();}});
            if(tick==260){check(conserved&&failure.isEmpty(),"Final server box conservation failed: "+failure);Files.writeString(mc.gameDirectory.toPath().getParent().resolve("build/jx3-inventory-box-client-result.txt"),"PASS\nOriginal inventory Box20/BagBox22 states and disabled vanilla hover; native left pickup/held mouse leave/release, actual quick-craft distribution with original pressed targets and suppressed white fill,64-book conservation, source bag/base icons, modal suppression, GUI2/4 UI1/1.25 held resize and real server close return. Original artwork reused; complete Hand/CicleBox/cooldown and all UI fidelity remain pending.\n");return true;}
            return false;
        }
    }
    private static void button(String label){var s=(Jx3ScaledScreen)Minecraft.getInstance().screen;var w=s.children().stream().filter(e->e instanceof AbstractWidget a&&a.getMessage().getString().equals(label)).map(e->(AbstractWidget)e).findFirst().orElseThrow();click(new Jx3Layout.Rect((int)s.screenCoordinate(w.getX()),(int)s.screenCoordinate(w.getY()),(int)s.screenCoordinate(w.getWidth()),(int)s.screenCoordinate(w.getHeight())));}
    public static boolean tick(int tick,Consumer<String> shot)throws Exception{
        if(tick>=245)return BackpackControlsProbe.tick(tick-245,shot);
        var mc=Minecraft.getInstance();
        if(tick==5){
            dragMetrics.clear();
            homeX=mc.player.getX();homeY=mc.player.getY();homeZ=mc.player.getZ();homeYaw=com.ultimate_kevin.mirror_moon_engine.mod.Mod.yaw;homePitch=com.ultimate_kevin.mirror_moon_engine.mod.Mod.pitch;
            saved=SkillCodec.GSON.fromJson(SkillCodec.GSON.toJson(HudSettings.get()),HudLayout.class);mc.setScreen(null);Jx3ScreenMovement.focusLost();
            var uuid=mc.player.getUUID();mc.getSingleplayerServer().execute(()->{
                var p=mc.getSingleplayerServer().getPlayerList().getPlayer(uuid);var runtime=RpgServer.get(p.server);
                var skill=runtime.library.get(LEARN);check(skill!=null,"Martial drag fixture missing");
                // Earlier checks may activate another heart; the drag fixture now requires its real heart.
                if(!skill.kungfu.required.isEmpty()){
                    var heart=runtime.library.get(skill.kungfu.required);check(heart!=null&&heart.kungfu.heart(),"Martial drag fixture heart missing");
                    var character=runtime.character(p);character.stats.level=Math.max(character.stats.level,heart.growth.minimumLevel);character.activeKungfu=skill.kungfu.required;
                    character.skillRanks.put(skill.kungfu.required,Math.max(1,character.skillRanks.getOrDefault(skill.kungfu.required,0)));
                }
                check(com.ultimate_kevin.mirror_moon_engine.rpg.runtime.SkillLearning.active(runtime.character(p),skill),"Server rejected drag fixture heart prerequisites");
                runtime.syncProgress(p);
                var storage=runtime.bags.get(p);storage.setItem(0,new ItemStack(Items.BOOK));storage.setItem(1,new ItemStack(Items.APPLE));var diamond=new ItemStack(Items.DIAMOND);diamond.setHoverName(Component.literal("背包验收物品"));storage.setItem(2,diamond);prepared=true;
            });
            up(true);
        }
        if(tick==10){mc.setScreen(new Jx3CharacterScreen(mc.player));measure();}
        if(tick==25){moved("Character window");shot.accept("jx3-feedback-character-movement.png");}
        if(tick==27){mc.setScreen(new Jx3TargetFaceScreen(null,new HudLayout()));}
        if(tick==30){measure();up(true);}
        if(tick==45){check(Math.hypot(mc.player.getX()-startX,mc.player.getZ()-startZ)<.03,"Settings allowed movement");up(false);mc.setScreen(null);check(prepared,"Bag fixture not prepared");mc.setScreen(new InventoryScreen(mc.player));}
        if(tick==60){bag();measure();up(true);}
        if(tick==75){moved("Backpack window");click(bag().searchHit());key(GLFW.GLFW_KEY_B,GLFW.GLFW_PRESS);text("b");key(GLFW.GLFW_KEY_B,GLFW.GLFW_RELEASE);}
        if(tick==80){check(bag().searchText().equals("b")&&bag().textInputActive(),"Search click/native B input lost focus or closed bag");check(bag().matchesFilter(new ItemStack(Items.BOOK),bag().searchText(),0,0,0)&&!bag().matchesFilter(new ItemStack(Items.APPLE),bag().searchText(),0,0,0),"Actual typed search failed to filter book/apple");erase();text("  背包  ");}
        if(tick==85){var named=new ItemStack(Items.DIAMOND);named.setHoverName(Component.literal("背包验收物品"));check(bag().matchesFilter(named,bag().searchText(),0,0,0)&&!bag().matchesFilter(new ItemStack(Items.BOOK),bag().searchText(),0,0,0),"Native Chinese input/space normalization failed");shot.accept("jx3-feedback-backpack-search.png");}
        if(tick==88){measure();up(true);text("w");}
        if(tick==95){erase();var s=bag();var slot=s.getMenu().slots.get(0);click(new Jx3Layout.Rect((int)s.screenCoordinate(s.getGuiLeft()+slot.x),(int)s.screenCoordinate(s.getGuiTop()+slot.y),(int)s.screenCoordinate(16),(int)s.screenCoordinate(16)));pointer(s.screenCoordinate(s.getGuiLeft()+slot.x+35),s.screenCoordinate(s.getGuiTop()+slot.y+38));}
        if(tick==97){check(bag().getMenu().getCarried().is(Items.BOOK),"Native backpack drag did not pick up the real book");shot.accept("jx3-feedback-backpack-item-drag.png");}
        if(tick==99){var s=bag();var slot=s.getMenu().slots.get(0);click(new Jx3Layout.Rect((int)s.screenCoordinate(s.getGuiLeft()+slot.x),(int)s.screenCoordinate(s.getGuiTop()+slot.y),(int)s.screenCoordinate(16),(int)s.screenCoordinate(16)));}
        if(tick==100){check(Math.hypot(mc.player.getX()-startX,mc.player.getZ()-startZ)<.03,"Typing W started movement");up(false);mc.screen.onClose();mc.setScreen(SkillBookScreen.create(LEARN));}
        if(tick==110){measure();up(true);}
        if(tick==125){moved("Martial window");var skill=RpgClient.LIBRARY.get(LEARN);check(skill!=null&&SkillBookScreen.rank(skill)>0&&SkillBookScreen.active(skill),"Martial drag fixture is not learned and active");var s=(Jx3SkillScreen)mc.screen;var r=s.skillHit(LEARN);dragX=r.x()+r.width()/2d;dragY=r.y()+r.height()/2d;iconWidth=r.width();pointer(dragX,dragY);mouse(GLFW.GLFW_PRESS);check(s.draggedIconSize()>0,"Native martial press did not begin drag");pointer(dragX+12,dragY+12);}
        if(tick==130){var s=(Jx3SkillScreen)mc.screen;check(Math.abs(s.draggedIconSize()*s.uiViewport().scale()-iconWidth)<=1,"Martial drag changed icon size");shot.accept("jx3-feedback-martial-drag.png");}
        if(tick==135){pointer(dragX,dragY);mouse(GLFW.GLFW_RELEASE);mc.screen.onClose();mc.setScreen(new Jx3MiddleMapScreen());HudSettings.get().mapOpacity=255;}
        if(tick==140){shot.accept("jx3-feedback-map-opacity-full.png");}
        if(tick==142){var r=((Jx3MiddleMapScreen)mc.screen).opacityHit();pointer(r.x()+4+(r.width()-8)*.25,r.y()+r.height()/2d);mouse(GLFW.GLFW_PRESS);mouse(GLFW.GLFW_RELEASE);opacity=HudSettings.get().mapOpacity;check(opacity>=50&&opacity<=80,"Map opacity slider missed native click: "+opacity);check(Files.readString(WorkshopFiles.ROOT.resolve("hud-layout.json")).contains("\"mapOpacity\": "+opacity),"Map opacity was not saved");measure();up(true);}
        if(tick==155){moved("Map window");shot.accept("jx3-feedback-map-opacity-quarter.png");}
        if(tick==160){mc.screen.onClose();mc.setScreen(new Jx3MiddleMapScreen());check(HudSettings.get().mapOpacity==opacity,"Map reopen lost opacity");}
        if(tick==163){mc.player.setPos(homeX,homeY,homeZ);com.ultimate_kevin.mirror_moon_engine.mod.Mod.yaw=homeYaw;com.ultimate_kevin.mirror_moon_engine.mod.Mod.pitch=homePitch;var uuid=mc.player.getUUID();mc.getSingleplayerServer().execute(()->{var p=mc.getSingleplayerServer().getPlayerList().getPlayer(uuid);p.teleportTo(homeX,homeY,homeZ);});}
        if(tick==165){mc.screen.onClose();mc.setScreen(new Jx3TargetFaceScreen(null,HudSettings.get()));button("角度");}
        if(tick==170){button("180°");button("确定");check(HudSettings.get().targetFacingAngle==180,"Facing settings did not apply 180 degrees");HudSettings.get().targetFacingOther=true;HudSettings.get().targetFacingEnemy=true;HudSettings.get().targetFacingHollow=false;HudSettings.get().targetFacingAlpha=255;HudSettings.get().targetFacingScale=1;HudSettings.get().targetLine=true;}
        if(tick==180){check(Jx3FacingRenderer.renderedAngle()==180&&Jx3FacingRenderer.lastDrawnLayers()==4,"180-degree facing did not render four layers");shot.accept("jx3-feedback-facing-180.png");}
        if(tick==185){HudSettings.get().targetFacingHollow=true;}
        if(tick==190){check(Jx3FacingRenderer.renderedAngle()==180&&Jx3FacingRenderer.lastDrawnLayers()==4,"180-degree hollow facing missing");shot.accept("jx3-feedback-facing-180-hollow.png");}
        if(tick==195){
            HudSettings.get().actionBarLocked=false;mc.options.guiScale().set(2);mc.resizeDisplay();
            // This is a drag probe for the visible page, independent of previous test-world loadouts.
            int source=Jx3ActionBars.offset(HudSettings.get(),HudLayout.Part.PRIMARY);var uuid=mc.player.getUUID();
            mc.getSingleplayerServer().submit(()->{
                var p=mc.getSingleplayerServer().getPlayerList().getPlayer(uuid);var runtime=RpgServer.get(p.server);
                check(SkillLearning.active(runtime.character(p),runtime.library.get(LEARN)),"Visible-page drag fixture is not active");
                runtime.character(p).loadout.set(source,LEARN);runtime.syncProgress(p);return null;
            }).get();
        }
        if(tick==200||tick==225){
            var r=Jx3Hud.slotRectangle(HudSettings.get(),HudLayout.Part.PRIMARY,0,mc.getWindow().getGuiScaledWidth(),mc.getWindow().getGuiScaledHeight());
            int visibleSlot=Jx3ActionBars.offset(HudSettings.get(),HudLayout.Part.PRIMARY);
            check(RpgClient.slot(visibleSlot)!=null,"Existing visible action bar skill missing");dragX=r.x()+r.width()/2d;dragY=r.y()+r.height()/2d;iconWidth=22*r.scale();pointer(dragX,dragY);mouse(GLFW.GLFW_PRESS);pointer(dragX+6*mc.getWindow().getGuiScaledWidth()/mc.getWindow().getScreenWidth(),dragY);var f=Jx3ActionBarDragging.class.getDeclaredField("source");f.setAccessible(true);int actualSlot=f.getInt(null);var m=Jx3ActionBarDragging.class.getDeclaredField("moved");m.setAccessible(true);
            dragMetrics.add(java.util.Map.of("guiScale",mc.options.guiScale().get(),"page",HudSettings.get().actionBarPage,"visibleSlot",visibleSlot,"actualSource",actualSlot,"moved",m.getBoolean(null),"expectedIconWidth",iconWidth,"previewIconWidth",Jx3ActionBarDragging.previewBounds(mc).width()));
            Files.writeString(mc.gameDirectory.toPath().toAbsolutePath().normalize().getParent().resolve("build/ui-port/feedback-drag-native-metrics.json"),SkillCodec.GSON.toJson(dragMetrics));
            check(actualSlot==visibleSlot,"Native action-bar press did not begin visible-page drag: expected="+visibleSlot+" actual="+actualSlot);check(m.getBoolean(null),"Native mouse move did not begin drag preview");check(Math.abs(Jx3ActionBarDragging.previewBounds(mc).width()-iconWidth)<=1,"Action bar drag changed icon size");
        }
        if(tick==205||tick==230){shot.accept("jx3-feedback-action-drag-gui"+mc.options.guiScale().get()+".png");}
        if(tick==210||tick==235){mouse(GLFW.GLFW_RELEASE);if(tick==210){mc.options.guiScale().set(4);mc.resizeDisplay();}}
        if(tick==240){
            Jx3ScreenMovement.focusLost();mc.setScreen(null);Jx3ActionBarDragging.cancel();HudSettings.set(saved);HudSettings.save();
            check(mc.options.keyUp.getKeyConflictContext()!=net.minecraftforge.client.settings.KeyConflictContext.UNIVERSAL,"Movement context not restored");
            Files.writeString(mc.gameDirectory.toPath().toAbsolutePath().normalize().getParent().resolve("build/jx3-feedback-client-result.txt"),"PASS\nNormal keyboard/character/mouse callbacks: held movement survives character open; character, real bag, martial and map windows permit movement and server ticks; settings block movement; clicked search accepts B and Chinese, normalizes surrounding spaces, filters items, and typing W does not move; martial/action-bar drag sizes stable at GUI2/GUI4; map opacity native slider saves/reopens; 180-degree solid/hollow four-layer facing renders with optional line retained. Physical hardware input and original 180-degree FX fidelity are not claimed.\n");return false;
        }
        return false;
    }

    private static final class BackpackControlsProbe {
        private static HudLayout originalHud;
        private static int originalGui;
        private static volatile boolean ready;
        private static String subLabel;
        private static final java.util.List<java.util.Map<String,Object>> metrics=new java.util.ArrayList<>();
        private static Jx3BackpackScreen.ControlPaint painted(String section,String label) {
            return bag().controlPaints().stream().filter(p->p.control().equals(section)&&(label==null||p.label().equals(label)))
                    .findFirst().orElseThrow(()->new IllegalStateException("Missing actual control paint: "+section+" "+label));
        }
        private static void close(double actual,double expected,String name){check(Math.abs(actual-expected)<.0001,name+": "+actual+" != "+expected);}
        private static void clickBox(Jx3ControlLayout.Box bounds) {
            var screen=bag();pointer(screen.screenCoordinate(bounds.x()+bounds.width()*.5),screen.screenCoordinate(bounds.y()+bounds.height()*.5));
            mouse(GLFW.GLFW_PRESS);mouse(GLFW.GLFW_RELEASE);
        }
        private static void hover(Jx3ControlLayout.Box bounds) {
            var screen=bag();pointer(screen.screenCoordinate(bounds.x()+bounds.width()*.5),screen.screenCoordinate(bounds.y()+bounds.height()*.5));
        }
        private static void verify(String stage)throws Exception {
            var screen=bag();var main=screen.controlPaints().stream().filter(p->p.control().equals("CheckBox_FilterMain")).toList();
            check(main.size()==1+Jx3UiSkin.bagFilters().stream().filter(f->f.subcategory()==0).count(),"Original main category count changed");
            double x=screen.getGuiLeft()+30;
            for(var tab:main) {
                double advance=Jx3UiSkin.font(18).getSplitter().stringWidth(tab.label());
                check(tab.fontScheme()==18,"Category did not use original FontScheme18");
                close(tab.bounds().x(),x,"Category float position");close(tab.bounds().width(),advance+10,"Category stretch width");
                close(tab.bounds().height(),Jx3UiSkin.fontHeight(18)+5.5,"Category stretch height");
                close(tab.text().x(),tab.bounds().x()+3.5,"Original category text X");close(tab.text().y(),tab.bounds().y()+3,"Original category text Y");
                close(tab.text().width(),advance,"Original AutoSize text width");close(tab.text().height(),Jx3UiSkin.fontHeight(18),"Original AutoSize text height");
                close(tab.image().x(),tab.bounds().x()-.5,"Original checkbox image X");close(tab.image().y(),tab.bounds().y()+5.5,"Original checkbox image Y");
                close(tab.image().width(),25,"Original checkbox image width");close(tab.image().height(),9.5,"Original checkbox image height");x+=advance+10;
            }
            for(var sub:screen.controlPaints().stream().filter(p->p.control().equals("CheckBox_FilterSub")).toList()) {
                close(sub.image().y(),sub.bounds().y()+8,"Original subfilter highlight Y");close(sub.image().height(),7.5,"Original subfilter highlight height");
                close(sub.text().x(),sub.bounds().x()+4,"Original subfilter icon X");close(sub.text().y(),sub.bounds().y()+3,"Original subfilter icon Y");
                close(sub.text().width(),12,"Original subfilter icon width");
            }
            var selector=painted("Wnd_Selector",null);check(selector.fontScheme()==329,"Original selector font missing");
            close(selector.text().x(),selector.bounds().x()+1.5,"Original selector text X");close(selector.text().y(),selector.bounds().y()+1,"Original selector text Y");
            close(selector.text().width(),68.5,"Original selector clip width");close(selector.image().x(),selector.bounds().x()+68.5,"Original selector arrow X");
            close(selector.image().y(),selector.bounds().y()+1.5,"Original selector arrow Y");
            close(painted("Image_Bg_Title",null).image().height(),16.5,"Original title odd height");
            close(painted("Image_TextureL",null).image().height(),16.5,"Original texture odd height");
            close(painted("Image_HBg_Ornament",null).image().width(),72.5,"Original ornament odd width");
            var line=painted("Image_Line",null).image();var subLine=painted("Image_Line_1",null).image();
            close(line.width()-subLine.width(),84,"Original ordinary-bag subfilter exclusion");close(subLine.height(),15.5,"Original subfilter line odd height");
            for(String button:java.util.List.of("Btn_CU","Btn_Split","Btn_Stack","Btn_Lock")) {
                var paint=painted(button,null);check(paint.fontScheme()==18&&!paint.textSection().isEmpty(),"Footer bypassed original Text child");
                close(paint.text().x(),paint.bounds().x(),"Original footer text origin");close(paint.text().height(),14,"Original footer text height");
            }
            close(painted("Btn_CU",null).bounds().x(),screen.getGuiLeft()+31.5,"Original footer container half-pixel position");
            close(painted("Btn_Stack",null).bounds().x()-painted("Btn_CU",null).bounds().x(),48,"Original footer child interval");
            metrics.add(java.util.Map.of("stage",stage,"guiScale",Minecraft.getInstance().options.guiScale().get(),"uiScale",HudSettings.get().uiScale,"painted",screen.controlPaints()));
            Files.writeString(Minecraft.getInstance().gameDirectory.toPath().toAbsolutePath().normalize().getParent().resolve("build/ui-port/backpack-control-native-metrics.json"),SkillCodec.GSON.toJson(metrics));
        }
        private static boolean tick(int tick,Consumer<String> shot)throws Exception {
            var mc=Minecraft.getInstance();
            if(tick==0) {
                originalGui=mc.options.guiScale().get();originalHud=SkillCodec.GSON.fromJson(SkillCodec.GSON.toJson(HudSettings.get()),HudLayout.class);metrics.clear();ready=false;
                mc.getSingleplayerServer().execute(()->{var p=mc.getSingleplayerServer().getPlayerList().getPlayer(mc.player.getUUID());var storage=RpgServer.get(p.server).bags.get(p);
                    storage.setItem(0,new ItemStack(Items.BOOK));storage.setItem(1,new ItemStack(Items.APPLE));storage.setItem(2,new ItemStack(Items.IRON_SWORD));ready=true;});
            }
            if(tick==5){HudSettings.get().uiScale=.75;mc.options.guiScale().set(2);mc.resizeDisplay();mc.setScreen(new InventoryScreen(mc.player));}
            if(tick==25){check(ready,"Control fixtures not prepared");verify("all-075-gui2");shot.accept("jx3-backpack-controls-all-075-gui2.png");}
            if(tick==30)clickBox(painted("CheckBox_FilterMain","装备").bounds());
            if(tick==40){check(painted("CheckBox_FilterMain","装备").state().startsWith("checked"),"Category click missed original bounds");check(bag().matches(new ItemStack(Items.IRON_SWORD))&&!bag().matches(new ItemStack(Items.APPLE)),"Actual category selection did not filter inventory");verify("equipment-gui2");shot.accept("jx3-backpack-controls-equipment-gui2.png");}
            if(tick==45){subLabel=Jx3UiSkin.bagFilters().stream().filter(f->f.category()==2&&f.subcategory()==1).findFirst().orElseThrow().label();clickBox(painted("CheckBox_FilterSub",subLabel).bounds());}
            if(tick==55){check(painted("CheckBox_FilterSub",subLabel).state().equals("checked"),"Subcategory click missed original bounds");verify("subfilter-gui2");shot.accept("jx3-backpack-controls-subfilter-gui2.png");}
            if(tick==60)clickBox(painted("Wnd_Selector",null).bounds());
            if(tick==70){check(bag().popupGeometry()!=null,"Original selector did not open filter menu");click(bag().popupItemHit(0));}
            if(tick==85){check(painted("Wnd_Selector",null).label().equals("可交易"),"Actual filter selection not reflected in original title");verify("trade-gui2");shot.accept("jx3-backpack-controls-selector-clear-gui2.png");}
            if(tick==90)clickBox(painted("Btn_ClearFilter",null).bounds());
            if(tick==100){check(painted("Wnd_Selector",null).label().equals("筛选")&&bag().popupGeometry()==null,"Clear child was intercepted by selector parent");check(bag().controlPaints().stream().noneMatch(p->p.control().equals("Btn_ClearFilter")),"Clear child remained after reset");}
            if(tick==105)hover(painted("Btn_CU",null).bounds());
            if(tick==110){check(painted("Btn_CU",null).state().equals("hover"),"Footer hover missed source Text bounds");verify("footer-hover-gui2");shot.accept("jx3-backpack-controls-footer-hover-gui2.png");}
            if(tick==115)clickBox(painted("Btn_Split",null).bounds());
            if(tick==125)check(painted("Btn_Split",null).state().equals("pressed"),"Split state did not use original control");
            if(tick==130)clickBox(painted("Btn_Split",null).bounds());
            if(tick==140){HudSettings.get().uiScale=1.25;mc.options.guiScale().set(4);mc.resizeDisplay();}
            if(tick==155){verify("equipment-125-gui4");shot.accept("jx3-backpack-controls-equipment-125-gui4.png");}
            if(tick==160)hover(painted("CheckBox_FilterMain","消耗品").bounds());
            if(tick==170){verify("wide-category-hover-gui4");shot.accept("jx3-backpack-controls-wide-category-hover-gui4.png");}
            if(tick==175)clickBox(painted("CheckBox_FilterMain","消耗品").bounds());
            if(tick==185){check(bag().matches(new ItemStack(Items.APPLE))&&!bag().matches(new ItemStack(Items.IRON_SWORD)),"GUI4 original category hit did not filter inventory");verify("consumables-gui4");shot.accept("jx3-backpack-controls-consumables-gui4.png");}
            if(tick==205){mc.screen.onClose();HudSettings.set(originalHud);HudSettings.save();mc.options.guiScale().set(originalGui);mc.resizeDisplay();
                var result=mc.gameDirectory.toPath().toAbsolutePath().normalize().getParent().resolve("build/jx3-feedback-client-result.txt");
                Files.writeString(result,Files.readString(result)+"Original backpack Text AutoSize, checkbox stretch/floating flow, fixed image offsets, selector clipping/clear child and footer Text states pass at UI0.75/GUI2 and1.25/GUI4 through actual callbacks. Full UI and physical hardware/IME remain pending.\n");return true;}
            return false;
        }
    }
}
