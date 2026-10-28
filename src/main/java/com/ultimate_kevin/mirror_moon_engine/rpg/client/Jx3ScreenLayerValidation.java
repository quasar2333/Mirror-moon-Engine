package com.ultimate_kevin.mirror_moon_engine.rpg.client;

import com.ultimate_kevin.mirror_moon_engine.rpg.model.*;
import com.ultimate_kevin.mirror_moon_engine.rpg.network.RpgNetwork;
import com.ultimate_kevin.mirror_moon_engine.rpg.runtime.*;
import com.ultimate_kevin.mirror_moon_engine.mixin.MouseInputAccessor;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.*;
import org.lwjgl.glfw.GLFW;
import java.nio.file.Files;
import java.util.*;
import java.util.function.Consumer;

/** Batched actual cast/window rendering checks; native screenshots verify the overlapping pixels. */
public final class Jx3ScreenLayerValidation {
    private static final String ID="mirror_moon_engine:jx3_screen_layer_validation";
    private static int phase,entered;
    private static final List<String> evidence=new ArrayList<>();
    private static void check(boolean ok,String message){if(!ok)throw new IllegalStateException(message);}
    private static void server(Consumer<ServerPlayer> work)throws Exception{
        var mc=Minecraft.getInstance();mc.getSingleplayerServer().submit(()->{work.accept(mc.getSingleplayerServer().getPlayerList().getPlayer(mc.player.getUUID()));return null;}).get();
    }
    private static void next(int tick){phase++;entered=tick;}
    private static void passes(String expected){check(Jx3Hud.castPasses().equals(expected.isEmpty()?List.of():List.of(expected)),"Expected exactly one "+expected+" cast, got "+Jx3Hud.castPasses());evidence.add("phase "+phase+": "+Jx3Hud.castPasses());}
    private static Jx3BackpackScreen<?> bag(){return (Jx3BackpackScreen<?>)Minecraft.getInstance().screen;}
    private static void pointer(double x,double y){var mc=Minecraft.getInstance();var w=mc.getWindow();((MouseInputAccessor)mc.mouseHandler).mirrorMoon$onMove(w.getWindow(),x*w.getScreenWidth()/w.getGuiScaledWidth(),y*w.getScreenHeight()/w.getGuiScaledHeight());}
    private static void itemPointer(){var s=bag();var slot=s.getMenu().slots.get(0);pointer(s.screenCoordinate(s.getGuiLeft()+slot.x+8),s.screenCoordinate(s.getGuiTop()+slot.y+8));}
    private static void clickItem(){var s=bag();var slot=s.getMenu().slots.get(0);double x=s.screenCoordinate(s.getGuiLeft()+slot.x+8),y=s.screenCoordinate(s.getGuiTop()+slot.y+8);s.mouseClicked(x,y,0);s.mouseReleased(x,y,0);}
    private static void prepare(ServerPlayer p){
        check(p.server.getWorldData().getLevelName().equals("MirrorMoon-JX3-Backpack-Validation"),"Requires owned disposable world");
        p.removeAllEffects();p.serverLevel().setWeatherParameters(6000,0,false,false);
        var r=RpgServer.get(p.server);var s=new SkillDefinition();s.id=ID;s.name="运功层级验证";s.category="界面验证";s.ui.iconId=632;s.ui.order=0;
        s.castMode=SkillDefinition.CastMode.CAST;s.castTicks=1200;s.targetMode=SkillDefinition.TargetMode.SELF;s.costs.clear();s.cooldownTicks=0;s.participatesInGcd=false;
        var fx=s.effects.get(0);fx.type=SkillDefinition.EffectType.HEAL;fx.recipient=SkillDefinition.Recipient.CASTER;fx.amount=1;fx.coefficient=0;
        try{r.library.publish(s,r.library.revision(ID));}catch(Exception e){throw new IllegalStateException(e);}
        var c=r.character(p);c.enabled=true;c.stats.level=130;c.skillRanks.put(ID,1);c.loadout.set(0,ID);c.itemShortcuts.remove(0);
        var storage=r.bags.initialize(p);storage.clearContent();storage.setItem(0,new ItemStack(Items.DIAMOND,17));
        r.trainingReset(p);check(r.reload(),"Layer fixture reload failed");r.syncProgress(p);
    }
    public static boolean tick(int tick,Consumer<String> shot)throws Exception{
        check(tick<1300,"Screen layer native batch timed out, phase "+phase);var mc=Minecraft.getInstance();
        if(phase>0&&tick-entered<12)return false;
        switch(phase){
            case 0->{if(tick<10)return false;server(Jx3ScreenLayerValidation::prepare);mc.options.guiScale().set(2);HudSettings.get().uiScale=.9;HudSettings.get().parts.get(HudLayout.Part.CAST).visible=true;mc.resizeDisplay();next(tick);}
            case 1->{RpgNetwork.CHANNEL.sendToServer(new RpgNetwork.Cast(0,-1,0,0,0));next(tick);}
            case 2->{if(!RpgClient.state.getAsJsonObject("cast").has("total"))return false;passes("hud");mc.setScreen(new InventoryScreen(mc.player));next(tick);}
            case 3->{
                if(!(mc.screen instanceof Jx3BackpackScreen<?>))return false;
                check(bag().originalWindow().value(bag().originalWindow().root(),"._Parent","").startsWith("Normal"),"Bag source layer not Normal");
                var s=bag();var slot=s.getMenu().slots.get(0);var shape=Jx3UiSkin.layout("cast");var style=Jx3CastBarRenderer.style(RpgClient.state.getAsJsonObject("cast"));var bar=shape.rectangle(style.progress(),0,0).scaled(.5);
                var view=Jx3UiMetrics.viewport(mc.getWindow().getGuiScaledWidth(),mc.getWindow().getGuiScaledHeight(),HudSettings.get().uiScale);
                HudSettings.get().parts.get(HudLayout.Part.CAST).scale=1;
                Jx3Hud.moveDesign(HudSettings.get(),HudLayout.Part.CAST,s.getGuiLeft()+slot.x+8-bar.x(),s.getGuiTop()+slot.y+8-bar.y(),view.width(),view.height());pointer(2,2);next(tick);
            }
            case 4->{passes("screen");shot.accept("jx3-layer-cast-over-backpack.png");next(tick);}
            case 5->{itemPointer();next(tick);}
            case 6->{passes("screen");check(Jx3Tooltip.lastFrame()!=null&&Jx3Tooltip.lastFrame().item(),"Real item tooltip missing");shot.accept("jx3-layer-tooltip-over-cast.png");next(tick);}
            case 7->{itemPointer();var slot=bag().getMenu().slots.get(0);bag().slotClicked(slot,slot.index,1,net.minecraft.world.inventory.ClickType.QUICK_MOVE);next(tick);}
            case 8->{passes("screen");check(bag().itemMenuHit(Jx3UiSkin.originalText("USE",""))!=null,"Original item popup missing");shot.accept("jx3-layer-popup-over-cast.png");next(tick);}
            case 9->{bag().keyPressed(GLFW.GLFW_KEY_ESCAPE,0,0);next(tick);}
            case 10->{clickItem();next(tick);}
            case 11->{check(bag().getMenu().getCarried().getCount()==17,"Topmost cast swallowed underlying inventory click");clickItem();next(tick);}
            case 12->{
                check(bag().getMenu().getCarried().isEmpty()&&bag().getMenu().slots.get(0).getItem().getCount()==17,"Click-through changed inventory quantity");
                bag().onClose();mc.setScreen(new Jx3SkillScreen(ID));var view=Jx3UiMetrics.viewport(mc.getWindow().getGuiScaledWidth(),mc.getWindow().getGuiScaledHeight(),HudSettings.get().uiScale);
                Jx3Hud.moveDesign(HudSettings.get(),HudLayout.Part.CAST,view.width()/2d-100,view.height()/2d-30,view.width(),view.height());pointer(2,2);next(tick);
            }
            case 13->{passes("screen");shot.accept("jx3-layer-cast-over-martial.png");next(tick);}
            case 14->{mc.setScreen(null);RpgNetwork.CHANNEL.sendToServer(new RpgNetwork.OpenCharacter());next(tick);}
            case 15->{
                if(!(mc.screen instanceof Jx3CharacterScreen))return false;
                var view=Jx3UiMetrics.viewport(mc.getWindow().getGuiScaledWidth(),mc.getWindow().getGuiScaledHeight(),HudSettings.get().uiScale);
                Jx3Hud.moveDesign(HudSettings.get(),HudLayout.Part.CAST,view.width()*.15,view.height()*.35,view.width(),view.height());next(tick);
            }
            case 16->{passes("screen");shot.accept("jx3-layer-cast-over-character.png");next(tick);}
            case 17->{mc.screen.onClose();mc.setScreen(new Jx3MiddleMapScreen());next(tick);}
            case 18->{passes("hud");shot.accept("jx3-layer-map-above-cast.png");next(tick);}
            case 19->{mc.setScreen(new Jx3HudLayoutScreen(null));next(tick);}
            case 20->{passes("editor");shot.accept("jx3-layer-editor-single-cast.png");next(tick);}
            case 21->{mc.screen.keyPressed(GLFW.GLFW_KEY_ESCAPE,0,0);mc.options.guiScale().set(4);HudSettings.get().uiScale=1.25;mc.resizeDisplay();mc.setScreen(new Jx3SkillScreen(ID));next(tick);}
            case 22->{passes("screen");shot.accept("jx3-layer-martial-gui4.png");next(tick);}
            case 23->{mc.options.hideGui=true;next(tick);}
            case 24->{passes("");mc.options.hideGui=false;HudSettings.get().parts.get(HudLayout.Part.CAST).visible=false;next(tick);}
            case 25->{passes("");HudSettings.get().parts.get(HudLayout.Part.CAST).visible=true;mc.setScreen(null);RpgNetwork.CHANNEL.sendToServer(new RpgNetwork.CancelCast());next(tick);}
            case 26->{
                check(!RpgClient.state.getAsJsonObject("cast").has("total"),"Cast did not cancel");passes("");
                Files.writeString(mc.gameDirectory.toPath().getParent().resolve("build/jx3-screen-layers-client-result.txt"),"PASS\nActual server cast across bag/martial/character; tooltip layer; original Topmost1 map; single editor pass; GUI2/4; F1 and cast visibility; click-through item conservation; cancellation.\n"+String.join("\n",evidence));return true;
            }
        }
        return false;
    }
}
