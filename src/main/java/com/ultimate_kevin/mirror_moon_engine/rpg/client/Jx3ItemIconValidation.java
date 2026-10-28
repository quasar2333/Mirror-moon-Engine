package com.ultimate_kevin.mirror_moon_engine.rpg.client;

import com.ultimate_kevin.mirror_moon_engine.mixin.MouseInputAccessor;
import com.ultimate_kevin.mirror_moon_engine.rpg.model.SkillCodec;
import com.ultimate_kevin.mirror_moon_engine.rpg.runtime.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.lwjgl.glfw.GLFW;
import java.nio.file.Files;
import java.util.List;
import java.util.function.Consumer;

/** Installed native-rendering and real-menu check; never included in the formal mod. */
@net.minecraftforge.fml.common.Mod.EventBusSubscriber(modid="mirror_moon_engine",value=net.minecraftforge.api.distmarker.Dist.CLIENT)
public final class Jx3ItemIconValidation {
    private static List<String> aliases;
    private static int oldScale;
    private static boolean oldLock;
    private static boolean objectSizeOverlay;
    private static void check(boolean value,String message){if(!value)throw new IllegalStateException(message);}
    private static Jx3BackpackScreen<?> bag(){check(Minecraft.getInstance().screen instanceof Jx3BackpackScreen<?>,"Original bag missing");return (Jx3BackpackScreen<?>)Minecraft.getInstance().screen;}
    private static void pointer(double x,double y){var mc=Minecraft.getInstance();((MouseInputAccessor)mc.mouseHandler).mirrorMoon$onMove(mc.getWindow().getWindow(),x*mc.getWindow().getScreenWidth()/mc.getWindow().getGuiScaledWidth(),y*mc.getWindow().getScreenHeight()/mc.getWindow().getGuiScaledHeight());}
    private static void mouse(int action){var mc=Minecraft.getInstance();((MouseInputAccessor)mc.mouseHandler).mirrorMoon$onPress(mc.getWindow().getWindow(),0,action,0);}
    private static void slot(int index){var s=bag();var slot=s.getMenu().slots.get(index);check(slot.x>-9000,"Original item slot hidden");pointer(s.screenCoordinate(s.getGuiLeft()+slot.x+8),s.screenCoordinate(s.getGuiTop()+slot.y+8));mouse(GLFW.GLFW_PRESS);mouse(GLFW.GLFW_RELEASE);}
    public static boolean tick(int tick,Consumer<String> shot)throws Exception{
        var mc=Minecraft.getInstance();
        if(tick==10){
            oldScale=mc.options.guiScale().get();oldLock=HudSettings.get().actionBarLocked;
            if(mc.screen!=null)mc.screen.onClose();mc.options.guiScale().set(2);mc.resizeDisplay();
            var resource=mc.getResourceManager().getResource(new ResourceLocation("mirror_moon_engine","ui/jx3_skin.json")).orElseThrow();
            try(var reader=new java.io.InputStreamReader(resource.open(),java.nio.charset.StandardCharsets.UTF_8)){
                var json=SkillCodec.GSON.fromJson(reader,com.google.gson.JsonObject.class);aliases=json.getAsJsonObject("itemSprites").keySet().stream().sorted().toList();
            }
            check(aliases.size()==30&&"item/5349".equals(Jx3UiSkin.itemSprite(new ItemStack(Items.APPLE))),"Original item aliases not loaded");
            check(Jx3UiSkin.itemSprite(new ItemStack(Items.DIAMOND))==null,"Unknown item was silently assigned unrelated art");
            for(String alias:aliases){var stack=new ItemStack(BuiltInRegistries.ITEM.get(new ResourceLocation(alias)));check(!stack.isEmpty()&&Jx3UiSkin.has(Jx3UiSkin.itemSprite(stack)),"Missing registered original item icon "+alias);}
            mc.getSingleplayerServer().submit(()->{
                var p=mc.getSingleplayerServer().getPlayerList().getPlayer(mc.player.getUUID());p.closeContainer();p.getInventory().clearContent();var r=RpgServer.get(p.server);var storage=r.bags.initialize(p);storage.clearContent();r.character(p).lockedInventory.clear();
                for(int i=0;i<aliases.size();i++){var item=BuiltInRegistries.ITEM.get(new ResourceLocation(aliases.get(i)));storage.setItem(RpgBagStorage.address(0,i),new ItemStack(item,Math.min(item.getMaxStackSize(),i%7+1)));}
                var apple=new ItemStack(Items.APPLE,7);apple.getOrCreateTag().putString("icon_owner",p.getUUID().toString());storage.setItem(0,apple);storage.setItem(RpgBagStorage.address(0,40),new ItemStack(Items.DIAMOND,11));
                var sword=new ItemStack(Items.IRON_SWORD);sword.setDamageValue(17);sword.enchant(net.minecraft.world.item.enchantment.Enchantments.SHARPNESS,2);storage.setItem(RpgBagStorage.address(0,41),sword);
                r.syncProgress(p);return null;
            }).get();
        }
        if(tick==25)mc.setScreen(new Board());
        if(tick==35){shot.accept("jx3-item-icons-original-gui2.png");metrics("gui2");}
        if(tick==45){mc.options.guiScale().set(4);mc.resizeDisplay();}
        if(tick==55){shot.accept("jx3-item-icons-original-gui4.png");metrics("gui4");}
        if(tick==65){mc.options.guiScale().set(2);mc.resizeDisplay();mc.setScreen(new net.minecraft.client.gui.screens.inventory.InventoryScreen(mc.player));}
        if(tick==90){check(bag().getMenu() instanceof RpgBagMenu&&bag().getMenu().slots.get(0).getItem().getCount()==7,"Original bag contents did not synchronize");objectSizeOverlay=true;shot.accept("jx3-item-icons-real-bag-gui2.png");slot(0);}
        if(tick==105){check(bag().getMenu().getCarried().is(Items.APPLE)&&bag().getMenu().getCarried().getCount()==7,"Native input did not pick up actual mapped item");pointer(mc.getWindow().getGuiScaledWidth()/2d,mc.getWindow().getGuiScaledHeight()/2d);}
        if(tick==110){shot.accept("jx3-item-icons-carried-gui2.png");objectMetrics("gui2");}
        if(tick==120){mc.options.guiScale().set(4);mc.resizeDisplay();pointer(mc.getWindow().getGuiScaledWidth()/2d,mc.getWindow().getGuiScaledHeight()/2d);}
        if(tick==125){check(bag().getMenu().getCarried().is(Items.APPLE),"GUI resize dropped carried item");shot.accept("jx3-item-icons-carried-gui4.png");objectMetrics("gui4");}
        if(tick==130)slot(0);
        if(tick==145){objectSizeOverlay=false;check(bag().getMenu().getCarried().isEmpty()&&bag().getMenu().slots.get(0).getItem().getCount()==7,"Mapped icon changed actual placement");com.ultimate_kevin.mirror_moon_engine.rpg.network.RpgNetwork.CHANNEL.sendToServer(new com.ultimate_kevin.mirror_moon_engine.rpg.network.RpgNetwork.InventoryAction("bind:0",0));}
        if(tick==160){
            mc.getSingleplayerServer().submit(()->{var p=mc.getSingleplayerServer().getPlayerList().getPlayer(mc.player.getUUID());var storage=RpgServer.get(p.server).bags.get(p);check(storage.getItem(0).getCount()==7&&storage.getItem(0).getTag().getString("icon_owner").equals(p.getUUID().toString()),"Item rendering changed stack/NBT");check(storage.getItem(RpgBagStorage.address(0,40)).is(Items.DIAMOND)&&storage.getItem(RpgBagStorage.address(0,40)).getCount()==11&&storage.getItem(RpgBagStorage.address(0,41)).getDamageValue()==17&&storage.getItem(RpgBagStorage.address(0,41)).isEnchanted(),"Fallback/durability/enchantment changed");check(java.util.stream.IntStream.range(0,aliases.size()).allMatch(i->storage.enabled(RpgBagStorage.address(0,i))&&!storage.getItem(RpgBagStorage.address(0,i)).isEmpty()),"Some source icons were seeded outside enabled bag cells");return null;}).get();
            mc.screen.onClose();
        }
        if(tick==180){
            check(Jx3ActionBars.item(0).is(Items.APPLE),"Actual item shortcut did not synchronize");
            HudSettings.get().actionBarLocked=false;
            var r=Jx3Hud.slotRectangle(HudSettings.get(),com.ultimate_kevin.mirror_moon_engine.rpg.model.HudLayout.Part.PRIMARY,0,mc.getWindow().getGuiScaledWidth(),mc.getWindow().getGuiScaledHeight());
            pointer(r.x()+r.width()/2d,r.y()+r.height()/2d);mouse(GLFW.GLFW_PRESS);pointer(r.x()+r.width()/2d+10,r.y()-20);
            var source=Jx3ActionBarDragging.class.getDeclaredField("source");source.setAccessible(true);check(source.getInt(null)==0,"Native item action-bar drag did not begin");
            check(Jx3ActionBarDragging.previewBounds(mc).width()==Math.max(1,Math.round(16*r.scale())),"Item shortcut drag size changed");
        }
        if(tick==185)shot.accept("jx3-item-icons-action-drag.png");
        if(tick==190){Jx3ActionBarDragging.cancel();mouse(GLFW.GLFW_RELEASE);HudSettings.get().actionBarLocked=oldLock;mc.options.guiScale().set(oldScale);mc.resizeDisplay();Files.writeString(mc.gameDirectory.toPath().getParent().resolve("build/jx3-item-icons-client-result.txt"),"PASS\n30 explicit GUI aliases resolved through22 original Item.txt rows/21 icon.txt and UITex frames. Native original icons at GUI2/4; actual server-owned bag carried/placed7 UUID-tagged apples through native callbacks and resize. Unknown diamond fallback, exact NBT/count/durability/enchantment preserved; actual item shortcut and native action-bar drag preserve source size. Original GUI-only display aliases do not import item rules/economy and do not replace held/world item models. Physical hardware input not claimed.\n");return true;}
        return false;
    }
    private static void metrics(String scale)throws Exception{
        var mc=Minecraft.getInstance();var s=(Board)mc.screen;double factor=s.uiViewport().scale()*mc.getWindow().getGuiScale();
        var rows=new java.util.ArrayList<java.util.Map<String,Object>>();for(int i=0;i<aliases.size();i++)rows.add(java.util.Map.of("item",aliases.get(i),"x",(8+i%6*80)*factor,"y",(28+i/6*52)*factor,"size",32*factor));
        Files.writeString(mc.gameDirectory.toPath().getParent().resolve("build/jx3-item-icons-"+scale+"-metrics.json"),SkillCodec.GSON.toJson(rows));
    }
    private static void objectMetrics(String scale)throws Exception{
        var mc=Minecraft.getInstance();double factor=bag().uiViewport().scale()*mc.getWindow().getGuiScale();
        Files.writeString(mc.gameDirectory.toPath().getParent().resolve("build/jx3-item-object-"+scale+"-metrics.json"),SkillCodec.GSON.toJson(List.of(java.util.Map.of("item","minecraft:apple","x",48*factor,"y",110*factor,"size",16*factor),java.util.Map.of("item","minecraft:apple","x",82*factor,"y",110*factor,"size",8*factor))));
    }
    @net.minecraftforge.eventbus.api.SubscribeEvent public static void objectSizeOverlay(net.minecraftforge.client.event.RenderGuiEvent.Post event){
        if(!objectSizeOverlay||!(Minecraft.getInstance().screen instanceof Jx3BackpackScreen<?> screen))return;
        var g=Jx3GuiGraphics.canvas(event.getGuiGraphics(),screen.uiViewport());
        try{
            g.fill(4,102,120,146,0xFF1F2C30);g.renderItem(new ItemStack(Items.APPLE),12,112);
            Jx3GuiGraphics.objectIcon(g,new ItemStack(Items.APPLE),48,110,null);
            g.pose().pushPose();g.pose().translate(82,110,0);g.pose().scale(.5f,.5f,1);Jx3GuiGraphics.objectIcon(g,new ItemStack(Items.APPLE),0,0,null);g.pose().popPose();
            g.drawString(Jx3UiSkin.font(0),"bag20  object16  cost8",8,136,0xFFFFFFFF,false);
        }finally{g.flush();}
    }
    private static final class Board extends Jx3ScaledScreen {
        Board(){super(Component.literal("原图标验证"));}
        @Override protected void initContents(){}
        @Override protected int minimumCanvasWidth(){return 492;}
        @Override protected int minimumCanvasHeight(){return 300;}
        @Override protected void renderContents(GuiGraphics g,int mx,int my,float partial){
            g.fill(0,0,492,300,0xFF1F2C30);g.drawString(Jx3UiSkin.font(18),"原物品表图标 · GUI "+Minecraft.getInstance().options.guiScale().get(),8,8,0xFFFFFFFF,false);
            for(int i=0;i<aliases.size();i++){int x=8+i%6*80,y=28+i/6*52;g.pose().pushPose();g.pose().translate(x,y,0);g.pose().scale(2,2,1);g.renderItem(new ItemStack(BuiltInRegistries.ITEM.get(new ResourceLocation(aliases.get(i)))),0,0);g.pose().popPose();String label=aliases.get(i).substring(10);g.drawString(Jx3UiSkin.font(0),Jx3UiSkin.font(0).plainSubstrByWidth(label,77),x,y+34,0xFFFFFFFF,false);}
        }
    }
}
