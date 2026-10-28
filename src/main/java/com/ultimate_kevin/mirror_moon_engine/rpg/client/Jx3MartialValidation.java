package com.ultimate_kevin.mirror_moon_engine.rpg.client;

import com.ultimate_kevin.mirror_moon_engine.rpg.model.*;
import com.ultimate_kevin.mirror_moon_engine.rpg.runtime.RpgServer;
import net.minecraft.client.Minecraft;
import org.lwjgl.glfw.GLFW;
import java.nio.file.Files;
import java.util.*;
import java.util.function.Consumer;

/** Owned disposable native world. No original game, Lua execution or human-player actions. */
public final class Jx3MartialValidation {
    private static final String PREFIX="mirror_moon_engine:jx3_martial_validation/",LEARN=PREFIX+"learn",A=PREFIX+"talent_a",B=PREFIX+"talent_b",GROUP="jx3_martial_validation";
    static final String LONG_SKILL_NAME="自定义第四招完整长名称";
    private static volatile boolean prepared,verified;
    private static volatile String failure="";
    private static final com.google.gson.JsonArray cultivationSamples=new com.google.gson.JsonArray();
    private static long savedCultivation;
    private static String fixtureHeart;
    private static int cultivationGui;
    private static double cultivationScale,cultivationMouseX,cultivationMouseY;
    private static void check(boolean value,String message){if(!value)throw new IllegalStateException(message);}
    private static Jx3SkillScreen screen(){check(Minecraft.getInstance().screen instanceof Jx3SkillScreen,"Original martial screen missing");return (Jx3SkillScreen)Minecraft.getInstance().screen;}
    private static SkillDefinition fixture(String id,String name,int school,int heart,int group,int section,int icon){
        var s=new SkillDefinition();s.id=PREFIX+id;s.name=name;s.category="A验收武学";
        s.ui.schoolId=school;s.ui.mountKungfuId=heart;s.ui.kungfuId=group;s.ui.section=section;s.ui.iconId=icon;
        s.description="现有自定义技能系统提供学习、伤害和快捷栏；原表只决定显示。";return s;
    }
    private static List<SkillDefinition> fixtures(){
        var list=new ArrayList<SkillDefinition>();
        list.add(fixture("legacy","旧定义仍可用",0,0,0,0,0));
        list.add(fixture("learn","穿云",1,10026,10017,0,648));
        list.add(fixture("longyin","龙吟",1,10026,10017,0,650));
        list.add(fixture("longya","龙牙",1,10026,10017,0,637));
        list.add(fixture("cangyue",LONG_SKILL_NAME,1,10026,10017,0,643));
        list.add(fixture("po","自定义号令",1,10026,10023,0,0));
        list.add(fixture("feng","疾如风",1,10026,10023,1,656));
        list.add(fixture("lei","撼如雷",1,10026,10023,1,635));
        list.add(fixture("shan","守如山",1,10026,10023,1,652));
        list.add(fixture("hu","啸如虎",1,10026,10023,1,649));
        list.add(fixture("tu","突",1,10026,10024,0,638));
        list.add(fixture("mie","灭",1,10026,10024,1,636));
        list.add(fixture("zhan","战八方",1,10026,10061,0,643));
        list.add(fixture("duan","断魂刺",1,10026,10061,1,642));
        list.add(fixture("horse","任驰骋",1,10026,10061,1,640));
        list.add(fixture("tank","铁牢自定义招式",1,10062,10017,0,632));
        list.add(fixture("style","自定义流派招式",999,0,0,0,0));
        var monster=fixture("monster","自定义百战招式",0,0,0,0,0);monster.ui.page=SkillUi.Page.MONSTER;list.add(monster);
        for(String id:List.of("talent_a","talent_b")){
            var s=fixture(id,id.endsWith("a")?"甲奇穴":"乙奇穴",1,10026,0,0,0);
            s.growth.talentGroup=GROUP;s.growth.talentLabel="验收奇穴";s.growth.initiallyLearned=false;s.growth.learnCost=3;s.growth.maxRank=1;list.add(s);
        }
        for(int i=0;i<list.size();i++)list.get(i).ui.order=i;
        var learn=list.stream().filter(s->s.id.equals(LEARN)).findFirst().orElseThrow();learn.growth.initiallyLearned=false;learn.growth.learnCost=3;learn.growth.rankCost=5;learn.growth.maxRank=2;
        return list;
    }
    private static void click(Jx3Layout.Rect r){double x=r.x()+r.width()/2d,y=r.y()+r.height()/2d;check(screen().mouseClicked(x,y,0),"Native pointer missed original widget");screen().mouseReleased(x,y,0);}
    private static void confirmPlan(){
        var s=screen();var dialog=s.planConfirmation();check(dialog!=null,"Original plan-enable confirmation missing");var b=dialog.button(true);
        click(new Jx3Layout.Rect((int)s.screenCoordinate(b.x()),(int)s.screenCoordinate(b.y()),(int)s.screenCoordinate(b.width()),(int)s.screenCoordinate(b.height())));
    }
    private static int rank(String id){return SkillBookScreen.rank(RpgClient.LIBRARY.get(id));}
    private static boolean active(String id){return SkillBookScreen.active(RpgClient.LIBRARY.get(id));}
    public static boolean tick(int tick,Consumer<String> shot)throws Exception{
        if(tick>=510&&Boolean.getBoolean("mirrorMoon.jx3AssistantPlaybackOnly"))return Jx3AssistantPlaybackValidation.tick(tick-510,shot);
        var mc=Minecraft.getInstance();
        if(tick>=510&&Boolean.getBoolean("mirrorMoon.jx3AssistantOnly"))return Jx3AssistantValidation.tick(tick-510,shot);
        if(tick>=510&&Boolean.getBoolean("mirrorMoon.jx3CultivationOnly"))return cultivation(tick-510,shot);
        if(tick==20){
            Files.deleteIfExists(mc.gameDirectory.toPath().toAbsolutePath().normalize().getParent().resolve("build/jx3-martial-client-result.txt"));
            var uuid=mc.player.getUUID();mc.getSingleplayerServer().execute(()->{
                try{
                    var p=mc.getSingleplayerServer().getPlayerList().getPlayer(uuid);var r=RpgServer.get(p.server);
                    check(p.server.getWorldData().getLevelName().equals("MirrorMoon-JX3-Backpack-Validation"),"Martial driver requires disposable world");
                    // Later drivers persist their own catalog; remove those fixtures before replaying this earlier stage.
                    for(var previous:r.library.all().stream().filter(s->s.id.startsWith("mirror_moon_engine:jx3_qixue_validation/")||s.id.startsWith("mirror_moon_engine:jx3_mixed_network/")).toList())r.library.delete(previous.id,r.library.revision(previous.id));
                    var heart=r.library.all().stream().filter(s->s.kungfu.heart()&&s.ui.schoolId==1&&s.kungfu.mountId==10026).findFirst().orElse(null);
                    if(heart==null){heart=Jx3KungfuValidation.heart(PREFIX+"heart",10026,true);r.library.publish(heart,r.library.revision(heart.id));}
                    fixtureHeart=heart.id;
                    for(var s:fixtures()){if(s.ui.mountKungfuId==10026)s.kungfu.required=fixtureHeart;r.library.publish(s,r.library.revision(s.id));}
                    var c=r.character(p);c.skillRanks.keySet().removeIf(id->id.startsWith(PREFIX));c.mastery.keySet().removeIf(id->id.startsWith(PREFIX));c.talents.remove(GROUP);c.talentPlans.clear();c.talentPlan=1;c.cultivation=100;
                    c.heartTalentPlans.clear();c.activeKungfu=fixtureHeart;c.skillRanks.put(fixtureHeart,1);c.stats.level=130;r.trainingReset(p);
                    check(r.reload(),"Custom skill publication failed");r.grantProgress(p,0,0);prepared=true;
                }catch(Exception ex){failure=ex.toString();}
            });
        }
        if(tick==55){check(prepared&&failure.isEmpty(),"Server fixtures unavailable: "+failure);mc.setScreen(SkillBookScreen.create(LEARN));}
        if(tick==70){
            check(screen().selectedHeart().equals("傲血战意"),"Selected custom skill did not choose its real heart");
            check(!screen().hasVisibleSkill(PREFIX+"tank")&&!screen().hasVisibleSkill(PREFIX+"legacy"),"Other heart/school skills leaked into this page");
            check(screen().skillHit(PREFIX+"feng").x()>screen().skillHit(PREFIX+"po").x()+screen().skillHit(PREFIX+"po").width()*8,"Original right section was flattened into the left list");
            shot.accept("jx3-martial-tiance-original-backgrounds.png");
        }
        if(tick==80)click(screen().skillLearnHit(LEARN));
        if(tick==100){check(rank(LEARN)==1&&RpgClient.state.get("cultivation").getAsLong()==97,"School page did not learn/pay through existing server");cultivationValue(97);click(screen().skillLearnHit(LEARN));}
        if(tick==120){check(rank(LEARN)==2&&RpgClient.state.get("cultivation").getAsLong()==92,"School page did not upgrade/pay");
            cultivationValue(92);
            var s=screen();var hit=s.skillHit(LEARN);var bar=Jx3Hud.slotRectangle(HudSettings.get(),HudLayout.Part.SECONDARY,7,mc.getWindow().getGuiScaledWidth(),mc.getWindow().getGuiScaledHeight());
            double x=hit.x()+hit.width()/2d,y=hit.y()+hit.height()/2d,dx=bar.x()+bar.width()/2d,dy=bar.y()+bar.height()/2d;s.mouseClicked(x,y,0);s.mouseDragged(dx,dy,0,dx-x,dy-y);s.mouseReleased(dx,dy,0);
        }
        if(tick==145){check(RpgClient.slot(87)!=null&&RpgClient.slot(87).id.equals(LEARN),"Real server slot 87 did not receive dragged skill");click(screen().talentHit(GROUP));}
        if(tick==155)click(screen().choiceHit(A));
        if(tick==175){check(rank(A)==1&&active(A),"Heart's talent did not activate on server");click(screen().presetHit(2));}
        if(tick==185){check(screen().planPreviewReady(),"Empty plan2 preview did not arrive");click(screen().enablePlanHit());}
        if(tick==190)confirmPlan();
        if(tick==195)click(screen().talentHit(GROUP));
        if(tick==205)click(screen().choiceHit(B));
        if(tick==225){check(active(B)&&!active(A)&&RpgClient.state.get("cultivation").getAsLong()==86,"Talent mutually exclusive/payment state failed");click(screen().presetHit(1));}
        if(tick==245){check(screen().planPreviewReady()&&active(B),"Number preview applied the old plan before enable");click(screen().enablePlanHit());}
        if(tick==255)confirmPlan();
        if(tick==285){check(active(A)&&!active(B),"Saved plan did not restore atomically");click(screen().heartHit());}
        if(tick==295)shot.accept("jx3-martial-original-heart-picker.png");
        if(tick==300)click(screen().heartChoiceHit(1));
        if(tick==310){check(screen().selectedHeart().equals("铁牢律")&&screen().hasVisibleSkill(PREFIX+"tank")&&!screen().hasVisibleSkill(LEARN),"Heart switch did not filter own contents");shot.accept("jx3-martial-tielao-table-alpha.png");}
        if(tick==320)click(screen().schoolHit("江湖"));
        if(tick==330){check(screen().hasVisibleSkill(PREFIX+"legacy")&&!screen().hasVisibleSkill(PREFIX+"monster"),"Legacy skills not preserved on Jianghu page");shot.accept("jx3-martial-jianghu-legacy.png");}
        if(tick==340)click(screen().schoolHit("流派"));
        if(tick==350){check(screen().hasVisibleSkill(PREFIX+"style")&&!screen().hasVisibleSkill(A),"Style page used talents as fake content");click(screen().schoolHit("百战"));}
        if(tick==370){check(screen().hasVisibleSkill(PREFIX+"monster")&&!screen().hasVisibleSkill(PREFIX+"style"),"Monster page leaked another page");shot.accept("jx3-martial-four-pages-monster.png");}
        if(tick==380)click(screen().schoolHit("天策"));
        if(tick==390){GLFW.glfwSetWindowSize(mc.getWindow().getWindow(),1260,720);mc.options.guiScale().set(4);mc.resizeDisplay();}
        if(tick==420){check(screen().insideWindow(),"Original panel clipped in GUI4");click(screen().heartHit());}
        if(tick==430)click(screen().heartChoiceHit(1));
        if(tick==450){check(screen().hasVisibleSkill(PREFIX+"tank"),"Scaled selector missed its native input");shot.accept("jx3-martial-gui4-heart-native-click.png");}
        if(tick==460){screen().keyPressed(GLFW.GLFW_KEY_P,0,0);mc.setScreen(SkillBookScreen.create(LEARN));}
        if(tick==475){
            check(rank(LEARN)==2&&active(A)&&!active(B)&&RpgClient.slot(87).id.equals(LEARN),"Reopen lost custom skill state");
            var uuid=mc.player.getUUID();mc.getSingleplayerServer().execute(()->{
                var p=mc.getSingleplayerServer().getPlayerList().getPlayer(uuid);var r=RpgServer.get(p.server);var c=r.character(p);
                var book=c.heartTalentPlans.get(fixtureHeart);
                verified=r.skillRank(p,LEARN)==2&&c.cultivation==86&&A.equals(c.talents.get(GROUP))&&book!=null&&book.current==1&&A.equals(book.plans.get(1).get(GROUP))&&B.equals(book.plans.get(2).get(GROUP))&&LEARN.equals(c.loadout.get(87));
            });
        }
        if(tick==500){check(verified,"Authoritative final skill/preset/loadout verification failed");Files.writeString(mc.gameDirectory.toPath().toAbsolutePath().normalize().getParent().resolve("build/jx3-martial-client-result.txt"),
                "PASS\nOriginal school templates, heart dropdown and GUI4 pointer; current source backgrounds/sections; custom learning0->1->2 and100->97->92, drag87. Source-unlinked custom talents learn3+3 to86; actual numbered preview/enable, MessageBox and per-heart autosave preserve1A/2B and restore A. Reopen verifies authoritative heart book and loadout. Original game/Lua not run. Full original business and visual/UI acceptance remain pending.\n");return !Boolean.getBoolean("mirrorMoon.jx3CultivationOnly")&&!Boolean.getBoolean("mirrorMoon.jx3AssistantOnly")&&!Boolean.getBoolean("mirrorMoon.jx3AssistantPlaybackOnly");}
        return false;
    }

