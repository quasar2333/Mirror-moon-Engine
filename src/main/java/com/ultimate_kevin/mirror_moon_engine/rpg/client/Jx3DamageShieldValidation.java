package com.ultimate_kevin.mirror_moon_engine.rpg.client;

import com.google.gson.JsonObject;
import com.ultimate_kevin.mirror_moon_engine.mod.Mod;
import com.ultimate_kevin.mirror_moon_engine.rpg.model.*;
import com.ultimate_kevin.mirror_moon_engine.rpg.runtime.RpgServer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.GameType;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL30;
import org.lwjgl.system.MemoryUtil;
import java.nio.file.Files;
import java.util.*;
import java.util.function.Consumer;

/** Native real-cast/damage/expiry and independent original atlas reference comparisons. Never shipped. */
public final class Jx3DamageShieldValidation {
    private static final String SKILL="mirror_moon_engine:shield_hud_validation";
    private static final List<HudLayout.Part> PARTS=List.of(HudLayout.Part.PLAYER,HudLayout.Part.TARGET,HudLayout.Part.FOCUS);
    private static final List<Map<String,Object>> metrics=new ArrayList<>();
    private static HudLayout saved,probe;
    private static int gui,targetId,otherId;
    private static double expectedShield;
    private static boolean switched;
    private static void check(boolean ok,String message){if(!ok)throw new IllegalStateException(message);}
    private static void server(Consumer<ServerPlayer> action)throws Exception{
        var mc=Minecraft.getInstance();mc.getSingleplayerServer().submit(()->{action.accept(mc.getSingleplayerServer().getPlayerList().getPlayer(mc.player.getUUID()));return null;}).get();
    }
    private static SkillDefinition skill(double amount,int duration,String key){
        var s=new SkillDefinition();s.id=SKILL;s.name="护盾界面验证";s.targetMode=SkillDefinition.TargetMode.SELF;
        s.castMode=SkillDefinition.CastMode.INSTANT;s.durationTicks=1;s.cooldownTicks=0;s.participatesInGcd=false;s.allowMovement=true;s.costs.clear();
        var e=s.effects.get(0);e.type=SkillDefinition.EffectType.SHIELD;e.recipient=SkillDefinition.Recipient.CASTER;
        e.amount=amount;e.coefficient=0;e.duration=duration;e.key=key;e.maxStacks=4;return s;
    }
    private static void cast(double amount,int duration,String key)throws Exception{
        server(p->{var r=RpgServer.get(p.server);var s=skill(amount,duration,key);
            try{r.library.publish(s,r.library.revision(SKILL));}catch(Exception e){throw new IllegalStateException(e);}
            r.character(p).skillRanks.put(SKILL,1);r.character(p).loadout.set(0,SKILL);r.character(p).itemShortcuts.remove(0);
            check(r.reload(),"Shield skill reload failed");r.syncProgress(p);
            check(r.castNpc((Mob)p.serverLevel().getEntity(targetId),s,null),"Target's actual shield cast failed");
        });
        // The actual player slot command uses the existing network/permission/skill execution path.
        RpgClient.castSlot(0);
    }
    private static void hit(float amount)throws Exception{
        server(p->{var mob=(LivingEntity)p.serverLevel().getEntity(targetId);
            for(var entity:List.of(p,mob)){entity.invulnerableTime=0;entity.hurt(entity.damageSources().generic(),amount);
                check(entity.getHealth()==10,"Absorbed real damage unexpectedly reduced health");}
        });
    }
    private static LivingEntity entity(HudLayout.Part part){var mc=Minecraft.getInstance();return part==HudLayout.Part.PLAYER?mc.player:(LivingEntity)mc.level.getEntity(part==HudLayout.Part.TARGET&&switched?otherId:targetId);}
    private static JsonObject state(HudLayout.Part part){return part==HudLayout.Part.PLAYER?RpgClient.state:RpgClient.WATCHED.get(entity(part).getId());}
    private static double expected(HudLayout.Part part){return part==HudLayout.Part.TARGET&&switched?0:expectedShield;}
    private static final class Probe extends Jx3ScaledScreen {
        Probe(){super(Component.literal("Original damage absorption reference"));}
        @Override protected void initContents(){}
        @Override public boolean isPauseScreen(){return false;}
        @Override protected void renderContents(GuiGraphics g,int mx,int my,float partial){
            g.fill(0,0,width,height,0xFF16232F);Jx3Hud.render(g,partial,probe,false);
            for(var part:PARTS)reference(g,part);
            g.drawString(Jx3UiSkin.font(187),"上：实际技能状态    下：原资源与独立比例校验",10,165,0xFFFFFFFF,false);
        }
    }
    private static void image(GuiGraphics g,String layout,String section){
        var src=Jx3UiSkin.layout(layout);String key=layout+"/"+section.toLowerCase(Locale.ROOT);var art=Jx3UiSkin.sprite(key);
        var b=src.rectangle(section,art.width,art.height);
        Jx3OriginalImage.draw(g,key,src.number(section,"ImageType",0),src.number(section,"Alpha",255),b.x()*.5f,b.y()*.5f,b.width()*.5f,b.height()*.5f,.5f);
    }
    private static void reference(GuiGraphics g,HudLayout.Part part){
        var screen=(Probe)Minecraft.getInstance().screen;var r=Jx3Hud.rectangleDesign(probe,part,screen.width,screen.height);
        String layout=part==HudLayout.Part.PLAYER?"player":"target";double shield=expected(part),denominator=Math.max(20,10+shield);
        // Literal original source geometry; do not call the production health/shield resolver here.
        float x=part==HudLayout.Part.PLAYER?52:43.5f;
        g.pose().pushPose();g.pose().translate(r.x(),r.y()+80,0);g.pose().scale(r.scale(),r.scale(),1);
        for(String frame:part==HudLayout.Part.PLAYER?List.of("Image_Back1","Image_Back2","Image_Back3"):List.of("Image_TarRedManaBg1","Image_TarRedManaBg2","Image_TarRedManaBg3"))image(g,layout,frame);
        if(shield>0)Jx3OriginalImage.percentage(g,layout+"/image_defenseshield",255,x,22.5f,105,7,(10+shield)/denominator);
        Jx3OriginalImage.percentage(g,layout+"/image_health",255,x,22.5f,105,7,10/denominator);
        Jx3OriginalText.draw(g,Jx3UiSkin.layout(layout),"Text_Health","10 / 20",0,0,0xFFFFFFFF);
        if(shield>0&&part==HudLayout.Part.PLAYER)Jx3OriginalImage.draw(g,"player/image_defenseshieldlight",0,255,(float)(156-105*(1-(10+shield)/denominator)),21.5f,1,9,.5f);
        g.pose().popPose();
    }
    private static int[] read(int x,int y,int width,int height){
        var frame=Minecraft.getInstance().getMainRenderTarget();var bytes=MemoryUtil.memAlloc(width*height*4);
        int before=GL11.glGetInteger(GL30.GL_READ_FRAMEBUFFER_BINDING),buffer=GL11.glGetInteger(GL11.GL_READ_BUFFER);
        try{GL30.glBindFramebuffer(GL30.GL_READ_FRAMEBUFFER,frame.frameBufferId);GL11.glReadBuffer(GL30.GL_COLOR_ATTACHMENT0);
            GL11.glReadPixels(x,frame.height-y-height,width,height,GL11.GL_RGBA,GL11.GL_UNSIGNED_BYTE,bytes);
            int[] result=new int[bytes.capacity()];for(int i=0;i<result.length;i++)result[i]=Byte.toUnsignedInt(bytes.get(i));return result;
        }finally{MemoryUtil.memFree(bytes);GL30.glBindFramebuffer(GL30.GL_READ_FRAMEBUFFER,before);GL11.glReadBuffer(buffer);}
    }
    private static void capture(String phase)throws Exception{
        var mc=Minecraft.getInstance();var screen=(Probe)mc.screen;double pixels=screen.uiViewport().scale()*mc.getWindow().getGuiScale();
        var rows=new ArrayList<Map<String,Object>>();
        for(var part:PARTS){
            check(entity(part)!=null&&entity(part).getHealth()==10&&entity(part).getMaxHealth()==20,"Actual entity health differs from independent reference");
            var state=state(part);check(state!=null&&state.has("buffs"),"Actual watched/own snapshot missing");
            double total=0;for(var v:state.getAsJsonArray("buffs")){var b=v.getAsJsonObject();if(b.get("type").getAsString().equals("SHIELD")&&b.get("remaining").getAsInt()>0)total+=b.get("value").getAsDouble();}
            check(Math.abs(total-expected(part))<1e-8,"Server shield snapshot mismatch "+part+": "+total+" expected "+expected(part));
            var r=Jx3Hud.rectangleDesign(probe,part,screen.width,screen.height);double x0=r.x()+(part==HudLayout.Part.PLAYER?52:43.5)*r.scale();
            int x=(int)Math.ceil(x0*pixels),y=(int)Math.ceil((r.y()+22.5*r.scale())*pixels),width=(int)Math.floor(105*r.scale()*pixels)-1,height=(int)Math.floor(7*r.scale()*pixels)-1;
            int[] actual=read(x,y,width,height),reference=read(x,y+(int)Math.round(80*pixels),width,height);int mismatch=0,max=0;
            for(int i=0;i<actual.length;i+=4){int delta=0;for(int c=0;c<3;c++)delta=Math.max(delta,Math.abs(actual[i+c]-reference[i+c]));if(delta>2)mismatch++;max=Math.max(max,delta);}
            rows.add(Map.of("part",part.name(),"shield",total,"pixels",width*height,"mismatch",mismatch,"maxChannelDifference",max));
            check(mismatch==0,"Actual shield/health atlas mismatch "+part+" pixels="+mismatch+" max="+max);
        }
        metrics.add(Map.of("phase",phase,"gui",mc.options.guiScale().get(),"uiScale",HudSettings.get().uiScale,"rows",rows));
        Files.writeString(mc.gameDirectory.toPath().getParent().resolve("build/ui-port/damage-shield-native-metrics.json"),SkillCodec.GSON.toJson(metrics));
        net.minecraft.client.Screenshot.grab(mc.gameDirectory,"jx3-shield-"+phase+".png",mc.getMainRenderTarget(),ignored->{});
    }
    public static boolean tick(int tick,Consumer<String> shot)throws Exception{
        var mc=Minecraft.getInstance();
        if(tick==5){
            check(mc.getSingleplayerServer().getWorldData().getLevelName().equals("MirrorMoon-JX3-Backpack-Validation"),"Requires disposable world");
            saved=SkillCodec.GSON.fromJson(SkillCodec.GSON.toJson(HudSettings.get()),HudLayout.class);probe=SkillCodec.GSON.fromJson(SkillCodec.GSON.toJson(saved),HudLayout.class);gui=mc.options.guiScale().get();
            for(var p:probe.parts.values())p.visible=false;probe.jx3LayoutVersion=5;probe.uiScale=1;HudSettings.get().uiScale=1;
            for(int i=0;i<PARTS.size();i++){var p=probe.parts.get(PARTS.get(i));p.visible=true;p.originalAnchor=false;p.scale=1;p.x=i*.5;p.y=0;}
            mc.options.guiScale().set(2);mc.resizeDisplay();
            server(p->{var r=RpgServer.get(p.server);r.trainingReset(p);p.setGameMode(GameType.SURVIVAL);p.setInvulnerable(false);p.setHealth(10);
                p.serverLevel().getGameRules().getRule(GameRules.RULE_NATURAL_REGENERATION).set(false,p.server);
                for(int i=0;i<2;i++){var mob=EntityType.VILLAGER.create(p.serverLevel());mob.moveTo(p.position().add(2+i,0,0));mob.setNoAi(true);mob.setNoGravity(true);mob.setHealth(10);mob.setCustomName(Component.literal(i==0?"护盾目标":"无盾目标"));p.serverLevel().addFreshEntity(mob);if(i==0)targetId=mob.getId();else otherId=mob.getId();}
                var s=skill(5,1000,"shield_hud");try{r.library.publish(s,r.library.revision(SKILL));}catch(Exception e){throw new IllegalStateException(e);}r.character(p).skillRanks.put(SKILL,1);r.character(p).loadout.set(0,SKILL);r.character(p).itemShortcuts.remove(0);check(r.reload(),"Shield fixture reload failed");r.syncProgress(p);
            });mc.setScreen(new Probe());
        }
        if(tick==25){Mod.lockOnTarget=mc.level.getEntity(targetId);RpgClient.focusId=targetId;}
        if(tick==40)capture("baseline");
        if(tick==45){cast(5,1000,"shield_hud");expectedShield=5;}
        if(tick==70)capture("partial");
        if(tick==75){hit(2);expectedShield=3;}
        if(tick==100)capture("consumed-two");
        if(tick==105){hit(3);expectedShield=0;}
        if(tick==130)capture("depleted");
        if(tick==135){cast(20,1000,"shield_hud");expectedShield=20;}
        if(tick==160)capture("over-maximum");
        if(tick==165){Mod.lockOnTarget=mc.level.getEntity(otherId);switched=true;}
        if(tick==190)capture("target-switched-focus-kept");
        if(tick==195){Mod.lockOnTarget=mc.level.getEntity(targetId);switched=false;cast(5,60,"shield_hud");expectedShield=5;}
        if(tick==230)capture("refresh-short-duration");
        if(tick==270)expectedShield=0;
        if(tick==275)capture("expired");
        if(tick==280){HudSettings.get().uiScale=1.25;probe.uiScale=1.25;mc.options.guiScale().set(4);mc.resizeDisplay();cast(20,1000,"shield_hud");expectedShield=20;}
        if(tick==310)capture("over-maximum-gui4-ui125");
        if(tick==315){cast(2,1000,"shield_hud_second");expectedShield=22;}
        if(tick==340)capture("two-independent-shields");
        if(tick==345){HudSettings.set(saved);mc.setScreen(null);}
        if(tick==360)shot.accept("jx3-shield-live-world.png");
        if(tick==375){server(p->{p.serverLevel().getEntity(targetId).discard();p.serverLevel().getEntity(otherId).discard();});Mod.lockOnTarget=null;RpgClient.focusId=-1;HudSettings.save();mc.options.guiScale().set(gui);mc.resizeDisplay();
            Files.writeString(mc.gameDirectory.toPath().getParent().resolve("build/jx3-damage-shield-client-result.txt"),"PASS\nActual custom player and NPC shield casts, real damage consumption, expiry, refresh, target switching with independent focus, stacked keys and GUI2/4 UI1/1.25. Three HUD bars compared against independent original frame13/frame7 geometry and shared-denominator ratios. Existing snapshots/packet IDs unchanged. Original therapy/rechargeable shields and full UI remain pending. Disposable native client; not external TCP/Windows acceptance.\n");return true;}
        return false;
    }
}
