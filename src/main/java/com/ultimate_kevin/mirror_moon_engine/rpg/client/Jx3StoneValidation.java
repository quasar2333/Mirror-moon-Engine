package com.ultimate_kevin.mirror_moon_engine.rpg.client;

import com.ultimate_kevin.mirror_moon_engine.rpg.model.*;
import com.ultimate_kevin.mirror_moon_engine.rpg.network.RpgNetwork;
import com.ultimate_kevin.mirror_moon_engine.rpg.runtime.*;
import com.ultimate_kevin.mirror_moon_engine.mixin.KeyboardInputAccessor;
import com.ultimate_kevin.mirror_moon_engine.mixin.MouseInputAccessor;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import org.lwjgl.glfw.GLFW;
import java.nio.file.Files;
import java.util.function.Consumer;

/** Actual installed single-JAR material models, source tooltips, category/search and large-stack packets. */
public final class Jx3StoneValidation {
    private static int delay, oldGui;
    private static HudLayout oldHud;
    private static RpgNetwork.InventorySplit stale;
    private static void check(boolean value,String message){if(!value)throw new IllegalStateException(message);}
    private static void server(Consumer<ServerPlayer> action)throws Exception{
        var mc=Minecraft.getInstance();mc.getSingleplayerServer().submit(()->{action.accept(mc.getSingleplayerServer().getPlayerList().getPlayer(mc.player.getUUID()));return null;}).get();
    }
    private static void key(int code,boolean down){var mc=Minecraft.getInstance();((KeyboardInputAccessor)mc.keyboardHandler).mirrorMoon$keyPress(mc.getWindow().getWindow(),code,0,down?GLFW.GLFW_PRESS:GLFW.GLFW_RELEASE,0);}
    private static Jx3BackpackScreen<?> bag(){var mc=Minecraft.getInstance();check(mc.screen instanceof Jx3BackpackScreen<?>,"Actual native backpack missing");return (Jx3BackpackScreen<?>)mc.screen;}
    private static Jx3Layout.Rect hit(int slot){var b=bag();var s=b.getMenu().slots.get(slot);return new Jx3Layout.Rect((int)b.screenCoordinate(b.getGuiLeft()+s.x),(int)b.screenCoordinate(b.getGuiTop()+s.y),(int)b.screenCoordinate(16),(int)b.screenCoordinate(16));}
    private static void pointer(Jx3Layout.Rect hit){var mc=Minecraft.getInstance();double x=(hit.x()+hit.width()/2d)*mc.getWindow().getScreenWidth()/mc.getWindow().getGuiScaledWidth(),y=(hit.y()+hit.height()/2d)*mc.getWindow().getScreenHeight()/mc.getWindow().getGuiScaledHeight();var input=(MouseInputAccessor)mc.mouseHandler;input.mirrorMoon$onMove(mc.getWindow().getWindow(),x,y);input.mirrorMoon$onMove(mc.getWindow().getWindow(),x,y);}
    private static void seed(ServerPlayer player){
        Jx3NativeEquipmentValidation.prepare(player);var r=RpgServer.get(player.server);
        try{
            var storage=r.bags.get(player);storage.setItem(0,RpgNativeStone.create(24423,2000));storage.setItem(1,RpgNativeStone.create(24442,2000));storage.setItem(2,RpgNativeStone.create(6337,200));storage.setItem(3,RpgNativeEquipment.create(7,261));r.syncProgress(player);
        }catch(Exception invalid){throw new IllegalStateException(invalid);}
    }
    private static void counts(ServerPlayer player){
        var r=RpgServer.get(player.server);var b=r.bags.get(player);
        check(b.getItem(0).getCount()+b.getItem(4).getCount()==2000&&b.getItem(1).getCount()==2000&&b.getItem(2).getCount()==200,"Real material quantities changed");
        check(r.character(player).copper==777&&r.character(player).coin==42&&r.character(player).loadout.get(0).equals(Jx3NativeEquipmentValidation.SKILL),"Material actions changed money or the old custom skill");
    }
    public static boolean tick(int realTick,Consumer<String> shot)throws Exception{
        var mc=Minecraft.getInstance();int tick=realTick-delay;
        if(tick==65&&(!(mc.screen instanceof Jx3BackpackScreen<?>)||mc.player.containerMenu.slots.get(0).getItem().getCount()!=2000)){check(++delay<200,"Actual large material menu did not synchronize");return false;}
        if(tick==20){
            check(mc.getSingleplayerServer()!=null&&mc.getSingleplayerServer().getWorldData().getLevelName().equals("MirrorMoon-JX3-Backpack-Validation"),"Material driver requires its disposable world");
            check(mc.getResourcePackRepository().getSelectedIds().stream().noneMatch(id->id.startsWith("file/")),"External resource pack selected");
            oldHud=SkillCodec.GSON.fromJson(SkillCodec.GSON.toJson(HudSettings.get()),HudLayout.class);HudSettings.get().numberKeys=true;HudSettings.get().actionBarPage=1;
            oldGui=mc.options.guiScale().get();mc.options.guiScale().set(2);mc.resizeDisplay();if(mc.screen!=null)mc.screen.onClose();server(Jx3StoneValidation::seed);
            Files.deleteIfExists(mc.gameDirectory.toPath().getParent().resolve("build/jx3-native-stones-client-result.txt"));
        }
        if(tick==40)key(GLFW.GLFW_KEY_E,true);if(tick==41)key(GLFW.GLFW_KEY_E,false);
        if(tick==70){
            var screen=bag();var menu=screen.getMenu();check(menu instanceof RpgBagMenu,"Native server bag missing");
            for(int i=0;i<3;i++){
                var item=menu.slots.get(i).getItem();var source=RpgNativeStone.definition(item);check(source!=null,"Original material identity missing");
                var model=mc.getItemRenderer().getModel(item,mc.level,mc.player,0);
                check(!model.getParticleIcon().contents().name().equals(net.minecraft.client.renderer.texture.MissingTextureAtlasSprite.getLocation()),"Original material model texture missing");
                check(Jx3UiSkin.has("stone/"+source.icon()),"Original material sprite not bundled");
                check(screen.matchesFilter(item,"五行石",6,2,0)&&!screen.matchesFilter(item,"",6,3,0),"Original material enhancement category/search failed");
            }
            check(screen.matchesFilter(menu.slots.get(0).getItem(),"",0,0,1)&&!screen.matchesFilter(menu.slots.get(1).getItem(),"",0,0,1),"Source binding did not filter bound/unbound stones");
            check(screen.matchesFilter(menu.slots.get(3).getItem(),"",2,2,0),"Native armor was absent from the armor category");
            var search=screen.children().stream().filter(EditBox.class::isInstance).map(EditBox.class::cast).findFirst().orElseThrow();search.setValue("五行石");search.setFocused(false);
        }
        if(tick==75)shot.accept("jx3-native-stones-search-gui2.png");
        if(tick==80)pointer(hit(0));
        if(tick==88){
            var item=mc.player.containerMenu.slots.get(0).getItem();var lines=item.getTooltipLines(mc.player,net.minecraft.world.item.TooltipFlag.Default.NORMAL);
            check(lines.stream().anyMatch(line->line.getString().equals("使用：可用于五行石精炼、装备栏熔嵌和装备栏精炼。")),"Original material description missing");
            check(Jx3Tooltip.lastFrame()!=null&&Jx3Tooltip.lastFrame().item(),"Actual material tooltip did not render");shot.accept("jx3-native-stones-tooltip-gui2.png");
        }
        if(tick==95){var item=mc.player.containerMenu.slots.get(0).getItem();stale=new RpgNetwork.InventorySplit(mc.player.containerMenu.containerId,0,1376,item.save(new CompoundTag()).hashCode());RpgNetwork.CHANNEL.sendToServer(stale);}
        if(tick==110)pointer(new Jx3Layout.Rect(mc.getWindow().getGuiScaledWidth()/3,mc.getWindow().getGuiScaledHeight()/3,2,2));
        if(tick==115){check(mc.player.containerMenu.getCarried().getCount()==1376&&mc.player.containerMenu.slots.get(0).getItem().getCount()==624,"Actual split response lost large quantity");shot.accept("jx3-native-stones-split-cursor-gui2.png");}
        if(tick==120)Jx3MainbarValidation.click(hit(4),0);
        if(tick==130){check(mc.player.containerMenu.getCarried().isEmpty()&&mc.player.containerMenu.slots.get(4).getItem().getCount()==1376,"Native cursor placement clamped materials");server(Jx3StoneValidation::counts);RpgNetwork.CHANNEL.sendToServer(stale);}
        if(tick==145){check(mc.player.containerMenu.slots.get(0).getItem().getCount()==624&&mc.player.containerMenu.slots.get(4).getItem().getCount()==1376,"Stale split request changed the actual inventory");mc.options.guiScale().set(4);mc.resizeDisplay();}
        if(tick==160){shot.accept("jx3-native-stones-split-gui4.png");Jx3MainbarValidation.click(hit(1),0);}
        if(tick==170)pointer(new Jx3Layout.Rect(mc.getWindow().getGuiScaledWidth()/3,mc.getWindow().getGuiScaledHeight()/3,2,2));
        if(tick==175){check(mc.player.containerMenu.getCarried().getCount()==2000,"Actual pickup clamped source quantity");shot.accept("jx3-native-stones-drag-gui4.png");}
        if(tick==180)Jx3MainbarValidation.click(hit(1),0);
        if(tick==195){server(Jx3StoneValidation::counts);check(mc.player.containerMenu.getCarried().isEmpty()&&mc.player.containerMenu.slots.get(1).getItem().getCount()==2000,"Dragged bound material was not restored");shot.accept("jx3-native-stones-restored-gui4.png");}
        if(tick==200)key(GLFW.GLFW_KEY_E,true);if(tick==201)key(GLFW.GLFW_KEY_E,false);
        if(tick==205)key(GLFW.GLFW_KEY_1,true);if(tick==206)key(GLFW.GLFW_KEY_1,false);
        if(tick==240){check(mc.player.getHealth()==13,"Existing custom skill did not heal10to13 after material operations");server(Jx3StoneValidation::counts);}
        if(tick==255){mc.options.guiScale().set(oldGui);mc.options.save();mc.resizeDisplay();HudSettings.set(oldHud);HudSettings.save();Files.writeString(mc.gameDirectory.toPath().getParent().resolve("build/jx3-native-stones-client-result.txt"),"PASS\nActual single-JAR original stone models and sprites, original mixed-case description/font and source binding/category/search, original armor category, GUI2/4 material counts2000/200 and split624+1376, actual packet21 and rejection of old fingerprint, live cursor pickup/placement/restoration and existing custom heal10to13 verified. Controlled input callbacks; physical hardware, actual external TCP and RefinePanel transactions remain pending.\n");return true;}
        return false;
    }
}
