package com.ultimate_kevin.mirror_moon_engine.validation;

import com.ultimate_kevin.mirror_moon_engine.rpg.client.*;
import com.ultimate_kevin.mirror_moon_engine.rpg.runtime.RpgServer;
import com.ultimate_kevin.mirror_moon_engine.rpg.network.RpgNetwork;
import com.ultimate_kevin.mirror_moon_engine.mod.Mod;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.world.level.*;
import net.minecraft.world.level.levelgen.*;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import net.minecraft.core.registries.Registries;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import java.nio.file.*;

/** Production-only driver; identical backpack/skill checks compiled in a separate test-module package. */
public final class InstalledJx3Capture {
    private static final String WORLD="MirrorMoon-Installed-JX3-Validation";
    private static boolean opened,started,done;
    private static int titleTicks,ticks,waitFrames,finishFrames;
    private static volatile boolean restartVerified;
    private static volatile boolean serverPrepared;
    private static volatile String preparationError="";
    private static String capture;
    private static void log(String value){com.mojang.logging.LogUtils.getLogger().info("Installed JX3 validation: {}",value);}
    private static void shot(String name){capture=name;waitFrames=0;}
    @SubscribeEvent public static void tick(TickEvent.ClientTickEvent event){
        if(event.phase!=TickEvent.Phase.END||done||!Boolean.getBoolean("mirrorMoon.productionValidation"))return;
        var mc=Minecraft.getInstance();
        if(!opened&&mc.screen!=null&&(mc.screen instanceof TitleScreen||mc.screen.getClass().getSimpleName().equals("AccessibilityOnboardingScreen"))&&mc.getOverlay()==null&&++titleTicks>40){
            opened=true;var flow=mc.createWorldOpenFlows();
            if(Files.exists(mc.gameDirectory.toPath().resolve("saves/"+WORLD+"/level.dat")))flow.loadLevel(mc.screen,WORLD);
            else{
                var rules=new GameRules();rules.getRule(GameRules.RULE_DOMOBSPAWNING).set(false,null);rules.getRule(GameRules.RULE_DAYLIGHT).set(false,null);
                flow.createFreshLevel(WORLD,new LevelSettings(WORLD,GameType.SURVIVAL,false,net.minecraft.world.Difficulty.NORMAL,true,rules,WorldDataConfiguration.DEFAULT),
                        new WorldOptions(20260930L,false,false),r->r.registryOrThrow(Registries.WORLD_PRESET).getHolderOrThrow(WorldPresets.FLAT).value().createWorldDimensions());
            }
        }
        if(mc.player==null||!RpgClient.ready||mc.getSingleplayerServer()==null)return;
        if(!started){
            started=true;mc.options.pauseOnLostFocus=false;mc.getTutorial().setStep(net.minecraft.client.tutorial.TutorialSteps.NONE);
            Mod.setEnabled(mc,true);Mod.yaw=-25;Mod.pitch=33;Mod.zoom=2;mc.getWindow().setTitle("镜月 · 安装版剑网三 UI 验收");
            var uuid=mc.player.getUUID();var forms=WorkshopFiles.examples().stream().filter(s->s.id.contains(":forms/")).toList();
            mc.getSingleplayerServer().execute(()->{
                try{
                var p=mc.getSingleplayerServer().getPlayerList().getPlayer(uuid);var level=p.serverLevel();level.setDayTime(6000);
                int y=level.getHeight(Heightmap.Types.MOTION_BLOCKING,0,0);p.connection.teleport(.5,y,.5,0,0);
                var dummy=net.minecraft.world.entity.EntityType.HUSK.create(level);dummy.moveTo(.5,y,6.5,180,0);dummy.setNoAi(true);dummy.setSilent(true);dummy.setPersistenceRequired();
                dummy.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MAX_HEALTH).setBaseValue(1024);dummy.setHealth(1024);dummy.setCustomName(net.minecraft.network.chat.Component.literal("试招木人"));level.addFreshEntity(dummy);
                var runtime=RpgServer.get(p.server);int[] loadout={0,1,6,10,15,20,40,42,45,23,31,35,36,37,38,39};
                var bookmark=mc.gameDirectory.toPath().toAbsolutePath().normalize().getParent().resolve("build/jx3-installed-skills-restart.json");
                if(Files.isRegularFile(bookmark)){
                    var saved=com.google.gson.JsonParser.parseString(Files.readString(bookmark)).getAsJsonObject();
                    var c=runtime.character(p);String prefix="mirror_moon_engine:jx3_validation/",a=prefix+"talent_a",b=prefix+"talent_b";
                    boolean persisted=saved.get("player").getAsString().equals(p.getUUID().toString())&&runtime.skillRank(p,prefix+"learn")==2
                            &&runtime.skillRank(p,a)==1&&runtime.skillRank(p,b)==1&&c.cultivation==86&&c.talentPlan==1
                            &&a.equals(c.talents.get("jx3_validation"))&&a.equals(c.talentPlans.get(1).get("jx3_validation"))&&b.equals(c.talentPlans.get(2).get("jx3_validation"))
                            &&c.loadout.get(15).equals(prefix+"learn");
                    if(!persisted)throw new IllegalStateException("Full application restart lost real skill ranks/payment/presets/loadout");
                    if(Math.abs(HudSettings.get().characterX-saved.get("characterX").getAsDouble())>.00001||Math.abs(HudSettings.get().characterY-saved.get("characterY").getAsDouble())>.00001)
                        throw new IllegalStateException("Full application restart lost original character window position");
                    restartVerified=true;log("full application restart skill/presets/character position PASS before resetting fixtures");
                }
                runtime.trainingReset(p);for(int i=0;i<loadout.length;i++)runtime.equip(p,new RpgNetwork.Equip(i,forms.get(loadout[i]).id));
                log("prepared real server and unchanged release jar");
                serverPrepared=true;
                }catch(Throwable failure){preparationError=failure.toString();}
            });
        }
        try{
            if(!preparationError.isEmpty())throw new IllegalStateException(preparationError);
            if(!serverPrepared)return;
            if(ticks==0)Jx3ChatValidation.verifyRestart();
            ++ticks;
            if(Boolean.getBoolean("mirrorMoon.jx3Chat")){
                if(ticks<=1650)Jx3BackpackValidation.tick(ticks,InstalledJx3Capture::shot);
                done=ticks>1650&&ticks<=1930&&Jx3ChatValidation.tick(ticks,InstalledJx3Capture::shot);
                if(Boolean.getBoolean("mirrorMoon.jx3Target")){
                    done=ticks>1930&&ticks<=2180&&Jx3TargetValidation.tick(ticks,InstalledJx3Capture::shot);
                    if(Boolean.getBoolean("mirrorMoon.jx3Mesh"))done=ticks>2180&&Jx3MeshValidation.tick(ticks,InstalledJx3Capture::shot);
                    else if(Boolean.getBoolean("mirrorMoon.jx3Consumable"))done=ticks>2180&&Jx3ConsumableValidation.tick(ticks,InstalledJx3Capture::shot);
                    else if(ticks>2180)done=true;
                }
            }else done=Jx3BackpackValidation.tick(ticks,InstalledJx3Capture::shot);
            if(ticks==1290){
                var marker=new com.google.gson.JsonObject();marker.addProperty("player",mc.player.getUUID().toString());
                marker.addProperty("characterX",HudSettings.get().characterX);marker.addProperty("characterY",HudSettings.get().characterY);
                Files.writeString(mc.gameDirectory.toPath().toAbsolutePath().normalize().getParent().resolve("build/jx3-installed-skills-restart.json"),marker.toString());
            }
            if(done)Jx3ChatValidation.restoreCustomChatForRestart();
            if(done&&restartVerified)Files.writeString(mc.gameDirectory.toPath().toAbsolutePath().normalize().getParent().resolve("build/jx3-backpack-client-result.txt"),
                    "\nInstalled full application restart: skill ranks/payments, both talent presets, equipped skill and original character position PASS before fixture reset.\n",StandardOpenOption.APPEND);
        }
        catch(Throwable failure){
            done=true;shot("jx3-installed-failure.png");log("FAIL tick="+ticks+": "+failure);
            try{Files.writeString(mc.gameDirectory.toPath().toAbsolutePath().normalize().getParent().resolve("build/jx3-backpack-client-result.txt"),"FAIL installed release tick="+ticks+": "+failure);}catch(Exception ignored){}
        }
    }
    @SubscribeEvent public static void render(TickEvent.RenderTickEvent event){
        if(event.phase!=TickEvent.Phase.END)return;var mc=Minecraft.getInstance();
        if(capture!=null&&++waitFrames>=3){String name=capture;capture=null;Screenshot.grab(mc.gameDirectory,name,mc.getMainRenderTarget(),c->log("captured "+name));}
        if(done&&capture==null&&++finishFrames==120){log("test ended; saving disposable world");mc.stop();}
    }
}
