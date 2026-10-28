package com.ultimate_kevin.mirror_moon_engine.rpg.client;

import com.ultimate_kevin.mirror_moon_engine.mixin.MouseInputAccessor;
import com.ultimate_kevin.mirror_moon_engine.rpg.model.*;
import com.ultimate_kevin.mirror_moon_engine.rpg.network.RpgNetwork;
import com.ultimate_kevin.mirror_moon_engine.rpg.runtime.*;
import net.minecraft.client.Minecraft;
import org.lwjgl.glfw.GLFW;
import java.nio.file.Files;
import java.util.*;
import java.util.function.Consumer;

/** One isolated, batched native check of actual recipe packets and the existing cast engine. */
public final class Jx3RecipeValidation {
    private static final String ID="mirror_moon_engine:jx3_recipe_validation";
    private static double walkX,walkZ;
    private static float yaw;
    private static int phaseTick;
    private static UUID fifthRequest;
    private static void check(boolean ok,String message){if(!ok)throw new IllegalStateException(message);}
    private static Jx3SkillScreen screen(){return (Jx3SkillScreen)Minecraft.getInstance().screen;}
    private static Jx3RecipePanel panel(){return screen().recipes();}
    private static void server(Consumer<net.minecraft.server.level.ServerPlayer> work)throws Exception{
        var mc=Minecraft.getInstance();mc.getSingleplayerServer().submit(()->{work.accept(mc.getSingleplayerServer().getPlayerList().getPlayer(mc.player.getUUID()));return null;}).get();
    }
    private static void pointer(double x,double y){var mc=Minecraft.getInstance();var w=mc.getWindow();((MouseInputAccessor)mc.mouseHandler).mirrorMoon$onMove(w.getWindow(),x*w.getScreenWidth()/w.getGuiScaledWidth(),y*w.getScreenHeight()/w.getGuiScaledHeight());}
    private static void mouse(int button,boolean down){var mc=Minecraft.getInstance();((MouseInputAccessor)mc.mouseHandler).mirrorMoon$onPress(mc.getWindow().getWindow(),button,down?GLFW.GLFW_PRESS:GLFW.GLFW_RELEASE,0);}
    private static void click(Jx3Layout.Rect rect){pointer(screen().screenCoordinate(rect.x()+rect.width()/2d),screen().screenCoordinate(rect.y()+rect.height()/2d));mouse(0,true);mouse(0,false);}
    private static void prepare(net.minecraft.server.level.ServerPlayer p){
        check(p.server.getWorldData().getLevelName().equals("MirrorMoon-JX3-Backpack-Validation"),"Requires owned disposable world");
        p.server.getGameRules().getRule(net.minecraft.world.level.GameRules.RULE_NATURAL_REGENERATION).set(false,p.server);p.removeAllEffects();
        var r=RpgServer.get(p.server);var s=new SkillDefinition();s.id=ID;s.name="秘籍研习";s.category="秘籍研习";s.ui.iconId=632;s.ui.order=0;
        s.targetMode=SkillDefinition.TargetMode.SELF;s.cooldownTicks=100;s.durationTicks=1;s.participatesInGcd=false;s.costs.clear();s.costs.put("mana",10d);
        var fx=s.effects.get(0);fx.type=SkillDefinition.EffectType.HEAL;fx.recipient=SkillDefinition.Recipient.CASTER;fx.amount=4;fx.coefficient=0;fx.canCrit=false;
        String[] groups={"治疗成效","调息时间","资源消耗","施展距离","招式效果","招式效果"};
        for(int i=0;i<6;i++){var recipe=new SkillRecipe();recipe.id="r"+i;recipe.name="研习·"+groups[i]+"残页";recipe.group=groups[i];recipe.initiallyLearned=i>0;recipe.learnCost=100;s.recipes.add(recipe);}
        s.recipes.get(0).healingBonus=.5;s.recipes.get(1).cooldownReduction=20;s.recipes.get(2).costReduction=.5;s.recipes.get(3).rangeBonus=2;s.recipes.get(4).maxTargetsBonus=1;s.recipes.get(5).durationBonus=20;
        try{r.library.publish(s,r.library.revision(ID));}catch(Exception error){throw new IllegalStateException(error);}
        var c=r.character(p);c.enabled=true;c.stats.level=130;c.cultivation=1000;c.skillRanks.put(ID,1);c.recipes.books.remove(ID);c.loadout.set(0,ID);c.itemShortcuts.remove(0);
        r.trainingReset(p);check(r.reload(),"Recipe fixture reload failed");r.syncProgress(p);
    }
    private static void equip(String id){check(panel().ready()&&!panel().pending(),"Recipe quote not ready for "+id);click(panel().iconHit(id));}
    public static boolean tick(int realTick,Consumer<String> shot)throws Exception{
        var mc=Minecraft.getInstance();
        check(realTick<1400,"Recipe validation timed out waiting for authoritative responses");
        if(mc.screen instanceof Jx3SkillScreen current&&current.recipes()!=null&&current.recipes().pending())return false;
        if(phaseTick==229&&fifthRequest!=null&&(!RpgClient.recipeView.has("request")||!fifthRequest.toString().equals(RpgClient.recipeView.get("request").getAsString())))return false;
        int tick=++phaseTick;
        if(tick==5){server(Jx3RecipeValidation::prepare);mc.options.guiScale().set(2);HudSettings.get().uiScale=.9;mc.resizeDisplay();}
        if(tick==25)mc.setScreen(Jx3SkillScreen.forRecipes(ID));
        if(tick==45){check(panel().ready()&&!panel().pending(),"Recipe panel did not receive packet44 response");shot.accept("jx3-recipes-unlearned.png");}
        if(tick==50){click(panel().learnHit("r0"));}
        if(tick==55){check(panel().confirmation()!=null,"Original recipe confirmation not opened");shot.accept("jx3-recipes-confirm.png");}
        if(tick==60){
            com.ultimate_kevin.mirror_moon_engine.config.Config.GSON.instance().controlMode=com.ultimate_kevin.mirror_moon_engine.client.ControlMode.TRADITIONAL;
            yaw=com.ultimate_kevin.mirror_moon_engine.mod.Mod.yaw;walkX=mc.player.getX();walkZ=mc.player.getZ();pointer(2,60);pointer(2,60);mouse(1,true);pointer(28,47);
            check(Jx3ScreenCamera.dragging(),"Recipe confirmation consumed outside camera drag");
            ((com.ultimate_kevin.mirror_moon_engine.mixin.KeyboardInputAccessor)mc.keyboardHandler).mirrorMoon$keyPress(mc.getWindow().getWindow(),mc.options.keyUp.getKey().getValue(),0,GLFW.GLFW_PRESS,0);
        }
        if(tick==68){mouse(1,false);((com.ultimate_kevin.mirror_moon_engine.mixin.KeyboardInputAccessor)mc.keyboardHandler).mirrorMoon$keyPress(mc.getWindow().getWindow(),mc.options.keyUp.getKey().getValue(),0,GLFW.GLFW_RELEASE,0);
            check(Math.abs(net.minecraft.util.Mth.wrapDegrees(com.ultimate_kevin.mirror_moon_engine.mod.Mod.yaw-yaw))>.1&&Math.hypot(mc.player.getX()-walkX,mc.player.getZ()-walkZ)>.1,"Recipe window blocks movement/camera");click(panel().confirmation().button(false));}
        if(tick==80){server(p->check(RpgServer.get(p.server).character(p).cultivation==1000,"Cancelled recipe charged cultivation"));click(panel().learnHit("r0"));}
        if(tick==90)click(panel().confirmation().button(true));
        if(tick==110){server(p->{var c=RpgServer.get(p.server).character(p);check(c.cultivation==900&&c.recipes.view(ID).learned.contains("r0"),"Recipe learn packet did not commit");});equip("r0");}
        if(tick==135)equip("r1");
        if(tick==160)equip("r2");
        if(tick==185)equip("r3");
        if(tick==210){check(ClientSkillRecipes.active(ID).size()==4,"Four equipped recipes not synchronized");shot.accept("jx3-recipes-equipped.png");
            var v=RpgClient.recipeView;fifthRequest=UUID.randomUUID();RpgNetwork.CHANNEL.sendToServer(new SkillRecipeChange(fifthRequest,ID,"r4",SkillRecipeChange.Action.ACTIVATE,v.get("definitionRevision").getAsInt(),v.get("revision").getAsLong(),0));}
        if(tick==230){check(!RpgClient.recipeView.get("accepted").getAsBoolean(),"Fifth recipe accepted");server(p->{var r=RpgServer.get(p.server);var c=r.character(p);check(c.recipes.active(r.library.get(ID)).size()==4&&c.cultivation==900,"Fifth recipe partially committed");r.trainingReset(p);p.setHealth(5);});}
        if(tick==245)RpgNetwork.CHANNEL.sendToServer(new RpgNetwork.Cast(0,-1,0,0,0));
        if(tick==265){server(p->{var r=RpgServer.get(p.server);var c=r.character(p);check(p.getHealth()==11,"Equipped healing recipe did not affect actual cast: "+p.getHealth());var effective=SkillRecipes.effective(c,r.library.get(ID));check(effective.cooldownTicks==80&&effective.costs.get("mana")==5&&effective.range==18,"Cast metadata lacks recipes");r.trainingReset(p);r.syncProgress(p);});equip("r0");}
        if(tick==290){server(p->{var r=RpgServer.get(p.server);check(SkillRecipes.effective(r.character(p),r.library.get(ID)).effects.get(0).amount==4,"Unequipped recipe still applies");});mc.options.guiScale().set(4);HudSettings.get().uiScale=1.25;mc.resizeDisplay();mc.setScreen(Jx3SkillScreen.forRecipes(ID));}
        if(tick==315){check(panel().ready(),"Resized recipe panel not ready");var r=panel().bounds();screen().mouseScrolled(screen().screenCoordinate(r.x()+20),screen().screenCoordinate(r.y()+100),-20);}
        if(tick==335){shot.accept("jx3-recipes-scroll-gui4.png");check(panel().iconHit("r5").y()+panel().iconHit("r5").height()<=panel().bounds().y()+241,"Recipe scroll did not reveal bottom row");}
        if(tick==350){mc.setScreen(null);Files.writeString(mc.gameDirectory.toPath().getParent().resolve("build/jx3-recipes-client-result.txt"),"PASS\nOriginal recipe list/confirmation, cancel/learn/equip/fifth rejection/unequip, actual custom heal cast, outside movement and camera, scroll and GUI2/4 verified in disposable world. Controlled native callbacks; TCP peers, authoring controls, item-book drops and full UI remain pending.\n");return true;}
        return false;
    }
}