    private static void cultivationValue(long expected){
        var paint=screen().cultivationPaint();
        check(paint!=null&&paint.current()==expected&&paint.maximum()==RpgRules.MAX_CULTIVATION
                &&paint.text().equals(expected+"/"+RpgRules.MAX_CULTIVATION),"Original cultivation display ignored synchronized skill payment");
        check(Math.abs(paint.percentage()-expected/(double)RpgRules.MAX_CULTIVATION)<1e-12,"Cultivation progress disagrees with displayed state");
        check(paint.number().x()+paint.number().width()-paint.numberAdvance()>=paint.labelRight()-.001,"Long cultivation amount overlaps the original label region");
        check(paint.number().x()+paint.number().width()<=paint.bar().x()+paint.bar().width()+.001,"Cultivation number escaped the original progress bar");
        var sample=SkillCodec.GSON.toJsonTree(paint).getAsJsonObject();sample.addProperty("guiScale",Minecraft.getInstance().getWindow().getGuiScale());sample.addProperty("uiScale",HudSettings.get().uiScale);cultivationSamples.add(sample);
    }

    private static void setCultivation(long amount,boolean save){
        var mc=Minecraft.getInstance();var uuid=mc.player.getUUID();
        mc.getSingleplayerServer().execute(()->{
            try{
                var p=mc.getSingleplayerServer().getPlayerList().getPlayer(uuid);var r=RpgServer.get(p.server);var c=r.character(p);
                if(save)savedCultivation=c.cultivation;
                c.cultivation=amount;r.grantProgress(p,0,0);
            }catch(Exception error){failure=error.toString();}
        });
    }

