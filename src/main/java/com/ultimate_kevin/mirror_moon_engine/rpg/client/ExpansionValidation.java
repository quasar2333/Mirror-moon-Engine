package com.ultimate_kevin.mirror_moon_engine.rpg.client;

import com.ultimate_kevin.mirror_moon_engine.mod.Mod;
import com.ultimate_kevin.mirror_moon_engine.rpg.model.*;
import com.ultimate_kevin.mirror_moon_engine.rpg.network.RpgNetwork;
import com.ultimate_kevin.mirror_moon_engine.rpg.runtime.RpgServer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.Blocks;
import org.lwjgl.glfw.GLFW;
import java.nio.file.*;
import java.util.*;
import java.util.function.Consumer;
import static com.ultimate_kevin.mirror_moon_engine.rpg.model.SkillDefinition.*;

/** Disposable native Forge exercise. This class is excluded from the customer JAR. */
public final class ExpansionValidation {
    private static SkillDefinition mount;private static volatile int horseId,targetId;private static volatile double health,mana;private static boolean climbed,mountedClimbed;private static double startY;
    private static final List<String> samples=new ArrayList<>();
    private static int mountedJumpPre,mountedJumpPost,uncancelledJump;
    private static double mountedAfterStage;
    private static void check(boolean b,String reason){if(!b)throw new IllegalStateException(reason);}
    private static void server(Consumer<net.minecraft.server.level.ServerPlayer> f){var mc=Minecraft.getInstance();var uuid=mc.player.getUUID();var s=mc.getSingleplayerServer();s.execute(()->f.accept(s.getPlayerList().getPlayer(uuid)));}
    private static void field(String label,String value){var s=Minecraft.getInstance().screen;var e=s.children().stream().filter(w->w instanceof EditBox b&&b.getMessage().getString().equals(label)).map(w->(EditBox)w).findFirst().orElseThrow(()->new IllegalStateException("Missing field "+label));s.setFocused(e);e.setFocused(true);e.setValue(value);}
    private static double[] xy(double x,double y){var s=Minecraft.getInstance().screen;double w=s instanceof SkillEditorScreen||s instanceof RulesScreen?940:s instanceof EffectPalette?740:s instanceof WorkshopScreen?1000:s.width,h=s instanceof SkillEditorScreen||s instanceof RulesScreen?560:s instanceof EffectPalette?520:s instanceof WorkshopScreen?600:s.height,k=Math.min(s.width/w,s.height/h);return new double[]{(s.width-w*k)/2+x*k,(s.height-h*k)/2+y*k};}
    private static void press(String text){var s=Minecraft.getInstance().screen;var b=s.children().stream().filter(w->w instanceof Button t&&t.getMessage().getString().startsWith(text)).map(w->(Button)w).findFirst().orElseThrow(()->new IllegalStateException("Missing button "+text));check(b.active,"Disabled "+text);var p=xy(b.getX()+b.getWidth()/2d,b.getY()+b.getHeight()/2d);s.mouseClicked(p[0],p[1],0);s.mouseReleased(p[0],p[1],0);}
    private static void drag(double x,double y,double ex,double ey){var s=Minecraft.getInstance().screen;var a=xy(x,y);var b=xy(ex,ey);s.mouseClicked(a[0],a[1],0);s.mouseDragged(b[0],b[1],0,b[0]-a[0],b[1]-a[1]);s.mouseReleased(b[0],b[1],0);}
    private static void key(int code,int action)throws Exception{var mc=Minecraft.getInstance();var m=net.minecraft.client.KeyboardHandler.class.getDeclaredMethod(net.minecraftforge.fml.loading.FMLEnvironment.production?"m_90893_":"keyPress",long.class,int.class,int.class,int.class,int.class);m.setAccessible(true);m.invoke(mc.keyboardHandler,mc.getWindow().getWindow(),code,0,action,0);}
    private static void publish(RpgServer r,SkillDefinition s){try{r.library.publish(s,r.library.revision(s.id));}catch(Exception e){throw new RuntimeException(e);}}
    private static boolean riding(){return RpgClient.state.getAsJsonArray("buffs").asList().stream().anyMatch(v->v.getAsJsonObject().get("key").getAsString().equals(RIDING_BUFF)&&v.getAsJsonObject().get("persistent").getAsBoolean());}
    private static void reset(int y,boolean dismount){var mc=Minecraft.getInstance();mc.options.keyUp.setDown(false);mc.options.keyJump.setDown(false);mc.options.keyShift.setDown(false);LightfootClient.clear();Mod.lockOnTarget=null;server(p->{var r=RpgServer.get(p.server);r.cancel(p,"验收");if(dismount){p.stopRiding();var old=p.serverLevel().getEntity(horseId);if(old!=null)old.discard();}r.trainingReset(p);p.connection.teleport(.5,y,.5,0,0);});}
    private static void sample(String phase,int t){var mc=Minecraft.getInstance();samples.add(phase+","+t+","+mc.player.getRootVehicle().position()+","+ClientTravel.active(mc.player)+",riding="+mc.player.isPassenger());}
    public static boolean tick(int t,int y,Consumer<String> shot)throws Exception{
        if(Boolean.getBoolean("mirrorMoon.uiMount"))return uiMount(t,y,shot);
        if(Boolean.getBoolean("mirrorMoon.combatTarget"))return combatTarget(t,y,shot);
        if(Boolean.getBoolean("mirrorMoon.skillDeletion"))return skillDeletion(t,y,shot);
        if(Boolean.getBoolean("mirrorMoon.modelDummy"))return modelDummy(t,y,shot);
        if(Boolean.getBoolean("mirrorMoon.mountVigor"))return mountVigor(t,y,shot);
        if(Boolean.getBoolean("mirrorMoon.skillQuickCast"))return skillQuickCast(t,y,shot);
        if(Boolean.getBoolean("mirrorMoon.expansionFP"))return firstPerson(t,y,shot);
        var mc=Minecraft.getInstance();mc.getToasts().clear();
        if(t==55){reset(y,true);mount=SkillCodec.copy(RpgClient.LIBRARY.get("mirror_moon_engine:mount_call"));mount.id="mirror_moon_engine:customer/owned_mount";mount.name="自创 · 骑乘招式";mc.setScreen(new SkillEditorScreen(null,mount,2));}
        if(t==60)press("坐骑 · 召唤");
        if(t==65){field("召唤名称","验收 · 青骢");field("保留时间 / 秒","600");}
        if(t==70)shot.accept("expansion-mount-editor.png");
        if(t==80)press("应用坐骑");if(t==85)press("发布");
        if(t==100){var s=RpgClient.LIBRARY.get(mount.id);check(s!=null&&s.effects.get(0).mount.name.equals("验收 · 青骢"),"Mount UI publish acknowledgement missing");RpgNetwork.CHANNEL.sendToServer(new RpgNetwork.Equip(0,mount.id));RpgNetwork.CHANNEL.sendToServer(new RpgNetwork.Equip(1,"mirror_moon_engine:mount_leave"));mc.setScreen(null);}
        if(t==110)RpgClient.castSlot(0);
        if(t==120){check(mc.player.isPassenger()&&riding(),"Summon/riding state failed");horseId=mc.player.getRootVehicle().getId();shot.accept("expansion-summoned-mount-buff.png");}
        if(t==125)RpgClient.castSlot(1);
        if(t==137)check(!mc.player.isPassenger()&&!riding(),"Dismount left riding buff");
        if(t==145)mc.setScreen(new RulesScreen(null,1));if(t==150)press("大轻功 · 步行");if(t==155)press("按键分支");
        if(t==160){field("分支名称","验收 · 爬升分支");field("起始段数（0 启动时）","1");field("结束段数（0 不限）","0");}
        if(t==165)shot.accept("expansion-lightfoot-branches.png");
        if(t==170)press("路径与事件");if(t==175)press("位移轨迹");if(t==180)press("移动方式");
        if(t==181)shot.accept("expansion-movement-mode-path-entry.png");if(t==183)press("编辑路径");
        if(t==187)press("示例 · 爬升");if(t==190){field("位置进度 / %","25");field("左右 / 格","1");field("高度 / 格","2");}
        if(t==191)field("左右 / 格","1000000000");if(t==193)field("左右 / 格","1");if(t==194)drag(650,220,700,240);
        if(t==197)shot.accept("expansion-interactive-path.png");if(t==200)press("3D · 人物");if(t==203)shot.accept("expansion-path-player-preview.png");
        if(t==208)press("应用路径");if(t==212){field("速度 / 格/秒","30");field("高度变化 / 格","6");field("距离 / 格","2");}
        if(t==218)press("应用轨迹");if(t==224)press("发布");
        if(t==243){var p=RpgClient.LIBRARY.get("mirror_moon_engine:lightfoot_climb").effects.get(0).movement;check(p.points.size()>=2&&p.speed==30&&p.verticalOffset==6,"Authored path not published");mc.screen.onClose();check(mc.screen instanceof LightfootRulesScreen,"Editor did not return to branch draft");}
        if(t==248)press("应用配置");if(t==253)press("发布规则");
        if(t==270){check(RpgClient.rules.lightfoot.branches.get(0).name.equals("验收 · 爬升分支"),"Branch draft lost across editors or not published");mc.setScreen(null);reset(y,true);Mod.yaw=0;Mod.pitch=25;}
        if(t==280||t==284)mc.options.keyUp.setDown(true);if(t==282)mc.options.keyUp.setDown(false);if(t==288)mc.options.keyJump.setDown(true);if(t==289)mc.options.keyJump.setDown(false);
        if(t==295){check(LightfootClient.armed()&&RpgClient.state.getAsJsonObject("lightfoot").get("stage").getAsInt()==1,"Real W/Space arming failed");startY=mc.player.getY();key(GLFW.GLFW_KEY_LEFT_SHIFT,GLFW.GLFW_PRESS);}
        if(t>=296&&t<=308&&ClientTravel.active(mc.player)){var play=PlayerAnimations.playback(mc.player.getId()).orElseThrow();if(play.motion().animation.contains("lightfoot_climb")){sample("shift_path",t);climbed|=mc.player.getY()>startY+1;}}
        if(t==302)shot.accept("expansion-shift-authored-climb.png");if(t==309)key(GLFW.GLFW_KEY_LEFT_SHIFT,GLFW.GLFW_RELEASE);
        if(t==318){check(climbed&&RpgClient.state.getAsJsonObject("lightfoot").get("stage").getAsInt()==1,"Shift path failed or consumed next stage");reset(y,true);}
        if(t==330)RpgClient.castSlot(0);if(t==343){check(mc.player.isPassenger()&&riding(),"Second mount summon failed");horseId=mc.player.getRootVehicle().getId();}
        if(t==350||t==354)mc.options.keyUp.setDown(true);if(t==352)mc.options.keyUp.setDown(false);if(t==358){mc.options.keyJump.setDown(true);startY=mc.player.getRootVehicle().getY();key(GLFW.GLFW_KEY_LEFT_SHIFT,GLFW.GLFW_PRESS);}if(t==359)mc.options.keyJump.setDown(false);
        if(t==366)check(mc.player.isPassenger()&&LightfootClient.consumesShift(),"Mounted Shift route unavailable");
        if(t>=360&&t<=375){check(mc.player.isPassenger(),"Raw Shift triggered vanilla dismount");if(ClientTravel.active(mc.player)){var play=PlayerAnimations.playback(mc.player.getId()).orElseThrow();if(play.motion().animation.contains("mounted_climb")){sample("mounted_shift",t);mountedClimbed|=mc.player.getRootVehicle().getY()>startY+1;check(play.motion().upperBodyOnly,"Mounted climb lost riding legs");}}}
        if(t==363)shot.accept("expansion-mounted-shift-climb.png");if(t==377)key(GLFW.GLFW_KEY_LEFT_SHIFT,GLFW.GLFW_RELEASE);
        if(t==386){check(mountedClimbed&&mc.player.isPassenger()&&riding(),"Mounted Shift climb failed");reset(y,true);}
        if(t==398){RpgClient.editable=false;PlayerCastSettings.setQuickGroundCast("mirror_moon_engine:customer/player_ground",false);server(p->{var r=RpgServer.get(p.server);r.trainingReset(p);var ground=new SkillDefinition();ground.id="mirror_moon_engine:customer/player_ground";ground.name="玩家快捷范围";ground.targetMode=TargetMode.GROUND;ground.shape=Shape.SPHERE;ground.radius=2;ground.range=24;ground.durationTicks=1;ground.cooldownTicks=0;ground.participatesInGcd=false;ground.costs.put("mana",10d);ground.effects.get(0).amount=7;ground.effects.get(0).coefficient=0;ground.effects.get(0).canCrit=false;publish(r,ground);r.equip(p,new RpgNetwork.Equip(2,ground.id));var target=EntityType.HUSK.create(p.serverLevel());target.setNoAi(true);target.setNoGravity(true);target.setSilent(true);target.getAttribute(Attributes.MAX_HEALTH).setBaseValue(100);target.setHealth(100);target.moveTo(.5,y,6.5,180,0);p.serverLevel().addFreshEntity(target);targetId=target.getId();r.reload();});}
        if(t==403){RpgClient.editable=false;check(RpgClient.LIBRARY.containsKey("mirror_moon_engine:customer/player_ground"),"Ground skill missing");mc.setScreen(new SkillBookScreen("mirror_moon_engine:customer/player_ground"));}
        if(t==407)press("快捷施法");if(t==411)shot.accept("expansion-player-quick-cast-toggle.png");if(t==415)mc.screen.onClose();
        if(t==418){check(PlayerCastSettings.quickGroundCast("mirror_moon_engine:customer/player_ground"),"Ordinary player could not toggle quick cast");var saved=SkillCodec.GSON.fromJson(Files.readString(WorkshopFiles.ROOT.resolve("cast-preferences.json")),CastPreferences.class);check(saved.quickGroundCast("mirror_moon_engine:customer/player_ground"),"Quick cast did not persist");}
        if(t==437){Mod.lockOnTarget=mc.level.getEntity(targetId);RpgClient.castSlot(2);check(RpgClient.aimingSlot==-1,"Quick target mode opened indicator");}
        if(t==448)server(p->{var e=(LivingEntity)p.serverLevel().getEntity(targetId);health=e.getHealth();mana=RpgServer.get(p.server).character(p).resources.get("mana");});
        if(t==456){check(health<100&&mana<100,"Quick target feet not accepted by server");shot.accept("expansion-quick-target-feet.png");Mod.lockOnTarget=null;var w=mc.getWindow();GLFW.glfwSetCursorPos(w.getWindow(),w.getScreenWidth()*.5,w.getScreenHeight()*.6);}
        if(t==461){check(RpgClient.groundHit()!=null&&RpgClient.groundHit().getType()==net.minecraft.world.phys.HitResult.Type.BLOCK,"Actual mouse cursor has no ground ray");RpgClient.castSlot(2);check(RpgClient.aimingSlot==-1,"Quick mouse mode waited for left click");}
        if(t==473)server(p->mana=RpgServer.get(p.server).character(p).resources.get("mana"));
        if(t==480){check(mana<90,"Quick mouse cast did not spend second cost");shot.accept("expansion-quick-mouse-ground.png");mc.setScreen(new SkillBookScreen("mirror_moon_engine:customer/player_ground"));}
        if(t==485)press("快捷施法");if(t==491)mc.screen.onClose();
        if(t==496){check(!PlayerCastSettings.quickGroundCast("mirror_moon_engine:customer/player_ground"),"Quick cast did not switch off");Mod.lockOnTarget=mc.level.getEntity(targetId);RpgClient.castSlot(2);check(RpgClient.aimingSlot==2,"Manual mode did not open indicator despite selected target");}
        if(t==501)shot.accept("expansion-manual-ground-indicator.png");
        if(t==506){RpgClient.worldClick(0,RpgClient.groundHit());check(RpgClient.aimingSlot==-1,"Manual click did not submit");}
        if(t==518)server(p->mana=RpgServer.get(p.server).character(p).resources.get("mana"));
        if(t==525){check(mana<80,"Manual confirmation was not accepted");check(EffectShaders.ready()&&EffectShaders.uiReady()&&EffectShaders.trailReady(),"GLSL link failed");RpgClient.editable=true;mc.options.keyUp.setDown(false);mc.options.keyShift.setDown(false);var out=mc.gameDirectory.toPath().toAbsolutePath().normalize().getParent().resolve("build");Files.writeString(out.resolve("expansion-client-samples.txt"),String.join("\n",samples));Files.writeString(out.resolve("customer-client-result.txt"),"PASS: actual UI mount edit/publish/server summon/dismount and derived riding buff; branch rule/name publication survives direct skill-editor roundtrip; movement-mode path entry; graph node creation/drag, numeric editing, 3D preview, path/speed publication; real double-W/Space then raw keyboard Shift walking/custom path and mounted climb retains rider and upper-body clip; ordinary-player quick-cast toggle persists; real target feet, actual mouse ground cast without confirmation, disabled mode indicator and left-click server acceptance; GLSL effect/UI/trail linked. Screenshots require visual inspection.\n");return true;}
        return false;
    }
    private static int mountHealthPre,mountHealthPost,mountHealthUncancelled;
    private static volatile boolean immuneMount;
    private static SkillDefinition uiSkill;
    private static boolean uiMount(int t,int y,Consumer<String> shot)throws Exception{
        var mc=Minecraft.getInstance();mc.getToasts().clear();
        if(t==55){reset(y,true);mc.options.guiScale().set(2);mc.resizeDisplay();var hud=new HudLayout();hud.hideVanillaVitals=false;HudSettings.set(hud);
            net.minecraftforge.common.MinecraftForge.EVENT_BUS.addListener(net.minecraftforge.eventbus.api.EventPriority.LOWEST,true,(net.minecraftforge.client.event.RenderGuiOverlayEvent.Pre e)->{if(mc.player!=null&&mc.player.isPassenger()&&e.getOverlay().id().equals(net.minecraftforge.client.gui.overlay.VanillaGuiOverlay.MOUNT_HEALTH.id())){mountHealthPre++;if(!e.isCanceled())mountHealthUncancelled++;}});
            net.minecraftforge.common.MinecraftForge.EVENT_BUS.addListener((net.minecraftforge.client.event.RenderGuiOverlayEvent.Post e)->{if(mc.player!=null&&mc.player.isPassenger()&&e.getOverlay().id().equals(net.minecraftforge.client.gui.overlay.VanillaGuiOverlay.MOUNT_HEALTH.id()))mountHealthPost++;});
            server(p->{var r=RpgServer.get(p.server);p.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);r.equip(p,new RpgNetwork.Equip(0,"mirror_moon_engine:mount_call"));r.equip(p,new RpgNetwork.Equip(1,"mirror_moon_engine:mount_leave"));p.getInventory().setItem(9,new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.DIAMOND,23));p.getInventory().setItem(11,new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.DIAMOND,13));p.getInventory().setItem(12,new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.APPLE,12));p.inventoryMenu.broadcastChanges();});
        }
        if(t==65)RpgClient.castSlot(0);
        if(t==78){check(mc.player.isPassenger()&&RpgClient.protectedMount(mc.player.getRootVehicle()),"Protected mount metadata did not reach the native client");horseId=mc.player.getRootVehicle().getId();Mod.lockOnTarget=mc.level.getEntity(horseId);RpgNetwork.CHANNEL.sendToServer(new RpgNetwork.Watch(horseId,horseId));}
        if(t==85)shot.accept("ui-mounted-target-no-health.png");
        if(t==94)server(p->{var horse=(LivingEntity)p.getRootVehicle();float hp=horse.getHealth();horse.hurt(horse.damageSources().generic(),100);horse.hurt(horse.damageSources().onFire(),100);horse.hurt(horse.damageSources().fellOutOfWorld(),1000);p.setGameMode(net.minecraft.world.level.GameType.CREATIVE);horse.hurt(horse.damageSources().playerAttack(p),1000);p.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);immuneMount=horse.isAlive()&&horse.getHealth()==hp&&!RpgServer.get(p.server).inCombat(p);});
        if(t==103){check(immuneMount,"Real vanilla, fire, void or creative damage killed the mount or entered combat");Mod.setEnabled(mc,false);mc.options.setCameraType(net.minecraft.client.CameraType.FIRST_PERSON);}
        if(t==108)shot.accept("ui-first-person-no-mount-hearts.png");
        if(t==117){Mod.setEnabled(mc,true);mc.options.setCameraType(net.minecraft.client.CameraType.THIRD_PERSON_BACK);RpgClient.castSlot(1);}
        if(t==130){check(!mc.player.isPassenger()&&RpgClient.protectedMount(mc.level.getEntity(horseId)),"Dismount lost protected metadata");check(mountHealthPre>0&&mountHealthPost==0&&mountHealthUncancelled==0,"Actual mount-health overlay was not canceled");shot.accept("ui-dismounted-mount-name-only.png");}
        if(t==140){uiSkill=SkillCodec.copy(RpgClient.LIBRARY.get("mirror_moon_engine:charge"));uiSkill.id="mirror_moon_engine:customer/ui_mount";uiSkill.cooldownTicks=0;uiSkill.effects.get(0).movement.speed=12;mc.setScreen(new SkillEditorScreen(uiSkill));}
        if(t==146)field("招式名称","青玉 · UI验收突进");if(t==150)shot.accept("ui-workshop-ink-jade.png");
        if(t==157)press("消耗资源");if(t==163)shot.accept("ui-cast-costs.png");if(t==170)press("应用");
        if(t==174){press("获得资源");field("获得数量","7");}if(t==180)shot.accept("ui-positive-gain-inspector.png");
        if(t==187){press("保存草稿");press("发布");}
        if(t==201){var published=RpgClient.LIBRARY.get(uiSkill.id);check(published!=null&&published.name.equals("青玉 · UI验收突进")&&published.costs.get("mana")==5&&published.effects.stream().anyMatch(f->f.type==EffectType.RESOURCE&&f.amount==7),"Restyled editor lost costs/gain or failed to publish");mc.setScreen(new SkillBookScreen(uiSkill.id));press("装备到栏位");}
        if(t==213)shot.accept("ui-martial-book-jade.png");if(t==218)mc.screen.onClose();
        if(t==223){Mod.lockOnTarget=null;RpgClient.castSlot(0);}
        if(t==228){check(ClientTravel.active(mc.player)&&PlayerAnimations.playback(mc.player.getId()).isPresent(),"Restyled book did not equip a real moving/animated skill");shot.accept("ui-combat-bars-and-dash.png");}
        if(t==245)mc.setScreen(new CharacterScreen());if(t==250)shot.accept("ui-character-overview.png");if(t==255)press("查看详细属性");if(t==262)shot.accept("ui-character-details.png");
        if(t==269){mc.setScreen(RpgInventoryScreen.create(mc.player));field("搜索物品","diamond");}if(t==274)shot.accept("ui-inventory-search.png");if(t==277)press("整理");
        if(t==285){mc.screen.onClose();mc.setScreen(new HudLayoutScreen());var r=HudSettings.get().rect(HudLayout.Part.PRIMARY,mc.screen.width,mc.screen.height);drag(r.x()+r.width()/2d,r.y()+r.height()/2d,r.x()+r.width()/2d-45,r.y()+r.height()/2d-15);}
        if(t==292)shot.accept("ui-hud-layout-drag.png");if(t==298)press("保存布局");
        if(t==309){var saved=SkillCodec.GSON.fromJson(Files.readString(WorkshopFiles.ROOT.resolve("hud-layout.json")),HudLayout.class);check(saved.parts.get(HudLayout.Part.PRIMARY).x<.5,"Restyled HUD lost drag/save behavior");mc.options.guiScale().set(3);mc.resizeDisplay();mc.setScreen(new SkillBookScreen(uiSkill.id));}
        if(t==320)shot.accept("ui-martial-book-gui3.png");if(t==331)mc.setScreen(new CharacterScreen());if(t==337)shot.accept("ui-character-gui3.png");
        if(t==345){mc.screen.onClose();mc.options.guiScale().set(2);mc.resizeDisplay();mc.options.keyUp.setDown(false);LightfootClient.clear();RpgClient.message="";RpgClient.messageUntil=0;
            server(p->{var r=RpgServer.get(p.server);r.trainingReset(p);p.connection.teleport(.5,y+12,.5,0,0);p.setNoGravity(true);p.setOnGround(false);var s=SkillCodec.copy(r.library.get("mirror_moon_engine:lightfoot_rise"));s.id="mirror_moon_engine:customer/ui_jump";s.cooldownTicks=0;s.participatesInGcd=false;s.durationTicks=10;var f=s.effects.get(0);f.amount=0;f.movement.speed=10;f.movement.timing=TravelTiming.DURATION;f.movement.ticks=4;f.movement.verticalOffset=2;f.movement.arcHeight=0;publish(r,s);r.rules.lightfoot.stages=new ArrayList<>(List.of(s.id));r.rules.lightfoot.mountedStages=new ArrayList<>(List.of(r.rules.lightfoot.mountedStages.get(0)));r.rules.lightfoot.autoGlide=false;r.rules.lightfoot.sprint="";r.rules.lightfoot.mountedSprint="";r.rules.lightfoot.branches.clear();r.login(p);});
        }
        if(t==360||t==365)mc.options.keyUp.setDown(true);if(t==362)mc.options.keyUp.setDown(false);if(t==370)mc.options.keyJump.setDown(true);if(t==372)mc.options.keyJump.setDown(false);
        if(t==382){check(RpgClient.state.getAsJsonObject("lightfoot").get("stage").getAsInt()==1,"Real jump did not exhaust the one-stage fixture round");mana=vigor("stamina");mc.options.keyJump.setDown(true);}
        if(t==384)mc.options.keyJump.setDown(false);
        if(t==390)server(p->RpgServer.get(p.server).lightfoot(p,new RpgNetwork.Lightfoot(3,0,0)));
        if(t==400){check(RpgClient.message.isEmpty()&&vigor("stamina")==mana&&!ClientTravel.active(mc.player),"Exhausted input: message="+RpgClient.message+", vigor="+vigor("stamina")+"/"+mana+", travel="+ClientTravel.active(mc.player));shot.accept("ui-exhausted-lightfoot-no-popup.png");mc.options.keyUp.setDown(false);}
        if(t==406)server(p->{p.setNoGravity(false);p.connection.teleport(.5,y,.5,0,0);p.setOnGround(true);});
        if(t==416||t==421)mc.options.keyUp.setDown(true);if(t==418)mc.options.keyUp.setDown(false);if(t==426)mc.options.keyJump.setDown(true);if(t==428)mc.options.keyJump.setDown(false);
        if(t==436){check(RpgClient.state.getAsJsonObject("lightfoot").get("stage").getAsInt()==1&&vigor("stamina")<mana,"Landing did not restore a real W/W/Space lightfoot round");shot.accept("ui-lightfoot-after-landing.png");mc.options.keyUp.setDown(false);}
        if(t==446){check(EffectShaders.ready()&&EffectShaders.uiReady()&&EffectShaders.trailReady(),"Shaders failed after restyling");Files.writeString(mc.gameDirectory.toPath().toAbsolutePath().normalize().getParent().resolve("build/customer-client-result.txt"),"PASS: native production Forge mount metadata, server immunity to vanilla/fire/void/creative hits; real MOUNT_HEALTH Pre canceled and Post absent even with vanilla player vitals enabled and in first person. Selected and dismounted mounts have name-only plates and mount target frame. Restyled authoring preserves mana5/positive gain7, draft saving and actual publication; P equips and real dash/animation execute. Character detail, inventory search/sort, HUD drag/save and GUI scales2/3 exercised. Actual W/W/Space one-stage exhaustion plus extra client/server inputs produces no notification/cost/motion; landing restores actual input/cost. Existing artwork and GLSL linked. Screenshots require individual visual inspection.\n");return true;}return false;
    }
    private static void selectBookSlot(int slot){var s=Minecraft.getInstance().screen;check(s instanceof SkillBookScreen,"P did not open martial arts");var p=xy(149+slot%8*72,470+slot/8*46);s.mouseClicked(p[0],p[1],0);s.mouseReleased(p[0],p[1],0);}
    private static void resourceField(int x,int y,String value){var s=Minecraft.getInstance().screen;var e=s.children().stream().filter(w->w instanceof EditBox b&&b.getX()==x+6&&b.getY()==y+5).map(w->(EditBox)w).findFirst().orElseThrow();s.setFocused(e);e.setFocused(true);e.setValue(value);}
    private static double vigor(String key){return RpgClient.state.getAsJsonObject("resources").get(key).getAsDouble();}
    private static boolean mountVigor(int t,int y,Consumer<String> shot)throws Exception{
        var mc=Minecraft.getInstance();mc.getToasts().clear();String mounted=RpgClient.rules.lightfoot.mountedResource,walking=RpgClient.rules.lightfoot.resource;
        if(t==55){
            reset(y,true);var hud=SkillCodec.GSON.fromJson(SkillCodec.GSON.toJson(HudSettings.get()),HudLayout.class);hud.hideVanillaVitals=false;HudSettings.set(hud);
            net.minecraftforge.common.MinecraftForge.EVENT_BUS.addListener(net.minecraftforge.eventbus.api.EventPriority.LOWEST,true,(net.minecraftforge.client.event.RenderGuiOverlayEvent.Pre e)->{if(mc.player!=null&&mc.player.isPassenger()&&e.getOverlay().id().equals(net.minecraftforge.client.gui.overlay.VanillaGuiOverlay.JUMP_BAR.id())){mountedJumpPre++;if(!e.isCanceled())uncancelledJump++;}});
            net.minecraftforge.common.MinecraftForge.EVENT_BUS.addListener((net.minecraftforge.client.event.RenderGuiOverlayEvent.Post e)->{if(mc.player!=null&&mc.player.isPassenger()&&e.getOverlay().id().equals(net.minecraftforge.client.gui.overlay.VanillaGuiOverlay.JUMP_BAR.id()))mountedJumpPost++;});
            server(p->{p.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);var r=RpgServer.get(p.server);r.equip(p,new RpgNetwork.Equip(0,"mirror_moon_engine:mount_call"));r.equip(p,new RpgNetwork.Equip(1,"mirror_moon_engine:mount_leave"));});
        }
        if(t==65)mc.setScreen(new RulesScreen(null,1));
        if(t==70){int row=128+new ArrayList<>(RpgClient.rules.resources.keySet()).indexOf(mounted)*60;resourceField(500,row+17,"马上气力");resourceField(610,row+17,"160");resourceField(708,row+17,"80");resourceField(806,row+17,"8");}
        if(t==74)shot.accept("mount-vigor-resource-rules.png");if(t==80)press("发布规则");
        if(t==90){var pool=RpgClient.rules.resources.get(mounted);check(pool.maximum()==160&&pool.initial()==80&&pool.regenerationPerSecond()==8&&pool.name().equals("马上气力"),"Mount resource UI publish was not acknowledged");press("大轻功 · 步行");}
        if(t==96){check(mc.screen.children().stream().anyMatch(w->w instanceof Button b&&b.getMessage().getString().equals("步行气力 · 气力")),"Walking resource selection missing");check(mc.screen.children().stream().anyMatch(w->w instanceof Button b&&b.getMessage().getString().equals("坐骑气力 · 马上气力")),"Independent mounted resource selection missing");shot.accept("mount-vigor-lightfoot-pools.png");}
        if(t==100)press("应用配置");if(t==105)press("发布规则");
        if(t==118){mc.screen.onClose();check(mc.screen==null,"Published rules did not close");RpgClient.castSlot(0);}
        if(t==132){check(mc.player.isPassenger()&&riding()&&RpgHud.partActive(HudLayout.Part.MOUNT_RESOURCE),"Mounted HUD or riding state missing");horseId=mc.player.getRootVehicle().getId();check(!RpgHud.resourceKey(HudLayout.Part.RESOURCE3).equals(mounted),"Mounted pool duplicated among walking bars");shot.accept("mount-vigor-mounted-no-vanilla-charge.png");}
        if(t==140)key(GLFW.GLFW_KEY_SPACE,GLFW.GLFW_PRESS);if(t==146)shot.accept("mount-vigor-space-no-vanilla-charge.png");if(t==148)key(GLFW.GLFW_KEY_SPACE,GLFW.GLFW_RELEASE);
        if(t==150)RpgClient.castSlot(1);if(t==155)reset(y,true);if(t==160)RpgClient.castSlot(0);
        if(t==166)server(p->{var r=RpgServer.get(p.server);r.character(p).resources.put(r.rules.lightfoot.resource,100d);r.character(p).resources.put(r.rules.lightfoot.mountedResource,80d);});
        if(t==170)mc.options.keyUp.setDown(true);if(t==174)mc.options.keyUp.setDown(false);if(t==176)mc.options.keyUp.setDown(true);
        if(t==182)key(GLFW.GLFW_KEY_SPACE,GLFW.GLFW_PRESS);if(t==184)key(GLFW.GLFW_KEY_SPACE,GLFW.GLFW_RELEASE);
        if(t==189){mountedAfterStage=vigor(mounted);check(mc.player.isPassenger()&&ClientTravel.active(mc.player)&&vigor(walking)==100&&vigor(mounted)<80,"Mounted input did not use independent vigor");var play=PlayerAnimations.playback(mc.player.getId()).orElseThrow();check(play.motion().animation.contains("mounted_")&&play.motion().upperBodyOnly,"Mounted vigor cast lost riding animation");shot.accept("mount-vigor-stage-independent-cost.png");}
        if(t==221){check(mc.player.isPassenger()&&ClientTravel.gliding(mc.player)&&vigor(walking)==100&&vigor(mounted)<=mountedAfterStage-8,"Mounted sustain did not spend separate upkeep: "+vigor(mounted)+" after stage "+mountedAfterStage);shot.accept("mount-vigor-sustain-independent-upkeep.png");}
        if(t==223)key(GLFW.GLFW_KEY_LEFT_SHIFT,GLFW.GLFW_PRESS);if(t==226)key(GLFW.GLFW_KEY_LEFT_SHIFT,GLFW.GLFW_RELEASE);
        if(t==232){check(mc.player.isPassenger()&&vigor(walking)==100&&vigor(mounted)<mountedAfterStage-8,"Mounted Shift branch borrowed walking vigor or dismounted");shot.accept("mount-vigor-shift-branch.png");}
        if(t==236)mc.options.keyUp.setDown(false);if(t==245)RpgClient.castSlot(1);
        if(t==258){check(!mc.player.isPassenger()&&!RpgHud.partActive(HudLayout.Part.MOUNT_RESOURCE)&&vigor(mounted)<160&&vigor(walking)==100,"Dismount refilled/exchanged vigor or left the mount HUD visible");shot.accept("mount-vigor-dismount-walking-hud.png");mc.setScreen(new HudLayoutScreen());}
        if(t==263){var r=HudSettings.get().rect(HudLayout.Part.MOUNT_RESOURCE,mc.screen.width,mc.screen.height);drag(r.x()+r.width()/2d,r.y()+r.height()/2d,r.x()+r.width()/2d-55,r.y()+r.height()/2d-22);press("非编辑时拖动");}
        if(t==266)shot.accept("mount-vigor-independent-hud-layout.png");if(t==270)press("保存布局");
        if(t==276){var saved=SkillCodec.GSON.fromJson(Files.readString(WorkshopFiles.ROOT.resolve("hud-layout.json")),HudLayout.class);saved.validate();check(saved.parts.get(HudLayout.Part.MOUNT_RESOURCE).dragOutsideEdit&&saved.parts.get(HudLayout.Part.MOUNT_RESOURCE).x<.985,"Independent mount HUD placement was not saved");RpgClient.castSlot(0);}
        if(t==292){check(mc.player.isPassenger()&&RpgHud.partActive(HudLayout.Part.MOUNT_RESOURCE)&&vigor(mounted)<160,"Remount refilled the mount pool or lost its HUD");shot.accept("mount-vigor-remount-saved-layout.png");}
        if(t==295)server(p->{var r=RpgServer.get(p.server);for(String key:List.of(r.rules.lightfoot.resource,r.rules.lightfoot.mountedResource)){var v=r.rules.resources.get(key);r.rules.resources.put(key,new RpgRules.Resource(v.name(),v.maximum(),v.initial(),0));}r.character(p).resources.put(r.rules.lightfoot.resource,0d);r.character(p).resources.put(r.rules.lightfoot.mountedResource,80d);r.equip(p,new RpgNetwork.Equip(2,r.rules.lightfoot.mountedSprint));});
        if(t==303){check(vigor(walking)==0&&RpgHud.hasCastResources(RpgClient.slot(2)),"HUD incorrectly disabled legacy mounted skill for empty walking vigor");RpgClient.castSlot(2);}
        if(t==317){check(vigor(walking)==0&&vigor(mounted)==72,"Legacy mounted hotbar cast did not use the pool shown by the HUD");shot.accept("mount-vigor-empty-walking-legacy-hotbar.png");}
        if(t==330){
            check(mountedJumpPre>0&&uncancelledJump==0&&mountedJumpPost==0,"Actual Forge jump overlay was not suppressed: "+mountedJumpPre+"/"+uncancelledJump+"/"+mountedJumpPost);check(EffectShaders.ready()&&EffectShaders.uiReady()&&EffectShaders.trailReady(),"GLSL link failed");
            Files.writeString(mc.gameDirectory.toPath().toAbsolutePath().normalize().getParent().resolve("build/customer-client-result.txt"),"PASS: actual rules UI edited/published independent mount name/max/initial/regen; separate lightfoot resource selectors; real mounted Space jump overlay Pre canceled, no Post ("+mountedJumpPre+" observed); native double-W/Space/Shift preserved riding and matched upper-body animation while consuming only mount vigor; sustain upkeep used mount pool; walking pool stayed unchanged; dismount hides mount bar, remount retains saved vigor; separate mount HUD drag/persistence; legacy mounted hotbar affordability and actual cast use mount vigor even with empty walking pool; GLSL linked. Screenshots require actual inspection.\n");return true;
        }
        return false;
    }
    private static boolean skillQuickCast(int t,int y,Consumer<String> shot)throws Exception{
        var mc=Minecraft.getInstance();mc.getToasts().clear();String a="mirror_moon_engine:customer/player_ground",b="mirror_moon_engine:customer/manual_ground";
        if(t==55){
            reset(y,true);RpgClient.editable=false;
            check(PlayerCastSettings.get().defaultQuickGroundCast&&PlayerCastSettings.quickGroundCast(a)&&PlayerCastSettings.quickGroundCast(b),"2.3.5 global quick setting was not migrated");
            server(p->{var r=RpgServer.get(p.server);var ground=new SkillDefinition();ground.id=a;ground.name="自创 · 快捷范围";ground.targetMode=TargetMode.GROUND;ground.shape=Shape.SPHERE;ground.radius=2;ground.range=24;ground.durationTicks=1;ground.cooldownTicks=0;ground.participatesInGcd=false;ground.costs.put("mana",10d);ground.effects.get(0).amount=7;ground.effects.get(0).coefficient=0;ground.effects.get(0).canCrit=false;publish(r,ground);var manual=SkillCodec.copy(ground);manual.id=b;manual.name="自创 · 手动范围";publish(r,manual);r.equip(p,new RpgNetwork.Equip(0,a));r.equip(p,new RpgNetwork.Equip(1,b));r.equip(p,new RpgNetwork.Equip(2,"mirror_moon_engine:mind_shield"));var target=EntityType.HUSK.create(p.serverLevel());target.setNoAi(true);target.setNoGravity(true);target.getAttribute(Attributes.MAX_HEALTH).setBaseValue(100);target.setHealth(100);target.moveTo(.5,y,6.5,180,0);p.serverLevel().addFreshEntity(target);targetId=target.getId();r.reload();});
        }
        if(t==72){RpgClient.editable=false;key(GLFW.GLFW_KEY_P,GLFW.GLFW_PRESS);key(GLFW.GLFW_KEY_P,GLFW.GLFW_RELEASE);}
        if(t==76){check(mc.screen instanceof SkillBookScreen&&!RpgClient.editable,"P did not open for ordinary player");selectBookSlot(0);}
        if(t==79)press("快捷施法");
        if(t==82){check(!PlayerCastSettings.quickGroundCast(a)&&PlayerCastSettings.quickGroundCast(b),"Changing one skill altered another");shot.accept("skill-quick-cast-a-off.png");}
        if(t==86)selectBookSlot(1);if(t==89)press("快捷施法");
        if(t==92){check(!PlayerCastSettings.quickGroundCast(a)&&!PlayerCastSettings.quickGroundCast(b),"Second skill could not be configured independently");selectBookSlot(0);}
        if(t==95)press("快捷施法");
        if(t==98){check(PlayerCastSettings.quickGroundCast(a)&&!PlayerCastSettings.quickGroundCast(b),"Independent on/off states lost");shot.accept("skill-quick-cast-a-on.png");}
        if(t==101){selectBookSlot(2);check(mc.screen.children().stream().noneMatch(w->w instanceof Button btn&&btn.visible&&btn.getMessage().getString().startsWith("快捷施法")),"Quick setting incorrectly shown for non-ground skill");}
        if(t==104){key(GLFW.GLFW_KEY_P,GLFW.GLFW_PRESS);key(GLFW.GLFW_KEY_P,GLFW.GLFW_RELEASE);check(mc.screen==null,"P did not close martial arts");}
        if(t==108){key(GLFW.GLFW_KEY_P,GLFW.GLFW_PRESS);key(GLFW.GLFW_KEY_P,GLFW.GLFW_RELEASE);}
        if(t==112){selectBookSlot(1);var saved=SkillCodec.GSON.fromJson(Files.readString(WorkshopFiles.ROOT.resolve("cast-preferences.json")),CastPreferences.class);saved.validate();check(saved.quickGroundCast(a)&&!saved.quickGroundCast(b),"Independent settings not persisted");mc.options.guiScale().set(2);mc.resizeDisplay();}
        if(t==115)shot.accept("skill-quick-cast-b-off-scale2.png");
        if(t==120){mc.screen.onClose();Mod.lockOnTarget=mc.level.getEntity(targetId);RpgClient.castSlot(0);check(RpgClient.aimingSlot==-1,"Quick skill opened indicator");}
        if(t==132)server(p->{mana=RpgServer.get(p.server).character(p).resources.get("mana");health=((LivingEntity)p.serverLevel().getEntity(targetId)).getHealth();});
        if(t==139){check(health<100&&mana<100,"Quick target feet cast failed");RpgClient.castSlot(1);check(RpgClient.aimingSlot==1,"Manual skill inherited quick mode from other skill");shot.accept("skill-quick-cast-b-manual.png");}
        if(t==145){check(RpgClient.worldClick(1,RpgClient.groundHit())&&RpgClient.aimingSlot==-1,"Manual cancellation failed");Mod.lockOnTarget=null;var w=mc.getWindow();GLFW.glfwSetCursorPos(w.getWindow(),w.getScreenWidth()*.5,w.getScreenHeight()*.6);}
        if(t==152){check(RpgClient.groundHit()!=null&&RpgClient.groundHit().getType()==net.minecraft.world.phys.HitResult.Type.BLOCK,"Mouse ground ray missing");RpgClient.castSlot(0);check(RpgClient.aimingSlot==-1,"Quick mouse cast requested confirmation");}
        if(t==164)server(p->mana=RpgServer.get(p.server).character(p).resources.get("mana"));
        if(t==170){check(mana<90,"Quick mouse cast failed");RpgClient.castSlot(1);check(RpgClient.aimingSlot==1,"Manual mode changed after another skill cast");}
        if(t==175)RpgClient.worldClick(0,RpgClient.groundHit());
        if(t==186)server(p->mana=RpgServer.get(p.server).character(p).resources.get("mana"));
        if(t==193){check(mana<80&&RpgClient.aimingSlot==-1,"Manual left-click cast failed");Mod.setEnabled(mc,false);mc.options.setCameraType(net.minecraft.client.CameraType.FIRST_PERSON);server(p->p.connection.teleport(.5,y,.5,0,30));}
        if(t==202){mc.player.setXRot(30);check(RpgClient.groundHit().getType()==net.minecraft.world.phys.HitResult.Type.BLOCK,"First-person ray missing");RpgClient.castSlot(0);check(RpgClient.aimingSlot==-1,"First-person ignored per-skill quick choice");}
        if(t==214)server(p->mana=RpgServer.get(p.server).character(p).resources.get("mana"));
        if(t==220){check(mana<70,"First-person per-skill quick cast failed");RpgClient.castSlot(1);check(RpgClient.aimingSlot==1,"First-person ignored per-skill manual choice");shot.accept("skill-quick-cast-first-person-manual.png");}
        if(t==227){RpgClient.worldClick(1,RpgClient.groundHit());mc.setScreen(new HudLayoutScreen());check(mc.screen.children().stream().noneMatch(w->w instanceof Button btn&&btn.getMessage().getString().startsWith("快捷施法")),"Old global HUD toggle remains");press("恢复默认");press("保存布局");check(PlayerCastSettings.quickGroundCast(a)&&!PlayerCastSettings.quickGroundCast(b),"HUD reset erased per-skill settings");}
        if(t==235){check(EffectShaders.ready()&&EffectShaders.uiReady()&&EffectShaders.trailReady(),"GLSL link failed");Files.writeString(mc.gameDirectory.toPath().toAbsolutePath().normalize().getParent().resolve("build/customer-client-result.txt"),"PASS: actual P opens/closes martial arts for ordinary player; selecting action-bar skills and toggling on/off independently; non-ground skill hides toggle; automatic persistent per-skill choices and 2.3.5 global migration; reopened P at GUI scale 2; quick target feet and actual mouse ground without confirmation; separate manual skill indicator/cancel/left-click server acceptance; first-person per-skill quick/manual behavior; HUD reset retains skill choices and old global toggle removed; GLSL linked. Screenshots require actual visual inspection.\n");return true;}
        return false;
    }
    private static com.ultimate_kevin.mirror_moon_engine.rpg.asset.AssetBundle customerModel;
    private static SkillDefinition customerModelSkill;
    private static SkillDefinition resourceGain,resourceSecond,resourceSpend;
    private static volatile double resourceEnergy,resourceHealth;
    private static double previousResourceHealth;
    private static boolean commandActorAlive,commandActorCleared,serverAssetsAccepted,permissionDenied;
    private static SkillDefinition deletionOld,deletionOther,deletionBuiltin;
    private static SkillDefinition combatSkill;private static volatile int nearestId,furtherId;private static volatile double nearestHp,furtherHp;private static double firstNearestHp;private static volatile long combatUntil;private static volatile boolean combatServerExpired;
    private static SkillDefinition editorDraft()throws Exception{var f=SkillEditorScreen.class.getDeclaredField("draft");f.setAccessible(true);return (SkillDefinition)f.get(Minecraft.getInstance().screen);}
    private static boolean combatTarget(int t,int y,Consumer<String> shot)throws Exception{
        var mc=Minecraft.getInstance();mc.getToasts().clear();
        if(t==55){reset(y,true);combatSkill=new SkillDefinition();combatSkill.id="mirror_moon_engine:customer/positive_gain";combatSkill.name="正数获得与自动锁定";combatSkill.description="消耗内力五点，命中后获得七点内力，无目标时锁定最近的敌人";combatSkill.durationTicks=1;combatSkill.cooldownTicks=0;combatSkill.participatesInGcd=false;combatSkill.requireFacing=true;combatSkill.effects.get(0).amount=20;combatSkill.effects.get(0).coefficient=0;combatSkill.effects.get(0).canCrit=false;mc.setScreen(new SkillEditorScreen(combatSkill));}
        if(t==60)press("消耗资源");
        if(t==62)field(RpgClient.rules.resources.get("mana").name()+" · 每次消耗","5");
        if(t==64)shot.accept("combat-resource-costs.png");if(t==68)press("应用");
        if(t==72)press("获得资源");if(t==74){field("获得数量","7");field("开始 / 秒","0");}
        if(t==76)shot.accept("combat-positive-gain.png");
        if(t==80){field("获得数量","-7");press("发布");check(!RpgClient.LIBRARY.containsKey(combatSkill.id)&&RpgClient.message.contains("请填零或正数"),"Negative gain was accepted");}
        if(t==82)shot.accept("combat-gain-negative-rejected.png");
        if(t==86)field("获得数量","7");if(t==88)press("发布");
        if(t==102){combatSkill=SkillCodec.copy(RpgClient.LIBRARY.get(combatSkill.id));check(combatSkill.costs.get("mana")==5&&combatSkill.effects.stream().anyMatch(f->f.type==EffectType.RESOURCE&&f.amount==7),"Cost/gain publish changed values");server(p->{var r=RpgServer.get(p.server);r.trainingReset(p);var pool=r.rules.resources.get("mana");r.rules.resources.put("mana",new RpgRules.Resource(pool.name(),pool.maximum(),pool.initial(),0));r.character(p).resources.put("mana",50d);r.equip(p,new RpgNetwork.Equip(14,combatSkill.id));r.equip(p,new RpgNetwork.Equip(15,r.rules.lightfoot.stages.get(0)));for(var e:p.serverLevel().getEntitiesOfClass(Mob.class,p.getBoundingBox().inflate(32)))e.discard();var near=EntityType.HUSK.create(p.serverLevel());near.moveTo(.5,y,-2.5,0,0);near.setNoAi(true);near.setNoGravity(true);near.setSilent(true);near.addTag("mirror_moon_training");near.getAttribute(Attributes.MAX_HEALTH).setBaseValue(1024);near.setHealth(1024);near.setCustomName(net.minecraft.network.chat.Component.literal("最近的试招木人"));near.setCustomNameVisible(true);p.serverLevel().addFreshEntity(near);nearestId=near.getId();var far=EntityType.HUSK.create(p.serverLevel());far.moveTo(.5,y,6.5,180,0);far.setNoAi(true);far.setNoGravity(true);far.setSilent(true);far.addTag("mirror_moon_training");far.getAttribute(Attributes.MAX_HEALTH).setBaseValue(1024);far.setHealth(1024);far.setCustomName(net.minecraft.network.chat.Component.literal("手选的试招木人"));far.setCustomNameVisible(true);p.serverLevel().addFreshEntity(far);furtherId=far.getId();});}
        if(t==110){mc.setScreen(null);Mod.lockOnTarget=null;}
        if(t==115)RpgClient.castSlot(14);
        if(t==120)server(p->{nearestHp=((LivingEntity)p.serverLevel().getEntity(nearestId)).getHealth();furtherHp=((LivingEntity)p.serverLevel().getEntity(furtherId)).getHealth();});
        if(t==124){check(Mod.lockOnTarget!=null&&Mod.lockOnTarget.getId()==nearestId&&nearestHp<1024&&furtherHp==1024,"Native no-lock cast did not select and damage the nearest enemy");check(RpgClient.state.getAsJsonObject("resources").get("mana").getAsDouble()==52,"Cast cost/gain total was incorrect");check(RpgClient.inCombat()&&RpgClient.state.getAsJsonArray("buffs").asList().stream().anyMatch(v->v.getAsJsonObject().get("key").getAsString().equals(CombatState.KEY)),"Combat status did not synchronize after dealing damage");firstNearestHp=nearestHp;Mod.yaw=180;}
        if(t==125)shot.accept("combat-auto-target.png");
        if(t==130){Mod.lockOnTarget=(LivingEntity)mc.level.getEntity(furtherId);RpgClient.castSlot(14);}
        if(t==135)server(p->{nearestHp=((LivingEntity)p.serverLevel().getEntity(nearestId)).getHealth();furtherHp=((LivingEntity)p.serverLevel().getEntity(furtherId)).getHealth();});
        if(t==140){check(Mod.lockOnTarget.getId()==furtherId&&nearestHp==firstNearestHp&&furtherHp<1024,"Automatic target replaced a manual selection");check(RpgClient.state.getAsJsonObject("resources").get("mana").getAsDouble()==54,"Second cost/gain total was incorrect");}
        if(t==145){Mod.yaw=0;shot.accept("combat-manual-target.png");}
        if(t==150)server(p->{p.invulnerableTime=0;check(p.hurt(p.damageSources().generic(),1),"Actual native player damage was rejected");combatUntil=RpgServer.get(p.server).character(p).combatUntil;check(combatUntil==RpgServer.get(p.server).now()+400,"Received damage did not restart the server deadline");});
        if(t==154)RpgClient.castSlot(15);
        if(t==158)key(GLFW.GLFW_KEY_W,GLFW.GLFW_PRESS);if(t==160)key(GLFW.GLFW_KEY_W,GLFW.GLFW_RELEASE);if(t==162)key(GLFW.GLFW_KEY_W,GLFW.GLFW_PRESS);if(t==164)key(GLFW.GLFW_KEY_SPACE,GLFW.GLFW_PRESS);if(t==166)key(GLFW.GLFW_KEY_SPACE,GLFW.GLFW_RELEASE);if(t==170)key(GLFW.GLFW_KEY_W,GLFW.GLFW_RELEASE);
        if(t==175){check(RpgClient.inCombat()&&!ClientTravel.active(mc.player)&&!LightfootClient.armed()&&RpgClient.state.getAsJsonObject("resources").get("stamina").getAsDouble()==100,"Combat hotbar/input lightfoot bypassed the server guard");var rect=HudSettings.get().rect(HudLayout.Part.BUFFS,mc.getWindow().getGuiScaledWidth(),mc.getWindow().getGuiScaledHeight());GLFW.glfwSetCursorPos(mc.getWindow().getWindow(),(rect.x()+8*rect.scale())*mc.getWindow().getWidth()/mc.getWindow().getGuiScaledWidth(),(rect.y()+8*rect.scale())*mc.getWindow().getHeight()/mc.getWindow().getGuiScaledHeight());shot.accept("combat-blocks-lightfoot.png");}
        if(t==190){var legacy=SkillCodec.copy(combatSkill);legacy.id="mirror_moon_engine:customer/legacy_debit";legacy.effects.clear();var f=new Effect();f.type=EffectType.RESOURCE;f.recipient=Recipient.CASTER;f.key="mana";f.amount=-2;legacy.effects.add(f);mc.setScreen(new SkillEditorScreen(legacy));press("事件");}
        if(t==194){check(editorDraft().effects.get(0).amount==-2,"Opening a legacy debit inverted its meaning");field("旧版扣除数量","2");shot.accept("combat-legacy-debit-preserved.png");}
        if(t==200)press("获得资源");if(t==202)field("获得数量","7");
        if(t==204){check(editorDraft().effects.size()==2&&editorDraft().effects.get(0).amount==-2&&editorDraft().effects.get(1).amount==7,"Gain button selected or converted the legacy negative event");shot.accept("combat-gain-separate-from-debit.png");}
        if(t==210)mc.setScreen(null);
        if(t==500)check(RpgClient.inCombat(),"Native combat state ended before the quiet period");
        if(t==560)server(p->{var r=RpgServer.get(p.server);check(r.now()>=combatUntil&&!r.inCombat(p),"Server combat did not expire naturally");combatServerExpired=true;p.connection.teleport(.5,y,.5,0,0);});
        if(t==570){check(combatServerExpired&&!RpgClient.inCombat()&&RpgClient.state.getAsJsonArray("buffs").asList().stream().noneMatch(v->v.getAsJsonObject().get("key").getAsString().equals(CombatState.KEY)),"Expired combat buff remained on the client");shot.accept("combat-quiet-window-expired.png");}
        if(t==575){Mod.lockOnTarget=null;RpgClient.castSlot(15);}
        if(t==580){check(ClientTravel.active(mc.player)&&RpgClient.state.getAsJsonObject("resources").get("stamina").getAsDouble()<100,"Lightfoot did not resume after twenty seconds without damage");check(PlayerAnimations.playback(mc.player.getId()).isPresent(),"Resumed lightfoot animation was missing");shot.accept("combat-lightfoot-restored.png");}
        if(t==590){check(EffectShaders.ready(),"Shaders did not link");Files.writeString(mc.gameDirectory.toPath().toAbsolutePath().normalize().getParent().resolve("build/customer-client-result.txt"),"PASS: native Forge 1.20.1 UI preserves cast costs, publishes positive resource gains, rejects negative gain entry, and preserves legacy negative events separately. Actual casts deduct five and gain seven, server selects nearest enemy behind an unlocked player and client locks it, manual selection stays selected. Dealt/received damage shows combat buff and resets timer, hotbar and W/W/Space lightfoot remain blocked without spending stamina, buff expires naturally after twenty quiet seconds and real movement plus animation resume. GLSL linked. Screenshots require actual inspection.\n");return true;}return false;
    }
    private static volatile boolean deletionDisk;
    private static void deletionList(SkillDefinition skill,String search){var mc=Minecraft.getInstance();mc.setScreen(new SkillEditorScreen(skill));press("服务器");field("搜索招式",search);}
    private static boolean skillDeletion(int t,int y,Consumer<String> shot)throws Exception{
        var mc=Minecraft.getInstance();mc.getToasts().clear();
        if(t==55){reset(y,true);deletionOld=new SkillDefinition();deletionOld.id="mirror_moon_engine:customer/skill_delete/old";deletionOld.name="穿云";deletionOld.targetMode=TargetMode.SELF;deletionOld.effects.get(0).type=EffectType.RESOURCE;deletionOld.effects.get(0).recipient=Recipient.CASTER;deletionOld.effects.get(0).key="energy";deletionOld.effects.get(0).amount=1;mc.setScreen(new SkillEditorScreen(deletionOld));}
        if(t==60)press("发布");
        if(t==75){deletionOld=RpgClient.LIBRARY.get(deletionOld.id);check(deletionOld!=null,"Old same-name skill did not publish");RpgNetwork.CHANNEL.sendToServer(new RpgNetwork.Equip(14,deletionOld.id));deletionOther=SkillCodec.copy(deletionOld);deletionOther.id="mirror_moon_engine:customer/skill_delete/keep";mc.setScreen(new SkillEditorScreen(deletionOther));}
        if(t==80)press("发布");
        if(t==95){deletionOther=RpgClient.LIBRARY.get(deletionOther.id);check(deletionOther!=null,"Second same-name skill did not publish");deletionList(deletionOld,"customer/skill_delete");}
        if(t==100)shot.accept("delete-server-list.png");if(t==102)press("删除当前招式");if(t==104)shot.accept("delete-server-confirm.png");if(t==106)press("取消");
        if(t==110)check(RpgClient.LIBRARY.containsKey(deletionOld.id)&&RpgClient.slot(14)!=null,"Cancel removed a skill or loadout");
        if(t==112)press("删除当前招式");if(t==114)press("删除");
        if(t==125){check(!RpgClient.LIBRARY.containsKey(deletionOld.id)&&RpgClient.LIBRARY.containsKey(deletionOther.id),"Deleting by ID removed the wrong same-name skill");check(RpgClient.slot(14)==null&&RpgClient.state.getAsJsonArray("slots").get(14).getAsJsonObject().get("id").getAsString().isEmpty(),"Deleted skill remained in the real player's loadout");shot.accept("delete-server-result.png");}
        if(t==130)press("保存草稿");if(t==135)press("草稿");if(t==140)shot.accept("delete-draft-list.png");
        if(t==142)press("删除当前草稿");if(t==144)shot.accept("delete-draft-confirm.png");if(t==146)press("删除");
        if(t==152)shot.accept("delete-draft-result.png");
        if(t==155){check(WorkshopFiles.drafts().stream().noneMatch(s->s.id.equals(deletionOther.id)),"Local draft was not deleted");check(RpgClient.LIBRARY.containsKey(deletionOther.id),"Deleting a draft removed the server skill");deletionBuiltin=SkillCodec.copy(RpgClient.LIBRARY.get("mirror_moon_engine:four_symbols"));deletionList(deletionBuiltin,"four_symbols");}
        if(t==160)press("删除当前招式");if(t==162)shot.accept("delete-builtin-confirm.png");if(t==164)press("删除");
        if(t==176){check(!RpgClient.LIBRARY.containsKey(deletionBuiltin.id),"Data-pack skill was not deleted");server(p->{try{var r=RpgServer.get(p.server);var disk=new com.ultimate_kevin.mirror_moon_engine.rpg.runtime.SkillLibrary(p.server.getWorldPath(net.minecraft.world.level.storage.LevelResource.ROOT).resolve("mirror_moon_engine/skills"));disk.load();check(disk.get(deletionBuiltin.id)==null&&disk.get(deletionOld.id)==null&&disk.get(deletionOther.id)!=null,"Fresh library resurrected deleted custom/data-pack skills");r.reload();deletionDisk=true;}catch(Exception ex){throw new RuntimeException(ex);}});}
        if(t==184){check(deletionDisk&&RpgClient.ready&&!RpgClient.LIBRARY.containsKey(deletionBuiltin.id)&&!RpgClient.LIBRARY.containsKey(deletionOld.id),"Library resync resurrected deleted skills");check(RpgClient.REVISIONS.getOrDefault(deletionBuiltin.id,0)>1,"Deletion revision missing after library resync");shot.accept("delete-after-reload.png");}
        if(t==188)mc.setScreen(new SkillEditorScreen(deletionBuiltin));
        if(t==190)press("发布");
        if(t==205){check(RpgClient.LIBRARY.containsKey(deletionBuiltin.id),"Intentional publication could not restore a deleted skill");RpgClient.editable=false;deletionList(deletionOther,"customer/skill_delete");}
        if(t==212){check(mc.screen.children().stream().anyMatch(w->w instanceof Button b&&b.getMessage().getString().equals("删除当前招式")&&!b.active),"Non-editor delete button was enabled");shot.accept("delete-permission-disabled.png");}
        if(t==216)RpgClient.editable=true;
        if(t==220){Files.writeString(mc.gameDirectory.toPath().toAbsolutePath().normalize().getParent().resolve("build/customer-client-result.txt"),"PASS: native Forge production-mapped UI creates/publishes two same-name skills; deletion button opens identity confirmation; cancellation preserves skill/loadout; confirmed deletion removes only the selected ID and clears real player slot 14. Save/delete local draft leaves server skill intact. Deleted custom and data-pack skills remain absent in a freshly loaded server library and actual library resync; tombstone revisions permit intentional republishing. Non-editor deletion is disabled. Screenshots require actual inspection.\n");return true;}return false;
    }
    private static boolean modelDummy(int t,int y,Consumer<String> shot)throws Exception{
        var mc=Minecraft.getInstance();mc.getToasts().clear();
        var file=Path.of(System.getProperty("mirrorMoon.customerModel"));
        if(t==55){
            customerModel=com.ultimate_kevin.mirror_moon_engine.rpg.asset.AssetImporter.read(List.of(file));
            check(customerModel.model().bones.size()==58&&customerModel.model().bones.values().stream().mapToInt(b->b.cubes().size()).sum()==431,"Customer model geometry changed");
            check(customerModel.model().textureWidth==256&&java.nio.ByteBuffer.wrap(customerModel.texture()).getInt(16)==512,"Customer model UV/pixel density lost");
            check(customerModel.model().animations.containsKey("idle")&&customerModel.model().animations.get("idle").length()==12,"Customer idle clip changed");
            customerModelSkill=new SkillDefinition();customerModelSkill.id="mirror_moon_engine:customer/kennis_import";customerModelSkill.name="模型导入与木桩验收";customerModelSkill.durationTicks=240;customerModelSkill.cooldownTicks=0;customerModelSkill.participatesInGcd=false;customerModelSkill.effects.get(0).amount=20;customerModelSkill.effects.get(0).coefficient=0;customerModelSkill.effects.get(0).canCrit=false;
            mc.setScreen(new SkillEditorScreen(customerModelSkill));
        }
        if(t==60)mc.screen.onFilesDrop(List.of(file));
        if(t==62)press("消耗资源");
        if(t==64){field(RpgClient.rules.resources.get("mana").name()+" · 每次消耗","5");field("站立读条起手宽限 / 秒","0.75");}
        if(t==66)shot.accept("model-resource-costs.png");if(t==68)press("应用");
        if(t==70)press("获得资源");if(t==72){field("获得数量","7");field("开始 / 秒","0");}
        if(t==74)shot.accept("model-resource-gains.png");
        if(t==76)press("动作");if(t==80)press("打开骨骼");
        if(t==85)mc.screen.onFilesDrop(List.of(file));
        if(t==90)press("播放");
        if(t==100)drag(350,230,650,230);if(t==102)press("骨架");
        if(t==110)shot.accept("model-dummy-animation-front.png");
        if(t==115)drag(465,230,550,235);
        if(t==125)shot.accept("model-dummy-animation-side.png");
        if(t==130)press("应用到技能");if(t==135)press("发布");
        if(t==160){
            var s=RpgClient.LIBRARY.get(customerModelSkill.id);check(s!=null&&s.visual.asset.equals(customerModel.id())&&s.motion.animation.equals("idle"),"Model and animation were not published through the UI");
            check(s.costs.get("mana")==5&&s.stationaryGraceTicks==15&&s.effects.stream().anyMatch(f->f.type==EffectType.RESOURCE&&f.recipient==Recipient.CASTER&&f.key.equals("mana")&&f.amount==7&&f.at==0),"Resource entry points or cast grace did not publish their UI edits");
            RpgNetwork.CHANNEL.sendToServer(new RpgNetwork.Equip(0,s.id));mc.setScreen(null);
            server(p->{p.connection.teleport(.5,y,.5,0,0);for(var old:p.serverLevel().getEntitiesOfClass(Mob.class,p.getBoundingBox().inflate(30),m->m.getTags().contains("mirror_moon_training")))old.discard();p.server.setDifficulty(net.minecraft.world.Difficulty.PEACEFUL,true);p.serverLevel().getGameRules().getRule(net.minecraft.world.level.GameRules.RULE_SENDCOMMANDFEEDBACK).set(false,p.server);});
        }
        if(t==170)mc.player.connection.sendCommand("mirror demo");
        if(t==181)shot.accept("model-dummy-peaceful-command.png");
        if(t==185)server(p->RpgServer.get(p.server).character(p).resources.put("mana",50d));
        if(t==195){
            var actor=java.util.stream.StreamSupport.stream(mc.level.entitiesForRendering().spliterator(),false).filter(e->e.getName().getString().equals("镜月 · 练功木人")).findFirst().orElseThrow(()->new IllegalStateException("Real /mirror demo generated no visible actor in peaceful world"));
            targetId=actor.getId();Mod.lockOnTarget=actor;RpgClient.castSlot(0);
        }
        if(t==213)shot.accept("model-dummy-imported-combat.png");
        if(t==225)server(p->{var actor=(LivingEntity)p.serverLevel().getEntity(targetId);commandActorAlive=actor!=null&&actor.isAlive();health=actor==null?1000:actor.getHealth();var r=RpgServer.get(p.server);mana=r.character(p).resources.get("mana");var s=r.library.get(customerModelSkill.id);try{serverAssetsAccepted=r.assets.get(s.visual.asset)!=null&&r.assets.get(s.motion.asset)!=null;}catch(java.io.IOException ex){throw new RuntimeException(ex);}});
        if(t==235){check(commandActorAlive&&health<1000,"Practice actor vanished or published model skill could not damage it");check(mana>=52&&mana<60,"UI-authored resource cost/gain did not execute on the server");check(serverAssetsAccepted,"Server did not accept uploaded high-density model assets");mc.player.connection.sendCommand("mirror clear_dummies");}
        if(t==246)server(p->commandActorCleared=p.serverLevel().getEntity(targetId)==null);
        if(t==250){check(commandActorCleared,"Real clear_dummies command did not clear practice actor");mc.player.connection.sendCommand("mirror dummy");}
        if(t==265){check(java.util.stream.StreamSupport.stream(mc.level.entitiesForRendering().spliterator(),false).anyMatch(e->e.getName().getString().equals("镜月 · 练功木人")),"Real dummy alias failed");shot.accept("model-dummy-alias-and-feedback.png");}
        if(t==275){mc.player.connection.sendCommand("mirror clear_dummies");server(p->{p.server.setDifficulty(net.minecraft.world.Difficulty.NORMAL,true);p.serverLevel().getGameRules().getRule(net.minecraft.world.level.GameRules.RULE_SENDCOMMANDFEEDBACK).set(true,p.server);});}
        if(t==278)server(p->{try{permissionDenied=p.server.getCommands().getDispatcher().execute("mirror dummy",p.createCommandSourceStack().withPermission(0))==0;}catch(com.mojang.brigadier.exceptions.CommandSyntaxException ex){throw new RuntimeException(ex);}});
        if(t==286){check(permissionDenied&&!RpgClient.messageSuccess&&RpgClient.message.contains("管理员权限"),"Permission failure did not reach the visible client notification");shot.accept("model-dummy-permission-feedback.png");}
        if(t==300)check(EffectShaders.ready()&&EffectShaders.uiReady()&&EffectShaders.trailReady(),"GLSL link failed");
        if(t==305){customerModelSkill=new SkillDefinition();customerModelSkill.id="mirror_moon_engine:customer/player_template";customerModelSkill.name="玩家骨架模板验收";customerModelSkill.targetMode=TargetMode.SELF;customerModelSkill.durationTicks=40;customerModelSkill.cooldownTicks=0;customerModelSkill.participatesInGcd=false;customerModelSkill.effects.get(0).type=EffectType.RESOURCE;customerModelSkill.effects.get(0).recipient=Recipient.CASTER;customerModelSkill.effects.get(0).key="mana";customerModelSkill.effects.get(0).amount=1;mc.setScreen(new SkillEditorScreen(customerModelSkill));}
        if(t==310)press("动作");if(t==315)press("新建玩家骨架动作");
        if(t==320)field("关键帧分量","-70");if(t==322)press("◆ 添加");
        if(t==324){drag(489,465,489,465);field("关键帧分量","-30");press("◆ 添加");}
        if(t==326)press("播放");if(t==332)shot.accept("model-player-template.png");
        if(t==337)press("映射");if(t==340)press("按名称自动");if(t==343)shot.accept("model-player-template-mapping.png");
        if(t==346)press("应用到技能");if(t==350)press("发布");
        if(t==365){var s=RpgClient.LIBRARY.get(customerModelSkill.id);check(s!=null&&s.motion.animation.equals("animation.custom.player")&&s.motion.bones.values().stream().allMatch(v->!v.isBlank()),"Player template and six body-part bindings did not publish");check(ClientAssets.get(s.motion.asset).bundle().model().bones.size()==6,"Template changed the standard skeleton");RpgNetwork.CHANNEL.sendToServer(new RpgNetwork.Equip(1,s.id));mc.setScreen(null);}
        if(t==376)RpgClient.castSlot(1);
        if(t==384){check(PlayerAnimations.playback(mc.player.getId()).map(p->p.motion().animation.equals("animation.custom.player")).orElse(false),"Published player-template clip did not reach the real player");shot.accept("model-player-template-combat.png");}
        if(t==396)server(p->{try{serverAssetsAccepted=RpgServer.get(p.server).assets.get(RpgServer.get(p.server).library.get(customerModelSkill.id).motion.asset)!=null;}catch(java.io.IOException ex){throw new RuntimeException(ex);}});
        if(t==410)check(serverAssetsAccepted,"Player template asset did not reach the server");
        if(t==420){resourceGain=new SkillDefinition();resourceGain.id="mirror_moon_engine:customer/resource_gain_one";resourceGain.name="验收 · 穿云加战意";resourceGain.durationTicks=20;resourceGain.cooldownTicks=0;resourceGain.participatesInGcd=false;var damage=resourceGain.effects.get(0);damage.amount=15;damage.coefficient=.7;damage.damageKind=DamageKind.PHYSICAL;damage.canCrit=false;mc.setScreen(new SkillEditorScreen(resourceGain));}
        if(t==425)press("获得资源");if(t==428)press("资源 · "+RpgClient.rules.resources.get("mana").name());if(t==430)field("获得数量","1");
        if(t==433){check(mc.screen.children().stream().noneMatch(w->w instanceof EditBox e&&e.getMessage().getString().equals("攻击 / 法强系数")),"Resource inspector still shows unused damage controls");shot.accept("model-energy-gain-editor.png");}
        if(t==435)press("发布");
        if(t==450){resourceGain=RpgClient.LIBRARY.get(resourceGain.id);check(resourceGain!=null&&resourceGain.effects.stream().anyMatch(f->f.type==EffectType.RESOURCE&&f.key.equals("energy")&&f.amount==1&&f.recipient==Recipient.CASTER),"Resource chooser and +1 quantity did not publish");resourceSecond=SkillCodec.copy(resourceGain);resourceSecond.id="mirror_moon_engine:customer/resource_gain_two";resourceSecond.name="验收 · 龙吟加战意";mc.setScreen(new SkillEditorScreen(resourceSecond));}
        if(t==455)press("获得资源");if(t==457)field("获得数量","2");if(t==459)shot.accept("model-energy-second-editor.png");if(t==462)press("发布");
        if(t==475){resourceSecond=RpgClient.LIBRARY.get(resourceSecond.id);check(resourceSecond!=null&&resourceSecond.effects.stream().anyMatch(f->f.type==EffectType.RESOURCE&&f.key.equals("energy")&&f.amount==2),"Second resource quantity did not publish");resourceSpend=SkillCodec.copy(resourceSecond);resourceSpend.id="mirror_moon_engine:customer/resource_spend_two";resourceSpend.name="验收 · 龙牙消耗战意";resourceSpend.effects.removeIf(f->f.type==EffectType.RESOURCE);mc.setScreen(new SkillEditorScreen(resourceSpend));}
        if(t==480)press("消耗资源");if(t==482)field(RpgClient.rules.resources.get("energy").name()+" · 每次消耗","2");if(t==484)shot.accept("model-energy-spend-editor.png");if(t==486)press("应用");if(t==490)press("发布");
        if(t==505){resourceSpend=RpgClient.LIBRARY.get(resourceSpend.id);check(resourceSpend!=null&&resourceSpend.costs.getOrDefault("energy",0d)==2,"Resource cost did not publish");for(var skill:List.of(resourceGain,resourceSecond,resourceSpend)){var damage=skill.effects.get(0);check(damage.type==EffectType.DAMAGE&&damage.amount==15&&damage.coefficient==.7&&damage.damageKind==DamageKind.PHYSICAL,"Editing resources changed the damage event");}RpgNetwork.CHANNEL.sendToServer(new RpgNetwork.Equip(1,resourceGain.id));RpgNetwork.CHANNEL.sendToServer(new RpgNetwork.Equip(2,resourceSecond.id));RpgNetwork.CHANNEL.sendToServer(new RpgNetwork.Equip(3,resourceSpend.id));mc.setScreen(null);reset(y,true);}
        if(t==508)mc.player.connection.sendCommand("mirror dummy");
        if(t==518)server(p->{var targets=p.serverLevel().getEntitiesOfClass(Mob.class,p.getBoundingBox().inflate(20),e->e.getTags().contains("mirror_moon_training"));check(targets.size()==1,"Resource validation needs one practice actor");targetId=targets.get(0).getId();resourceHealth=targets.get(0).getHealth();RpgServer.get(p.server).character(p).resources.put("energy",0d);});
        if(t==522){Mod.lockOnTarget=mc.level.getEntity(targetId);check(Mod.lockOnTarget!=null,"Resource practice actor not synchronized");previousResourceHealth=resourceHealth;}
        if(t==525)RpgClient.castSlot(1);
        if(t==535||t==555||t==575)server(p->{resourceEnergy=RpgServer.get(p.server).character(p).resources.get("energy");resourceHealth=((LivingEntity)p.serverLevel().getEntity(targetId)).getHealth();});
        if(t==540){check(resourceEnergy==1&&resourceHealth<previousResourceHealth,"First skill did not both damage and grant +1 energy");previousResourceHealth=resourceHealth;shot.accept("model-energy-first-cast.png");}
        if(t==545)RpgClient.castSlot(2);
        if(t==560){check(resourceEnergy==3&&resourceHealth<previousResourceHealth,"Second skill did not both damage and grant +2 energy");previousResourceHealth=resourceHealth;shot.accept("model-energy-second-cast.png");}
        if(t==565)RpgClient.castSlot(3);
        if(t==580){check(resourceEnergy==1&&resourceHealth<previousResourceHealth,"Third skill did not both spend 2 energy and damage");shot.accept("model-energy-third-cast.png");}
        if(t==590||t==600||t==610)RpgClient.castSlot(2);
        if(t==595||t==605||t==615)server(p->resourceEnergy=RpgServer.get(p.server).character(p).resources.get("energy"));
        if(t==599)check(resourceEnergy==3,"First refill did not reach 3 energy");if(t==609)check(resourceEnergy==5,"Second refill did not reach the 5 energy cap");
        if(t==625){check(resourceEnergy==5,"Full resource bar did not retain its maximum");shot.accept("model-energy-at-cap.png");Files.writeString(mc.gameDirectory.toPath().toAbsolutePath().normalize().getParent().resolve("build/customer-client-result.txt"),"PASS: real customer BBModel (58 bones, 431 cubes, 12s idle; 512px PNG / 256 UV grid), native corrected texture/rotation and orbit preview, UI resource cost=5/gain=7 and cast grace=15 publication, server resource execution, peaceful dummy persistence/damage/clear/alias/denial, fresh six-part player template, authored/played keyframes and auto mappings, publication/asset upload and animation acknowledged on the real player. Resource-specific inspector hides unused damage controls; live UI resource chooser and +1/+2 quantities plus 2-energy cast cost published without changing physical damage=15/coefficient=0.7. Three successive player casts each damage the practice actor; server energy is 0 -> 1 -> 3 -> 1, refills 3 -> 5 -> 5 confirm the resource cap. Screenshots require actual inspection.\n");return true;}
        return false;
    }
    private static boolean firstPerson(int t,int y,Consumer<String> shot)throws Exception{
        var mc=Minecraft.getInstance();
        if(t==55){reset(y,true);Mod.setEnabled(mc,false);mc.options.setCameraType(net.minecraft.client.CameraType.FIRST_PERSON);PlayerCastSettings.setQuickGroundCast("mirror_moon_engine:customer/player_ground",true);server(p->{var r=RpgServer.get(p.server);r.trainingReset(p);p.connection.teleport(.5,y,.5,0,30);r.equip(p,new RpgNetwork.Equip(2,"mirror_moon_engine:customer/player_ground"));});}
        if(t==70){mc.player.setXRot(30);check(!Mod.isCameraActive(mc)&&RpgClient.groundHit().getType()==net.minecraft.world.phys.HitResult.Type.BLOCK,"Vanilla first-person ground ray failed");RpgClient.castSlot(2);check(RpgClient.aimingSlot==-1,"First-person quick cast requested confirmation");}
        if(t==82)server(p->mana=RpgServer.get(p.server).character(p).resources.get("mana"));
        if(t==88){check(mana<100,"First-person quick cast not accepted");PlayerCastSettings.setQuickGroundCast("mirror_moon_engine:customer/player_ground",false);RpgClient.castSlot(2);check(RpgClient.aimingSlot==2,"First-person manual indicator absent");shot.accept("expansion-first-person-ground.png");}
        if(t==95)RpgClient.worldClick(0,RpgClient.groundHit());if(t==105)server(p->mana=RpgServer.get(p.server).character(p).resources.get("mana"));
        if(t==112){check(mana<90&&RpgClient.aimingSlot==-1,"First-person manual confirmation failed");Files.writeString(mc.gameDirectory.toPath().toAbsolutePath().normalize().getParent().resolve("build/expansion-first-person-result.txt"),"PASS: native Forge first-person block-only ground ray, quick cast without confirmation, manual indicator and confirmed server cost.\n");return true;}return false;
    }
}
