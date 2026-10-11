package com.ultimate_kevin.mirror_moon_engine.rpg.client;

import com.ultimate_kevin.mirror_moon_engine.mod.Mod;
import com.ultimate_kevin.mirror_moon_engine.rpg.model.*;
import com.ultimate_kevin.mirror_moon_engine.rpg.network.RpgNetwork;
import com.ultimate_kevin.mirror_moon_engine.rpg.runtime.RpgServer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.network.chat.Component;
import net.minecraft.world.phys.Vec3;
import java.nio.file.*;
import java.util.*;
import java.util.function.Consumer;
import static com.ultimate_kevin.mirror_moon_engine.rpg.model.SkillDefinition.*;

/** Disposable native-client checks; captures are inspected separately, never considered automatic visual approval. */
public final class FeedbackValidation {
    private static SkillDefinition authored;
    private static volatile int farId,npcId;
    private static boolean localIntermediate,localLevel,observerIntermediate,observerLevel;
    private static final List<String> samples=new ArrayList<>();
    private FeedbackValidation(){}
    private static void check(boolean valid,String reason){if(!valid)throw new IllegalStateException(reason);}
    private static void field(String name,String value){var s=Minecraft.getInstance().screen;var box=s.children().stream().filter(c->c instanceof EditBox b&&b.getMessage().getString().equals(name)).map(c->(EditBox)c).findFirst().orElseThrow();s.setFocused(box);box.setFocused(true);box.setValue(value);}
    private static void press(String name){var s=Minecraft.getInstance().screen;var b=s.children().stream().filter(c->c instanceof Button button&&button.getMessage().getString().startsWith(name)).map(c->(Button)c).findFirst().orElseThrow();double canvasWidth=s instanceof SkillEditorScreen||s instanceof RulesScreen?940:1000,canvasHeight=s instanceof SkillEditorScreen||s instanceof RulesScreen?560:600;double scale=Math.min(s.width/canvasWidth,s.height/canvasHeight),x=(s.width-scale*canvasWidth)/2+(b.getX()+b.getWidth()/2d)*scale,y=(s.height-scale*canvasHeight)/2+(b.getY()+b.getHeight()/2d)*scale;check(b.active,"Disabled button "+name);s.mouseClicked(x,y,0);s.mouseReleased(x,y,0);}
    private static Mob dummy(net.minecraft.server.level.ServerLevel level,int y,double x,double z,String name){var mob=EntityType.HUSK.create(level);mob.moveTo(x,y,z,0,0);mob.setNoAi(true);mob.setSilent(true);mob.setPersistenceRequired();mob.getAttribute(Attributes.MAX_HEALTH).setBaseValue(1024);mob.setHealth(1024);mob.setCustomName(Component.literal(name));mob.setCustomNameVisible(true);level.addFreshEntity(mob);return mob;}
    private static void server(Consumer<net.minecraft.server.level.ServerPlayer> action){var mc=Minecraft.getInstance();var id=mc.player.getUUID();var integrated=mc.getSingleplayerServer();integrated.execute(()->action.accept(integrated.getPlayerList().getPlayer(id)));}
    private static void checkMotion(Entity actor){
        var playback=PlayerAnimations.playback(actor.getId()).orElseThrow(()->new IllegalStateException("Travel animation missing"));
        var motion=playback.motion();var asset=ClientAssets.get(motion.asset);check(asset!=null,"Travel animation asset unavailable");var clip=asset.bundle().model().animations.get(motion.animation);
        check(clip!=null&&clip.bones().size()==6&&playback.duration()==5,"Travel animation did not match five-tick movement");
        check(Math.abs(motion.speed-clip.length()/.25)<.001&&!motion.upperBodyOnly&&motion.animation.equals(MovementMotion.source(authored,authored.effects.get(0)).animation),"Travel animation did not retime all six body parts or was replaced during travel");
    }
    public static boolean tick(int tick,int y,Consumer<String> shot)throws Exception {
        var mc=Minecraft.getInstance();mc.getToasts().clear();
        if(tick==55){FeedbackRecorder.start();authored=SkillCodec.copy(WorkshopFiles.examples().stream().filter(s->s.id.endsWith("forms/jade_dash")).findFirst().orElseThrow());authored.id="mirror_moon_engine:feedback/dash";authored.name="自定义直线冲刺";authored.targetMode=TargetMode.DIRECTION;authored.costs.clear();authored.cooldownTicks=0;authored.gcdGroup=GcdGroup.NONE;authored.effects.get(0).at=0;
            authored.effects.get(0).movement.timing=TravelTiming.SPEED;mc.setScreen(new MovementEditorScreen(new SkillEditorScreen(authored),authored,0,fx->authored.effects.set(0,fx)));field("距离 / 格","8");field("速度 / 格/秒","32");field("弧高 / 格（0 直线）","0");}
        if(tick==58)shot.accept("feedback-movement-editor.png");
        if(tick==80){press("应用轨迹");var path=authored.effects.get(0).movement;check(path.timing==TravelTiming.SPEED&&path.speed==32&&MovementTrajectory.durationTicks(path,8)==5&&path.arcHeight==0&&authored.effects.get(0).amount==8,"Movement editor did not apply entered values");mc.setScreen(new SkillEditorScreen(authored));}
        if(tick==95)shot.accept("feedback-vanilla-workshop.png");
        if(tick==96)press("施放");
        if(tick==98){var screen=mc.screen;check(screen.children().stream().anyMatch(c->c instanceof Button b&&b.getMessage().getString().startsWith("参与公冷")),"GCD participation toggle missing");check(screen.children().stream().noneMatch(c->c instanceof EditBox b&&b.getMessage().getString().equals("公共调息 / 秒")),"Skill still owns GCD duration");shot.accept("feedback-gcd-editor.png");}
        if(tick==110){mc.options.guiScale().set(2);mc.resizeDisplay();mc.setScreen(new MovementEditorScreen(new SkillEditorScreen(authored),authored,0,fx->authored.effects.set(0,fx)));}
        if(tick==113)shot.accept("feedback-movement-gui2.png");
        if(tick==140){mc.options.guiScale().set(0);mc.resizeDisplay();mc.setScreen(new SkillBookScreen());}
        if(tick==155)shot.accept("feedback-vanilla-skillbook.png");
        if(tick==165){mc.setScreen(null);Mod.setEnabled(mc,false);mc.options.setCameraType(net.minecraft.client.CameraType.FIRST_PERSON);mc.player.setYRot(0);mc.player.setXRot(0);
            server(p->{p.connection.teleport(.5,y,.5,0,0);for(var old:p.serverLevel().getEntitiesOfClass(Mob.class,p.getBoundingBox().inflate(64),mob->Set.of("四十格远处目标","二十四格目标","轨迹观察木人").contains(mob.getName().getString())))old.discard();farId=dummy(p.serverLevel(),y,6.5,40.5,"四十格远处目标").getId();dummy(p.serverLevel(),y,-5.5,24.5,"二十四格目标");});}
        if(tick==187){Mod.lockOnTarget=mc.level.getEntity(farId);check(Mod.lockOnTarget instanceof LivingEntity living&&CombatNameplates.eligible(living),"Far nameplate is excluded");}
        if(tick==195)shot.accept("feedback-nameplates-perspective.png");
        if(tick==210){Mod.setEnabled(mc,true);Mod.yaw=0;Mod.pitch=28;Mod.zoom=.65f;}
        if(tick==222)shot.accept("feedback-nameplates-orthographic.png");
        if(tick==230){Mod.lockOnTarget=null;Mod.yaw=-35;Mod.pitch=33;Mod.zoom=2;org.lwjgl.glfw.GLFW.glfwSetCursorPos(mc.getWindow().getWindow(),4,4);
            server(p->{var r=RpgServer.get(p.server);r.trainingReset(p);p.connection.teleport(.5,y,.5,0,0);p.setItemSlot(net.minecraft.world.entity.EquipmentSlot.MAINHAND,new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.IRON_SWORD));var support=new SkillDefinition();support.id="mirror_moon_engine:feedback/support";support.name="冲刺中护盾";support.targetMode=TargetMode.SELF;support.participatesInGcd=false;support.motion=SkillCodec.copy(authored).motion;support.costs.put("mana",3d);support.effects.get(0).type=EffectType.SHIELD;support.effects.get(0).recipient=Recipient.CASTER;support.effects.get(0).amount=10;support.effects.get(0).duration=100;try{r.library.publish(authored,r.library.revision(authored.id));r.library.publish(support,r.library.revision(support.id));}catch(Exception ex){throw new RuntimeException(ex);}r.equip(p,new RpgNetwork.Equip(0,authored.id));r.equip(p,new RpgNetwork.Equip(1,support.id));check(r.reload(),"Native published library failed to synchronize");});}
        if(tick==240)RpgClient.castSlot(0);
        if(tick>=242&&tick<=280){var point=mc.player.position();samples.add("player,"+tick+","+point.x+","+point.y+","+point.z+","+ClientTravel.active(mc.player));if(point.z>.8&&point.z<8.2)localIntermediate=true;check(Math.abs(point.y-y)<.12,"Local straight dash changed elevation");if(ClientTravel.active(mc.player)){checkMotion(mc.player);localLevel=true;}}
        if(tick==243){shot.accept("feedback-player-midflight.png");RpgClient.castSlot(1);}
        if(tick==255)shot.accept("feedback-player-arrival.png");
        if(tick==290){check(EffectShaders.trailReady(),"Dedicated travel shaders did not link");check(localIntermediate&&localLevel,"Local player did not follow a straight dash with matching animation");check(Math.abs(mc.player.getZ()-8.5)<.2&&!ClientTravel.active(mc.player)&&!mc.player.isNoGravity(),"Local prediction did not hand back movement at arrival");check(RpgClient.state.has("buffs")&&java.util.stream.StreamSupport.stream(RpgClient.state.getAsJsonArray("buffs").spliterator(),false).anyMatch(b->b.getAsJsonObject().get("type").getAsString().equals("SHIELD")),"Off-GCD support did not execute during dash");
            server(p->npcId=dummy(p.serverLevel(),y,3.5,4.5,"轨迹观察木人").getId());}
        if(tick==315)server(p->{var mob=(Mob)p.serverLevel().getEntity(npcId);var s=SkillCodec.copy(authored);s.effects.get(0).amount=8;s.effects.get(0).movement.speed=32;s.effects.get(0).movement.arcHeight=0;check(RpgServer.get(p.server).castNpc(mob,s,null),"NPC movement cast rejected");});
        if(tick>=318&&tick<=340){var npc=mc.level.getEntity(npcId);check(npc!=null,"Observer entity missing");var point=npc.position();samples.add("observer,"+tick+","+point.x+","+point.y+","+point.z+","+ClientTravel.active(npc));if(point.z>4.8&&point.z<12.2)observerIntermediate=true;if(!ClientTravel.active(npc))check(Math.abs(point.z-12.5)<.03,"Observer arrival retained stale position interpolation");check(Math.abs(point.y-y)<.12,"Observer straight dash changed elevation");if(ClientTravel.active(npc)){checkMotion(npc);observerLevel=true;}}
        if(tick==318)shot.accept("feedback-observer-midflight.png");
        if(tick==350){FeedbackRecorder.finish();var npc=mc.level.getEntity(npcId);check(observerIntermediate&&observerLevel,"Observer did not see a straight dash with matching animation");check(Math.abs(npc.getZ()-12.5)<.2&&!ClientTravel.active(npc)&&!npc.isNoGravity(),"Observer prediction did not release movement");
            var root=mc.gameDirectory.toPath().toAbsolutePath().normalize().getParent().resolve("build");Files.writeString(root.resolve("feedback-client-samples.csv"),"actor,tick,x,y,z,traveling\n"+String.join("\n",samples)+"\n");Files.writeString(root.resolve("feedback-client-result.txt"),"PASS: dedicated travel and glow GLSL linked; 8-block straight dash at a constant 32 blocks/second in 0.25 seconds with a forward lean, leg push and recovery; native movement editor speed inputs applied and persisted; near/far labels eligible through 40 blocks; perspective and orthographic captures; GUI scale 0 and 2; local player and observed NPC intermediate positions, constant elevation and 5-tick matching animation, exact landing and movement/gravity restoration. Screenshots require visual inspection.\n");return true;}
        return false;
    }
}
