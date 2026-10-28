package com.ultimate_kevin.mirror_moon_engine.rpg.client;

import com.ultimate_kevin.mirror_moon_engine.rpg.model.SkillCodec;
import com.ultimate_kevin.mirror_moon_engine.rpg.runtime.RpgServer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.lwjgl.glfw.GLFW;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.function.Consumer;

/** Opt-in native-client exercise in a disposable world; excluded from release jars. */
@net.minecraftforge.fml.common.Mod.EventBusSubscriber(modid=com.ultimate_kevin.mirror_moon_engine.MirrorMoonEngine.MOD_ID,value=net.minecraftforge.api.distmarker.Dist.CLIENT)
public final class Jx3BackpackValidation {
    private static int[][] nativeSlots;
    private static double savedX,savedY;
    private static boolean restartVerified;
    private static int castSlot=-1;
    private static double castX,castY;
    private static boolean tooltipFontVerified,tooltipBackgroundVerified;
    private static volatile boolean serverInventoryVerified;
    private static volatile boolean serverEquipmentVerified;
    private static final java.util.Set<String> suppressedOverlays=new java.util.HashSet<>();
    private static Path bookmark() {return result().resolveSibling("jx3-backpack-restart-bookmark.json");}
    @net.minecraftforge.eventbus.api.SubscribeEvent(receiveCanceled=true,priority=net.minecraftforge.eventbus.api.EventPriority.LOWEST)
    public static void overlays(net.minecraftforge.client.event.RenderGuiOverlayEvent.Pre event) {
        if("jx3".equals(System.getProperty("mirrorMoon.forms"))&&event.isCanceled())suppressedOverlays.add(event.getOverlay().id().toString());
    }
    @net.minecraftforge.eventbus.api.SubscribeEvent(priority=net.minecraftforge.eventbus.api.EventPriority.LOWEST)
    public static void tooltip(net.minecraftforge.client.event.RenderTooltipEvent.Pre event) {
        if("jx3".equals(System.getProperty("mirrorMoon.forms"))&&event.getItemStack().is(Items.DIAMOND))
            tooltipFontVerified=event.getFont()==(Jx3UiSkin.has("tip/image_bg")?Jx3UiSkin.font(0):Jx3UiSkin.backpackFont(Minecraft.getInstance().font));
    }
    @net.minecraftforge.eventbus.api.SubscribeEvent(priority=net.minecraftforge.eventbus.api.EventPriority.LOWEST)
    public static void tooltipColors(net.minecraftforge.client.event.RenderTooltipEvent.Color event) {
        if("jx3".equals(System.getProperty("mirrorMoon.forms"))&&event.getItemStack().is(Items.DIAMOND))
            tooltipBackgroundVerified=event.getBackgroundStart()==0&&event.getBorderStart()==0&&event.getBorderEnd()==0;
    }
    private static Path result() {return Minecraft.getInstance().gameDirectory.toPath().toAbsolutePath().normalize().getParent().resolve("build/jx3-backpack-client-result.txt");}
    private static void check(boolean value,String message) {if(!value)throw new IllegalStateException(message);}
    private static Jx3BackpackScreen screen() {
        check(Minecraft.getInstance().screen instanceof Jx3BackpackScreen,"Original backpack screen was not opened");
        return (Jx3BackpackScreen)Minecraft.getInstance().screen;
    }
    private static EditBox search() {return screen().children().stream().filter(c->c instanceof EditBox).map(c->(EditBox)c).findFirst().orElseThrow();}
    private static void click(double x,double y) {var s=screen();s.mouseClicked(s.screenCoordinate(x),s.screenCoordinate(y),0);s.mouseReleased(s.screenCoordinate(x),s.screenCoordinate(y),0);}
    private static void press(String label) {
        var button=screen().children().stream().filter(c->c instanceof Button b&&b.getMessage().getString().equals(label)).map(c->(Button)c).findFirst().orElseThrow();
        check(button.active,"Button disabled: "+label);click(button.getX()+button.getWidth()/2d,button.getY()+button.getHeight()/2d);
    }
    private static void slot(int index) {
        var mc=Minecraft.getInstance();var s=screen();
        var item=s.getMenu().slots.stream().filter(v->v.container==mc.player.getInventory()&&v.getContainerSlot()==index).findFirst().orElseThrow();
        click(s.getGuiLeft()+item.x+8,s.getGuiTop()+item.y+8);
    }
    private static void hover(int index) {
        var mc=Minecraft.getInstance();var s=screen();
        var item=s.getMenu().slots.stream().filter(v->v.container==mc.player.getInventory()&&v.getContainerSlot()==index).findFirst().orElseThrow();
        double x=s.screenCoordinate(s.getGuiLeft()+item.x+8)*mc.getWindow().getScreenWidth()/(double)mc.getWindow().getGuiScaledWidth();
        double y=s.screenCoordinate(s.getGuiTop()+item.y+8)*mc.getWindow().getScreenHeight()/(double)mc.getWindow().getGuiScaledHeight();
        GLFW.glfwSetCursorPos(mc.getWindow().getWindow(),x,y);
        ((com.ultimate_kevin.mirror_moon_engine.mixin.MouseInputAccessor)mc.mouseHandler).mirrorMoon$onMove(mc.getWindow().getWindow(),x,y);
    }
    private static void contained() {
        var s=screen();check(s.getGuiLeft()>=0&&s.getGuiTop()>=0&&s.getGuiLeft()+s.getXSize()<=s.width&&s.getGuiTop()+s.getYSize()<=s.height,"Backpack clipped after resize");
    }
    private static int diamonds() {return Minecraft.getInstance().player.getInventory().items.stream().filter(v->v.is(Items.DIAMOND)).mapToInt(ItemStack::getCount).sum();}
    private static Jx3CharacterScreen character() {
        check(Minecraft.getInstance().screen instanceof Jx3CharacterScreen,"Original character opening hook was not used");
        return (Jx3CharacterScreen)Minecraft.getInstance().screen;
    }
    private static void equipmentClick(int slot) {
        var s=character();var item=s.getMenu().slots.get(slot);
        double x=s.getGuiLeft()+item.x+8,y=s.getGuiTop()+item.y+8;
        s.mouseClicked(s.screenCoordinate(x),s.screenCoordinate(y),0);s.mouseReleased(s.screenCoordinate(x),s.screenCoordinate(y),0);
    }
    private static void characterContained(){var s=character();check(s.getGuiLeft()>=0&&s.getGuiTop()>=0&&s.getGuiLeft()+s.getXSize()<=s.width&&s.getGuiTop()+s.getYSize()<=s.height,"Original character windows clipped after resize");}

