package com.ultimate_kevin.mirror_moon_engine.rpg.client;

import com.ultimate_kevin.mirror_moon_engine.mixin.MouseInputAccessor;
import com.ultimate_kevin.mirror_moon_engine.rpg.model.*;
import com.ultimate_kevin.mirror_moon_engine.rpg.runtime.*;
import com.ultimate_kevin.mirror_moon_engine.rpg.network.RpgNetwork;
import net.minecraft.client.Minecraft;
import org.lwjgl.glfw.GLFW;
import java.nio.file.Files;
import java.util.*;
import java.util.function.Consumer;

/** Real server packets, cost/plan persistence and original UI geometry in the disposable client. */
public final class Jx3QixueValidation {
    private static final String PREFIX="mirror_moon_engine:jx3_qixue_validation/",POOL="qx_validation_mixed";
    private static volatile boolean prepared,verified;
    private static volatile String failure="";
    private static void check(boolean value,String message){if(!value)throw new IllegalStateException(message);}
    private static Jx3SkillScreen screen(){return (Jx3SkillScreen)Minecraft.getInstance().screen;}
    private static SkillDefinition fixture(String id,String name,SkillUi.TalentKind kind,String group,int order){
        var s=new SkillDefinition();s.id=PREFIX+id;s.name=name;s.ui.schoolId=1;s.ui.mountKungfuId=10026;s.ui.kungfuId=10017;s.ui.talentKind=kind;s.ui.order=order;s.ui.iconId=632+order%26;s.growth.talentGroup=group;s.growth.talentChoices=kind==SkillUi.TalentKind.MIXED?3:1;return s;
    }
    private static List<SkillDefinition> fixtures(){
        var list=new ArrayList<SkillDefinition>();
        for(int i=0;i<2;i++){var s=fixture("core"+i,"核心"+(i+1),SkillUi.TalentKind.CORE,"qx_validation_core",0);s.ui.talentColor=i+1;list.add(s);}
        for(int tier=0;tier<5;tier++)for(int i=0;i<2;i++){var s=fixture("regular"+tier+"_"+i,"常规"+(tier+1)+(i==0?"甲":"乙"),SkillUi.TalentKind.REGULAR,"qx_validation_regular"+tier,tier+1);s.ui.talentColor=i+1;list.add(s);}
        for(int i=0;i<12;i++){var s=fixture("mix"+i,"混选"+(i+1),SkillUi.TalentKind.MIXED,POOL,20+i);s.growth.initiallyLearned=false;s.growth.learnCost=3;s.ui.talentColor=i%4+1;list.add(s);}
        for(int i=0;i<23;i++){var s=fixture("legacy"+i,"扩展"+(i+1),SkillUi.TalentKind.LEGACY,"qx_validation_legacy"+i,100+i);if(i==22)s.growth.minimumLevel=140;list.add(s);}
        var cast=fixture("cast","运功校验",SkillUi.TalentKind.LEGACY,"",200);cast.targetMode=SkillDefinition.TargetMode.SELF;cast.castMode=SkillDefinition.CastMode.CAST;cast.castTicks=80;cast.costs.clear();cast.effects.get(0).type=SkillDefinition.EffectType.HEAL;cast.effects.get(0).amount=1;list.add(cast);return list;
    }
    private static void pointer(double x,double y){var mc=Minecraft.getInstance();((MouseInputAccessor)mc.mouseHandler).mirrorMoon$onMove(mc.getWindow().getWindow(),x*mc.getWindow().getScreenWidth()/mc.getWindow().getGuiScaledWidth(),y*mc.getWindow().getScreenHeight()/mc.getWindow().getGuiScaledHeight());}
    private static void click(Jx3Layout.Rect r){var mc=Minecraft.getInstance();pointer(r.x()+r.width()/2d,r.y()+r.height()/2d);var m=(MouseInputAccessor)mc.mouseHandler;m.mirrorMoon$onPress(mc.getWindow().getWindow(),0,GLFW.GLFW_PRESS,0);m.mirrorMoon$onPress(mc.getWindow().getWindow(),0,GLFW.GLFW_RELEASE,0);}
    private static void button(String label){var s=screen();var b=s.children().stream().filter(w->w instanceof net.minecraft.client.gui.components.AbstractWidget a&&a.getMessage().getString().equals(label)).map(w->(net.minecraft.client.gui.components.AbstractWidget)w).findFirst().orElseThrow();click(new Jx3Layout.Rect((int)s.screenCoordinate(b.getX()),(int)s.screenCoordinate(b.getY()),(int)s.screenCoordinate(b.getWidth()),(int)s.screenCoordinate(b.getHeight())));}
    private static void choose(int number){click(screen().choiceHit(PREFIX+"mix"+number));}
    private static Set<String> selection(){var state=RpgClient.state.getAsJsonObject("talentSelections");var ids=new LinkedHashSet<String>();for(int i=0;i<3;i++)if(state.has(POOL+"#"+i))ids.add(state.get(POOL+"#"+i).getAsString());return ids;}
    private static void selected(long cultivation,int...numbers){var expected=new HashSet<String>();for(int n:numbers)expected.add(PREFIX+"mix"+n);check(expected.equals(selection()),"Mixed server selection differs: "+selection());check(RpgClient.state.get("cultivation").getAsLong()==cultivation,"Mixed learning cost was not atomic");}
    private static void malformed(List<String> expected,List<String> chosen){RpgNetwork.CHANNEL.sendToServer(new RpgNetwork.MixedTalents(POOL,expected,chosen));}
    private static void page(int amount){var r=screen().talentAreaHit();pointer(r.x()+r.width()-5,r.y()+r.height()/2d);((MouseInputAccessor)Minecraft.getInstance().mouseHandler).mirrorMoon$onScroll(Minecraft.getInstance().getWindow().getWindow(),0,amount);}
    public static boolean tick(int tick,Consumer<String> shot)throws Exception{
        var mc=Minecraft.getInstance();
        if(tick==20){Files.deleteIfExists(mc.gameDirectory.toPath().toAbsolutePath().normalize().getParent().resolve("build/jx3-qixue-client-result.txt"));var uuid=mc.player.getUUID();mc.getSingleplayerServer().execute(()->{try{var p=mc.getSingleplayerServer().getPlayerList().getPlayer(uuid);var r=RpgServer.get(p.server);for(var s:fixtures())r.library.publish(s,r.library.revision(s.id));var c=r.character(p);c.skillRanks.keySet().removeIf(id->id.startsWith(PREFIX));c.talents.keySet().removeIf(id->id.startsWith("qx_validation"));c.cultivation=1000;c.stats.level=130;check(r.reload(),"Mixed fixture publication failed");r.grantProgress(p,0,0);prepared=true;}catch(Exception ex){failure=ex.toString();}});}
        if(tick==60){check(prepared&&failure.isEmpty(),failure);mc.setScreen(SkillBookScreen.create(PREFIX+"core0"));}
        if(tick==75){var core=screen().talentHit("qx_validation_core");var regular=screen().talentHit("qx_validation_regular0");var mixed=screen().talentHit(POOL);check(core.x()+core.width()<regular.x()&&regular.x()+regular.width()<mixed.x(),"HX/CG/MIX source containers collapsed");check(screen().talentPageCount()>=4,"Extra talent groups were truncated");check(screen().talentPaint("qx_validation_core").empty()&&screen().talentPaint("qx_validation_core").frame()==-1&&screen().talentPaint(POOL).empty(),"Empty talent slots displayed an unselected candidate icon or color");shot.accept("jx3-qixue-original-core-regular-mixed.png");}
        if(tick==80)click(screen().talentHit("qx_validation_core"));
        if(tick==90)click(screen().choiceHit(PREFIX+"core1"));
        if(tick==100){check(SkillBookScreen.active(RpgClient.LIBRARY.get(PREFIX+"core1")),"Core choice did not use existing server skill system");check(screen().talentPaint("qx_validation_core").frame()==2&&!screen().talentPaint("qx_validation_core").empty()&&screen().talentPaint("qx_validation_regular0").frame()==2,"Selected core color did not update the original regular slot frame");screen().keyPressed(GLFW.GLFW_KEY_ESCAPE,0,0);click(screen().talentHit("qx_validation_regular0"));}
        if(tick==105){var other=screen().talentPaint("choice:"+PREFIX+"regular0_0");var matching=screen().talentPaint("choice:"+PREFIX+"regular0_1");check(other.frame()==1&&other.colorLocked()&&matching.frame()==2&&!matching.colorLocked(),"Original candidate color frames/mismatch lock did not follow the selected core");shot.accept("jx3-qixue-original-color-locks.png");}
        if(tick==108){screen().keyPressed(GLFW.GLFW_KEY_ESCAPE,0,0);click(screen().talentHit(POOL));}
        if(tick==110){choose(0);choose(1);choose(2);choose(3);shot.accept("jx3-qixue-mixed-three-draft.png");}
        if(tick==115){for(int i=0;i<4;i++)check(screen().talentPaint("choice:"+PREFIX+"mix"+i).frame()==new int[]{1,2,4,5}[i],"Mixed candidates did not use original color frames");}
        if(tick==120){check(selection().isEmpty()&&RpgClient.state.get("cultivation").getAsLong()==1000,"Draft selection modified server");click(screen().mixedSubmitHit());}
        if(tick==125)shot.accept("jx3-qixue-mixed-cost-confirm.png");
        if(tick==130)click(screen().mixedConfirmationHit(false));
        if(tick==140){check(selection().isEmpty()&&RpgClient.state.get("cultivation").getAsLong()==1000,"Cancelled confirmation spent cultivation");click(screen().mixedSubmitHit());}
        if(tick==150)click(screen().mixedConfirmationHit(true));
        if(tick==170){selected(991,0,1,2);shot.accept("jx3-qixue-mixed-applied-three.png");click(screen().presetHit(3));}
        if(tick==180)button("保存");
        if(tick==195){check(RpgClient.state.get("talentPlan").getAsInt()==3,"Mixed plan3 not saved");click(screen().talentHit(POOL));}
        if(tick==205){choose(0);choose(3);}
        if(tick==215)click(screen().mixedSubmitHit());
        if(tick==225)click(screen().mixedConfirmationHit(true));
        if(tick==240){selected(988,1,2,3);check(!SkillBookScreen.active(RpgClient.LIBRARY.get(PREFIX+"mix0")),"Replaced mixed skill remained active");click(screen().presetHit(4));}
        if(tick==250)button("保存");
        if(tick==265)click(screen().presetHit(3));
        if(tick==280){selected(988,0,1,2);click(screen().talentHit(POOL));}
        if(tick==290){choose(0);choose(1);choose(2);choose(4);choose(5);choose(6);screen().keyPressed(GLFW.GLFW_KEY_ESCAPE,0,0);}
        if(tick==305){selected(988,0,1,2);malformed(List.of(PREFIX+"mix0",PREFIX+"mix1",PREFIX+"mix2"),List.of(PREFIX+"mix0",PREFIX+"mix0",PREFIX+"mix3"));}
        if(tick==320){selected(988,0,1,2);malformed(List.of(PREFIX+"mix0",PREFIX+"mix1",PREFIX+"mix2"),List.of(PREFIX+"mix0",PREFIX+"mix1",PREFIX+"regular0_0"));}
        if(tick==335){selected(988,0,1,2);malformed(List.of(PREFIX+"mix0"),List.of(PREFIX+"mix3",PREFIX+"mix4",PREFIX+"mix5"));}
        if(tick==350){selected(988,0,1,2);RpgNetwork.CHANNEL.sendToServer(new RpgNetwork.Equip(100,PREFIX+"cast"));}
        if(tick==365)RpgNetwork.CHANNEL.sendToServer(new RpgNetwork.Cast(100,mc.player.getId(),mc.player.getX(),mc.player.getY(),mc.player.getZ()));
        if(tick==375){check(RpgClient.state.has("cast")&&!RpgClient.state.getAsJsonObject("cast").entrySet().isEmpty(),"Casting fixture did not start");malformed(List.of(PREFIX+"mix0",PREFIX+"mix1",PREFIX+"mix2"),List.of(PREFIX+"mix3",PREFIX+"mix4",PREFIX+"mix5"));}
        if(tick==390){selected(988,0,1,2);check(RpgClient.state.has("cast")&&!RpgClient.state.getAsJsonObject("cast").entrySet().isEmpty(),"No real cast for mixed-change guard");RpgNetwork.CHANNEL.sendToServer(new RpgNetwork.CancelCast());}
        if(tick==405){var uuid=mc.player.getUUID();mc.getSingleplayerServer().execute(()->{try{var p=mc.getSingleplayerServer().getPlayerList().getPlayer(uuid);var r=RpgServer.get(p.server);var c=r.character(p);var data=p.server.overworld().getDataStorage().computeIfAbsent(PlayerProgress::load,PlayerProgress::new,PlayerProgress.KEY);var restored=PlayerProgress.load(data.save(new net.minecraft.nbt.CompoundTag())).character(uuid,r.rules);verified=c.cultivation==988&&TalentSelections.selected(c.talents,POOL).equals(List.of(PREFIX+"mix0",PREFIX+"mix1",PREFIX+"mix2"))&&restored.talentPlans.equals(c.talentPlans)&&restored.talents.equals(c.talents)&&c.talentPlans.get(3).containsValue(PREFIX+"mix0")&&c.talentPlans.get(4).containsValue(PREFIX+"mix3");}catch(Exception e){failure=e.toString();}});}
        if(tick==420){check(verified,"Server save/plan state failed: "+failure);mc.options.guiScale().set(2);mc.resizeDisplay();}
        if(tick==435){shot.accept("jx3-qixue-gui2-nine-slots.png");page(-1);}
        if(tick==445)page(-1);
        if(tick==455)page(-1);
        if(tick==465){screen().talentHit("qx_validation_legacy22");var locked=screen().talentPaint("qx_validation_legacy22");check(locked.empty()&&locked.levelLocked()&&locked.frame()==-1,"Future-level neutral slot did not use its original locked empty state");shot.accept("jx3-qixue-more-than-ten-last-page.png");}
        if(tick==475){page(1);page(1);page(1);mc.options.guiScale().set(4);mc.resizeDisplay();}
        if(tick==490){screen().talentHit(POOL);shot.accept("jx3-qixue-gui4-nine-slots.png");}
        if(tick==500){mc.screen.onClose();mc.setScreen(SkillBookScreen.create(PREFIX+"core0"));}
        if(tick==515){selected(988,0,1,2);Files.writeString(mc.gameDirectory.toPath().toAbsolutePath().normalize().getParent().resolve("build/jx3-qixue-client-result.txt"),"PASS\nProtocol "+com.ultimate_kevin.mirror_moon_engine.rpg.network.RpgNetwork.protocolVersion()+" actual server/normal mouse callbacks: original HX/CG/MIX container positions; original four color frames1/2/4/5, regular slots follow selected core, candidate color mismatch locks, neutral frame hidden and actual open/future-level empty slots; three-choice mixed pool, draft/cancel/cost confirmation; atomic learning1000->991->988; replacement deactivates old skill; plans3/4 save and restore; duplicate/foreign/stale/casting requests leave state unchanged; live SavedData NBT roundtrip; 23 legacy groups accessible through pages; GUI2/GUI4 and close/reopen. Core-color indicators are presentation; native auto-replacement/heart gameplay and physical hardware are not claimed.\n");return true;}
        return false;
    }
}
