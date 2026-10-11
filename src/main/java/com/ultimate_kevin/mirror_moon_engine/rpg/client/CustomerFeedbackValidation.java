package com.ultimate_kevin.mirror_moon_engine.rpg.client;

import com.ultimate_kevin.mirror_moon_engine.client.*;
import com.ultimate_kevin.mirror_moon_engine.mod.Mod;
import com.ultimate_kevin.mirror_moon_engine.rpg.model.*;
import com.ultimate_kevin.mirror_moon_engine.rpg.network.RpgNetwork;
import com.ultimate_kevin.mirror_moon_engine.rpg.runtime.RpgServer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.*;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.Attributes;
import java.nio.file.*;
import java.util.*;
import java.util.function.Consumer;
import static com.ultimate_kevin.mirror_moon_engine.rpg.model.SkillDefinition.*;

/** Opt-in disposable production-client exercise, always excluded from the delivered mod. */
public final class CustomerFeedbackValidation {
    private static SkillDefinition ground,rise;
    private static volatile int targetId,horseId;
    private static boolean footTravel,mountTravel,elevatedTravel;
    private static double strafeStart;
    private static final List<String> samples=new ArrayList<>();
    private CustomerFeedbackValidation(){}
    private static void check(boolean value,String reason){if(!value)throw new IllegalStateException(reason);}
    private static void server(Consumer<net.minecraft.server.level.ServerPlayer> action){var mc=Minecraft.getInstance();var uuid=mc.player.getUUID();var server=mc.getSingleplayerServer();server.execute(()->action.accept(server.getPlayerList().getPlayer(uuid)));}
    private static void field(String name,int index,String value){var s=Minecraft.getInstance().screen;var f=s.children().stream().filter(c->c instanceof EditBox b&&b.getMessage().getString().equals(name)).map(c->(EditBox)c).toList().get(index);s.setFocused(f);f.setFocused(true);f.setValue(value);}
    private static void field(String name,String value){field(name,0,value);}
    private static void press(String label){var s=Minecraft.getInstance().screen;var b=s.children().stream().filter(c->c instanceof Button w&&w.getMessage().getString().contains(label)).map(c->(Button)c).findFirst().orElseThrow(()->new IllegalStateException("Missing button: "+label));check(b.active,"Disabled button: "+label);double w=s instanceof SkillEditorScreen||s instanceof RulesScreen?940:s instanceof EffectPalette?740:1000,h=s instanceof SkillEditorScreen||s instanceof RulesScreen?560:s instanceof EffectPalette?520:600,scale=Math.min(s.width/w,s.height/h),x=(s.width-w*scale)/2+(b.getX()+b.getWidth()/2d)*scale,y=(s.height-h*scale)/2+(b.getY()+b.getHeight()/2d)*scale;s.mouseClicked(x,y,0);s.mouseReleased(x,y,0);}
    private static void publish(RpgServer r,SkillDefinition s){try{r.library.publish(s,r.library.revision(s.id));}catch(Exception e){throw new RuntimeException(e);}}
    private static Mob dummy(net.minecraft.server.level.ServerLevel level,double y){var e=EntityType.HUSK.create(level);e.moveTo(.5,y,6.5,180,0);e.setNoAi(true);e.setNoGravity(true);e.setSilent(true);e.getAttribute(Attributes.MAX_HEALTH).setBaseValue(1024);e.setHealth(1024);e.setCustomName(Component.literal("快捷施法与高度木人"));e.setCustomNameVisible(true);level.addFreshEntity(e);return e;}
    private static void motion(boolean mounted){var mc=Minecraft.getInstance();var play=PlayerAnimations.playback(mc.player.getId()).orElseThrow(()->new IllegalStateException("Lightfoot animation absent"));check(play.motion().animation.contains(mounted?"mounted_":"lightfoot_"),"Wrong lightfoot animation "+play.motion().animation);check(play.motion().upperBodyOnly==mounted,"Mounted pose did not retain riding legs");var bundle=ClientAssets.get(play.motion().asset);check(bundle!=null&&bundle.bundle().model().animations.containsKey(play.motion().animation),"Lightfoot keyframes were not loaded");}
    public static boolean tick(int tick,int y,Consumer<String> shot)throws Exception{
        if(Boolean.getBoolean("mirrorMoon.expansion"))return ExpansionValidation.tick(tick,y,shot);
        if(tick>505)return FollowupFeedbackValidation.tick(tick,y,shot);
        var mc=Minecraft.getInstance();mc.getToasts().clear();
        if(tick==55){FeedbackRecorder.start();PlayerCastSettings.setQuickGroundCast("mirror_moon_engine:customer/quick_ground",false);ground=SkillCodec.copy(RpgClient.LIBRARY.get("mirror_moon_engine:taiji_field"));ground.id="mirror_moon_engine:customer/quick_ground";ground.name="自创 · 目标脚下阵";ground.cooldownTicks=0;mc.setScreen(new SkillEditorScreen(ground));}
        if(tick==58)press("施放");
        if(tick==61)press("快捷施法 · 旋转");
        if(tick==73)shot.accept("customer-cast-settings.png");
        if(tick==83)press("应用");if(tick==87)press("发布");
        if(tick==100){check(RpgClient.LIBRARY.containsKey(ground.id),"Ground authoring did not publish");RpgNetwork.CHANNEL.sendToServer(new RpgNetwork.Equip(0,ground.id));mc.setScreen(new SkillBookScreen(ground.id));server(p->{RpgServer.get(p.server).trainingReset(p);targetId=dummy(p.serverLevel(),y).getId();p.connection.teleport(.5,y,.5,0,0);});}
        if(tick==105)press("快捷施法");
        if(tick==111){check(PlayerCastSettings.quickGroundCast(ground.id),"Per-skill quick setting failed");mc.setScreen(null);}
        if(tick==115)Mod.lockOnTarget=mc.level.getEntity(targetId);
        if(tick==120){RpgClient.castSlot(0);check(RpgClient.aimingSlot==-1,"Quick cast opened a ground picker");}
        if(tick==127)shot.accept("customer-target-feet-cast.png");
        if(tick==145){check(RpgClient.state.getAsJsonObject("resources").get("mana").getAsDouble()<100,"Quick cast was rejected");var cone=SkillCodec.copy(RpgClient.LIBRARY.get("mirror_moon_engine:rear_fan"));mc.setScreen(new CastSettingsScreen(new SkillEditorScreen(cone),cone,s->{}));field("范围旋转 / 度","180");field("扇形开口 / 度","100");}
        if(tick==151)shot.accept("customer-cone-rotation.png");
        if(tick==160)mc.setScreen(new RulesScreen(null,1));
        if(tick==166){field("能量条名称",1,"剑意");field("上限",1,"8");}
        if(tick==171)shot.accept("customer-energy-definitions.png");
        if(tick==180)press("大轻功 · 步行");
        if(tick==184)shot.accept("customer-lightfoot-rules.png");
        if(tick==190)press("步行 · 大轻功");
        if(tick==193)field("搜索已发布的招式","大轻功 · 起势");
        if(tick==196)shot.accept("customer-lightfoot-skill-picker.png");
        if(tick==201)press("大轻功 · 起势");
        if(tick==207)press("应用配置");
        if(tick==212)press("发布规则");
        if(tick==235){check(RpgClient.rules.resources.get("energy").name().equals("剑意")&&RpgClient.rules.resources.get("energy").maximum()==8,"Energy editor did not receive server acknowledgement");rise=SkillCodec.copy(RpgClient.LIBRARY.get("mirror_moon_engine:lightfoot_rise"));mc.setScreen(new MovementEditorScreen(new SkillEditorScreen(rise),rise,0,f->rise.effects.set(0,f)));field("速度 / 格/秒","32");field("高度变化 / 格","6");}
        if(tick==245)shot.accept("customer-lightfoot-movement.png");
        if(tick==260){press("应用轨迹");check(rise.effects.get(0).movement.speed==32&&rise.effects.get(0).movement.verticalOffset==6,"Movement inputs not applied");mc.setScreen(new SkillEditorScreen(rise));}
        if(tick==267)press("发布");
        if(tick==295){check(RpgClient.LIBRARY.get(rise.id).effects.get(0).movement.verticalOffset==6,"Edited stage was not published");mc.setScreen(null);Mod.yaw=0;Mod.pitch=20;Mod.zoom=1.2f;server(p->{var r=RpgServer.get(p.server);r.cancel(p,"验收重置");r.trainingReset(p);p.connection.teleport(.5,y,.5,0,0);});}
        if(tick==310||tick==314)mc.options.keyUp.setDown(true);
        if(tick==312)mc.options.keyUp.setDown(false);
        if(tick==316||tick==321||tick==326)mc.options.keyJump.setDown(true);
        if(tick==317||tick==322||tick==327)mc.options.keyJump.setDown(false);
        if(tick>=319&&tick<=334){samples.add("foot,"+tick+","+mc.player.position()+","+ClientTravel.active(mc.player));if(ClientTravel.active(mc.player)){motion(false);footTravel|=mc.player.getY()>y+.5;}}
        if(tick==320)shot.accept("customer-lightfoot-rise.png");
        if(tick==324)shot.accept("customer-lightfoot-soar.png");
        if(tick==331)shot.accept("customer-lightfoot-glide.png");
        if(tick==335){check(footTravel&&RpgClient.state.getAsJsonObject("lightfoot").get("stage").getAsInt()==3,"Real double-W / space edges did not cast three stages");check(RpgClient.state.getAsJsonObject("resources").get("stamina").getAsDouble()<=44,"Lightfoot costs were not applied");mc.options.keyUp.setDown(false);}
        if(tick==355)server(p->{var r=RpgServer.get(p.server);r.cancel(p,"坐骑验收");r.trainingReset(p);p.connection.teleport(.5,y,.5,0,0);var horse=EntityType.HORSE.create(p.serverLevel());horse.moveTo(.5,y,.5,0,0);horse.setTamed(true);horse.setNoAi(true);horse.equipSaddle(net.minecraft.sounds.SoundSource.NEUTRAL);p.serverLevel().addFreshEntity(horse);p.startRiding(horse,true);horse.positionRider(p);horseId=horse.getId();});
        if(tick==368)check(mc.player.isPassenger()&&mc.player.getRootVehicle().getId()==horseId,"Mounted client did not receive riding relation");
        if(tick==370||tick==374)mc.options.keyUp.setDown(true);
        if(tick==372)mc.options.keyUp.setDown(false);
        if(tick==376||tick==381)mc.options.keyJump.setDown(true);
        if(tick==377||tick==382)mc.options.keyJump.setDown(false);
        if(tick>=379&&tick<=389&&ClientTravel.active(mc.player)){motion(true);mountTravel|=mc.player.getRootVehicle().getY()>y+.5;check(mc.player.getRootVehicle().getId()==horseId,"Skill dismounted rider");samples.add("mounted,"+tick+","+mc.player.getRootVehicle().position()+",true");}
        if(tick==380)shot.accept("customer-mounted-rise.png");
        if(tick==386)shot.accept("customer-mounted-soar.png");
        if(tick==390){check(mountTravel,"Mounted lightfoot never moved the carrier upward");mc.options.keyUp.setDown(false);}
        if(tick==400)server(p->{var r=RpgServer.get(p.server);r.cancel(p,"三维冲刺验收");p.stopRiding();var horse=p.serverLevel().getEntity(horseId);if(horse!=null)horse.discard();r.trainingReset(p);p.connection.teleport(.5,y,.5,0,0);var target=p.serverLevel().getEntity(targetId);target.setPos(.5,y+3,6.5);var s=SkillCodec.copy(r.library.get("mirror_moon_engine:charge"));s.id="mirror_moon_engine:customer/elevation";s.cooldownTicks=0;s.durationTicks=1;s.costs.clear();s.participatesInGcd=false;s.requireFacing=false;publish(r,s);r.equip(p,new RpgNetwork.Equip(0,s.id));r.reload();});
        if(tick==414)Mod.lockOnTarget=mc.level.getEntity(targetId);
        if(tick==420)RpgClient.castSlot(0);
        if(tick>=422&&tick<=431){samples.add("elevation,"+tick+","+mc.player.position()+","+ClientTravel.active(mc.player));elevatedTravel|=mc.player.getY()>y+2;}
        if(tick==423)shot.accept("customer-three-dimensional-dash.png");
        if(tick==438){check(elevatedTravel&&!mc.player.isPassenger(),"Production client ignored target elevation");server(p->{var r=RpgServer.get(p.server);r.cancel(p,"悬浮菜单验收");r.trainingReset(p);p.connection.teleport(.5,y,.5,0,0);p.serverLevel().getEntity(targetId).setPos(.5,y,6.5);var attack=new SkillDefinition();attack.id="mirror_moon_engine:customer/attack_gcd";attack.targetMode=TargetMode.SELF;attack.durationTicks=1;attack.cooldownTicks=0;attack.costs.clear();attack.effects.get(0).type=EffectType.BUFF;attack.effects.get(0).recipient=Recipient.CASTER;attack.effects.get(0).key="menu_attack";attack.effects.get(0).duration=100;publish(r,attack);r.equip(p,new RpgNetwork.Equip(0,attack.id));var dash=SkillCodec.copy(r.library.get("mirror_moon_engine:charge"));dash.id="mirror_moon_engine:customer/movement_gcd";dash.targetMode=TargetMode.DIRECTION;dash.cooldownTicks=0;dash.costs.clear();dash.effects.get(0).amount=4;dash.effects.get(0).movement.speed=10;publish(r,dash);r.equip(p,new RpgNetwork.Equip(1,dash.id));var free=SkillCodec.copy(attack);free.id="mirror_moon_engine:customer/menu_support";free.participatesInGcd=false;free.effects.get(0).key="menu_support";publish(r,free);r.equip(p,new RpgNetwork.Equip(2,free.id));r.reload();});}
        if(tick==460){Mod.lockOnTarget=mc.level.getEntity(targetId);org.lwjgl.glfw.GLFW.glfwSetCursorPos(mc.getWindow().getWindow(),mc.getWindow().getScreenWidth()*.62,mc.getWindow().getScreenHeight()*.44);WorldMouseInput.requestContext(Mod.lockOnTarget);}
        if(tick==464){check(TargetContextOverlay.open()&&mc.screen==null,"Context menu still grabs a modal Screen");RpgClient.castSlot(0);}
        if(tick==468)RpgClient.castSlot(1);
        if(tick==472){RpgClient.castSlot(2);shot.accept("customer-floating-menu-gcd.png");}
        if(tick==475){var gcd=RpgClient.state.getAsJsonObject("gcd");check(gcd.get("attack").getAsInt()>0&&gcd.get("movement").getAsInt()>0,"Independent GCD bars lack authoritative clocks");check(TargetContextOverlay.open()&&mc.screen==null,"Casting closed or blocked floating context");}
        if(tick==485){strafeStart=mc.player.getX();mc.options.keyLeft.setDown(true);}
        if(tick==492){mc.options.keyLeft.setDown(false);check(Math.abs(mc.player.getX()-strafeStart)>.05,"Floating menu blocked walking");check(TargetContextOverlay.open(),"Walking closed the floating menu");check(java.util.stream.StreamSupport.stream(RpgClient.state.getAsJsonArray("buffs").spliterator(),false).anyMatch(b->b.getAsJsonObject().get("key").getAsString().equals("menu_support")),"Off-GCD support failed during dash/menu");shot.accept("customer-menu-walking.png");}
        if(tick==505){check(EffectShaders.ready()&&EffectShaders.uiReady()&&EffectShaders.trailReady(),"Production GLSL effects did not link");var root=mc.gameDirectory.toPath().toAbsolutePath().normalize().getParent().resolve("build");Files.writeString(root.resolve("customer-client-samples.txt"),String.join("\n",samples));Files.writeString(root.resolve("customer-client-result.txt"),"PASS: UI authored/published target-feet quick cast; cone angle diagram; named energy definition server acknowledgement; lightfoot binding picker; edited stage speed/height publication; actual double-W / space input three stages with authored player keyframes and stamina; mounted stages retained rider and upper-body animation; target-height travel; floating context uses no Screen and permits casting/walking; independent attack/movement GCD; off-GCD support during dash; effect/UI/travel GLSL linked. Captures require separate visual inspection.\n");return false;}
        return false;
    }
}
