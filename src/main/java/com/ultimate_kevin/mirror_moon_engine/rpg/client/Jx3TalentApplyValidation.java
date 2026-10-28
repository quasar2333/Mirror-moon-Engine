package com.ultimate_kevin.mirror_moon_engine.rpg.client;

import com.ultimate_kevin.mirror_moon_engine.mixin.MouseInputAccessor;
import com.ultimate_kevin.mirror_moon_engine.rpg.model.*;
import com.ultimate_kevin.mirror_moon_engine.rpg.network.RpgNetwork;
import com.ultimate_kevin.mirror_moon_engine.rpg.runtime.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.AbstractWidget;
import org.lwjgl.glfw.GLFW;
import java.nio.file.Files;
import java.util.*;
import java.util.function.Consumer;

/** Actual installed guide/MessageBox callbacks and packet39, only in the disposable world. */
public final class Jx3TalentApplyValidation {
    private static final String PREFIX="mirror_moon_engine:jx3_guide_apply/";
    private static final String ALTERNATE=PREFIX+"single_alternate",EXTRA_MIXED=PREFIX+"mixed_extra";
    private static final List<String> created=new ArrayList<>(), recommended=new ArrayList<>(), previous=new ArrayList<>();
    private static final Map<String,String> initialSelections=new LinkedHashMap<>();
    private static final com.google.gson.JsonArray samples=new com.google.gson.JsonArray();
    private static PlayerProgress.Character original;
    private static String heart;
    private static double originalScale;
    private static int originalGui;
    private static boolean originalReplace;
    private static float originalHealth;
    private static float cameraYaw;
    private static double walkX,walkZ;
    private static int nativeScrollDelay,revealAttempts;
    private static com.ultimate_kevin.mirror_moon_engine.client.ControlMode originalMode;
    private static void check(boolean ok,String message){if(!ok)throw new IllegalStateException(message);}
    private static Jx3SkillScreen screen(){return (Jx3SkillScreen)Minecraft.getInstance().screen;}
    private static Jx3SkillGuidePanel panel(){var p=screen().guide();check(p!=null,"Guide did not open");return p;}
    private static Jx3MessageDialog dialog(){var d=panel().confirmation();check(d!=null,"Original recommendation confirmation missing");return d;}
    private static void server(Consumer<net.minecraft.server.level.ServerPlayer> work)throws Exception{
        var mc=Minecraft.getInstance();mc.getSingleplayerServer().submit(()->{work.accept(mc.getSingleplayerServer().getPlayerList().getPlayer(mc.player.getUUID()));return null;}).get();
    }
    private static void pointer(double x,double y){
        var mc=Minecraft.getInstance();var w=mc.getWindow();
        ((MouseInputAccessor)mc.mouseHandler).mirrorMoon$onMove(w.getWindow(),x*w.getScreenWidth()/w.getGuiScaledWidth(),y*w.getScreenHeight()/w.getGuiScaledHeight());
    }
    private static void mouse(int button,boolean down){
        var mc=Minecraft.getInstance();((MouseInputAccessor)mc.mouseHandler).mirrorMoon$onPress(mc.getWindow().getWindow(),button,down?GLFW.GLFW_PRESS:GLFW.GLFW_RELEASE,0);
    }
    private static void click(double x,double y){
        pointer(screen().screenCoordinate(x),screen().screenCoordinate(y));mouse(0,true);mouse(0,false);
    }
    private static void click(Jx3Layout.Rect r){click(r.x()+r.width()/2d,r.y()+r.height()/2d);}
    private static void hit(Jx3Layout.Rect r){pointer(r.x()+r.width()/2d,r.y()+r.height()/2d);mouse(0,true);mouse(0,false);}
    private static boolean reveal(String pool){
        try{screen().talentHit(pool);revealAttempts=0;return true;}
        catch(NoSuchElementException missing){
            check(++revealAttempts<=screen().talentPageCount()+2,"Native talent group cannot be reached through paging: "+pool);
            var r=screen().talentAreaHit();pointer(r.x()+r.width()-5,r.y()+r.height()/2d);
            var mc=Minecraft.getInstance();((MouseInputAccessor)mc.mouseHandler).mirrorMoon$onScroll(mc.getWindow().getWindow(),0,-1);return false;
        }
    }
    private static void choiceSample(String name,Consumer<String> shot){
        var row=new com.google.gson.JsonObject();row.addProperty("name",name);row.addProperty("cultivation",RpgClient.state.get("cultivation").getAsLong());
        row.add("selections",RpgClient.state.getAsJsonObject("talentSelections").deepCopy());row.add("singlePrice",SkillBookScreen.learning(RpgClient.LIBRARY.get(ALTERNATE)).deepCopy());samples.add(row);shot.accept("jx3-talent-costs-"+name+".png");
    }
    private static void apply(){var r=panel().applyHit(0);click(r.x()+r.width()/2,r.y()+r.height()/2);}
    private static void open(){
        var b=screen().children().stream().filter(c->c instanceof AbstractWidget w&&w.getMessage().getString().equals("武学指导")).map(c->(AbstractWidget)c).findFirst().orElseThrow();
        check(b.active,"Guide button disabled");click(b.getX()+b.getWidth()/2d,b.getY()+b.getHeight()/2d);
    }
    private static void sample(String name,Consumer<String> shot){
        var row=new com.google.gson.JsonObject();row.addProperty("name",name);row.addProperty("guiScale",Minecraft.getInstance().getWindow().getGuiScale());
        row.addProperty("uiScale",HudSettings.get().uiScale);row.addProperty("cultivation",RpgClient.state.get("cultivation").getAsLong());
        row.addProperty("autoReplace",PlayerCastSettings.get().autoReplaceTalents);row.add("result",RpgClient.talentResult.deepCopy());
        row.add("selections",RpgClient.state.getAsJsonObject("talentSelections").deepCopy());
        if(panel().confirmation()!=null){row.add("yes",SkillCodec.GSON.toJsonTree(dialog().button(true)));row.add("checkbox",SkillCodec.GSON.toJsonTree(dialog().checkbox()));}
        samples.add(row);shot.accept("jx3-talent-apply-"+name+".png");
    }
    private static void prepare(net.minecraft.server.level.ServerPlayer p){
        check(p.server.getWorldData().getLevelName().equals("MirrorMoon-JX3-Backpack-Validation"),"Recommendation fixture requires disposable world");
        var r=RpgServer.get(p.server);var c=r.character(p);original=SkillCodec.GSON.fromJson(SkillCodec.GSON.toJson(c),PlayerProgress.Character.class);originalHealth=p.getHealth();
        var existing=r.library.all().stream().filter(s->s.kungfu.heart()&&s.ui.schoolId==1&&s.kungfu.mountId==10026).findFirst().orElse(null);
        var h=existing==null?Jx3KungfuValidation.heart(PREFIX+"heart",10026,true):existing;heart=h.id;
        try{
            if(existing==null){r.library.publish(h,r.library.revision(h.id));created.add(h.id);}c.skillRanks.put(heart,1);
            var lesson=Jx3UiSkin.skillGuide().forHeart(10026,130).get(0);check(lesson.talents().size()==9,"Fixture no longer covers every source recommendation");
            for(int i=0;i<9;i++){
                int nativeId=lesson.talents().get(i).get(2);var metadata=Jx3UiSkin.skillGuide().skills.get(nativeId);
                for(boolean old:List.of(false,true)){
                    var s=new SkillDefinition();s.id=PREFIX+(old?"old_":"new_")+i;s.name=old?"旧奇穴"+i:metadata.name();
                    s.ui.schoolId=1;s.ui.mountKungfuId=10026;s.ui.originalSkillId=old?0:nativeId;s.ui.iconId=metadata.iconId();
                    s.ui.order=i;s.ui.talentKind=i<6?SkillUi.TalentKind.REGULAR:SkillUi.TalentKind.MIXED;s.kungfu.required=heart;
                    s.growth.talentGroup="jx3_guide_apply/"+(i<6?"regular_"+i:"mixed");s.growth.talentChoices=i<6?1:3;
                    s.growth.initiallyLearned=false;s.growth.learnCost=3;s.cooldownTicks=100;s.participatesInGcd=false;s.durationTicks=1;
                    s.targetMode=SkillDefinition.TargetMode.SELF;s.costs.clear();var fx=s.effects.get(0);fx.type=SkillDefinition.EffectType.HEAL;
                    fx.recipient=SkillDefinition.Recipient.CASTER;fx.amount=2;fx.coefficient=0;fx.canCrit=false;
                    r.library.publish(s,r.library.revision(s.id));created.add(s.id);c.skillRanks.put(s.id,old?1:0);
                    (old?previous:recommended).add(s.id);
                    if(old)initialSelections.put(s.growth.talentKey()+(i<6?"":"#"+(i-6)),s.id);
                }
            }
        }catch(Exception error){throw new IllegalStateException(error);}
        c.activeKungfu=heart;c.stats.level=130;c.cultivation=10000;c.talentPlan=1;c.talentPlans.clear();c.talents.clear();c.talents.putAll(initialSelections);
        c.loadout=Jx3ActionBarSlots.empty();c.itemShortcuts.clear();for(int i=0;i<9;i++)c.loadout.set(i,previous.get(i));c.loadout.set(127,previous.get(0));
        r.trainingReset(p);check(r.reload(),"Original guide recommendation fixture reload failed");r.syncProgress(p);
    }
    private static void accepted(boolean replace)throws Exception{
        check(!panel().pending()&&RpgClient.talentResult.get("accepted").getAsBoolean(),"Guide did not receive its successful correlated result");
        server(p->{var r=RpgServer.get(p.server);var c=r.character(p);check(c.cultivation==(replace?4573:7273),"Recommendation charged incorrect original change plus learning cultivation");
            check(c.talents.size()==9&&new HashSet<>(c.talents.values()).equals(new HashSet<>(recommended)),"Guide only applied part of the recommendation");
            check(c.talentPlans.get(1).equals(c.talents),"Current recommendation plan was not persisted");
            for(int i=0;i<9;i++)check(c.loadout.get(i).equals((replace?recommended:previous).get(i)),"Auto replacement choice was ignored at slot"+i);
            check(c.loadout.get(127).equals((replace?recommended:previous).get(0)),"Auto replacement missed another action bar");});
        for(String id:recommended){
            var skill=RpgClient.LIBRARY.get(id);check(SkillBookScreen.rank(skill)==1,"Client learning state did not synchronize");
            check(Jx3UiSkin.sprite("icon/"+skill.ui.iconId)!=null||Jx3UiSkin.sprite("guide_icon/"+skill.ui.iconId)!=null,"Replaced shortcut lacks its exact original icon");
        }
    }
    public static boolean tick(int realTick,Consumer<String> shot)throws Exception{
        int tick=realTick-nativeScrollDelay;var mc=Minecraft.getInstance();
        if(tick==0){
            originalScale=HudSettings.get().uiScale;originalGui=mc.options.guiScale().get();originalReplace=PlayerCastSettings.get().autoReplaceTalents;
            originalMode=com.ultimate_kevin.mirror_moon_engine.config.Config.GSON.instance().controlMode;
            check(PlayerCastSettings.autoReplaceTalents(false),"Cannot save initial auto-replace preference");
            HudSettings.get().uiScale=.75;mc.options.guiScale().set(2);mc.resizeDisplay();server(Jx3TalentApplyValidation::prepare);
        }
        if(tick==20)mc.setScreen(new Jx3SkillScreen(heart));
        if(tick==35)open();
        if(tick==50)sample("before-gui2",shot);
        if(tick==60)apply();
        if(tick==70){check(dialog().checkbox()!=null&&!PlayerCastSettings.get().autoReplaceTalents,"Original checkbox missing/default changed");sample("confirm-2727-gui2",shot);}
        if(tick==72){
            com.ultimate_kevin.mirror_moon_engine.config.Config.GSON.instance().controlMode=com.ultimate_kevin.mirror_moon_engine.client.ControlMode.TRADITIONAL;
            cameraYaw=com.ultimate_kevin.mirror_moon_engine.mod.Mod.yaw;walkX=mc.player.getX();walkZ=mc.player.getZ();
            pointer(2,60);pointer(2,60);mouse(1,true);pointer(28,47);check(Jx3ScreenCamera.dragging(),"Guide confirmation captured the background camera gesture");
            ((com.ultimate_kevin.mirror_moon_engine.mixin.KeyboardInputAccessor)mc.keyboardHandler).mirrorMoon$keyPress(mc.getWindow().getWindow(),mc.options.keyUp.getKey().getValue(),0,GLFW.GLFW_PRESS,0);
        }
        if(tick==78){
            check(Math.abs(net.minecraft.util.Mth.wrapDegrees(com.ultimate_kevin.mirror_moon_engine.mod.Mod.yaw-cameraYaw))>.1&&Math.hypot(mc.player.getX()-walkX,mc.player.getZ()-walkZ)>.1,"Guide confirmation blocked camera or movement");
            mouse(1,false);((com.ultimate_kevin.mirror_moon_engine.mixin.KeyboardInputAccessor)mc.keyboardHandler).mirrorMoon$keyPress(mc.getWindow().getWindow(),mc.options.keyUp.getKey().getValue(),0,GLFW.GLFW_RELEASE,0);
        }
        if(tick==80)click(dialog().button(false));
        if(tick==90){check(panel().confirmation()==null,"Cancel left confirmation open");server(p->{var c=RpgServer.get(p.server).character(p);check(c.cultivation==10000&&c.talents.equals(initialSelections)&&recommended.stream().allMatch(id->c.skillRanks.get(id)==0),"Cancel learned, selected or charged skills");});}
        if(tick==100)apply();
        if(tick==120)click(dialog().button(true));
        if(tick==140){accepted(false);sample("unchecked-applied-gui2",shot);}
        if(tick==150)server(p->{var r=RpgServer.get(p.server);var c=r.character(p);c.talents.clear();c.talents.putAll(initialSelections);r.syncProgress(p);});
        if(tick==165){HudSettings.get().uiScale=1.25;mc.options.guiScale().set(4);mc.resizeDisplay();}
        if(tick==180)apply();
        if(tick==190){click(dialog().checkbox());check(PlayerCastSettings.get().autoReplaceTalents,"Original checkbox click failed");
            var saved=SkillCodec.GSON.fromJson(Files.readString(WorkshopFiles.ROOT.resolve("cast-preferences.json")),CastPreferences.class);check(saved.autoReplaceTalents,"Checkbox preference not persisted");}
        if(tick==200)sample("confirm-2700-checked-gui4",shot);
        if(tick==210)click(dialog().button(true));
        if(tick==230){accepted(true);sample("checked-applied-gui4",shot);server(p->{var r=RpgServer.get(p.server);r.trainingReset(p);p.setHealth(10);});}
        if(tick==240)RpgNetwork.CHANNEL.sendToServer(new RpgNetwork.Cast(0,-1,0,0,0));
        if(tick==255){server(p->{var c=RpgServer.get(p.server).character(p);check(p.getHealth()==12&&c.clock.recovery().containsKey(recommended.get(0)),"Replaced shortcut did not cast existing custom skill");});sample("custom-skill-cast-gui4",shot);}
        if(tick==265)RpgNetwork.CHANNEL.sendToServer(new RpgNetwork.Cast(0,-1,0,0,0));
        if(tick==280)server(p->check(p.getHealth()==12,"Replaced shortcut bypassed existing cooldown"));
        if(tick==290)apply();
        if(tick==300){dialog();server(p->{var r=RpgServer.get(p.server);r.character(p).talentPlan=2;r.syncProgress(p);});}
        if(tick==310)click(dialog().button(true));
        if(tick==330){check(!panel().pending()&&!RpgClient.talentResult.get("accepted").getAsBoolean(),"Stale current-plan confirmation was accepted or hung");
            server(p->check(RpgServer.get(p.server).character(p).cultivation==4573,"Rejected stale confirmation charged cultivation"));sample("stale-plan-rejected-gui4",shot);}
        if(tick==345){
            mc.setScreen(null);server(p->{var r=RpgServer.get(p.server);var c=r.character(p);c.talentPlan=1;
                for(var entry:Map.of(ALTERNATE,30654,EXTRA_MIXED,44401).entrySet()){
                    var base=r.library.get(entry.getKey().equals(ALTERNATE)?recommended.get(0):recommended.get(6));var s=SkillCodec.decode(SkillCodec.encode(base));s.id=entry.getKey();s.ui.originalSkillId=entry.getValue();var metadata=Jx3UiSkin.skillGuide().skills.get(entry.getValue());check(metadata!=null,"Native fee choice metadata missing");s.name=metadata.name();s.ui.iconId=metadata.iconId();
                    try{r.library.publish(s,r.library.revision(s.id));created.add(s.id);}catch(Exception error){throw new IllegalStateException(error);}c.skillRanks.put(s.id,0);
                }
                check(r.reload(),"Single/mixed fee fixture reload failed");r.syncProgress(p);
            });
        }
        if(tick==365)mc.setScreen(new Jx3SkillScreen(heart));
        if(tick==380){if(!reveal("jx3_guide_apply/regular_0")){nativeScrollDelay++;return false;}hit(screen().talentHit("jx3_guide_apply/regular_0"));}
        if(tick==390)hit(screen().choiceHit(ALTERNATE));
        if(tick==395)choiceSample("single-confirm-303-gui4",shot);
        if(tick==400)hit(screen().mixedConfirmationHit(false));
        if(tick==410)server(p->check(RpgServer.get(p.server).character(p).cultivation==4573,"Single cancel spent cultivation"));
        if(tick==415)hit(screen().choiceHit(ALTERNATE));
        if(tick==425)hit(screen().mixedConfirmationHit(true));
        if(tick==440){server(p->{var c=RpgServer.get(p.server).character(p);check(c.cultivation==4270&&c.skillRanks.get(ALTERNATE)==1&&c.talents.containsValue(ALTERNATE)&&c.loadout.get(0).equals(ALTERNATE)&&c.loadout.get(127).equals(ALTERNATE),"Single original303 learning/selection/auto replacement failed");});choiceSample("single-applied-303-gui4",shot);}
        if(tick==450)server(p->{var r=RpgServer.get(p.server);r.character(p).cultivation=299;r.syncProgress(p);});
        if(tick==465)hit(screen().talentHit("jx3_guide_apply/regular_0"));
        if(tick==470){hit(screen().choiceHit(recommended.get(0)));RpgNetwork.CHANNEL.sendToServer(new RpgNetwork.Learn(recommended.get(0),true));}
        if(tick==485)server(p->{var r=RpgServer.get(p.server);var c=r.character(p);check(c.cultivation==299&&c.talents.containsValue(ALTERNATE),"Raw single entry bypassed native fee");c.cultivation=1000;r.syncProgress(p);});
        if(tick==495)hit(screen().talentHit("jx3_guide_apply/regular_0"));
        if(tick==500)hit(screen().choiceHit(recommended.get(0)));
        if(tick==505)choiceSample("known-confirm-300-gui4",shot);
        if(tick==510)hit(screen().mixedConfirmationHit(true));
        if(tick==525)server(p->{var c=RpgServer.get(p.server).character(p);check(c.cultivation==700&&c.talents.containsValue(recommended.get(0))&&c.loadout.get(0).equals(recommended.get(0)),"Known native switch did not charge300 or replace old shortcut");});
        if(tick==535){if(!reveal("jx3_guide_apply/mixed")){nativeScrollDelay++;return false;}hit(screen().talentHit("jx3_guide_apply/mixed"));}
        if(tick==540){hit(screen().choiceHit(recommended.get(8)));hit(screen().choiceHit(EXTRA_MIXED));}
        if(tick==545)hit(screen().mixedSubmitHit());
        if(tick==550)choiceSample("mixed-confirm-303-gui4",shot);
        if(tick==555)hit(screen().mixedConfirmationHit(true));
        if(tick==570){server(p->{var c=RpgServer.get(p.server).character(p);check(c.cultivation==397&&c.skillRanks.get(EXTRA_MIXED)==1&&c.talents.containsValue(EXTRA_MIXED)&&c.loadout.get(8).equals(EXTRA_MIXED),"Mixed native303 learning/selection/shortcut replacement failed");});choiceSample("mixed-applied-303-gui4",shot);}
        if(tick==585){if(!reveal("jx3_guide_apply/mixed")){nativeScrollDelay++;return false;}hit(screen().talentHit("jx3_guide_apply/mixed"));}
        if(tick==590){for(String id:List.of(recommended.get(6),recommended.get(7),EXTRA_MIXED))hit(screen().choiceHit(id));for(String id:List.of(EXTRA_MIXED,recommended.get(7),recommended.get(6)))hit(screen().choiceHit(id));}
        if(tick==605)hit(screen().mixedSubmitHit());
        if(tick==610)choiceSample("mixed-retained-confirm-zero-gui4",shot);
        if(tick==615)hit(screen().mixedConfirmationHit(true));
        if(tick==630)server(p->check(RpgServer.get(p.server).character(p).cultivation==397,"Retained mixed membership charged again"));
        if(tick==645)RpgNetwork.CHANNEL.sendToServer(new RpgNetwork.Cast(8,-1,0,0,0));
        if(tick==665){server(p->{var c=RpgServer.get(p.server).character(p);check(p.getHealth()==14&&c.clock.recovery().containsKey(EXTRA_MIXED),"Mixed replacement did not use the existing custom cast/cooldown backend");});choiceSample("mixed-custom-skill-gui4",shot);}
        if(tick==700){
            mc.setScreen(null);server(p->{var r=RpgServer.get(p.server);r.logout(p);var c=r.character(p);
                try{for(String id:created)r.library.delete(id,r.library.revision(id));for(var field:PlayerProgress.Character.class.getFields())field.set(c,field.get(original));}
                catch(Exception error){throw new IllegalStateException(error);}r.login(p);p.setHealth(originalHealth);r.reload();r.syncProgress(p);});
            PlayerCastSettings.autoReplaceTalents(originalReplace);HudSettings.get().uiScale=originalScale;mc.options.guiScale().set(originalGui);mc.resizeDisplay();
            com.ultimate_kevin.mirror_moon_engine.config.Config.GSON.instance().controlMode=originalMode;
        }
        if(tick==720){
            var out=mc.gameDirectory.toPath().toAbsolutePath().normalize().getParent().resolve("build");Files.createDirectories(out.resolve("ui-port"));
            Files.writeString(out.resolve("ui-port/talent-apply-native-metrics.json"),SkillCodec.GSON.toJson(samples));
            Files.writeString(out.resolve("jx3-talent-apply-client-result.txt"),"PASS\nOriginal guide, single and mixed MessageBox callbacks; native2700 plus authored27 learning quote2727, learned native switch2700, cancel, checkbox and128-slot replacement. Actual single303 learns/selects/replaces, known300 switches, wallet299 and forced raw Learn reject. Mixed303 learns/selects/replaces, retained membership reorder0, actual new mixed custom heal/cooldown. Heart-current automatic save, real packet39 and correlated stale failure, GUI2/4 and background movement/camera preserved. Full original point/color/quest binding, rich/visual fidelity, old driver migration, physical hardware/IME, current externalTCP, recipes and fullUI remain pending.\n");return true;
        }
        return false;
    }
}