    public static boolean tick(int tick,Consumer<String> shot) throws Exception {
        var mc=Minecraft.getInstance();
        if(tick==15){
            if(Boolean.getBoolean("mirrorMoon.jx3Physical"))mc.getWindow().setTitle("镜月 · 剑网三 UI 实测（独立测试存档）");
            Files.deleteIfExists(result());
            mc.getToasts().clear();
            if(Files.isRegularFile(bookmark())) {
                var previous=SkillCodec.GSON.fromJson(Files.readString(bookmark()),com.google.gson.JsonObject.class);
                check(previous.get("process").getAsLong()!=ProcessHandle.current().pid(),"Restart check reused the same application process");
                check(HudSettings.get().backpackX==previous.get("x").getAsDouble()&&HudSettings.get().backpackY==previous.get("y").getAsDouble(),"A full application restart lost saved position");
                restartVerified=true;
            }
            var uuid=mc.player.getUUID();mc.getSingleplayerServer().execute(()->{
                var p=mc.getSingleplayerServer().getPlayerList().getPlayer(uuid);var r=RpgServer.get(p.server);
                r.character(p).lockedInventory.clear();r.grantCurrency(p,234567-r.character(p).copper);
                p.getInventory().clearContent();p.getInventory().setItem(0,new ItemStack(Items.IRON_SWORD));
                p.getInventory().setItem(9,new ItemStack(Items.DIAMOND,23));p.getInventory().setItem(11,new ItemStack(Items.DIAMOND,13));
                p.getInventory().setItem(12,new ItemStack(Items.APPLE,12));p.getInventory().setItem(19,new ItemStack(Items.IRON_CHESTPLATE));
                p.inventoryMenu.broadcastChanges();
            });
            nativeSlots=new int[mc.player.inventoryMenu.slots.size()][2];
            for(int i=0;i<nativeSlots.length;i++){nativeSlots[i][0]=mc.player.inventoryMenu.slots.get(i).x;nativeSlots[i][1]=mc.player.inventoryMenu.slots.get(i).y;}
        }
        if(tick==45){mc.getToasts().clear();mc.setScreen(new InventoryScreen(mc.player));contained();check(diamonds()==36,"Fixture did not synchronize");}
        if(tick==55){
            var field=search();click(field.getX()+3,field.getY()+3);screen().charTyped('钻',0);screen().charTyped('石',0);
            check(field.getValue().equals("钻石"),"Chinese input did not reach native EditBox");
            check(screen().matches(mc.player.getInventory().getItem(9)),"Chinese search did not match the real item name: "+mc.player.getInventory().getItem(9).getHoverName().getString()+"; locale="+mc.options.languageCode);
            check(screen().keyPressed(GLFW.GLFW_KEY_E,0,0),"Search key was not consumed");check(mc.screen instanceof Jx3BackpackScreen,"Search E closed inventory");
            shot.accept("jx3-chinese-search.png");
        }
        if(tick==65){search().setValue("");search().setFocused(false);}
        if(tick==75){hover(9);com.mojang.logging.LogUtils.getLogger().info("JX3 tooltip input: screen={}x{}, GUI={}x{}, scale={}, cursor={}x{}",mc.getWindow().getScreenWidth(),mc.getWindow().getScreenHeight(),mc.getWindow().getGuiScaledWidth(),mc.getWindow().getGuiScaledHeight(),mc.getWindow().getGuiScale(),mc.mouseHandler.xpos(),mc.mouseHandler.ypos());shot.accept("jx3-original-tooltip.png");}
        if(tick==85){check(tooltipFontVerified&&tooltipBackgroundVerified,"Original tooltip was not actually rendered: font="+tooltipFontVerified+", background="+tooltipBackgroundVerified);}
        if(tick==86||tick==88){
            var s=screen();var item=s.getMenu().slots.stream().filter(v->v.container==mc.player.getInventory()&&v.getContainerSlot()==9).findFirst().orElseThrow();
            click(s.getGuiLeft()+item.x-1,s.getGuiTop()+item.y-1);
        }
        if(tick==89){check(screen().getMenu().getCarried().isEmpty()&&diamonds()==36,"Rapid original slot border clicks triggered native collect-all or failed pickup/place: inventory="+diamonds()+", carried="+screen().getMenu().getCarried());}
        if(tick==90){GLFW.glfwSetWindowSize(mc.getWindow().getWindow(),960,600);}
        if(tick==110){contained();shot.accept("jx3-backpack-960x600.png");press("锁定");slot(9);}
        if(tick==130){press("整理");}
        if(tick==145){check(mc.player.getInventory().getItem(9).getCount()==23,"Sort moved the locked stack");slot(9);}
        if(tick==165){press("锁定");press("堆叠");}
        if(tick==185){
            check(diamonds()==36,"Stack lost items");int stacks=0;for(int i=9;i<36;i++)if(mc.player.getInventory().getItem(i).is(Items.DIAMOND))stacks++;
            check(stacks==1,"Stack action did not merge");press("拆分");
            for(int i=9;i<36;i++)if(mc.player.getInventory().getItem(i).is(Items.DIAMOND)){slot(i);break;}
        }
        if(tick==205){check(screen().getMenu().getCarried().getCount()==18,"Split did not pick up half");shot.accept("jx3-split-18.png");press("拆分");}
        if(tick==190){check(screen().quantityInput()!=null&&screen().quantityInput().getValue().equals("18"),"Original quantity dialog/default did not open");shot.accept("jx3-original-quantity-dialog.png");}
        if(tick==195){screen().keyPressed(GLFW.GLFW_KEY_ENTER,0,0);}
        if(tick==220){for(int i=9;i<36;i++)if(mc.player.getInventory().getItem(i).isEmpty()){slot(i);break;}}
        if(tick==240){check(screen().getMenu().getCarried().isEmpty()&&diamonds()==36,"Split placement failed conservation");press("整理");}
        if(tick==260){
            var s=screen();double x=s.getGuiLeft()+135,y=s.getGuiTop()+7;
            check(s.mouseClicked(s.screenCoordinate(x),s.screenCoordinate(y),0),"Title drag did not start");s.mouseDragged(s.screenCoordinate(x-45),s.screenCoordinate(y+20),0,s.screenCoordinate(-45),s.screenCoordinate(20));s.mouseReleased(s.screenCoordinate(x-45),s.screenCoordinate(y+20),0);
            savedX=HudSettings.get().backpackX;savedY=HudSettings.get().backpackY;contained();shot.accept("jx3-backpack-dragged.png");
        }
        if(tick==280){
            mc.setScreen(null);
            for(int i=0;i<nativeSlots.length;i++)check(mc.player.inventoryMenu.slots.get(i).x==nativeSlots[i][0]&&mc.player.inventoryMenu.slots.get(i).y==nativeSlots[i][1],"Native slot coordinates were not restored");
        }
        if(tick==300){mc.setScreen(new InventoryScreen(mc.player));contained();check(HudSettings.get().backpackX==savedX&&HudSettings.get().backpackY==savedY,"Reopening lost position");}
        if(tick==320){mc.options.guiScale().set(4);GLFW.glfwSetWindowSize(mc.getWindow().getWindow(),1260,720);mc.resizeDisplay();}
        if(tick==340){contained();press("整理");shot.accept("jx3-backpack-1260x720-scale4.png");}
        if(tick==360){
            var disk=SkillCodec.GSON.fromJson(Files.readString(WorkshopFiles.ROOT.resolve("hud-layout.json")),com.ultimate_kevin.mirror_moon_engine.rpg.model.HudLayout.class);
            disk.validate();check(disk.backpackX==savedX&&disk.backpackY==savedY,"Saved layout on disk did not match");
            check(diamonds()==36,"Final inventory count changed");check(RpgClient.state.get("copper").getAsLong()==234567,"Currency was not the real server balance");
            hover(9);shot.accept("jx3-backpack-final.png");
        }
        if(tick==380){
            var close=screen().children().stream().filter(c->c instanceof Button b&&b.getMessage().getString().isEmpty()).map(c->(Button)c).max(java.util.Comparator.comparingInt(Button::getX)).orElseThrow();
            click(close.getX()+5,close.getY()+5);check(mc.screen==null,"Original close control failed");
            var position=new com.google.gson.JsonObject();position.addProperty("x",savedX);position.addProperty("y",savedY);position.addProperty("process",ProcessHandle.current().pid());
            Files.writeString(bookmark(),SkillCodec.GSON.toJson(position));
        }
        if(tick==261){press("拆分");for(int i=9;i<36;i++)if(mc.player.getInventory().getItem(i).is(Items.DIAMOND)){slot(i);break;}}
        if(tick==265){check(screen().quantityInput()!=null,"Requested quantity dialog did not open");screen().keyPressed(GLFW.GLFW_KEY_BACKSPACE,0,0);screen().keyPressed(GLFW.GLFW_KEY_BACKSPACE,0,0);screen().charTyped('7',0);check(screen().quantityInput().getValue().equals("7"),"Quantity input did not accept seven");screen().keyPressed(GLFW.GLFW_KEY_ENTER,0,0);}
        if(tick==272){check(screen().getMenu().getCarried().getCount()==7&&diamonds()==29,"Requested seven did not reach the authoritative inventory transaction");}
        if(tick==275){press("拆分");for(int i=9;i<36;i++)if(mc.player.getInventory().getItem(i).isEmpty()){slot(i);break;}}
        if(tick==395){
            HudSettings.get().actionBarPage=1;
            check(Jx3UiSkin.hudReady(),"Original HUD resources did not load");
            for(String id:java.util.List.of("13","17","18","22","325","327"))check(Jx3UiSkin.has("icon/"+id),"Original DDS skill icon was not loaded: "+id);
            var dummy=mc.level.getEntitiesOfClass(net.minecraft.world.entity.Mob.class,mc.player.getBoundingBox().inflate(30)).stream().filter(e->e.getName().getString().equals("试招木人")).findFirst().orElseThrow();
            com.ultimate_kevin.mirror_moon_engine.mod.Mod.lockOnTarget=dummy;
            com.ultimate_kevin.mirror_moon_engine.rpg.network.RpgNetwork.CHANNEL.sendToServer(new com.ultimate_kevin.mirror_moon_engine.rpg.network.RpgNetwork.Watch(dummy.getId(),-1));
            for(var part:java.util.List.of(com.ultimate_kevin.mirror_moon_engine.rpg.model.HudLayout.Part.PRIMARY,com.ultimate_kevin.mirror_moon_engine.rpg.model.HudLayout.Part.SECONDARY)) {
                for(int i=0;i<Jx3ActionBars.count();i++){
                    var r=Jx3Hud.slotRectangle(HudSettings.get(),part,i,mc.getWindow().getGuiScaledWidth(),mc.getWindow().getGuiScaledHeight());
                    check(RpgHud.slotAt(HudSettings.get(),r.x()+r.width()/2d,r.y()+r.height()/2d,mc.getWindow().getGuiScaledWidth(),mc.getWindow().getGuiScaledHeight())==i+Jx3ActionBars.offset(HudSettings.get(),part),"Original skill slot hit position did not match rendering");
                }
            }
            mc.getToasts().clear();shot.accept("jx3-original-hud.png");
        }
        if(tick==405){
            for(int i=0;i<16;i++) {
                var skill=RpgClient.slot(i);
                if(skill!=null&&skill.targetMode!=com.ultimate_kevin.mirror_moon_engine.rpg.model.SkillDefinition.TargetMode.GROUND&&RpgHud.castReady(skill)&&RpgHud.hasCastResources(skill)){castSlot=i;break;}
            }
            check(castSlot>=0,"No actual equipped skill was ready for a HUD cast");
            var part=com.ultimate_kevin.mirror_moon_engine.rpg.model.HudLayout.Part.PRIMARY;
            var r=Jx3Hud.slotRectangle(HudSettings.get(),part,castSlot,mc.getWindow().getGuiScaledWidth(),mc.getWindow().getGuiScaledHeight());
            castX=r.x()+r.width()/2d;castY=r.y()+r.height()/2d;
            GLFW.glfwSetCursorPos(mc.getWindow().getWindow(),castX*mc.getWindow().getScreenWidth()/mc.getWindow().getGuiScaledWidth(),castY*mc.getWindow().getScreenHeight()/mc.getWindow().getGuiScaledHeight());
        }
        if(tick==410){
            // An unfocused native window can suppress OS cursor callbacks. Exercise
            // the same game callback explicitly; physical IME/input remains separate.
            ((com.ultimate_kevin.mirror_moon_engine.mixin.MouseInputAccessor)mc.mouseHandler).mirrorMoon$onMove(mc.getWindow().getWindow(),castX*mc.getWindow().getScreenWidth()/mc.getWindow().getGuiScaledWidth(),castY*mc.getWindow().getScreenHeight()/mc.getWindow().getGuiScaledHeight());
            double x=mc.mouseHandler.xpos()*mc.getWindow().getGuiScaledWidth()/mc.getWindow().getScreenWidth(),y=mc.mouseHandler.ypos()*mc.getWindow().getGuiScaledHeight()/mc.getWindow().getScreenHeight();
            check(RpgHud.slotAt(HudSettings.get(),x,y,mc.getWindow().getGuiScaledWidth(),mc.getWindow().getGuiScaledHeight())==castSlot,"Game input callback did not enter the original skill slot: "+x+","+y+" expected "+castX+","+castY);
            check(RpgHud.click(mc,0),"Original skill slot click did not dispatch");
        }
        if(tick==420){
            var status=RpgClient.state.getAsJsonArray("slots").get(castSlot).getAsJsonObject();
            check(status.get("cooldown").getAsDouble()>0||RpgClient.state.has("cast")&&RpgClient.state.getAsJsonObject("cast").has("total"),"Original HUD click did not receive a real server cast/cooldown acknowledgement: "+RpgClient.message);
            shot.accept("jx3-original-hud-cooldown.png");
        }
        if(tick==430){
            var uuid=mc.player.getUUID();mc.getSingleplayerServer().execute(()->{
                var player=mc.getSingleplayerServer().getPlayerList().getPlayer(uuid);
                serverInventoryVerified=player.getInventory().items.stream().filter(item->item.is(Items.DIAMOND)).mapToInt(ItemStack::getCount).sum()==36&&player.inventoryMenu.getCarried().isEmpty();
            });
        }
        if(tick==460){
            check(serverInventoryVerified,"Authoritative server inventory did not conserve all 36 diamonds");
            check(suppressedOverlays.contains("minecraft:hotbar")&&suppressedOverlays.contains("minecraft:player_health")&&suppressedOverlays.contains("minecraft:food_level"),"Native HUD overlays were still rendered: "+suppressedOverlays);
            Files.writeString(result(),"PASS\nOriginal resource pack; native inventory-opening hook; Chinese character input; search E; actually rendered original tooltip font/background; rapid border pickup/place without native collect-all; 960x600 and 1260x720/GUI-scale4; lock/sort/stack/split server acknowledgements; authoritative server conserved 36 diamonds; carried stack emptied; title drag; slot restoration; reopen position; disk settings; real currency; original HUD loaded; all 32 visible skill hit positions checked; actual native hotbar/health/food overlay events cancelled; game input callback skill click acknowledged by the server cast/cooldown.\nFull application restart persistence: "+(restartVerified?"PASS":"pending second run")+".\nStill pending: Windows physical mouse/IME composition, multiple clients, JX3 item double-click use/equip and original-game visual comparison.\n");
            // The backpack checkpoint remains on disk even if the next stage fails.
        }
        if(tick==470){
            var uuid=mc.player.getUUID();mc.getSingleplayerServer().execute(()->{
                var p=mc.getSingleplayerServer().getPlayerList().getPlayer(uuid);
                for(int i=0;i<36;i++)if(p.getInventory().getItem(i).is(Items.IRON_CHESTPLATE)){
                    p.setItemSlot(net.minecraft.world.entity.EquipmentSlot.CHEST,p.getInventory().getItem(i));p.getInventory().setItem(i,ItemStack.EMPTY);break;
                }
                p.inventoryMenu.broadcastChanges();
            });
        }
        if(tick==500){mc.setScreen(CharacterScreen.create());characterContained();check(mc.player.getItemBySlot(net.minecraft.world.entity.EquipmentSlot.CHEST).is(Items.IRON_CHESTPLATE),"Real armor fixture did not synchronize");}
        if(tick==510){shot.accept("jx3-character-equipment.png");}
        if(tick==515){equipmentClick(6);}
        if(tick==530){check(character().getMenu().getCarried().is(Items.IRON_CHESTPLATE)&&mc.player.getItemBySlot(net.minecraft.world.entity.EquipmentSlot.CHEST).isEmpty(),"Original chest slot did not remove real equipped armor");equipmentClick(6);}
        if(tick==550){check(character().getMenu().getCarried().isEmpty()&&mc.player.getItemBySlot(net.minecraft.world.entity.EquipmentSlot.CHEST).is(Items.IRON_CHESTPLATE),"Original chest slot did not re-equip armor");equipmentClick(36+mc.player.getInventory().selected);}
        if(tick==570){check(character().getMenu().getCarried().is(Items.IRON_SWORD),"Original weapon slot did not pick up the real main hand item");equipmentClick(6);}
        if(tick==590){check(character().getMenu().getCarried().is(Items.IRON_SWORD)&&mc.player.getItemBySlot(net.minecraft.world.entity.EquipmentSlot.CHEST).is(Items.IRON_CHESTPLATE),"Armor slot accepted an invalid sword or lost its real contents");equipmentClick(36+mc.player.getInventory().selected);}
        if(tick==610){check(character().getMenu().getCarried().isEmpty()&&mc.player.getMainHandItem().is(Items.IRON_SWORD),"Weapon return did not empty the carried stack");}
        if(tick==630){
            var s=character();var b=s.children().stream().filter(c->c instanceof Button button&&button.getMessage().getString().equals("详细")).map(c->(Button)c).findFirst().orElseThrow();
            s.mouseClicked(s.screenCoordinate(b.getX()+3),s.screenCoordinate(b.getY()+3),0);s.mouseReleased(s.screenCoordinate(b.getX()+3),s.screenCoordinate(b.getY()+3),0);characterContained();
        }
        if(tick==650){shot.accept("jx3-character-details.png");}
        if(tick==655){GLFW.glfwSetWindowSize(mc.getWindow().getWindow(),960,600);}
        if(tick==670){characterContained();shot.accept("jx3-character-960x600.png");}
        if(tick==675){var s=character();double x=s.getGuiLeft()+20,y=s.getGuiTop()+6;s.mouseClicked(s.screenCoordinate(x),s.screenCoordinate(y),0);s.mouseDragged(s.screenCoordinate(x+20),s.screenCoordinate(y+10),0,s.screenCoordinate(20),s.screenCoordinate(10));s.mouseReleased(s.screenCoordinate(x+20),s.screenCoordinate(y+10),0);}
        if(tick==690){GLFW.glfwSetWindowSize(mc.getWindow().getWindow(),1260,720);mc.options.guiScale().set(4);mc.resizeDisplay();}
        if(tick==710){characterContained();shot.accept("jx3-character-1260x720-scale4.png");}
        if(tick==720){check(character().keyPressed(GLFW.GLFW_KEY_C,0,0)&&mc.screen==null,"Original character C close action failed");}
        if(tick==730){mc.setScreen(CharacterScreen.create());characterContained();}
        if(tick==750){
            var uuid=mc.player.getUUID();mc.getSingleplayerServer().execute(()->{
                var p=mc.getSingleplayerServer().getPlayerList().getPlayer(uuid);
                int armor=p.getInventory().items.stream().filter(s->s.is(Items.IRON_CHESTPLATE)).mapToInt(ItemStack::getCount).sum()+p.getInventory().armor.stream().filter(s->s.is(Items.IRON_CHESTPLATE)).mapToInt(ItemStack::getCount).sum();
                int sword=p.getInventory().items.stream().filter(s->s.is(Items.IRON_SWORD)).mapToInt(ItemStack::getCount).sum();
                serverEquipmentVerified=armor==1&&sword==1&&p.inventoryMenu.getCarried().isEmpty();
            });
        }
        if(tick==780){
            check(serverEquipmentVerified&&diamonds()==36,"Authoritative character transactions duplicated/lost equipment or backpack items");
            var disk=SkillCodec.GSON.fromJson(Files.readString(WorkshopFiles.ROOT.resolve("hud-layout.json")),com.ultimate_kevin.mirror_moon_engine.rpg.model.HudLayout.class);
            check(disk.characterX==HudSettings.get().characterX&&disk.characterY==HudSettings.get().characterY,"Character drag position was not saved");
            mc.setScreen(null);
            for(int i=0;i<nativeSlots.length;i++)check(mc.player.inventoryMenu.slots.get(i).x==nativeSlots[i][0]&&mc.player.inventoryMenu.slots.get(i).y==nativeSlots[i][1],"Character close did not restore native slot coordinates");
            Files.writeString(result(),"\nOriginal character stage PASS: CharacterPanel/CharInfo/CharInfoMore assets/layouts; real armor remove/re-equip; reject sword in armor slot; actual main-hand pickup/return; server conserved exactly one sword and one chestplate; carried stack empty; attributes/details; 960x600 and 1260x720/GUI-scale4; title drag saved; C close; reopen; native slot restoration.\nStill pending: additional JX3 accessory/ranged equipment slots and full JX3 item use/double-click behavior.\n",java.nio.file.StandardOpenOption.APPEND);
            return false;
        }
        if(tick>=800)return Jx3SkillValidation.tick(tick,shot);
        return false;
    }
}