    private static boolean cultivation(int tick,Consumer<String> shot)throws Exception{
        var mc=Minecraft.getInstance();
        if(tick==0){
            cultivationGui=mc.options.guiScale().get();cultivationScale=HudSettings.get().uiScale;
            cultivationMouseX=mc.mouseHandler.xpos();cultivationMouseY=mc.mouseHandler.ypos();
            setCultivation(0,true);
        }
        if(tick==25){HudSettings.get().uiScale=.75;mc.options.guiScale().set(2);mc.resizeDisplay();mc.setScreen(SkillBookScreen.create(LEARN));}
        if(tick==40){cultivationValue(0);shot.accept("jx3-martial-cultivation-empty-gui2.png");}
        if(tick==55){setCultivation(RpgRules.MAX_CULTIVATION/2,false);}
        if(tick==75){cultivationValue(RpgRules.MAX_CULTIVATION/2);shot.accept("jx3-martial-cultivation-half-gui2.png");}
        if(tick==90){
            var s=screen();var hit=s.cultivationTipHit();
            ((com.ultimate_kevin.mirror_moon_engine.mixin.MouseInputAccessor)mc.mouseHandler).mirrorMoon$onMove(mc.getWindow().getWindow(),
                    s.screenCoordinate(hit.x()+hit.width()/2d)*mc.getWindow().getScreenWidth()/mc.getWindow().getGuiScaledWidth(),
                    s.screenCoordinate(hit.y()+hit.height()/2d)*mc.getWindow().getScreenHeight()/mc.getWindow().getGuiScaledHeight());
        }
        if(tick==105){
            var tip=Jx3Tooltip.lastFrame();check(tip!=null&&tip.source().equals("skill:martial:cultivation"),"Original cultivation tooltip did not own its source region");
            shot.accept("jx3-martial-cultivation-tooltip-gui2.png");
        }
        if(tick==120){
            ((com.ultimate_kevin.mirror_moon_engine.mixin.MouseInputAccessor)mc.mouseHandler).mirrorMoon$onMove(mc.getWindow().getWindow(),0,0);
            setCultivation(RpgRules.MAX_CULTIVATION,false);HudSettings.get().uiScale=1.25;mc.options.guiScale().set(4);mc.resizeDisplay();
        }
        if(tick==140){cultivationValue(RpgRules.MAX_CULTIVATION);shot.accept("jx3-martial-cultivation-full-gui4.png");}
        if(tick==155){click(screen().schoolHit("百战"));}
        if(tick==170){check(screen().cultivationPaint()==null,"Monster page retained the original hidden cultivation region");shot.accept("jx3-martial-cultivation-hidden-monster.png");}
        if(tick==185){click(screen().schoolHit("江湖"));}
        if(tick==200){cultivationValue(RpgRules.MAX_CULTIVATION);shot.accept("jx3-martial-cultivation-jianghu-gui4.png");}
        if(tick==215){
            setCultivation(savedCultivation,false);HudSettings.get().uiScale=cultivationScale;mc.options.guiScale().set(cultivationGui);mc.resizeDisplay();
            ((com.ultimate_kevin.mirror_moon_engine.mixin.MouseInputAccessor)mc.mouseHandler).mirrorMoon$onMove(mc.getWindow().getWindow(),cultivationMouseX,cultivationMouseY);
        }
        if(tick==240){
            check(failure.isEmpty()&&RpgClient.state.get("cultivation").getAsLong()==savedCultivation,"Cultivation fixture failed to restore server state: "+failure);
            var output=mc.gameDirectory.toPath().toAbsolutePath().normalize().getParent().resolve("build");
            Files.createDirectories(output.resolve("ui-port"));Files.writeString(output.resolve("ui-port/cultivation-native-metrics.json"),SkillCodec.GSON.toJson(cultivationSamples));
            Files.writeString(output.resolve("jx3-cultivation-client-result.txt"),"PASS\nOriginal NewSkillPanel cultivation background/proportional UV crop, fractional positions, current/max and original tooltip. Real learning payments97/92 reach displayed state; server0/half/full state, GUI2/4, source monster hide and Jianghu reappearance, state/options restoration checked. Existing custom skill cap1000000000 retained; original JX3 cap and deferred training draft are not claimed. Controlled callbacks; physical input/IME and current externalTCP remain pending.\n");return true;
        }
        return false;
    }
}
