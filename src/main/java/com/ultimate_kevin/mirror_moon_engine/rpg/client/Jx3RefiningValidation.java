package com.ultimate_kevin.mirror_moon_engine.rpg.client;

import com.ultimate_kevin.mirror_moon_engine.mixin.KeyboardInputAccessor;
import com.ultimate_kevin.mirror_moon_engine.mixin.MouseInputAccessor;
import com.ultimate_kevin.mirror_moon_engine.rpg.model.*;
import com.ultimate_kevin.mirror_moon_engine.rpg.runtime.*;
import net.minecraft.client.Minecraft;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import org.lwjgl.glfw.GLFW;
import java.nio.file.Files;
import java.util.function.Consumer;

/** Seeded server slot progress verifies actual character rendering; it does not simulate a refine transaction. */
public final class Jx3RefiningValidation {
    private static int delay,oldGui;
    private static HudLayout oldHud;
    private static void check(boolean value,String message){if(!value)throw new IllegalStateException(message);}
    private static void server(Consumer<ServerPlayer> action)throws Exception{
        var mc=Minecraft.getInstance();mc.getSingleplayerServer().submit(()->{action.accept(mc.getSingleplayerServer().getPlayerList().getPlayer(mc.player.getUUID()));return null;}).get();
    }
    private static void key(int code,boolean down){var mc=Minecraft.getInstance();((KeyboardInputAccessor)mc.keyboardHandler).mirrorMoon$keyPress(mc.getWindow().getWindow(),code,0,down?GLFW.GLFW_PRESS:GLFW.GLFW_RELEASE,0);}
    private static Jx3CharacterScreen<?> character(){var mc=Minecraft.getInstance();check(mc.screen instanceof Jx3CharacterScreen<?>,"Actual character window missing");return (Jx3CharacterScreen<?>)mc.screen;}
    private static void hoverPants(){
        var mc=Minecraft.getInstance();var ui=character();var slot=ui.getMenu().slots.get(RpgCharacterMenu.EQUIPMENT+Jx3EquipmentSlot.PANTS.ordinal());
        double x=ui.screenCoordinate(ui.getGuiLeft()+slot.x+8),y=ui.screenCoordinate(ui.getGuiTop()+slot.y+8);
        var mouse=(MouseInputAccessor)mc.mouseHandler;
        mouse.mirrorMoon$onMove(mc.getWindow().getWindow(),x*mc.getWindow().getScreenWidth()/mc.getWindow().getGuiScaledWidth(),y*mc.getWindow().getScreenHeight()/mc.getWindow().getGuiScaledHeight());
    }
    private static int score(String name){return RpgClient.state.getAsJsonObject("equipmentAttributes").getAsJsonObject("score").get(name).getAsInt();}
    private static void seed(ServerPlayer player){
        Jx3NativeEquipmentValidation.prepare(player);var r=RpgServer.get(player.server);var c=r.character(player);
        for(var position:Jx3EquipmentSlot.values())RpgEquipmentSets.set(player,position,ItemStack.EMPTY);
        c.stats.level=130;c.refining=new Jx3RefiningState();
        try{RpgEquipmentSets.set(player,Jx3EquipmentSlot.PANTS,RpgNativeEquipment.create(7,111020));}
        catch(Exception invalid){throw new IllegalStateException(invalid);}
        r.syncProgress(player);player.setHealth(10);
    }
    private static void setLevel(ServerPlayer player,int level){
        var r=RpgServer.get(player.server);var c=r.character(player);
        try{check(c.refining.replace(Jx3RefiningRules.bundled(),Jx3EquipmentSlot.PANTS,c.refining.revision,new Jx3RefiningRules.Progress(level,43900)),"Server fixture progress rejected");}
        catch(Exception invalid){throw new IllegalStateException(invalid);}
        r.syncProgress(player);
    }
    private static void tooltip(boolean refined){
        var mc=Minecraft.getInstance();var item=character().getMenu().slots.get(RpgCharacterMenu.EQUIPMENT+Jx3EquipmentSlot.PANTS.ordinal()).getItem();
        var lines=item.getTooltipLines(mc.player,net.minecraft.world.item.TooltipFlag.Default.NORMAL);
        check(lines.stream().anyMatch(line->line.getString().equals(refined?"体质提高19105(+1433)":"体质提高19105")),"Actual native vitality tooltip disagrees with slot progress");
        check(lines.stream().anyMatch(line->line.getString().equals(refined?"内功攻击提高3936(+295)":"内功攻击提高3936")),"Actual native attack tooltip disagrees with slot progress");
        check(!refined||Jx3Tooltip.lastFrame()!=null&&Jx3Tooltip.lastFrame().item(),"Actual original attribute tooltip did not render");
    }
    public static boolean tick(int realTick,Consumer<String> shot)throws Exception{
        var mc=Minecraft.getInstance();int tick=realTick-delay;
        if(tick==65&&(!(mc.screen instanceof Jx3CharacterScreen<?>)||!RpgClient.state.has("refining")||score("base")!=62640)){check(++delay<200,"Actual character refinement state did not synchronize");return false;}
        if(tick==20){
            check(mc.getSingleplayerServer()!=null&&mc.getSingleplayerServer().getWorldData().getLevelName().equals("MirrorMoon-JX3-Backpack-Validation"),"Refinement driver requires its disposable world");
            check(mc.getResourcePackRepository().getSelectedIds().stream().noneMatch(id->id.startsWith("file/")),"External UI resource pack selected");
            oldHud=SkillCodec.GSON.fromJson(SkillCodec.GSON.toJson(HudSettings.get()),HudLayout.class);HudSettings.get().numberKeys=true;HudSettings.get().actionBarPage=1;
            oldGui=mc.options.guiScale().get();mc.options.guiScale().set(2);mc.resizeDisplay();if(mc.screen!=null)mc.screen.onClose();server(Jx3RefiningValidation::seed);
            Files.deleteIfExists(mc.gameDirectory.toPath().getParent().resolve("build/jx3-native-refining-client-result.txt"));
        }
        if(tick==40)key(GLFW.GLFW_KEY_C,true);if(tick==41)key(GLFW.GLFW_KEY_C,false);
        if(tick==85){check(mc.player.getMaxHealth()==19125&&score("strength")==0,"Native unrefined state incorrect");shot.accept("jx3-native-refining-unrefined-gui2.png");}
        if(tick==95)server(player->setLevel(player,6));
        if(tick==115){check(mc.player.getMaxHealth()==20558&&score("strength")==4698&&score("total")==67338,"Native refined health or score did not synchronize");shot.accept("jx3-native-refining-refined-gui2.png");}
        if(tick==120)hoverPants();if(tick==140){tooltip(true);shot.accept("jx3-native-refining-tooltip-gui2.png");}
        if(tick==145){mc.options.guiScale().set(4);mc.resizeDisplay();}
        if(tick==150)shot.accept("jx3-native-refining-refined-gui4.png");
        if(tick==155)hoverPants();if(tick==170){tooltip(true);shot.accept("jx3-native-refining-tooltip-gui4.png");}
        if(tick==175)key(GLFW.GLFW_KEY_C,true);if(tick==176)key(GLFW.GLFW_KEY_C,false);
        if(tick==185)key(GLFW.GLFW_KEY_1,true);if(tick==186)key(GLFW.GLFW_KEY_1,false);
        if(tick==220)check(mc.player.getHealth()==13,"Existing authored skill did not heal10to13 with native refinement");
        if(tick==230)key(GLFW.GLFW_KEY_C,true);if(tick==231)key(GLFW.GLFW_KEY_C,false);
        if(tick==240)server(player->setLevel(player,0));
        if(tick==250)hoverPants();
        if(tick==265){check(mc.player.getMaxHealth()==19125&&score("strength")==0&&score("total")==62640,"Cleared slot progress left client-derived attributes or score");tooltip(false);shot.accept("jx3-native-refining-restored-gui4.png");}
        if(tick==285){mc.options.guiScale().set(oldGui);mc.options.save();mc.resizeDisplay();HudSettings.set(oldHud);HudSettings.save();Files.writeString(mc.gameDirectory.toPath().getParent().resolve("build/jx3-native-refining-client-result.txt"),"PASS\nSeeded server-owned native pants slot6: actual health19125to20558, source score62640+4698=67338, original attribute text19105(+1433)/3936(+295) and font192 at GUI2/4, clearing progress restores original values, existing authored heal10to13. No external resource pack. Controlled callbacks and seeded progress; actual refine controls/deductions/outcomes and external TCP are not verified.\n");return true;}
        return false;
    }
}
