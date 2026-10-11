package com.ultimate_kevin.mirror_moon_engine.rpg.client;

import com.ultimate_kevin.mirror_moon_engine.MirrorMoonEngine;
import com.ultimate_kevin.mirror_moon_engine.mod.Mod;
import com.ultimate_kevin.mirror_moon_engine.rpg.model.*;
import com.ultimate_kevin.mirror_moon_engine.rpg.network.RpgNetwork;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.*;
import net.minecraft.world.level.levelgen.*;
import net.minecraft.world.level.levelgen.presets.*;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.loading.FMLEnvironment;
import java.nio.file.*;
import java.util.*;

/** Opt-in development integration exercise. Never enabled in a production jar; uses its own test world. */
@net.minecraftforge.fml.common.Mod.EventBusSubscriber(modid=MirrorMoonEngine.MOD_ID,value=Dist.CLIENT)
public final class WorkshopPreviewCapture {
    private static int ticks,worldTicks,stage,ruleRevision;private static boolean opened,started,rulesPassed;
    private static SkillEditorScreen editor;private static boolean animationPassed,packagePassed,layoutPassed,iconPassed,enemyPassed,downloadPassed,enemyDamagePassed,interruptPassed,interruptWasActive;
    private static String editedAsset,customIcon;
    private static final String NEWID="mirror_moon_engine:validation_workshop_v2_"+Long.toString(System.currentTimeMillis(),36);
    private static String capture;private static int captureFrames;
    private static final String WORLD="MirrorMoon-RPG-Validation",ID="mirror_moon_engine:validation_published";
    private static void log(String message){com.mojang.logging.LogUtils.getLogger().info("RPG validation: {}",message);}
    private static boolean enabled(){return !FMLEnvironment.production&&System.getProperty("mirrorMoon.preview")!=null;}
    @SubscribeEvent public static void tick(TickEvent.ClientTickEvent event) {
        if(!enabled()||event.phase!=TickEvent.Phase.END)return;var mc=Minecraft.getInstance();
        boolean world=System.getProperty("mirrorMoon.preview").equals("world");
        if(!opened&&mc.screen!=null&&(mc.screen instanceof TitleScreen||mc.screen.getClass().getSimpleName().equals("AccessibilityOnboardingScreen"))&&mc.getOverlay()==null&&++ticks>40) {
            opened=true;
            if(world) {
                var flow=mc.createWorldOpenFlows();Path path=mc.gameDirectory.toPath().resolve("saves/"+WORLD+"/level.dat");
                if(Files.exists(path))flow.loadLevel(mc.screen,WORLD);
                else {
                    var rules=new GameRules();rules.getRule(GameRules.RULE_DOMOBSPAWNING).set(false,null);rules.getRule(GameRules.RULE_DAYLIGHT).set(false,null);
                    flow.createFreshLevel(WORLD,new LevelSettings(WORLD,GameType.SURVIVAL,false,net.minecraft.world.Difficulty.NORMAL,true,rules,WorldDataConfiguration.DEFAULT),
                        new WorldOptions(20260930L,false,false),registries->registries.registryOrThrow(Registries.WORLD_PRESET).getHolderOrThrow(WorldPresets.FLAT).value().createWorldDimensions());
                }
            }else {mc.setScreen(new SkillEditorScreen());capture="workshop-preview.png";captureFrames=0;}
        }
        if(!world||mc.player==null||!RpgClient.ready||mc.getSingleplayerServer()==null)return;
        if(!started) {
            started=true;log("connected; "+RpgClient.LIBRARY.size()+" skills, editable="+RpgClient.editable);
            mc.options.pauseOnLostFocus=false;HudSettings.set(new HudLayout());
            mc.getTutorial().setStep(net.minecraft.client.tutorial.TutorialSteps.NONE);
            Mod.setEnabled(mc,true);Mod.yaw=0;Mod.pitch=45;Mod.zoom=2;
            var uuid=mc.player.getUUID();
            mc.getSingleplayerServer().execute(()->{
                var server=mc.getSingleplayerServer();var p=server.getPlayerList().getPlayer(uuid);if(p==null)return;
                var level=p.serverLevel();level.setDayTime(6000);
                var old=new ArrayList<net.minecraft.world.entity.Entity>();level.getEntities().getAll().forEach(old::add);old.forEach(e->{if(e.getTags().contains("mirror_moon_validation"))e.discard();});
                int y=level.getHeight(Heightmap.Types.MOTION_BLOCKING,0,0);
                p.connection.teleport(.5,y,.5,0,0);
                var dummy=net.minecraft.world.entity.EntityType.HUSK.create(level);
                dummy.moveTo(.5,y,6.5,180,0);dummy.setNoAi(true);dummy.setSilent(true);dummy.setPersistenceRequired();
                dummy.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MAX_HEALTH).setBaseValue(1000);dummy.setHealth(1000);dummy.addTag("mirror_moon_validation");
                dummy.setCustomName(net.minecraft.network.chat.Component.literal("试剑 · 练功木人"));dummy.setCustomNameVisible(true);level.addFreshEntity(dummy);
                var runtime=com.ultimate_kevin.mirror_moon_engine.rpg.runtime.RpgServer.get(server);runtime.trainingReset(p);String[] second={"healing_dance","flowing_lotus","bleeding_spear","sword_finish","interrupt","last_stand"};for(int i=0;i<second.length;i++)runtime.equip(p,new RpgNetwork.Equip(i+8,"mirror_moon_engine:"+second[i]));
                log("training world ready");
            });
        }
        worldTicks++;
        if(worldTicks==70){for(var entity:mc.level.entitiesForRendering())if(entity.getTags().contains("mirror_moon_validation"))Mod.lockOnTarget=entity;}
        // Entity tags are server-only; the visible name is a fallback for client targeting.
        if(worldTicks==72&&Mod.lockOnTarget==null)for(var entity:mc.level.entitiesForRendering())if(entity.getName().getString().contains("试剑"))Mod.lockOnTarget=entity;
        if(worldTicks==80){RpgClient.castSlot(0);log("sent first cast; target="+(Mod.lockOnTarget==null?"none":Mod.lockOnTarget.getId()));}
        if(worldTicks==96){capture="combat-casting.png";captureFrames=0;}
        if(worldTicks==108){capture="combat-effects.png";captureFrames=0;}
        if(worldTicks==200)RpgClient.castSlot(2);
        if(worldTicks==215){capture="combat-vortex.png";captureFrames=0;}
        if(worldTicks==145) {
            var s=SkillCodec.copy(RpgClient.LIBRARY.get("mirror_moon_engine:four_symbols"));s.id=ID;s.name="联机验证 · 试剑";
            s.castMode=SkillDefinition.CastMode.INSTANT;s.cooldownTicks=40;s.gcdGroup=SkillDefinition.GcdGroup.NONE;
            s.effects.get(0).amount=7;s.effects.get(0).coefficient=0;s.effects.get(0).canCrit=false;
            ClientAssets.publish(SkillCodec.encode(s),RpgClient.REVISIONS.getOrDefault(ID,0),s.visual.asset);stage=1;log("upload and publish requested");
        }
        if(stage==1&&worldTicks>150&&RpgClient.LIBRARY.containsKey(ID)&&RpgClient.message.startsWith("已发布")) {
            RpgNetwork.CHANNEL.sendToServer(new RpgNetwork.Equip(7,ID));stage=2;log("published definition received");
        }
        if(stage==2&&RpgClient.slot(7)!=null&&RpgClient.slot(7).id.equals(ID)) {RpgClient.castSlot(7);stage=3;log("equipped and cast published skill");}
        if(stage==3&&RpgClient.state.has("slots")&&RpgClient.state.getAsJsonArray("slots").get(7).getAsJsonObject().get("charges").getAsInt()==0) {
            stage=4;log("PASS: upload, publication, client sync, equip, server cast, cooldown acknowledgement");
        }
        if(worldTicks==230) {
            var screen=new SkillEditorScreen();mc.setScreen(screen);
            try{screen.onFilesDrop(List.of(mc.gameDirectory.toPath().toAbsolutePath().normalize().getParent().resolve("examples/workshop/jade-blade.zip")));click(screen,805,32);log("editor import and save exercised");}
            catch(Exception ex){log("editor import failed: "+ex.getMessage());}
            capture="workshop-import.png";captureFrames=0;
        }
        if(worldTicks==280) {
            ruleRevision=RpgClient.rulesRevision;
            var rules=new RulesScreen(mc.screen);mc.setScreen(rules);click(rules,570,82);capture="economy-sandbox.png";captureFrames=0;
        }
        if(worldTicks==284)click(mc.screen,764,32);
        if(worldTicks==288)click(mc.screen,866,32);
        if(worldTicks==305&&RpgClient.rulesAcknowledged==ruleRevision+1) {
            click(mc.screen,664,32);click(mc.screen,866,32);
        }
        if(worldTicks==320) {
            rulesPassed=RpgClient.rulesAcknowledged==ruleRevision+2&&Files.isRegularFile(WorkshopFiles.ROOT.resolve("rules.json"));
            log(rulesPassed?"PASS: rules save, read, publish, acknowledge and publish again":"FAILED: rules editing pipeline");
        }
        if(worldTicks==325) {
            mc.setScreen(new SkillEditorScreen());capture="workshop-final.png";captureFrames=0;
            log(stage==4&&rulesPassed?"BASELINE INTEGRATION CHECKS PASSED":"FAILED: publication pipeline did not complete; stage="+stage+", rules="+rulesPassed);
        }
        try{
            if(worldTicks==350){editor=new SkillEditorScreen();mc.setScreen(editor);setField(editor,"唯一标识",NEWID);setField(editor,"招式名称","试剑 · 动作与图标");click(editor,888,105);click(editor,785,372);if(!(mc.screen instanceof AnimationEditorScreen))throw new IllegalStateException("动作编辑器未打开");log("opened bone studio from skill editor");}
            if(worldTicks==355){var studio=(AnimationEditorScreen)mc.screen;studio.onFilesDrop(List.of(projectFile(mc,"examples/workshop/martial-actor.zip")));clickVirtual(studio,350,470,1000,600);var fields=studio.children().stream().filter(c->c instanceof net.minecraft.client.gui.components.EditBox).map(c->(net.minecraft.client.gui.components.EditBox)c).toList();fields.get(0).setValue("-75");fields.get(1).setValue("20");fields.get(2).setValue("10");clickVirtual(studio,850,356,1000,600);clickVirtual(studio,520,376,1000,600);capture="animation-studio.png";captureFrames=0;}
            if(worldTicks==368){clickVirtual(mc.screen,792,102,1000,600);capture="animation-playback.png";captureFrames=0;}
            if(worldTicks==380){clickVirtual(mc.screen,900,39,1000,600);animationPassed=mc.screen==editor;click(editor,838,105);var png=projectFile(mc,"examples/workshop/martial-actor/martial_actor.png");editor.onFilesDrop(List.of(png));customIcon=com.ultimate_kevin.mirror_moon_engine.rpg.asset.SkillIcon.read(png).id();click(editor,805,32);click(editor,694,105);click(editor,850,453);var pack=com.ultimate_kevin.mirror_moon_engine.rpg.asset.SkillPackage.read(WorkshopFiles.ROOT.resolve("exports/"+NEWID.replace(':','_')+".zip"));packagePassed=pack!=null&&pack.skill().icon.equals(customIcon)&&pack.models().size()==2;editedAsset=pack.skill().motion.asset;log("animation applied="+animationPassed+", complete package="+packagePassed);click(editor,882,32);}
            if(worldTicks>385&&worldTicks<460&&RpgClient.LIBRARY.containsKey(NEWID)&&RpgClient.LIBRARY.get(NEWID).motion.asset.equals(editedAsset)&&RpgClient.LIBRARY.get(NEWID).icon.equals(customIcon)&&!iconPassed){iconPassed=true;RpgNetwork.CHANNEL.sendToServer(new RpgNetwork.Equip(15,NEWID));log("PASS: edited animation and custom icon published through network");}
            if(worldTicks==430){editor.onFilesDrop(List.of(WorkshopFiles.ROOT.resolve("exports/"+NEWID.replace(':','_')+".zip")));log("portable package import exercised");click(editor,805,32);mc.setScreen(null);RpgClient.focusId=Mod.lockOnTarget==null?-1:Mod.lockOnTarget.getId();RpgClient.castSlot(15);capture="combat-custom-action.png";captureFrames=0;}
            if(worldTicks==460){mc.setScreen(new SkillBookScreen());capture="skill-book.png";captureFrames=0;}
            if(worldTicks==485){var layout=new HudLayoutScreen();mc.setScreen(layout);var r=HudSettings.get().rect(HudLayout.Part.PLAYER,layout.width,layout.height);layout.mouseClicked(r.x()+5,r.y()+5,0);layout.mouseDragged(r.x()+14,r.y()+10,0,9,5);layout.mouseReleased(r.x()+14,r.y()+10,0);layout.mouseScrolled(0,0,.5);capture="hud-layout.png";captureFrames=0;}
            if(worldTicks==495){var screen=mc.screen;int toolbar=Math.max(6,screen.width/2-146);screen.mouseClicked(toolbar+29,17,0);screen.mouseReleased(toolbar+29,17,0);layoutPassed=Files.isRegularFile(WorkshopFiles.ROOT.resolve("hud-layout.json"));log("PASS: movable HUD layout saved="+layoutPassed);}
            if(worldTicks==505){mc.setScreen(null);var uuid=mc.player.getUUID();mc.getSingleplayerServer().execute(()->{var p=mc.getSingleplayerServer().getPlayerList().getPlayer(uuid);var r=com.ultimate_kevin.mirror_moon_engine.rpg.runtime.RpgServer.get(p.server);r.trainingReset(p);for(var e:p.serverLevel().getEntitiesOfClass(net.minecraft.world.entity.Mob.class,p.getBoundingBox().inflate(20),e->e.getName().getString().contains("试剑"))){var skill=SkillCodec.copy(r.library.get("mirror_moon_engine:four_symbols"));skill.id="mirror_moon_engine:validation_enemy_cast";skill.name="剑阁 · 破空剑意";skill.castTicks=60;skill.cooldownTicks=120;skill.requireFacing=false;skill.effects.get(0).amount=2;skill.effects.get(0).coefficient=0;try{r.library.publish(skill,r.library.revision(skill.id));}catch(Exception ex){throw new RuntimeException(ex);}r.npcs.configure(e,List.of(skill.id));e.setTarget(p);}});}
            if(worldTicks==530){capture="enemy-cast.png";captureFrames=0;enemyPassed=RpgClient.WATCHED.values().stream().anyMatch(j->j.has("cast")&&j.getAsJsonObject("cast").has("total"));log("enemy cast synchronized="+enemyPassed);}
            if(worldTicks==400&&iconPassed){for(String id:List.of(editedAsset,customIcon)){String extension=id.equals(customIcon)?".png":".mma";ClientAssets.evict(id);var path=ClientAssets.DIRECTORY.resolve(id+extension);Files.move(path,path.resolveSibling(path.getFileName()+".validation-backup"),StandardCopyOption.REPLACE_EXISTING);}ClientAssets.get(editedAsset);ClientAssets.getIcon(customIcon);log("requested published motion and PNG after removing local cache");}
            if(worldTicks>400&&worldTicks<480&&iconPassed&&!downloadPassed&&Files.isRegularFile(ClientAssets.DIRECTORY.resolve(editedAsset+".mma"))&&Files.isRegularFile(ClientAssets.DIRECTORY.resolve(customIcon+".png"))){downloadPassed=true;log("PASS: server asset download, reassembly, verification and texture reload");}
            if(worldTicks==575){enemyDamagePassed=mc.player.getHealth()<mc.player.getMaxHealth();capture="enemy-hit.png";captureFrames=0;log("NPC damage acknowledged="+enemyDamagePassed+", health="+mc.player.getHealth());}
            if(worldTicks==625){var uuid=mc.player.getUUID();int target=Mod.lockOnTarget==null?-1:Mod.lockOnTarget.getId();mc.getSingleplayerServer().execute(()->{var p=mc.getSingleplayerServer().getPlayerList().getPlayer(uuid);var enemy=p.level().getEntity(target);if(enemy==null)throw new IllegalStateException("打断验证目标丢失");p.setDeltaMovement(net.minecraft.world.phys.Vec3.ZERO);p.connection.teleport(enemy.getX(),enemy.getY(),enemy.getZ()-3,0,0);log("moved inside interrupt range; server distance="+p.distanceTo(enemy));});}
            if(worldTicks==650){interruptWasActive=RpgClient.WATCHED.values().stream().anyMatch(j->j.has("cast")&&j.getAsJsonObject("cast").has("total"));log("interrupt request: active="+interruptWasActive+", client distance="+(Mod.lockOnTarget==null?-1:mc.player.distanceTo(Mod.lockOnTarget)));RpgClient.castSlot(12);}
            if(worldTicks==660){interruptPassed=interruptWasActive&&RpgClient.WATCHED.values().stream().noneMatch(j->j.has("cast")&&j.getAsJsonObject("cast").has("total"));capture="enemy-interrupt.png";captureFrames=0;log("NPC interruption synchronized="+interruptPassed);}
            if(worldTicks==675){log(stage==4&&rulesPassed&&animationPassed&&packagePassed&&iconPassed&&layoutPassed&&enemyPassed&&downloadPassed&&enemyDamagePassed&&interruptPassed?"ALL INTEGRATION CHECKS PASSED":"FAILED extended checks: "+List.of(animationPassed,packagePassed,iconPassed,layoutPassed,enemyPassed,downloadPassed,enemyDamagePassed,interruptPassed));RpgClient.messageUntil=0;mc.setScreen(new SkillEditorScreen());capture="workshop-final.png";captureFrames=0;}
            if(worldTicks==545){mc.setScreen(null);capture="combat-final.png";captureFrames=0;log(stage==4&&rulesPassed&&animationPassed&&packagePassed&&iconPassed&&layoutPassed&&enemyPassed?"AUTHORING INTEGRATION CHECKS PASSED":"FAILED authoring checks: "+List.of(animationPassed,packagePassed,iconPassed,layoutPassed,enemyPassed));}
        }catch(Exception ex){log("FAILED extended UI exercise at "+worldTicks+": "+ex);}

    }
    private static Path projectFile(Minecraft mc,String name){return mc.gameDirectory.toPath().toAbsolutePath().normalize().getParent().resolve(name);}
    private static void setField(Screen screen,String name,String value){for(var child:screen.children())if(child instanceof net.minecraft.client.gui.components.EditBox e&&e.getMessage().getString().equals(name)){e.setValue(value);return;}throw new IllegalStateException("字段不存在："+name);}
    private static void clickVirtual(Screen screen,double x,double y,int w,int h){double s=Math.min(screen.width/(double)w,screen.height/(double)h),ox=(screen.width-w*s)/2,oy=(screen.height-h*s)/2;screen.mouseClicked(ox+x*s,oy+y*s,0);screen.mouseReleased(ox+x*s,oy+y*s,0);}
    private static void click(Screen screen,double x,double y) {
        double scale=Math.min(screen.width/940.0,screen.height/560.0),ox=(screen.width-940*scale)/2,oy=(screen.height-560*scale)/2;
        screen.mouseClicked(ox+x*scale,oy+y*scale,0);screen.mouseReleased(ox+x*scale,oy+y*scale,0);
    }
    @SubscribeEvent public static void render(TickEvent.RenderTickEvent event) {
        if(!enabled()||event.phase!=TickEvent.Phase.END||capture==null)return;
        if(++captureFrames<3)return;var mc=Minecraft.getInstance();String name=capture;capture=null;
        Screenshot.grab(mc.gameDirectory,name,mc.getMainRenderTarget(),component->log(component.getString()));
    }
}
