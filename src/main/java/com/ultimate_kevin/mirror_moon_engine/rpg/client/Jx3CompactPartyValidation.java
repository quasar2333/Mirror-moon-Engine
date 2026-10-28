package com.ultimate_kevin.mirror_moon_engine.rpg.client;

import com.google.gson.JsonObject;
import com.ultimate_kevin.mirror_moon_engine.client.ControlMode;
import com.ultimate_kevin.mirror_moon_engine.config.Config;
import com.ultimate_kevin.mirror_moon_engine.mixin.MouseInputAccessor;
import com.ultimate_kevin.mirror_moon_engine.mod.Mod;
import com.ultimate_kevin.mirror_moon_engine.rpg.model.*;
import com.ultimate_kevin.mirror_moon_engine.rpg.network.RpgNetwork;
import com.ultimate_kevin.mirror_moon_engine.rpg.runtime.RpgServer;
import net.minecraft.client.Minecraft;
import net.minecraft.server.level.*;
import net.minecraft.world.effect.*;
import org.lwjgl.glfw.GLFW;
import java.nio.file.Files;
import java.util.*;
import java.util.function.Consumer;

/** Disposable server roster, real skill activation and client callback acceptance. */
public final class Jx3CompactPartyValidation {
    private static String A="mirror_moon_engine:party_heart_a",B="mirror_moon_engine:party_heart_b";
    private static final List<ServerPlayer> created=new ArrayList<>();
    private static ServerPlayer near;
    private static HudLayout saved;
    private static int gui,waitTicks;
    private static ControlMode mode;
    private static boolean camera;
    private static void check(boolean value,String reason){if(!value)throw new IllegalStateException(reason);}
    private static void server(Consumer<ServerPlayer> action)throws Exception{var mc=Minecraft.getInstance();mc.getSingleplayerServer().submit(()->{action.accept(mc.getSingleplayerServer().getPlayerList().getPlayer(mc.player.getUUID()));return null;}).get();}
    private static ServerPlayer player(ServerPlayer viewer,ServerLevel level,String name,double x){
        var p=new net.minecraftforge.common.util.FakePlayer(level,new com.mojang.authlib.GameProfile(UUID.randomUUID(),name));p.moveTo(x,level==viewer.level()?viewer.getY():128,viewer.getZ(),0,0);p.setNoGravity(true);
        if(level==viewer.level())viewer.connection.send(new net.minecraft.network.protocol.game.ClientboundPlayerInfoUpdatePacket(net.minecraft.network.protocol.game.ClientboundPlayerInfoUpdatePacket.Action.ADD_PLAYER,p));
        level.addNewPlayer(p);var r=RpgServer.get(viewer.server);r.trainingReset(p);r.setRole(p,"天策","SWORD");created.add(p);return p;
    }
    private static void pointer(double x,double y,boolean click,int button){var mc=Minecraft.getInstance();var w=mc.getWindow();var m=(MouseInputAccessor)mc.mouseHandler;m.mirrorMoon$onMove(w.getWindow(),x*w.getScreenWidth()/w.getGuiScaledWidth(),y*w.getScreenHeight()/w.getGuiScaledHeight());if(click){m.mirrorMoon$onPress(w.getWindow(),button,GLFW.GLFW_PRESS,0);m.mirrorMoon$onPress(w.getWindow(),button,GLFW.GLFW_RELEASE,0);}}
    private static void menu(String label,boolean click){var hit=Jx3PartyUi.menuHit(label);check(hit!=null,"Missing menu: "+label);var w=Minecraft.getInstance().getWindow();var v=Jx3UiMetrics.viewport(w.getGuiScaledWidth(),w.getGuiScaledHeight(),HudSettings.get().uiScale);pointer(v.screen(hit.x()+hit.width()/2d),v.screen(hit.y()+hit.height()/2d),click,0);}
    private static void openMenu(){var mc=Minecraft.getInstance();var w=mc.getWindow();var r=Jx3Hud.rectangle(HudSettings.get(),HudLayout.Part.PLAYER,w.getGuiScaledWidth(),w.getGuiScaledHeight());var b=Jx3UiSkin.layout("player").rectangle("Btn_RoleChange",24,24);pointer(r.x()+(b.x()+b.width()/2d)*.5*r.scale(),r.y()+(b.y()+b.height()/2d)*.5*r.scale(),true,0);check(Jx3PartyUi.active(),"Avatar menu failed");}
    private static JsonObject near(){return RpgClient.PARTY.stream().filter(v->v.get("account").getAsString().equals("Jx3Near")).findFirst().orElseThrow();}
    private static void clickNear(int button){var mc=Minecraft.getInstance();var w=mc.getWindow();var r=Jx3Hud.rectangle(HudSettings.get(),HudLayout.Part.PARTY,w.getGuiScaledWidth(),w.getGuiScaledHeight());int row=Jx3CompactParty.indices().indexOf(RpgClient.PARTY.indexOf(near()));check(row>=0,"Near member outside compact roster");var box=Jx3CompactParty.cell(row);pointer(r.x()+80*r.scale(),r.y()+(box.y()+16)*r.scale(),true,button);}
    public static boolean tick(int realTick,Consumer<String> shot)throws Exception{
        int tick=realTick-waitTicks;
        var syncedNear=RpgClient.PARTY.stream().filter(v->v.has("account")&&v.get("account").getAsString().equals("Jx3Near")).findFirst().orElse(null);
        boolean pending=tick==50&&(RpgClient.PARTY.size()!=5||syncedNear==null||!syncedNear.has("kungfu"))
                ||tick==115&&(syncedNear==null||!syncedNear.has("health")||syncedNear.get("health").getAsDouble()!=5||syncedNear.getAsJsonArray("buffs").size()<2)
                ||tick==180&&(syncedNear==null||!syncedNear.has("kungfu")||!syncedNear.getAsJsonObject("kungfu").get("id").getAsString().equals(B))
                ||tick==255&&(syncedNear==null||syncedNear.get("online").getAsBoolean())
                ||tick==335&&!RpgClient.PARTY.isEmpty();
        if(pending&&waitTicks<400){waitTicks++;return false;}
        var mc=Minecraft.getInstance();
        if(tick==20){
            check(mc.getSingleplayerServer().getWorldData().getLevelName().equals("MirrorMoon-JX3-Backpack-Validation"),"Wrong world");saved=SkillCodec.GSON.fromJson(SkillCodec.GSON.toJson(HudSettings.get()),HudLayout.class);gui=mc.options.guiScale().get();mode=Config.GSON.instance().controlMode;camera=Mod.enabled;
            Config.GSON.instance().controlMode=ControlMode.TRADITIONAL;Mod.enabled=true;HudSettings.get().uiScale=1;HudSettings.get().partyCompact=false;HudSettings.get().parts.get(HudLayout.Part.PARTY).visible=true;mc.options.guiScale().set(2);mc.resizeDisplay();mc.setScreen(null);
            server(p->{var r=RpgServer.get(p.server);var board=p.getScoreboard();var previous=board.getPlayerTeam("jx3_compact");if(previous!=null)board.removePlayerTeam(previous);var team=board.addPlayerTeam("jx3_compact");board.addPlayerToTeam(p.getScoreboardName(),team);
                near=player(p,p.serverLevel(),"Jx3Near",p.getX()+3);player(p,p.serverLevel(),"Jx3Mate",p.getX()+5);player(p,p.server.getLevel(net.minecraft.world.level.Level.NETHER),"Jx3Other",0);
                for(var v:created)board.addPlayerToTeam(v.getScoreboardName(),team);board.addPlayerToTeam("ZOffline",team);
                A=r.library.all().stream().filter(h->h.kungfu.heart()&&h.ui.schoolId==1&&h.kungfu.mountId==10026).map(h->h.id).findFirst().orElse(A);
                B=r.library.all().stream().filter(h->h.kungfu.heart()&&h.ui.schoolId==1&&h.kungfu.mountId==10062).map(h->h.id).findFirst().orElse(B);
                try{for(var heart:List.of(Jx3KungfuValidation.heart(A,10026,true),Jx3KungfuValidation.heart(B,10062,true))){heart.cooldownTicks=0;heart.growth.minimumLevel=1;r.library.publish(heart,r.library.revision(heart.id));}}catch(Exception e){throw new IllegalStateException(e);}
                check(r.reload(),"Skill reload failed");check(r.activateKungfu(near,new RpgNetwork.ActivateKungfu(A,r.character(near).activeKungfu,r.library.revision(A))),"Server heart activation failed");near.setHealth(12);
            });
        }
        if(tick==50){check(RpgClient.PARTY.size()==5,"Server roster incomplete after bounded wait: "+RpgClient.PARTY.size());check(near().has("kungfu")&&near().getAsJsonObject("kungfu").get("id").getAsString().equals(A),"Active custom heart not synchronized");openMenu();menu("队伍显示方式",true);}
        if(tick==60){menu("显示小队面板",true);check(HudSettings.get().partyCompact&&!Jx3PartyUi.active(),"Compact display did not apply and dismiss");check(Jx3CompactParty.indices().size()==4,"Compact roster must exclude self");}
        if(tick==80)shot.accept("jx3-compact-party-heart-gui2.png");
        if(tick==90){Mod.lockOnTarget=null;clickNear(0);check(Mod.lockOnTarget!=null&&Mod.lockOnTarget.getUUID().equals(near.getUUID()),"Compact cell did not select tracked teammate");server(p->{near.setHealth(5);near.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN,400,0));near.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED,400,0));});}
        if(tick==115){check(near().get("health").getAsDouble()==5&&near().getAsJsonArray("buffs").size()>=2,"Live health and status snapshot missing");shot.accept("jx3-compact-party-target-debuff.png");}
        if(tick==120){openMenu();menu("队伍显示方式",true);}
        if(tick==125)menu("显示小队面板",false);
        if(tick==135)shot.accept("jx3-compact-party-display-menu.png");
        if(tick==140){menu("显示门派图标",true);check(!HudSettings.get().partyKungfuIcon,"School preference did not apply");}
        if(tick==155)shot.accept("jx3-compact-party-school.png");
        if(tick==160)server(p->{var r=RpgServer.get(p.server);check(r.activateKungfu(near,new RpgNetwork.ActivateKungfu(B,r.character(near).activeKungfu,r.library.revision(B))),"Second real heart activation failed");});
        if(tick==180){check(near().getAsJsonObject("kungfu").get("id").getAsString().equals(B)&&near().getAsJsonObject("kungfu").get("iconId").getAsInt()==632,"Team heart change did not synchronize");openMenu();menu("队伍显示方式",true);}
        if(tick==185)menu("显示小队面板",false);
        if(tick==195){menu("显示心法图标",true);check(HudSettings.get().partyKungfuIcon,"Heart preference did not apply");mc.options.guiScale().set(4);mc.resizeDisplay();}
        if(tick==215){var w=mc.getWindow();var r=Jx3Hud.rectangle(HudSettings.get(),HudLayout.Part.PARTY,w.getGuiScaledWidth(),w.getGuiScaledHeight());var last=Jx3CompactParty.cell(3);check(r.x()>=0&&r.y()>=0&&r.x()+r.width()<=w.getGuiScaledWidth()&&r.y()+r.height()<=w.getGuiScaledHeight()&&(last.y()+last.height())*r.scale()<=r.height()+.001,"Compact bounds clipped last row");shot.accept("jx3-compact-party-switched-heart-gui4.png");}
        if(tick==220)clickNear(1);
        if(tick==230){check(Jx3PartyUi.active(),"Compact member context menu missing");shot.accept("jx3-compact-party-member-menu.png");}
        if(tick==235){Jx3PartyUi.clear();server(p->{RpgServer.get(p.server).logout(near);near.discard();});}
        if(tick==255){check(!near().get("online").getAsBoolean(),"Disconnected teammate retained online state");Mod.lockOnTarget=null;clickNear(0);check(Mod.lockOnTarget==null,"Offline compact cell targeted stale entity");shot.accept("jx3-compact-party-offline.png");}
        if(tick==260){openMenu();menu("队伍显示方式",true);}
        if(tick==270){menu("显示团队面板",true);check(!HudSettings.get().partyCompact&&HudSettings.get().parts.get(HudLayout.Part.PARTY).visible,"Raid view did not return");}
        if(tick==285)shot.accept("jx3-compact-party-raid-return.png");
        if(tick==290){openMenu();menu("队伍显示方式",true);}
        if(tick==300){menu("显示团队面板",true);check(!HudSettings.get().parts.get(HudLayout.Part.PARTY).visible,"Selected display did not toggle off");}
        if(tick==310){server(p->{var board=p.getScoreboard();board.removePlayerTeam(board.getPlayerTeam("jx3_compact"));for(var v:created){RpgServer.get(p.server).logout(v);v.discard();}});}
        if(tick==335){check(RpgClient.PARTY.isEmpty(),"Leaving party kept stale roster");HudSettings.set(saved);HudSettings.save();Jx3PartyUi.clear();Config.GSON.instance().controlMode=mode;Mod.enabled=camera;mc.options.guiScale().set(gui);mc.resizeDisplay();Files.writeString(mc.gameDirectory.toPath().getParent().resolve("build/jx3-compact-party-result.txt"),"PASS: original Teammate artwork/half-pixel layout; actual five-member server roster, own group excludes self, school/heart menu; real custom heart A->B activation and synchronized icon632; health12->5 and positive/negative status; tracked-player selection, other-dimension/offline rows, offline stale selection rejected; GUI2/4 complete bounds, native popup submenu/check-with-child, switch to raid/hide, cleanup. Controlled native callbacks and integrated server; not physical input or Windows/two-client acceptance.\n");return true;}
        return false;
    }
}
