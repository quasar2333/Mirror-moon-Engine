package com.ultimate_kevin.mirror_moon_engine.validation;

import com.ultimate_kevin.mirror_moon_engine.mod.Mod;
import com.ultimate_kevin.mirror_moon_engine.rpg.client.*;
import com.ultimate_kevin.mirror_moon_engine.rpg.model.HudLayout;
import com.ultimate_kevin.mirror_moon_engine.rpg.network.RpgNetwork;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.components.*;
import net.minecraft.client.gui.screens.*;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.client.multiplayer.resolver.ServerAddress;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import com.google.gson.JsonObject;
import java.nio.file.*;

/** Two separate native clients with actual network data; no local integrated server or fake players. */
public final class Jx3NetworkClientValidation {
    private static boolean connected,done,observer;
    private static int titles,ticks,stage,wait,finish;
    private static long began=System.nanoTime();
    private static String capture;
    private static Path directory(){return Path.of(System.getProperty("mirrorMoon.networkValidation"));}
    private static void check(boolean value,String message){if(!value)throw new IllegalStateException(message);}
    private static void record(String value)throws Exception{Files.writeString(directory().resolve(observer?"observer-result.txt":"primary-result.txt"),value);}
    private static void request(String value)throws Exception{Files.writeString(directory().resolve("request.txt"),value);}
    private static JsonObject other(){return RpgClient.PARTY.stream().filter(p->!p.get("account").getAsString().equals(Minecraft.getInstance().player.getGameProfile().getName())).findFirst().orElseThrow();}
    private static Jx3BackpackScreen bag(){check(Minecraft.getInstance().screen instanceof Jx3BackpackScreen,"Original network backpack hook failed");return (Jx3BackpackScreen)Minecraft.getInstance().screen;}
    private static void press(String text){var button=bag().children().stream().filter(c->c instanceof Button b&&b.getMessage().getString().equals(text)).map(c->(Button)c).findFirst().orElseThrow();check(button.active,"Network bag button disabled "+text);bag().mouseClicked(button.getX()+button.getWidth()/2d,button.getY()+button.getHeight()/2d,0);bag().mouseReleased(button.getX()+button.getWidth()/2d,button.getY()+button.getHeight()/2d,0);}
    private static void slot(int index){var mc=Minecraft.getInstance();var s=bag();var slot=s.getMenu().slots.stream().filter(v->v.container==mc.player.getInventory()&&v.getContainerSlot()==index).findFirst().orElseThrow();double x=s.getGuiLeft()+slot.x+8,y=s.getGuiTop()+slot.y+8;s.mouseClicked(x,y,0);s.mouseReleased(x,y,0);}
    private static int diamonds(){return Minecraft.getInstance().player.getInventory().items.stream().filter(i->i.is(net.minecraft.world.item.Items.DIAMOND)).mapToInt(net.minecraft.world.item.ItemStack::getCount).sum();}
    private static void chooseOther(){var mc=Minecraft.getInstance();int index=RpgClient.PARTY.indexOf(other());var box=Jx3PartyFrames.cell(index);var r=Jx3Hud.rectangle(HudSettings.get(),HudLayout.Part.PARTY,mc.getWindow().getGuiScaledWidth(),mc.getWindow().getGuiScaledHeight());double x=r.x()+(box.x()+box.width()/2d)*r.scale(),y=r.y()+(box.y()+box.height()/2d)*r.scale();((com.ultimate_kevin.mirror_moon_engine.mixin.MouseInputAccessor)mc.mouseHandler).mirrorMoon$onMove(mc.getWindow().getWindow(),x*mc.getWindow().getScreenWidth()/mc.getWindow().getGuiScaledWidth(),y*mc.getWindow().getScreenHeight()/mc.getWindow().getGuiScaledHeight());check(RpgHud.click(mc,0),"Original real-client party click missed");check(Mod.lockOnTarget!=null&&Mod.lockOnTarget.getUUID().toString().equals(other().get("uuid").getAsString()),"Original party click selected wrong real client");}
    private static void next(int value){stage=value;wait=0;}
    @SubscribeEvent public static void tick(TickEvent.ClientTickEvent event){
        if(event.phase!=TickEvent.Phase.END||System.getProperty("mirrorMoon.networkValidation")==null||done)return;
        var mc=Minecraft.getInstance();observer="observer".equals(System.getProperty("mirrorMoon.networkRole"));
        try{
            if((System.nanoTime()-began)/1e9>360)throw new IllegalStateException("Network validation timed out at stage "+stage);
            if(!connected&&mc.screen instanceof TitleScreen&&mc.getOverlay()==null&&++titles>40){connected=true;String address="127.0.0.1:25576";ConnectScreen.startConnecting(mc.screen,mc,ServerAddress.parseString(address),new ServerData("JX3 local validation",address,false),false);}
            if(mc.player==null||!RpgClient.ready)return;
            check(mc.getSingleplayerServer()==null,"Network fixture unexpectedly used an integrated server");
            if(++ticks%10==0)RpgNetwork.CHANNEL.sendToServer(new RpgNetwork.Watch(Mod.lockOnTarget==null?-1:Mod.lockOnTarget.getId(),-1));
            mc.options.pauseOnLostFocus=false;
            if(stage==0){if(RpgClient.PARTY.size()!=2||!Jx3PartyFrames.ready())return;mc.getWindow().setTitle(observer?"镜月 · 联机观察客户端":"镜月 · 联机操作客户端");Mod.setEnabled(mc,true);HudSettings.get().parts.get(HudLayout.Part.PARTY).visible=true;next(1);}
            wait++;
            if(observer){
                if(stage==1){check(diamonds()==0,"Observer inherited primary inventory");Files.writeString(directory().resolve("observer-ready.txt"),"READY actual second client");next(2);}
                if(stage==2&&Files.isRegularFile(directory().resolve("server-result.txt"))){check(Files.readString(directory().resolve("server-result.txt")).startsWith("PASS"),"Dedicated server verification failed");check(diamonds()==0,"Observer received primary diamonds");capture="jx3-network-observer.png";record("PASS: actual second native Minecraft client with no integrated server; original roster shows both real network players; own inventory remains empty.\n");done=true;}
                return;
            }
            if(stage==1&&Files.isRegularFile(directory().resolve("observer-ready.txt"))){check(diamonds()==36,"Network bag fixture not synchronized");mc.setScreen(new InventoryScreen(mc.player));press("堆叠");next(2);}
            else if(stage==2&&wait>30){check(diamonds()==36&&mc.player.getInventory().getItem(9).getCount()==36,"Original stack button did not merge on dedicated server");press("拆分");slot(9);next(3);}
            else if(stage==3&&wait>5){check(bag().quantityInput()!=null,"Original network quantity dialog missing");bag().keyPressed(org.lwjgl.glfw.GLFW.GLFW_KEY_ENTER,0,0);next(4);}
            else if(stage==4&&wait>30){check(bag().getMenu().getCarried().getCount()==18&&diamonds()==18,"Network split acknowledgement wrong");press("拆分");slot(11);next(5);}
            else if(stage==5&&wait>30){check(diamonds()==36&&bag().getMenu().getCarried().isEmpty(),"Network split/place lost or duplicated items");Screenshot.grab(mc.gameDirectory,"jx3-network-backpack.png",mc.getMainRenderTarget(),c->{});mc.setScreen(null);chooseOther();request("health");next(6);}
            else if(stage==6&&other().get("health").getAsFloat()==5&&other().getAsJsonArray("buffs").asList().stream().anyMatch(v->v.getAsJsonObject().get("type").getAsString().equals("SLOW"))){capture="jx3-network-party-negative-state.png";RpgClient.castSlot(0);next(7);}
            else if(stage==7&&other().get("health").getAsFloat()==9){capture="jx3-network-real-heal.png";Mod.lockOnTarget=null;request("far");next(8);}
            else if(stage==8&&other().has("distance")&&other().get("distance").getAsDouble()>900){check(other().get("online").getAsBoolean(),"Unloaded real player disappeared from roster");capture="jx3-network-distant-roster.png";request("near");next(9);}
            else if(stage==9&&other().has("distance")&&other().get("distance").getAsDouble()<5&&wait>30){chooseOther();request("finish");next(10);}
            else if(stage==10&&Files.isRegularFile(directory().resolve("server-result.txt"))){check(Files.readString(directory().resolve("server-result.txt")).startsWith("PASS"),"Dedicated server rejected final conservation checks");record("PASS: actual primary native client connected to installed dedicated Forge using normal release; original bag stack/split18/place via network conserved36 diamonds; click actual second player; health12to5 and real SLOW state synchronized; client healing skill5to9; actual distant player1000 remains in roster and returns; no integrated server.\nStill pending: complete multiplayer death/cross-dimension/reconnect/permissions and full original-game behavior.\n");done=true;}
        }catch(Exception error){done=true;capture="jx3-network-failure.png";try{record("FAIL stage="+stage+" "+error);}catch(Exception ignored){}com.mojang.logging.LogUtils.getLogger().error("JX3 native network validation failed",error);}
    }
    @SubscribeEvent public static void render(TickEvent.RenderTickEvent event){if(event.phase!=TickEvent.Phase.END||System.getProperty("mirrorMoon.networkValidation")==null)return;var mc=Minecraft.getInstance();if(capture!=null){String name=capture;capture=null;Screenshot.grab(mc.gameDirectory,name,mc.getMainRenderTarget(),c->{});}if(done&&++finish==120)mc.stop();}
}
