package com.ultimate_kevin.mirror_moon_engine.rpg.client;

import com.ultimate_kevin.mirror_moon_engine.ClientInit;
import com.ultimate_kevin.mirror_moon_engine.mod.Mod;
import com.ultimate_kevin.mirror_moon_engine.rpg.model.*;
import com.ultimate_kevin.mirror_moon_engine.rpg.runtime.RpgServer;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.monster.Husk;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.Attributes;
import java.nio.file.Files;
import java.util.*;
import java.util.function.Consumer;

/** Actual ordinary Cast packets and server damage in the owned disposable martial world. */
public final class Jx3AssistantPlaybackValidation {
    private static final String P="mirror_moon_engine:jx3_assistant_playback/",A=P+"a",B=P+"b",BLOCKED=P+"blocked",CD=P+"cooldown",CAST=P+"cast",TAG="jx3_assistant_validation";
    private static volatile int targetId;
    private static volatile String failure="";
    private static int gui,previousA,previousB;
    private static com.mojang.blaze3d.platform.InputConstants.Key targetKey,assistantKey;
    private static net.minecraftforge.client.settings.KeyModifier assistantModifier;
    private static double scale;
    private static String profile;
    private static float stoppedHealth,castHealth;
    private static final List<String> custom=new ArrayList<>(),defaults=new ArrayList<>();
    private static final com.google.gson.JsonArray samples=new com.google.gson.JsonArray();
    private static void check(boolean value,String why){if(!value)throw new IllegalStateException(why);}
    private static Husk target(){return (Husk)Minecraft.getInstance().level.getEntity(targetId);}
    private static int mastery(String id){var s=RpgClient.LIBRARY.get(id);var l=s==null?new com.google.gson.JsonObject():SkillBookScreen.learning(s);return l.has("mastery")?l.get("mastery").getAsInt():0;}
    private static SkillDefinition skill(String id,int amount){
        var s=new SkillDefinition();s.id=id;s.name=id.equals(A)?"助手验证甲":id.equals(B)?"助手验证乙":"助手验证";s.ui.page=SkillUi.Page.MONSTER;
        s.cooldownTicks=0;s.range=16;s.growth.maxRank=2;s.growth.masteryPerCast=1;s.ui.autoPriority=id.equals(B)?100:10;
        var effect=s.effects.get(0);effect.amount=amount;effect.coefficient=0;effect.fixedCoefficient=0;effect.damageKind=SkillDefinition.DamageKind.FIXED;effect.canCrit=false;
        if(id.equals(A)){var g=new SkillRequirements.Group();var p=new SkillRequirements.Predicate();p.kind=SkillRequirements.Kind.TAG;p.key=TAG;g.predicates.add(p);s.castRequirements.groups.add(g);}
        if(id.equals(BLOCKED))s.costs.put("mana",10000d);
        if(id.equals(CD)){s.targetMode=SkillDefinition.TargetMode.SELF;s.participatesInGcd=false;s.cooldownTicks=200;effect.type=SkillDefinition.EffectType.PARTICLE;}
        if(id.equals(CAST)){s.castMode=SkillDefinition.CastMode.CAST;s.castTicks=30;s.allowMovement=true;}
        return s;
    }
    private static void toggle(){
        var mc=Minecraft.getInstance();var hud=HudSettings.get();var view=Jx3UiMetrics.viewport(mc.getWindow().getGuiScaledWidth(),mc.getWindow().getGuiScaledHeight(),hud.uiScale);
        var frame=Jx3Hud.rectangleDesign(hud,HudLayout.Part.PRIMARY,view.width(),view.height());var r=Jx3ActionBars.control("CheckBox_Assisant");
        check(Jx3ActionBars.clickControls(mc,view.screen(frame.x()+(r.x()+r.width()/2d)*frame.scale()),view.screen(frame.y()+(r.y()+r.height()/2d)*frame.scale()),0),"Original assistant HUD switch missed");
    }
    private static void observe(List<String> sequence){int a=mastery(A),b=mastery(B);for(int i=previousA;i<a;i++)sequence.add("A");for(int i=previousB;i<b;i++)sequence.add("B");previousA=a;previousB=b;}
    private static void snapshot(String name){var s=new com.google.gson.JsonObject();s.addProperty("name",name);s.addProperty("enabled",Jx3SkillAssistant.enabled());s.addProperty("health",target().getHealth());s.addProperty("a",mastery(A));s.addProperty("b",mastery(B));s.addProperty("cast",mastery(CAST));s.add("gcd",RpgClient.state.get("gcd").deepCopy());samples.add(s);}
    public static boolean tick(int tick,Consumer<String> shot)throws Exception{
        var mc=Minecraft.getInstance();
        if(tick==0){
            mc.setScreen(null);targetKey=ClientInit.cycleTarget.getKey();assistantKey=ClientInit.skillAssistant.getKey();assistantModifier=ClientInit.skillAssistant.getKeyModifier();gui=mc.options.guiScale().get();scale=HudSettings.get().uiScale;HudSettings.get().uiScale=.75;mc.options.guiScale().set(2);mc.resizeDisplay();
            mc.getSingleplayerServer().execute(()->{try{
                var p=mc.getSingleplayerServer().getPlayerList().getPlayer(mc.player.getUUID());var r=RpgServer.get(p.server);var c=r.character(p);r.trainingReset(p);
                for(var s:List.of(skill(A,7),skill(B,11),skill(BLOCKED,13),skill(CD,0),skill(CAST,17))){r.library.publish(s,r.library.revision(s.id));c.skillRanks.put(s.id,1);c.mastery.remove(s.id);}
                p.addTag(TAG);check(r.reload(),"Assistant fixtures did not reload");
                for(var e:Map.of(84,BLOCKED,85,CD,86,A,87,B,88,CAST).entrySet()){r.equip(p,new com.ultimate_kevin.mirror_moon_engine.rpg.network.RpgNetwork.Equip(e.getKey(),e.getValue()));check(c.loadout.get(e.getKey()).equals(e.getValue()),"Assistant fixture was not equipped");}
                var target=new Husk(EntityType.HUSK,p.serverLevel());target.setNoAi(true);target.setSilent(true);target.getAttribute(Attributes.MAX_HEALTH).setBaseValue(1000);target.setHealth(1000);target.setPos(p.getX(),p.getY(),p.getZ()+3);p.serverLevel().addFreshEntity(target);targetId=target.getId();r.syncProgress(p);
            }catch(Exception e){failure=e.toString();}});
        }
        if(tick==16){check(failure.isEmpty()&&targetId>0&&target()!=null,"Assistant preparation failed: "+failure);profile=Jx3SkillAssistantPanel.profile();Mod.lockOnTarget=target();PlayerCastSettings.assistantCustomized(Jx3SkillAssistantPanel.owner(),true);PlayerCastSettings.assistantQueue(profile,List.of(BLOCKED,CD,B,A));check(RpgClient.state.getAsJsonArray("tags").asList().stream().anyMatch(t->t.getAsString().equals(TAG)),"Server-only tag was absent from assistant preflight");RpgClient.castSlot(85);}
        if(tick==20)RpgClient.castSlot(86);
        if(tick==40){check(mastery(A)==1&&RpgClient.state.get("combat").getAsBoolean(),"Manual opening skill did not enter real combat");previousA=mastery(A);previousB=mastery(B);toggle();check(Jx3SkillAssistant.enabled(),"HUD switch did not start the assistant");}
        if(tick>40&&tick<=150)observe(custom);
        if(tick==85){snapshot("custom active");shot.accept("jx3-assistant-playback-custom-gear.png");}
        if(tick==150){toggle();check(!Jx3SkillAssistant.enabled()&&custom.size()>=3&&custom.get(0).equals("B")&&custom.get(1).equals("A")&&custom.get(2).equals("B"),"Custom queue did not skip unusable cells and walk B,A,B: "+custom);check(mastery(BLOCKED)==0&&mastery(CD)==1,"Unavailable resource/cooldown skill was auto-cast");stoppedHealth=target().getHealth();snapshot("custom stopped");}
        if(tick==165){check(target().getHealth()==stoppedHealth,"Stopping the assistant continued instant damage");PlayerCastSettings.assistantCustomized(Jx3SkillAssistantPanel.owner(),false);previousA=mastery(A);previousB=mastery(B);toggle();}
        if(tick>165&&tick<=255)observe(defaults);
        if(tick==200){HudSettings.get().uiScale=1.25;mc.options.guiScale().set(4);mc.resizeDisplay();}
        if(tick==210){snapshot("default active");shot.accept("jx3-assistant-playback-priority-gear.png");}
        if(tick==225){HudSettings.get().uiScale=.75;mc.options.guiScale().set(2);mc.resizeDisplay();}
        if(tick==255){toggle();check(defaults.size()>=2&&defaults.stream().allMatch(v->v.equals("B")),"Default assistant ignored descending priority: "+defaults);PlayerCastSettings.assistantCustomized(Jx3SkillAssistantPanel.owner(),true);PlayerCastSettings.assistantQueue(profile,List.of(CAST));}
        if(tick==285){
            castHealth=target().getHealth();mc.setScreen(new Jx3MiddleMapScreen());
            ClientInit.skillAssistant.setKeyModifierAndCode(net.minecraftforge.client.settings.KeyModifier.NONE,com.mojang.blaze3d.platform.InputConstants.Type.KEYSYM.getOrCreate(org.lwjgl.glfw.GLFW.GLFW_KEY_F9));net.minecraft.client.KeyMapping.resetMapping();
            check(Jx3ScreenSkillInput.key(org.lwjgl.glfw.GLFW.GLFW_KEY_F9,0,org.lwjgl.glfw.GLFW.GLFW_PRESS,0)&&Jx3SkillAssistant.enabled(),"Assistant hotkey did not work over the original map");
            check(Jx3ScreenSkillInput.key(org.lwjgl.glfw.GLFW.GLFW_KEY_F9,0,org.lwjgl.glfw.GLFW.GLFW_REPEAT,0)&&Jx3SkillAssistant.enabled(),"OS repeat toggled the assistant again");
        }
        if(tick==290){mc.setScreen(null);ClientInit.skillAssistant.setKeyModifierAndCode(assistantModifier,assistantKey);net.minecraft.client.KeyMapping.resetMapping();}
        if(tick==300){check(RpgClient.state.getAsJsonObject("cast").has("id")&&RpgClient.state.getAsJsonObject("cast").get("id").getAsString().equals(CAST),"Assistant did not start the real cast-time skill");shot.accept("jx3-assistant-playback-cast-bar.png");}
        if(tick==305)toggle();
        if(tick==335){check(mastery(CAST)==1&&target().getHealth()<castHealth,"Stopping only the assistant interrupted the accepted cast");castHealth=target().getHealth();toggle();}
        if(tick==345)mc.setScreen(new Jx3MiddleMapScreen());
        if(tick==350){check(RpgClient.state.getAsJsonObject("cast").size()>0,"Second real cast did not start");check(Jx3ScreenSkillInput.key(ClientInit.cancelCast.getKey().getValue(),0,org.lwjgl.glfw.GLFW.GLFW_PRESS,0),"Cancel hotkey was blocked by the map");}
        if(tick==355){
            mc.setScreen(new Jx3ChatScreen("draft"));
            check(!Jx3ScreenSkillInput.key(ClientInit.cancelCast.getKey().getValue(),0,org.lwjgl.glfw.GLFW.GLFW_PRESS,0),"Cancel shortcut consumed focused chat input");
            check(mc.screen.charTyped('x',0)&&((Jx3ChatScreen)mc.screen).messageInput().getValue().endsWith("x"),"Focused chat lost its character");
        }
        if(tick==357)mc.setScreen(new Jx3MiddleMapScreen());
        if(tick==365){check(!Jx3SkillAssistant.enabled()&&RpgClient.state.getAsJsonObject("cast").size()==0&&target().getHealth()==castHealth,"Cancel key did not stop both assistant and pending cast");snapshot("cancelled");shot.accept("jx3-assistant-playback-cancelled.png");}
        if(tick==385){
            mc.setScreen(null);check(ClientInit.cycleTarget.getKey().equals(targetKey),"Assistant replaced the existing target-cycle key");
            mc.getSingleplayerServer().execute(()->{try{var p=mc.getSingleplayerServer().getPlayerList().getPlayer(mc.player.getUUID());var r=RpgServer.get(p.server);r.trainingReset(p);var c=r.character(p);for(String id:List.of(A,B,BLOCKED,CD,CAST)){c.skillRanks.remove(id);c.mastery.remove(id);r.library.delete(id,r.library.revision(id));}p.removeTag(TAG);r.reload();r.equip(p,new com.ultimate_kevin.mirror_moon_engine.rpg.network.RpgNetwork.Equip(87,"mirror_moon_engine:jx3_martial_validation/learn"));if(p.serverLevel().getEntity(targetId)!=null)p.serverLevel().getEntity(targetId).discard();r.syncProgress(p);}catch(Exception e){failure=e.toString();}});
            Mod.lockOnTarget=null;HudSettings.get().uiScale=scale;mc.options.guiScale().set(gui);mc.resizeDisplay();
        }
        if(tick==405){
            check(failure.isEmpty(),"Assistant fixture cleanup failed: "+failure);var output=mc.gameDirectory.toPath().toAbsolutePath().normalize().getParent().resolve("build");Files.createDirectories(output.resolve("ui-port"));var metrics=new com.google.gson.JsonObject();metrics.add("custom",SkillCodec.GSON.toJsonTree(custom));metrics.add("defaults",SkillCodec.GSON.toJsonTree(defaults));metrics.add("samples",samples);Files.writeString(output.resolve("ui-port/assistant-playback-native-metrics.json"),SkillCodec.GSON.toJson(metrics));
            Files.writeString(output.resolve("jx3-assistant-playback-client-result.txt"),"PASS\nActual HUD toggle and original gear, ordinary authored-skill Cast packets, real server damage and mastery, custom B,A,B cycle with resource/cooldown skips, default descending priority, server-only TAG requirement, real cast-time completion after stopping assistant, X cancelling assistant and cast, original target-cycle key retained; GUI2/4 active gear, toggle/repeat and cancel over the map, focused chat x retained. Controlled callbacks only; native macro/init queue/Append/hoard, physical input/IME and externalTCP remain incomplete.\n");return true;
        }
        return false;
    }
}
