package com.ultimate_kevin.mirror_moon_engine.rpg.client;

import com.ultimate_kevin.mirror_moon_engine.mod.Mod;
import com.ultimate_kevin.mirror_moon_engine.rpg.model.*;
import com.ultimate_kevin.mirror_moon_engine.rpg.runtime.RpgServer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import java.nio.file.Files;
import java.util.*;
import java.util.function.Consumer;

/** Actual source skills, timed/native effects and native editable original lists. Never shipped. */
public final class Jx3BuffValidation {
    private static final String FIRST="mirror_moon_engine:buff_ui_first",SECOND="mirror_moon_engine:buff_ui_second";
    private static final List<Map<String,Object>> metrics=new ArrayList<>();
    private static HudLayout saved,probe;
    private static int gui,targetId;
    private static long normalFrames;
    private static HudLayout.Rect oldDebuff;
    private static void check(boolean ok,String message){if(!ok)throw new IllegalStateException(message);}
    private static void server(Consumer<ServerPlayer> action)throws Exception{var mc=Minecraft.getInstance();mc.getSingleplayerServer().submit(()->{action.accept(mc.getSingleplayerServer().getPlayerList().getPlayer(mc.player.getUUID()));return null;}).get();}
    private static SkillDefinition skill(String id,int icon){
        var s=new SkillDefinition();s.id=id;s.name=icon==324?"独立图标甲":"独立图标乙";s.ui.iconId=icon;s.targetMode=SkillDefinition.TargetMode.SELF;
        s.castMode=SkillDefinition.CastMode.INSTANT;s.durationTicks=1;s.cooldownTicks=0;s.participatesInGcd=false;s.allowMovement=true;s.costs.clear();s.effects.clear();return s;
    }
    private static void effect(SkillDefinition s,SkillDefinition.EffectType type,String key,int duration){
        var e=new SkillDefinition.Effect();e.type=type;e.key=key;e.amount=type==SkillDefinition.EffectType.SHIELD?5:.1;e.coefficient=0;e.duration=duration;e.maxStacks=4;e.recipient=SkillDefinition.Recipient.CASTER;s.effects.add(e);
    }
    private static void cast(int slot)throws Exception{server(p->{var r=RpgServer.get(p.server);check(r.castNpc((Mob)p.serverLevel().getEntity(targetId),r.library.get(slot==0?FIRST:SECOND),null),"Actual NPC buff cast failed");});RpgClient.castSlot(slot);}
    private static final class Probe extends Jx3ScaledScreen {
        Probe(){super(Component.literal("Original buff lists"));}
        @Override protected void initContents(){}
        @Override public boolean isPauseScreen(){return false;}
        @Override protected void renderContents(GuiGraphics g,int mx,int my,float partial){g.fill(0,0,width,height,0xFF16232F);Jx3Hud.render(g,partial,probe,false);}
    }
    private static Jx3Buffs.Paint find(HudLayout.Part part,String key){return Jx3Buffs.paints().stream().filter(p->p.part()==part&&p.key().equals(key)).findFirst().orElseThrow(()->new IllegalStateException("Missing rendered status "+part+"/"+key));}
    private static void capture(String phase)throws Exception{
        var mc=Minecraft.getInstance();var rows=new ArrayList<Map<String,Object>>();
        for(var p:Jx3Buffs.paints())rows.add(Map.of("part",p.part().name(),"key",p.key(),"icon",p.iconId(),"x",p.x(),"y",p.y(),"size",p.size(),"stacks",p.stacks(),"time",p.time(),"font",p.font(),"fromMe",p.fromMe()));
        metrics.add(Map.of("phase",phase,"gui",mc.options.guiScale().get(),"uiScale",HudSettings.get().uiScale,"paints",rows));
        Files.writeString(mc.gameDirectory.toPath().getParent().resolve("build/ui-port/buffs-native-metrics.json"),SkillCodec.GSON.toJson(metrics));
        net.minecraft.client.Screenshot.grab(mc.gameDirectory,"jx3-buffs-"+phase+".png",mc.getMainRenderTarget(),ignored->{});
    }
    public static boolean tick(int tick,Consumer<String> shot)throws Exception{
        var mc=Minecraft.getInstance();
        if(tick==5){
            check(mc.getSingleplayerServer().getWorldData().getLevelName().equals("MirrorMoon-JX3-Backpack-Validation"),"Requires disposable world");
            saved=SkillCodec.GSON.fromJson(SkillCodec.GSON.toJson(HudSettings.get()),HudLayout.class);probe=new HudLayout();probe.uiScale=1;gui=mc.options.guiScale().get();
            for(var p:probe.parts.values())p.visible=false;for(var part:Jx3Buffs.PARTS)probe.parts.get(part).visible=true;
            probe.parts.get(HudLayout.Part.PLAYER).visible=true;probe.parts.get(HudLayout.Part.TARGET).visible=true;
            HudSettings.get().uiScale=1;mc.options.guiScale().set(2);mc.resizeDisplay();
            server(p->{var r=RpgServer.get(p.server);r.trainingReset(p);p.removeAllEffects();p.setInvulnerable(true);
                var mob=EntityType.VILLAGER.create(p.serverLevel());mob.moveTo(p.position().add(3,0,0));mob.setNoAi(true);mob.setNoGravity(true);mob.setInvulnerable(true);mob.setCustomName(Component.literal("状态列表目标"));p.serverLevel().addFreshEntity(mob);targetId=mob.getId();
                var a=skill(FIRST,324);effect(a,SkillDefinition.EffectType.SHIELD,"buff_ui_shield",12000);effect(a,SkillDefinition.EffectType.SLOW,"buff_ui_slow",500);
                var b=skill(SECOND,325);effect(b,SkillDefinition.EffectType.SPEED,"buff_ui_speed",6000);b.effects.get(0).cancelable=false;
                for(var s:List.of(a,b))try{r.library.publish(s,r.library.revision(s.id));r.character(p).skillRanks.put(s.id,1);}catch(Exception e){throw new IllegalStateException(e);}
                r.character(p).loadout.set(0,FIRST);r.character(p).loadout.set(1,SECOND);r.character(p).itemShortcuts.remove(0);r.character(p).itemShortcuts.remove(1);check(r.reload(),"Buff library reload failed");r.syncProgress(p);
                p.addEffect(new MobEffectInstance(MobEffects.WATER_BREATHING,-1,0,false,true,true));p.addEffect(new MobEffectInstance(MobEffects.WEAKNESS,1000,0,false,true,true));p.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION,72100,0,false,true,true));
            });mc.setScreen(new Probe());
        }
        if(tick==25){Mod.lockOnTarget=mc.level.getEntity(targetId);cast(0);}
        if(tick==45)cast(1);
        if(tick==65)cast(0);
        if(tick==85)cast(0);
        if(tick==110){
            for(var part:List.of(HudLayout.Part.BUFFS,HudLayout.Part.TARGET_BUFFS)){
                var a=find(part,"buff_ui_shield");var b=find(part,"buff_ui_speed");check(a.iconId()==324&&b.iconId()==325,"Custom source skill icons did not synchronize");
                check(a.stacks()==3&&a.font()==163&&a.time().endsWith("'"),"Real stacked minute buff has wrong count/font/text");check(b.font()==163,"Real speed buff has wrong font");
                check(a.size()==(part==HudLayout.Part.BUFFS?20:17.5),"Wrong source runtime Box size");check(!a.fromMe(),"NPC source incorrectly marked as my target buff");
            }
            for(var part:List.of(HudLayout.Part.DEBUFFS,HudLayout.Part.TARGET_DEBUFFS)){var a=find(part,"buff_ui_slow");check(a.negative()&&a.stacks()==3&&a.font()==166,"Negative slow not split into red second list");}
            check(find(HudLayout.Part.BUFFS,"vanilla:minecraft:water_breathing").time().isEmpty(),"Permanent native effect has invented time label");
            check(find(HudLayout.Part.BUFFS,"vanilla:minecraft:night_vision").font()==162,"Real native hour effect has wrong font");
            check(find(HudLayout.Part.DEBUFFS,"vanilla:minecraft:weakness").negative(),"Native negative effect not separated");capture("split-stacks-and-times");
        }
        if(tick==120){Mod.lockOnTarget=mc.player;}
        if(tick==145){check(find(HudLayout.Part.TARGET_BUFFS,"buff_ui_shield").fromMe()&&find(HudLayout.Part.TARGET_DEBUFFS,"buff_ui_slow").fromMe(),"Original frame125 source highlighting missing");capture("own-source-target");}
        if(tick==155){Mod.lockOnTarget=mc.level.getEntity(targetId);HudSettings.get().uiScale=1.25;probe.uiScale=1.25;mc.options.guiScale().set(4);mc.resizeDisplay();}
        if(tick==180){check(!find(HudLayout.Part.TARGET_BUFFS,"buff_ui_shield").fromMe(),"Target switch retained old source highlight");capture("gui4-ui125");}
        if(tick==190){server(p->{var r=RpgServer.get(p.server);var s=skill(SECOND,325);for(int i=0;i<17;i++)effect(s,SkillDefinition.EffectType.BUFF,"buff_ui_bulk_"+i,300);try{r.library.publish(s,r.library.revision(s.id));}catch(Exception e){throw new IllegalStateException(e);}check(r.reload(),"Bulk reload failed");r.syncProgress(p);});cast(1);}
        if(tick==220){var list=Jx3Buffs.paints().stream().filter(p->p.part()==HudLayout.Part.BUFFS).toList();check(list.size()>16,"State list still truncates at old limit");int columns=(int)list.stream().filter(p->p.y()==list.get(0).y()).count();check(columns<16&&list.get(columns).x()==list.get(0).x()&&list.get(columns).y()-list.get(0).y()==30,"Responsive rows did not leave time space");
            for(var part:Jx3Buffs.PARTS){var frame=Jx3Hud.rectangleDesign(probe,part,mc.screen.width,mc.screen.height);var positive=Jx3Hud.rectangleDesign(probe,Jx3Buffs.target(part)?HudLayout.Part.TARGET_BUFFS:HudLayout.Part.BUFFS,mc.screen.width,mc.screen.height);
                if(Jx3Buffs.negative(part))check(frame.y()>=positive.y()+positive.height(),"Negative list overlaps positive rows");}
            capture("row-wrap");}
        if(tick==230){Mod.lockOnTarget=null;}
        if(tick==250){check(Jx3Buffs.paints().stream().noneMatch(p->p.part()==HudLayout.Part.TARGET_BUFFS||p.part()==HudLayout.Part.TARGET_DEBUFFS),"Cleared target retained status icons");capture("target-cleared");}
        if(tick==260){HudSettings.set(probe);mc.setScreen(new Jx3HudLayoutScreen(null));}
        if(tick==275){var screen=(Jx3HudLayoutScreen)mc.screen;var draft=Jx3Hud.editedLayout();oldDebuff=Jx3Hud.rectangleDesign(draft,HudLayout.Part.DEBUFFS,screen.width,screen.height);normalFrames=Jx3Hud.normalFrames();
            double x=oldDebuff.x()+2,y=oldDebuff.y()+2;check(screen.mouseClicked(screen.screenCoordinate(x),screen.screenCoordinate(y),0),"Native editor did not select status list");screen.mouseDragged(screen.screenCoordinate(x+40),screen.screenCoordinate(y+70),0,screen.screenCoordinate(40),screen.screenCoordinate(70));screen.mouseReleased(screen.screenCoordinate(x+40),screen.screenCoordinate(y+70),0);
        }
        if(tick==290){var screen=(Jx3HudLayoutScreen)mc.screen;var r=Jx3Hud.rectangleDesign(Jx3Hud.editedLayout(),HudLayout.Part.DEBUFFS,screen.width,screen.height);check(r.x()!=oldDebuff.x()&&r.y()!=oldDebuff.y(),"New status list did not move");check(Jx3Hud.normalFrames()==normalFrames,"Normal HUD still renders below layout editor");capture("editor-moved");mc.screen.onClose();}
        if(tick==300){HudSettings.set(saved);mc.setScreen(null);}
        if(tick==315)shot.accept("jx3-buffs-live-world.png");
        if(tick==330){HudSettings.set(probe);Mod.lockOnTarget=mc.level.getEntity(targetId);mc.setScreen(new Probe());
            for(String key:List.of("buff_ui_slow","buff_ui_speed","vanilla:minecraft:weakness"))
                com.ultimate_kevin.mirror_moon_engine.rpg.network.RpgNetwork.CHANNEL.sendToServer(new com.ultimate_kevin.mirror_moon_engine.rpg.network.RpgNetwork.CancelBuff(key));
        }
        if(tick==350){
            find(HudLayout.Part.DEBUFFS,"buff_ui_slow");find(HudLayout.Part.DEBUFFS,"vanilla:minecraft:weakness");
            check(!find(HudLayout.Part.BUFFS,"buff_ui_speed").status().get("cancelable").getAsBoolean(),"Author-protected beneficial state became cancelable");
            for(String key:List.of("buff_ui_shield","vanilla:minecraft:water_breathing")){
                var paint=find(HudLayout.Part.BUFFS,key);var frame=Jx3Hud.rectangleDesign(probe,HudLayout.Part.BUFFS,mc.screen.width,mc.screen.height);
                check(Jx3Buffs.clickDesign(probe,frame.x()+(paint.x()+paint.size()/2)*frame.scale(),frame.y()+(paint.y()+paint.size()/2)*frame.scale(),mc.screen.width,mc.screen.height,1),"Actual status right click was not consumed");
            }
        }
        if(tick==375){
            check(Jx3Buffs.paints().stream().noneMatch(p->p.part()==HudLayout.Part.BUFFS&&(p.key().equals("buff_ui_shield")||p.key().equals("vanilla:minecraft:water_breathing"))),"Real server did not cancel own custom/native beneficial status");
            find(HudLayout.Part.TARGET_BUFFS,"buff_ui_shield");find(HudLayout.Part.BUFFS,"buff_ui_speed");find(HudLayout.Part.DEBUFFS,"buff_ui_slow");find(HudLayout.Part.DEBUFFS,"vanilla:minecraft:weakness");capture("cancel-own-buff");
            HudSettings.set(saved);mc.setScreen(null);
        }
        if(tick==400)shot.accept("jx3-buffs-after-cancel-live-world.png");
        if(tick==415){server(p->p.serverLevel().getEntity(targetId).discard());Mod.lockOnTarget=null;HudSettings.save();mc.options.guiScale().set(gui);mc.resizeDisplay();
            Files.writeString(mc.gameDirectory.toPath().getParent().resolve("build/jx3-buffs-client-result.txt"),"PASS\nActual custom player/NPC skill icons324/325, source UUID, three stacks, separate beneficial/negative/native/persistent effects, minute/hour/second fonts, original runtime40/35px Boxes and2px gap, responsive wrap with countdown space and separate negative lists, source frame125 selection/clearing, GUI2/4 UI1/1.25, target clearing and actual layout drag without normal-HUD duplication. Real42 packet cancels own custom/native benefits, rejects harmful/author-protected statuses, preserves NPC buffs. Folding/dispel/monitor/custom timer settings and full UI remain pending; native integrated client, not physical input/Windows/TCP acceptance.\n");return true;}
        return false;
    }
}
