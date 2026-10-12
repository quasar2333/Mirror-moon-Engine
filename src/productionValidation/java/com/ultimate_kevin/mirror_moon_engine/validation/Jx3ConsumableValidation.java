package com.ultimate_kevin.mirror_moon_engine.validation;

import com.ultimate_kevin.mirror_moon_engine.rpg.client.*;
import com.ultimate_kevin.mirror_moon_engine.rpg.runtime.RpgServer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.*;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.*;
import net.minecraft.world.item.alchemy.*;
import org.lwjgl.glfw.GLFW;
import java.nio.file.*;
import java.util.function.Consumer;

/** Separate test module: real Screen input, packets, items and native renderer. */
public final class Jx3ConsumableValidation {
    private static int step, since, started;
    private static volatile boolean prepared, conservation;
    private static boolean interrupted;
    private static boolean milkCaptured, smallResizeRequested;
    private static volatile int oldGroundBottles;
    private static volatile String failure = "";
    private static void check(boolean value, String message) { if (!value) throw new IllegalStateException(message); }
    private static boolean cast() {
        var value=RpgClient.state.getAsJsonObject("cast");
        return value!=null&&value.has("inventoryUse")&&value.get("inventoryUse").getAsBoolean();
    }
    private static void server(Consumer<ServerPlayer> operation) {
        var mc=Minecraft.getInstance();var uuid=mc.player.getUUID();
        mc.getSingleplayerServer().execute(()->{
            try { operation.accept(mc.getSingleplayerServer().getPlayerList().getPlayer(uuid)); }
            catch(Throwable error) { failure=error.toString(); }
        });
    }
    private static void use(int slot) {
        var mc=Minecraft.getInstance();
        if(!(mc.screen instanceof Jx3BackpackScreen))mc.setScreen(new InventoryScreen(mc.player));
        check(mc.screen instanceof Jx3BackpackScreen,"Native inventory hook did not open original bag");
        var screen=(Jx3BackpackScreen)mc.screen;
        var actual=screen.getMenu().slots.stream().filter(s->s.container==mc.player.getInventory()&&s.getContainerSlot()==slot).findFirst().orElseThrow();
        double x=screen.getGuiLeft()+actual.x+8,y=screen.getGuiTop()+actual.y+8;
        check(x>=0&&y>=0&&x<screen.width&&y<screen.height,"Actual consumable slot was outside the scaled window");
        screen.mouseClicked(x,y,1);screen.mouseReleased(x,y,1);
    }
    private static void next(int tick) { step++;since=tick; }
    private static boolean nativeBuff(String id, boolean negative) {
        var buffs=RpgClient.state.getAsJsonArray("buffs");
        if(buffs==null)return false;
        for(var element:buffs){var value=element.getAsJsonObject();
            if(value.has("nativeEffect")&&value.get("nativeEffect").getAsString().equals(id)
                    &&value.get("negative").getAsBoolean()==negative)return true;
        }
        return false;
    }
    public static boolean tick(int tick, Consumer<String> shot) throws Exception {
        var mc=Minecraft.getInstance();
        if(!failure.isEmpty())throw new IllegalStateException(failure);
        if(started==0){started=tick;since=tick;}
        check(tick-started<800,"Native food/drink validation timed out at step "+step);
        var inventory=mc.player.getInventory();
        switch(step) {
            case 0 -> {
                GLFW.glfwSetWindowSize(mc.getWindow().getWindow(),1260,720);mc.options.guiScale().set(3);mc.resizeDisplay();mc.setScreen(null);
                server(p->{
                    RpgServer.get(p.server).cancel(p,"重置独立测试");p.removeAllEffects();p.setNoGravity(true);p.setHealth(p.getMaxHealth());
                    p.getFoodData().setFoodLevel(10);p.getFoodData().setSaturation(0);p.getInventory().selected=0;
                    p.getInventory().setItem(0,new ItemStack(Items.IRON_SWORD));
                    p.getInventory().setItem(9,new ItemStack(Items.APPLE,3));
                    p.getInventory().setItem(10,PotionUtils.setPotion(new ItemStack(Items.POTION),Potions.SWIFTNESS));
                    p.getInventory().setItem(11,new ItemStack(Items.MILK_BUCKET));
                    p.inventoryMenu.broadcastChanges();prepared=true;
                });next(tick);
            }
            case 1 -> {
                if(prepared&&tick-since>10&&mc.getWindow().getScreenWidth()==1260&&mc.getWindow().getScreenHeight()==720
                        &&inventory.getItem(9).is(Items.APPLE)&&inventory.getItem(9).getCount()==3&&mc.player.getFoodData().getFoodLevel()==10){use(9);next(tick);}
            }
            case 2 -> {
                if(cast()){
                    check(ServerDisplayNames.cast(RpgClient.state.getAsJsonObject("cast")).equals("使用 苹果"),"Real item component did not resolve in Chinese");
                    check(inventory.getItem(9).getCount()==3,"Food was consumed before original progress bar completion");
                    // Close only the screen, retaining the actual use. This
                    // exposes the HUD name otherwise covered by the bag window.
                    mc.setScreen(null);mc.getToasts().clear();
                    shot.accept("jx3-original-bag-food-progress.png");next(tick);
                }
                else check(tick-since<30,"Original bag right click received no server use acknowledgement");
            }
            case 3 -> {
                if(tick-since>45){
                    check(inventory.getItem(9).getCount()==2&&mc.player.getFoodData().getFoodLevel()==14&&!cast(),"Actual food count/nutrition did not synchronize");
                    check(inventory.getItem(0).is(Items.IRON_SWORD),"Bag use replaced held weapon");
                    mc.setScreen(new InventoryScreen(mc.player));
                    shot.accept("jx3-original-bag-food-finished.png");use(10);next(tick);
                }
            }
            case 4 -> {
                if(tick-since>45){
                    check(inventory.getItem(10).is(Items.GLASS_BOTTLE)&&inventory.getItem(10).getCount()==1
                            &&mc.player.hasEffect(MobEffects.MOVEMENT_SPEED)&&nativeBuff("minecraft:speed",false),"Potion bottle/effect did not reach real client and original HUD data");
                    mc.setScreen(null);shot.accept("jx3-original-hud-native-potion.png");prepared=false;
                    server(p->{p.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN,400));prepared=true;});next(tick);
                }
            }
            case 5 -> {
                if(prepared&&nativeBuff("minecraft:slowness",true)){use(11);next(tick);}
            }
            case 6 -> {
                if(!milkCaptured&&tick-since>45){
                    check(inventory.getItem(11).is(Items.BUCKET)&&!mc.player.hasEffect(MobEffects.MOVEMENT_SPEED)
                            &&!mc.player.hasEffect(MobEffects.MOVEMENT_SLOWDOWN)&&!nativeBuff("minecraft:slowness",true),"Milk bucket or actual removal did not synchronize");
                    shot.accept("jx3-original-bag-milk-finished.png");milkCaptured=true;since=tick;
                }
                if(milkCaptured&&tick-since>=8){
                    prepared=false;
                    server(p->{for(int i=0;i<36;i++)p.getInventory().setItem(i,new ItemStack(Items.COBBLESTONE,64));
                        p.getInventory().setItem(0,new ItemStack(Items.IRON_SWORD));p.getInventory().setItem(11,new ItemStack(Items.HONEY_BOTTLE,2));
                        oldGroundBottles=p.serverLevel().getEntitiesOfClass(ItemEntity.class,p.getBoundingBox().inflate(8)).stream()
                                .filter(e->e.getItem().is(Items.GLASS_BOTTLE)).mapToInt(e->e.getItem().getCount()).sum();
                        p.getFoodData().setFoodLevel(10);p.getFoodData().setSaturation(0);p.inventoryMenu.broadcastChanges();prepared=true;});next(tick);
                }
            }
            case 7 -> {if(prepared&&inventory.getItem(11).is(Items.HONEY_BOTTLE)&&inventory.getItem(11).getCount()==2){use(11);next(tick);}}
            case 8 -> {
                if(tick-since>55){
                    check(inventory.getItem(11).is(Items.HONEY_BOTTLE)&&inventory.getItem(11).getCount()==1,"Full-inventory honey did not consume once");
                    server(p->{int bottles=0,cobble=0;for(int i=0;i<36;i++){var s=p.getInventory().getItem(i);if(s.is(Items.GLASS_BOTTLE))bottles+=s.getCount();if(s.is(Items.COBBLESTONE))cobble+=s.getCount();}
                        for(var entity:p.serverLevel().getEntitiesOfClass(ItemEntity.class,p.getBoundingBox().inflate(8)))if(entity.getItem().is(Items.GLASS_BOTTLE))bottles+=entity.getItem().getCount();
                        check(bottles==oldGroundBottles+1&&cobble==34*64,"Authoritative full inventory lost/duplicated return bottle or unrelated stacks: before="+oldGroundBottles+", after="+bottles+", cobble="+cobble);conservation=true;
                    });next(tick);
                }
            }
            case 9 -> {
                if(conservation){
                    int clientGround=mc.level.getEntitiesOfClass(ItemEntity.class,mc.player.getBoundingBox().inflate(8)).stream()
                            .filter(e->e.getItem().is(Items.GLASS_BOTTLE)).mapToInt(e->e.getItem().getCount()).sum();
                    check(clientGround==oldGroundBottles+1,"Native overflow bottle entity/count did not synchronize: "+clientGround);
                    mc.setScreen(null);shot.accept("jx3-original-honey-full-bag-return.png");prepared=false;
                    server(p->{p.getInventory().setItem(9,new ItemStack(Items.APPLE,4));p.getFoodData().setFoodLevel(10);p.getFoodData().setSaturation(0);p.inventoryMenu.broadcastChanges();prepared=true;});next(tick);
                }
            }
            case 10 -> {
                if(prepared&&inventory.getItem(9).is(Items.APPLE)&&inventory.getItem(9).getCount()==4){
                    if(!smallResizeRequested){smallResizeRequested=true;since=tick;GLFW.glfwSetWindowSize(mc.getWindow().getWindow(),960,600);mc.options.guiScale().set(4);mc.resizeDisplay();}
                    if(tick-since>10&&mc.getWindow().getScreenWidth()==960&&mc.getWindow().getScreenHeight()==600){use(9);next(tick);}
                }
            }
            case 11 -> {if(cast()){mc.setScreen(null);mc.getToasts().clear();shot.accept("jx3-original-food-960x600-scale4.png");next(tick);}}
            case 12 -> {
                if(!interrupted&&tick-since>=8){interrupted=true;server(p->p.connection.teleport(p.getX()+.5,p.getY(),p.getZ(),p.getYRot(),p.getXRot()));}
                if(tick-since>45){
                    check(inventory.getItem(9).getCount()==4&&mc.player.getFoodData().getFoodLevel()==10&&!cast(),"Server movement consumed interrupted food");
                    mc.setScreen(new InventoryScreen(mc.player));shot.accept("jx3-original-bag-food-interrupted.png");server(p->p.setNoGravity(false));
                    Files.writeString(mc.gameDirectory.toPath().toAbsolutePath().normalize().getParent().resolve("build/jx3-backpack-client-result.txt"),
                            "\nOriginal bag consumables stage PASS: real original bag right-click through Screen/packet handlers; Chinese item component; delayed native apple completion/nutrition; one potion bottle and synchronized speed; positive/negative native effect snapshot; milk removes real effects and returns bucket; full inventory honey consumes once and returns one native overflow bottle while preserving 2176 cobblestone; actual native client sees overflow entity; 960x600 GUI scale4 slot input; movement interrupts without consuming food. Physical mouse/IME, third-party custom item start/tick hooks and hand-use animation remain unverified or unadapted.\n",StandardOpenOption.APPEND);
                    return true;
                }
            }
        }
        return false;
    }
}
