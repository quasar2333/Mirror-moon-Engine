package com.ultimate_kevin.mirror_moon_engine.rpg.client;

import com.ultimate_kevin.mirror_moon_engine.client.*;
import com.ultimate_kevin.mirror_moon_engine.config.Config;
import com.ultimate_kevin.mirror_moon_engine.mod.Mod;
import com.ultimate_kevin.mirror_moon_engine.rpg.model.*;
import com.ultimate_kevin.mirror_moon_engine.rpg.network.RpgNetwork;
import com.ultimate_kevin.mirror_moon_engine.rpg.runtime.RpgServer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.*;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.Blocks;
import java.nio.file.*;
import java.util.*;
import java.util.function.Consumer;
import static com.ultimate_kevin.mirror_moon_engine.rpg.model.SkillDefinition.*;

/** Real production client, server packets, editable UI and native renders; never shipped. */
public final class FollowupFeedbackValidation {
    private static SkillDefinition grace,glide;
    private static double energyX,dragYaw,startY,lastY;
    private static boolean glided;
    private static long scans,checks;
    private static int glideTicks;
    private static final List<String> samples=new ArrayList<>();
    private FollowupFeedbackValidation(){}
    private static void check(boolean ok,String reason){if(!ok)throw new IllegalStateException(reason);}
    private static void server(Consumer<net.minecraft.server.level.ServerPlayer> callback){var mc=Minecraft.getInstance();var id=mc.player.getUUID();var server=mc.getSingleplayerServer();server.execute(()->callback.accept(server.getPlayerList().getPlayer(id)));}
    private static void field(String label,String value){var s=Minecraft.getInstance().screen;var f=s.children().stream().filter(c->c instanceof EditBox box&&box.getMessage().getString().equals(label)).map(c->(EditBox)c).findFirst().orElseThrow();s.setFocused(f);f.setFocused(true);f.setValue(value);}
    private static void press(String label){var s=Minecraft.getInstance().screen;var b=s.children().stream().filter(c->c instanceof Button button&&button.getMessage().getString().contains(label)).map(c->(Button)c).findFirst().orElseThrow(()->new IllegalStateException("Missing button: "+label));check(b.active,"Button disabled: "+label);
        double w=s instanceof SkillEditorScreen||s instanceof RulesScreen?940:s instanceof EffectPalette?740:s instanceof WorkshopScreen?1000:s.width,h=s instanceof SkillEditorScreen||s instanceof RulesScreen?560:s instanceof EffectPalette?520:s instanceof WorkshopScreen?600:s.height,scale=Math.min(s.width/w,s.height/h);
        double x=(s.width-w*scale)/2+(b.getX()+b.getWidth()/2d)*scale,y=(s.height-h*scale)/2+(b.getY()+b.getHeight()/2d)*scale;s.mouseClicked(x,y,0);s.mouseReleased(x,y,0);
    }
    private static void pointer(double guiX,double guiY)throws Exception{var mc=Minecraft.getInstance();double x=guiX*mc.getWindow().getScreenWidth()/mc.getWindow().getGuiScaledWidth(),y=guiY*mc.getWindow().getScreenHeight()/mc.getWindow().getGuiScaledHeight();org.lwjgl.glfw.GLFW.glfwSetCursorPos(mc.getWindow().getWindow(),x,y);
        // Invoke the same mouse callback when macOS does not emit a move event for a warp.
        var move=net.minecraft.client.MouseHandler.class.getDeclaredMethod(net.minecraftforge.fml.loading.FMLEnvironment.production?"m_91561_":"onMove",long.class,double.class,double.class);move.setAccessible(true);move.invoke(mc.mouseHandler,mc.getWindow().getWindow(),x,y);
    }
    private static void mouse(int action)throws Exception{var mc=Minecraft.getInstance();var press=net.minecraft.client.MouseHandler.class.getDeclaredMethod(net.minecraftforge.fml.loading.FMLEnvironment.production?"m_91530_":"onPress",long.class,int.class,int.class,int.class);press.setAccessible(true);press.invoke(mc.mouseHandler,mc.getWindow().getWindow(),0,action,0);}
    private static void publish(RpgServer r,SkillDefinition s){try{r.library.publish(s,r.library.revision(s.id));}catch(Exception e){throw new RuntimeException(e);}}
    public static boolean tick(int t,int floor,Consumer<String> shot)throws Exception{
        var mc=Minecraft.getInstance();
        if(t==510){TargetContextOverlay.close();WorldMouseInput.reset();Config.GSON.instance().controlMode=ControlMode.JOYSTICK;mc.options.keyUp.setDown(false);mc.setScreen(new HudLayoutScreen());}
        if(t==513){var r=HudSettings.get().rect(HudLayout.Part.RESOURCES,mc.screen.width,mc.screen.height);mc.screen.mouseClicked(r.x()+12,r.y()+12,0);mc.screen.mouseReleased(r.x()+12,r.y()+12,0);}
        if(t==515)press("非编辑时拖动");
        if(t==518)shot.accept("followup-layout-per-module-toggle.png");
        if(t==522){press("保存布局");check(HudSettings.get().parts.get(HudLayout.Part.RESOURCES).dragOutsideEdit,"Selected resource drag toggle did not save");check(!HudSettings.get().parts.get(HudLayout.Part.PLAYER).dragOutsideEdit,"Toggle changed unrelated player module");energyX=HudSettings.get().parts.get(HudLayout.Part.RESOURCES).x;dragYaw=Mod.yaw;}
        if(t==524){var r=HudSettings.get().rect(HudLayout.Part.RESOURCES,mc.getWindow().getGuiScaledWidth(),mc.getWindow().getGuiScaledHeight());pointer(r.x()+15,r.y()+10);}
        if(t==525){mouse(org.lwjgl.glfw.GLFW.GLFW_PRESS);check(HudDragging.active(),"World HUD drag: shown="+RpgHud.shown()+", camera="+Mod.isCameraActive(mc)+", held="+Mod.isCameraControlHeld()+", context="+TargetContextOverlay.open()+", active="+mc.isWindowActive()+", mouse="+mc.mouseHandler.xpos()+","+mc.mouseHandler.ypos()+", screen="+mc.getWindow().getScreenWidth()+","+mc.getWindow().getScreenHeight()+", gui="+mc.getWindow().getGuiScaledWidth()+","+mc.getWindow().getGuiScaledHeight()+", rect="+HudSettings.get().rect(HudLayout.Part.RESOURCES,mc.getWindow().getGuiScaledWidth(),mc.getWindow().getGuiScaledHeight()));}
        if(t==526){var r=HudSettings.get().rect(HudLayout.Part.RESOURCES,mc.getWindow().getGuiScaledWidth(),mc.getWindow().getGuiScaledHeight());pointer(r.x()-70,r.y()-40);}
        if(t==527)WorldMouseInput.move(mc.mouseHandler.xpos(),mc.mouseHandler.ypos());
        if(t==528)mouse(org.lwjgl.glfw.GLFW.GLFW_RELEASE);
        if(t==530){check(HudSettings.get().parts.get(HudLayout.Part.RESOURCES).x<energyX-.03,"Resource did not drag outside edit mode");check(Math.abs(Mod.yaw-dragYaw)<.01&&!WorldMouseInput.isDragging(),"HUD drag rotated or captured the camera");var saved=SkillCodec.GSON.fromJson(Files.readString(WorkshopFiles.ROOT.resolve("hud-layout.json")),HudLayout.class);check(saved.parts.get(HudLayout.Part.RESOURCES).dragOutsideEdit&&saved.parts.get(HudLayout.Part.RESOURCES).x==HudSettings.get().parts.get(HudLayout.Part.RESOURCES).x,"World drag position was not persisted");check(RpgHud.resourceKey(HudLayout.Part.RESOURCES).equals("energy")&&RpgHud.resourceKey(HudLayout.Part.RESOURCE2).equals("stamina"),"Energy panels included mana or dropped stamina");shot.accept("followup-independent-energy-world-drag.png");}
        if(t==535){grace=new SkillDefinition();grace.id="mirror_moon_engine:customer/startup_grace";grace.name="自创 · 站立运功";grace.targetMode=TargetMode.SELF;grace.castMode=CastMode.CAST;grace.castTicks=25;grace.durationTicks=1;grace.cooldownTicks=0;grace.participatesInGcd=false;grace.effects.get(0).type=EffectType.BUFF;grace.effects.get(0).recipient=Recipient.CASTER;grace.effects.get(0).key="startup_grace";grace.effects.get(0).duration=100;mc.setScreen(new CastSettingsScreen(new SkillEditorScreen(grace),grace,s->grace=s));}
        if(t==540)field("站立读条起手宽限 / 秒","0.30");
        if(t==545)shot.accept("followup-stationary-grace-authoring.png");
        if(t==550){press("应用");mc.setScreen(new SkillEditorScreen(grace));}
        if(t==555)press("发布");
        if(t==576){check(RpgClient.LIBRARY.get(grace.id).stationaryGraceTicks==6,"Startup grace was not published through editor");RpgNetwork.CHANNEL.sendToServer(new RpgNetwork.Equip(0,grace.id));mc.setScreen(null);server(p->{var r=RpgServer.get(p.server);r.cancel(p,"起手验收");r.trainingReset(p);p.connection.teleport(.5,floor,.5,0,0);});}
        if(t==590)RpgClient.castSlot(0);
        if(t==592)server(p->p.connection.teleport(p.getX()+.2,p.getY(),p.getZ(),p.getYRot(),p.getXRot()));
        if(t==597){check(RpgClient.state.getAsJsonObject("cast").has("total"),"Residual startup motion interrupted cast");shot.accept("followup-grace-survives-inertia.png");}
        if(t==600)mc.options.keyRight.setDown(true);
        if(t==610){mc.options.keyRight.setDown(false);check(!RpgClient.state.getAsJsonObject("cast").has("total"),"Movement after grace failed to interrupt standing cast");}
        if(t==615)server(p->{var r=RpgServer.get(p.server);r.cancel(p,"草皮位移验收");r.trainingReset(p);for(int x=-2;x<=2;x++)for(int z=0;z<=12;z++)p.serverLevel().setBlock(new BlockPos(x,floor-1,z),(z<5?Blocks.DIRT_PATH:Blocks.GRASS_BLOCK).defaultBlockState(),3);p.connection.teleport(.5,floor-.0625,.5,0,0);var s=SkillCodec.copy(r.library.get("mirror_moon_engine:charge"));s.id="mirror_moon_engine:customer/grass_step";s.targetMode=TargetMode.DIRECTION;s.requireFacing=false;s.cooldownTicks=0;s.durationTicks=1;s.participatesInGcd=false;s.costs.clear();var fx=s.effects.get(0);fx.amount=8;fx.movement.speed=16;fx.movement.direction=TravelDirection.HORIZONTAL;fx.movement.arcHeight=0;fx.movement.verticalOffset=0;s.effects.subList(1,s.effects.size()).clear();publish(r,s);r.equip(p,new RpgNetwork.Equip(0,s.id));r.reload();});
        if(t==626){Mod.yaw=0;RpgClient.castSlot(0);}
        if(t>=627&&t<=642)samples.add("grass,"+t+","+mc.player.position()+","+ClientTravel.active(mc.player));
        if(t==640){check(mc.player.getZ()>8&&Math.abs(mc.player.getY()-floor)<.02,"Production path-to-grass dash stalled: "+mc.player.position());shot.accept("followup-grass-edge-dash.png");}
        if(t==660){glide=SkillCodec.copy(RpgClient.LIBRARY.get("mirror_moon_engine:lightfoot_sustain"));glide.id="mirror_moon_engine:customer/custom_sustain";glide.name="自创 · 浮空御风";mc.setScreen(new MovementEditorScreen(new SkillEditorScreen(glide),glide,0,f->glide.effects.set(0,f)));}
        if(t==665){field("水平速度 / 格/秒","12");field("持续上限 / 秒","20");field("下沉速度 / 格/秒","0.8");field("转向速度 / 度/秒","180");field("每秒消耗","8");}
        if(t==674)shot.accept("followup-editable-continuous-glide.png");
        if(t==682){press("应用轨迹");mc.setScreen(new SkillEditorScreen(glide));}
        if(t==688)press("发布");
        if(t==705){check(RpgClient.LIBRARY.get(glide.id).effects.get(0).movement.mode==TravelMode.GLIDE,"Custom glide did not publish");mc.setScreen(new RulesScreen(null,1));}
        if(t==708)press("大轻功 · 步行");
        if(t==711)shot.accept("followup-glide-binding-controls.png");
        if(t==714)press("步行滑翔");
        if(t==718)field("搜索已发布的招式",glide.name);
        if(t==722)press(glide.name);
        if(t==727)press("应用配置");
        if(t==731)press("发布规则");
        if(t==740){check(RpgClient.rules.lightfoot.glide.equals(glide.id),"Custom glide binding did not receive server acknowledgement");mc.setScreen(null);WorldMouseInput.reset();Mod.yaw=0;Mod.pitch=25;Mod.zoom=1.4f;server(p->{var r=RpgServer.get(p.server);r.cancel(p,"连续轻功验收");r.trainingReset(p);p.connection.teleport(.5,floor,.5,0,0);});}
        if(t==744||t==748)mc.options.keyUp.setDown(true);
        if(t==746)mc.options.keyUp.setDown(false);
        if(t==750)mc.options.keyJump.setDown(true);
        if(t==751)mc.options.keyJump.setDown(false);
        if(t>=752&&t<=757){Mod.yaw=net.minecraft.util.Mth.wrapDegrees(Mod.yaw+25);if(ClientTravel.active(mc.player))check(Math.abs(mc.player.yHeadRot-mc.player.yBodyRot)<.1&&Math.abs(mc.player.yHeadRot-mc.player.yHeadRotO)<180,"Joystick leap head spun while orbiting camera");}
        if(t==764){check(ClientTravel.gliding(mc.player),"Holding W after leap did not start authored continuous glide");glided=true;startY=lastY=mc.player.getY();scans=CombatViewCache.scans();checks=CombatViewCache.sightChecks();}
        if(t>=765&&t<=802){Mod.yaw=net.minecraft.util.Mth.wrapDegrees(Mod.yaw+25);check(ClientTravel.gliding(mc.player),"Glide stopped while W remained down");var play=PlayerAnimations.playback(mc.player.getId()).orElseThrow();check(play.motion().animation.equals(glide.motion.animation),"Continuous glide animation was replaced");check(Math.abs(mc.player.yHeadRot-mc.player.yBodyRot)<.1&&Math.abs(mc.player.yHeadRot-mc.player.yHeadRotO)<180,"Joystick lightfoot head/body interpolation spun");check(mc.player.getY()>lastY-.2,"Sustained glide free-fell instead of sinking smoothly");lastY=mc.player.getY();glideTicks++;samples.add("glide,"+t+","+mc.player.position()+","+Mod.yaw+","+mc.player.yBodyRot+","+mc.player.yHeadRot);}
        if(t==775||t==791)shot.accept("followup-glide-fast-orbit-"+t+".png");
        if(t==800){CombatViewCache.enemies();long before=CombatViewCache.sightChecks();for(int i=0;i<500;i++){CombatViewCache.enemies();CombatViewCache.nameplates();CombatNameplates.eligible(mc.player);}check(CombatViewCache.sightChecks()==before,"Render calls repeated visibility scans in the same tick");samples.add("visibility-cache,500-repeat-calls,scans="+(CombatViewCache.scans()-scans)+",LOS="+(CombatViewCache.sightChecks()-checks));}
        if(t==803){mc.options.keyUp.setDown(false);check(startY-mc.player.getY()>1&&startY-mc.player.getY()<2,"Authored glide sink speed was not respected: "+(startY-mc.player.getY()));}
        if(t==810){check(!ClientTravel.active(mc.player)&&!mc.player.isNoGravity(),"Forward release left glide or gravity ownership active");check(PlayerAnimations.playback(mc.player.getId()).isEmpty(),"Forward release left glide animation active");shot.accept("followup-glide-release.png");}
        if(t==830){check(glided&&glideTicks>=30&&EffectShaders.trailReady(),"Glide/render exercise incomplete");FeedbackRecorder.finish();var out=mc.gameDirectory.toPath().toAbsolutePath().normalize().getParent().resolve("build");Files.writeString(out.resolve("followup-client-samples.txt"),String.join("\n",samples));Files.writeString(out.resolve("customer-client-result.txt"),Files.readString(out.resolve("customer-client-result.txt"))+"PASS: per-module outside-editor drag toggle and saved live resource drag; energy/stamina independent from unit mana; published standing-cast startup grace survives inertia then movement interrupts; actual production client/server dirt-path to grass dash; custom continuous glide authored, published and bound through UI; real double-W / space leap transitions to sustained W glide; camera fast orbit while joystick head/torso remain on a short-angle branch; authored sink/upkeep/looped player motion and GLSL trail; release restores gravity and animation; 500 repeated render queries reuse tick visibility cache. Captures require visual inspection. Customer-PC frame rates are not measured.\n");return true;}
        return false;
    }
}
