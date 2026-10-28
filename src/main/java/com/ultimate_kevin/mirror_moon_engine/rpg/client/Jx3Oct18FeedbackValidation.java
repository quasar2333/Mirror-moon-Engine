package com.ultimate_kevin.mirror_moon_engine.rpg.client;

import com.ultimate_kevin.mirror_moon_engine.client.ControlMode;
import com.ultimate_kevin.mirror_moon_engine.config.Config;
import com.ultimate_kevin.mirror_moon_engine.mixin.KeyboardInputAccessor;
import com.ultimate_kevin.mirror_moon_engine.mixin.MouseInputAccessor;
import com.ultimate_kevin.mirror_moon_engine.mod.Mod;
import com.ultimate_kevin.mirror_moon_engine.rpg.model.*;
import com.ultimate_kevin.mirror_moon_engine.rpg.network.RpgNetwork;
import com.ultimate_kevin.mirror_moon_engine.rpg.runtime.*;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import org.lwjgl.glfw.GLFW;
import java.nio.file.Files;
import java.util.function.Consumer;

/** Customer Oct18 controls and actual server inventory permissions in the disposable client. */
public final class Jx3Oct18FeedbackValidation {
    private static HudLayout saved;
    private static ControlMode mode;
    private static int gui,apples;
    private static boolean camera;
    private static double startX,startZ;
    private static void check(boolean value,String message){if(!value)throw new IllegalStateException(message);}
    private static void server(Consumer<ServerPlayer> action)throws Exception{
        var mc=Minecraft.getInstance();mc.getSingleplayerServer().submit(()->{action.accept(mc.getSingleplayerServer().getPlayerList().getPlayer(mc.player.getUUID()));return null;}).get();
    }
    private static void key(int key,boolean down){var mc=Minecraft.getInstance();((KeyboardInputAccessor)mc.keyboardHandler).mirrorMoon$keyPress(mc.getWindow().getWindow(),key,0,down?GLFW.GLFW_PRESS:GLFW.GLFW_RELEASE,0);}
    private static void click(double x,double y,int button){var mc=Minecraft.getInstance();var w=mc.getWindow();var mouse=(MouseInputAccessor)mc.mouseHandler;mouse.mirrorMoon$onMove(w.getWindow(),x*w.getScreenWidth()/w.getGuiScaledWidth(),y*w.getScreenHeight()/w.getGuiScaledHeight());mouse.mirrorMoon$onPress(w.getWindow(),button,GLFW.GLFW_PRESS,0);mouse.mirrorMoon$onPress(w.getWindow(),button,GLFW.GLFW_RELEASE,0);}
    private static Jx3BackpackScreen<?> bag(){check(Minecraft.getInstance().screen instanceof Jx3BackpackScreen<?>,"Bag absent");return (Jx3BackpackScreen<?>)Minecraft.getInstance().screen;}
    private static int apples(ServerPlayer p){var b=RpgServer.get(p.server).bags.get(p);int count=0;for(int i:RpgBagStorage.itemAddresses())if(b.getItem(i).is(Items.APPLE))count+=b.getItem(i).getCount();return count;}
    private static void catalogClick(int button){var s=bag();var at=s.itemCatalog().cell(0);click((at.x()+10)*s.uiViewport().scale(),(at.y()+10)*s.uiViewport().scale(),button);}
    private static void openCatalog(){var s=bag();var b=s.children().stream().filter(w->w instanceof net.minecraft.client.gui.components.AbstractWidget a&&a.getMessage().getString().equals("原版物品")).map(w->(net.minecraft.client.gui.components.AbstractWidget)w).findFirst().orElseThrow();click((b.getX()+b.getWidth()/2d)*s.uiViewport().scale(),(b.getY()+5)*s.uiViewport().scale(),0);check(s.itemCatalog()!=null,"Visible item catalog button did not open");}
    private static void playerMenu(int button){var mc=Minecraft.getInstance();var r=Jx3Hud.rectangle(HudSettings.get(),HudLayout.Part.PLAYER,mc.getWindow().getGuiScaledWidth(),mc.getWindow().getGuiScaledHeight());var b=Jx3UiSkin.layout("player").rectangle("Btn_RoleChange",24,24);click(r.x()+(b.x()+b.width()/2d)*.5*r.scale(),r.y()+(b.y()+b.height()/2d)*.5*r.scale(),button);}
    public static boolean tick(int tick,Consumer<String> shot)throws Exception{
        var mc=Minecraft.getInstance();
        if(tick==20){
            check(mc.getSingleplayerServer().getWorldData().getLevelName().equals("MirrorMoon-JX3-Backpack-Validation"),"Wrong world");
            saved=SkillCodec.GSON.fromJson(SkillCodec.GSON.toJson(HudSettings.get()),HudLayout.class);gui=mc.options.guiScale().get();mode=Config.GSON.instance().controlMode;camera=Mod.enabled;
            Config.GSON.instance().controlMode=ControlMode.TRADITIONAL;Mod.enabled=true;HudSettings.get().uiScale=1;mc.options.guiScale().set(2);mc.resizeDisplay();
            server(p->{Jx3NativeEquipmentValidation.prepare(p);p.setGameMode(GameType.CREATIVE);RpgEquipmentSets.set(p,Jx3EquipmentSlot.PENDANT,net.minecraft.world.item.ItemStack.EMPTY);});
        }
        if(tick==40)RpgNetwork.CHANNEL.sendToServer(new RpgNetwork.OpenCharacter());
        if(tick==70){check(mc.screen instanceof Jx3CharacterScreen<?>,"Character missing");shot.accept("jx3-oct18-character-gui2.png");}
        if(tick==75)mc.screen.onClose();
        if(tick==85)RpgNetwork.CHANNEL.sendToServer(new RpgNetwork.OpenBackpack());
        if(tick==110){shot.accept("jx3-oct18-bag-controls-gui2.png");var b=bag().maxButtonPaint().bounds();check(b.height()==11&&b.y()-bag().getGuiTop()==2,"Title button centerline incorrect");}
        if(tick==115)openCatalog();
        if(tick==120){check(bag().itemCatalog().matches()>500,"Vanilla registry browser incomplete");bag().itemCatalog().input().setValue("minecraft:apple");check(bag().itemCatalog().matches()==1,"Item ID search failed");server(p->apples=apples(p));shot.accept("jx3-oct18-catalog-search.png");}
        if(tick==125)catalogClick(0);
        if(tick==140){server(p->check(apples(p)==apples+1,"Left click did not grant exactly one apple"));catalogClick(1);}
        if(tick==155){server(p->{check(apples(p)==apples+65,"Right click did not grant one stack");p.setGameMode(GameType.SURVIVAL);});}
        if(tick==170){RpgNetwork.CHANNEL.sendToServer(new RpgNetwork.InventoryAction("catalog_all",net.minecraft.core.registries.BuiltInRegistries.ITEM.getId(Items.APPLE)));shot.accept("jx3-oct18-catalog-survival.png");}
        if(tick==185){server(p->{check(apples(p)==apples+65,"Survival forged request granted items");p.setGameMode(GameType.CREATIVE);});}
        if(tick==190){startX=mc.player.getX();startZ=mc.player.getZ();key(GLFW.GLFW_KEY_W,true);RpgNetwork.CHANNEL.sendToServer(new RpgNetwork.InventoryAction("catalog_all",-1));}
        if(tick==200){key(GLFW.GLFW_KEY_W,false);check(Math.hypot(mc.player.getX()-startX,mc.player.getZ()-startZ)>.1,"Catalog blocked unfocused movement");server(p->check(apples(p)==apples+65,"Invalid registry request mutated inventory"));mc.options.guiScale().set(4);mc.resizeDisplay();}
        if(tick==210){check(bag().itemCatalog()!=null&&bag().itemCatalog().input().getValue().equals("minecraft:apple"),"Catalog resize lost search");shot.accept("jx3-oct18-catalog-gui4.png");bag().keyPressed(GLFW.GLFW_KEY_ESCAPE,0,0);check(bag().itemCatalog()==null,"Escape did not close only catalog");}
        if(tick==215){mc.screen.onClose();playerMenu(0);}
        if(tick==225){check(Jx3PartyUi.active(),"Avatar arrow did not open interaction menu");shot.accept("jx3-oct18-player-menu-gui4.png");startX=mc.player.getX();startZ=mc.player.getZ();key(GLFW.GLFW_KEY_W,true);}
        if(tick==240){key(GLFW.GLFW_KEY_W,false);check(Math.hypot(mc.player.getX()-startX,mc.player.getZ()-startZ)>.1,"Interaction menu blocked movement");Jx3PartyUi.clear();playerMenu(1);check(Jx3PartyUi.active(),"Avatar right click did not open menu");}
        if(tick==241){var hit=Jx3PartyUi.menuHit("队伍显示方式");check(hit!=null,"Display submenu missing");var v=Jx3UiMetrics.viewport(mc.getWindow().getGuiScaledWidth(),mc.getWindow().getGuiScaledHeight(),HudSettings.get().uiScale);click(v.screen(hit.x()+5),v.screen(hit.y()+5),0);}
        if(tick==242){
            var name=Jx3UiSkin.originalText("STR_TEAMMATE_WAY1","显示团队面板");var hit=Jx3PartyUi.menuHit(name);check(hit!=null,"Team visibility menu missing");
            boolean before=HudSettings.get().parts.get(HudLayout.Part.PARTY).visible;
            var view=Jx3UiMetrics.viewport(mc.getWindow().getGuiScaledWidth(),mc.getWindow().getGuiScaledHeight(),HudSettings.get().uiScale);
            click(view.screen(hit.x()+5),view.screen(hit.y()+5),0);
            check(HudSettings.get().parts.get(HudLayout.Part.PARTY).visible!=before&&!Jx3PartyUi.active(),"Menu checkbox did not apply and dismiss");
        }
        if(tick==245){Jx3PartyUi.clear();mc.options.guiScale().set(2);mc.resizeDisplay();mc.gui.getChat().addMessage(Component.literal("反馈校验甲"));mc.gui.getChat().addMessage(Component.literal("反馈校验乙"));mc.setScreen(new Jx3ChatScreen(""));}
        if(tick==255){var s=(Jx3ChatScreen)mc.screen;s.toggleSearch();s.searchInput().setValue("反馈校验甲");}
        if(tick==265){check(Jx3ChatPane.matchedMessageCount()==1,"Chat query did not filter messages");shot.accept("jx3-oct18-chat-search-match.png");}
        if(tick==268)((Jx3ChatScreen)mc.screen).searchInput().setValue("");
        if(tick==275)shot.accept("jx3-oct18-chat-search-hint.png");
        if(tick==280){((Jx3ChatScreen)mc.screen).searchInput().setValue("反馈校验甲");((Jx3ChatScreen)mc.screen).toggleSearch();}
        if(tick==285){check(Jx3ChatPane.matchedMessageCount()>1,"Hidden chat search still filtered messages");shot.accept("jx3-oct18-chat-search-closed.png");}
        if(tick==288)mc.screen.onClose();
        if(tick==295){HudSettings.set(saved);HudSettings.save();Config.GSON.instance().controlMode=mode;Mod.enabled=camera;mc.options.guiScale().set(gui);mc.resizeDisplay();Files.writeString(mc.gameDirectory.toPath().getParent().resolve("build/jx3-oct18-feedback-result.txt"),"PASS: original equipment AutoSize, aligned bag title controls, visible vanilla item catalog and ID search, actual one/stack packet grants, survival/invalid-ID rejection, GUI2/4 search retention, avatar left/right menu and movement, chat query/hint/hidden-filter reset. Controlled native callbacks; hardware input and customer NVIDIA not exercised.\n");return true;}
        return false;
    }
}
