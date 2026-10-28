package com.ultimate_kevin.mirror_moon_engine.rpg;

import com.ultimate_kevin.mirror_moon_engine.rpg.model.*;
import com.ultimate_kevin.mirror_moon_engine.rpg.runtime.*;
import org.junit.jupiter.api.Test;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;

class SkillRecipesTest {
    private static SkillDefinition skill(){
        var s=new SkillDefinition();s.id="test:recipe";s.growth.initiallyLearned=true;
        for(int i=0;i<6;i++){var r=new SkillRecipe();r.id="r"+i;r.name="秘籍"+i;r.learnCost=100;s.recipes.add(r);}return s;
    }
    private static PlayerProgress.Character character(){var c=new PlayerProgress.Character();c.stats.level=130;c.cultivation=1000;return c;}
    private static SkillRecipeChange request(PlayerProgress.Character c,SkillDefinition s,int index,SkillRecipeChange.Action action){
        var r=s.recipes.get(index);return new SkillRecipeChange(UUID.randomUUID(),s.id,r.id,action,2,c.recipes.view(s.id).revision,action==SkillRecipeChange.Action.LEARN?r.learnCost:0);
    }
    private static String change(PlayerProgress.Character c,SkillDefinition s,int index,SkillRecipeChange.Action action){return SkillRecipes.change(c,s,2,request(c,s,index,action),null,"");}
    @Test void learningChargesExactlyOnceAndReplayedRequestsCannotEquipOrSpendAgain(){
        var s=skill();var c=character();var request=request(c,s,0,SkillRecipeChange.Action.LEARN);
        assertEquals("",SkillRecipes.change(c,s,2,request,null,""));assertEquals(900,c.cultivation);assertTrue(c.recipes.active(s).isEmpty());
        String snapshot=SkillCodec.GSON.toJson(c);assertFalse(SkillRecipes.change(c,s,2,request,null,"").isEmpty());assertEquals(snapshot,SkillCodec.GSON.toJson(c));
    }
    @Test void forgedPriceStaleDefinitionCombatAndLevelFailuresLeaveProgressUntouched(){
        for(int condition=0;condition<5;condition++){
            var s=skill();var c=character();if(condition==4)s.recipes.get(0).minimumLevel=131;
            var original=request(c,s,0,SkillRecipeChange.Action.LEARN);
            var request=new SkillRecipeChange(original.request(),s.id,"r0",original.action(),condition==1?1:2,condition==2?1:0,condition==0?0:100);
            String before=SkillCodec.GSON.toJson(c);assertFalse(SkillRecipes.change(c,s,2,request,null,condition==3?"combat":"").isEmpty());assertEquals(before,SkillCodec.GSON.toJson(c));
        }
    }
    @Test void onlyFourLearnedPagesActivateAndRemovingOneAllowsAnotherWithoutChangingBindings(){
        var s=skill();var c=character();c.loadout.set(0,s.id);
        for(int i=0;i<5;i++){assertEquals("",change(c,s,i,SkillRecipeChange.Action.LEARN));if(i<4)assertEquals("",change(c,s,i,SkillRecipeChange.Action.ACTIVATE));}
        String before=SkillCodec.GSON.toJson(c);assertFalse(change(c,s,4,SkillRecipeChange.Action.ACTIVATE).isEmpty());assertEquals(before,SkillCodec.GSON.toJson(c));
        assertEquals("",change(c,s,1,SkillRecipeChange.Action.DEACTIVATE));assertEquals("",change(c,s,4,SkillRecipeChange.Action.ACTIVATE));
        assertEquals(List.of("r0","r2","r3","r4"),c.recipes.active(s));assertEquals(s.id,c.loadout.get(0));assertEquals(500,c.cultivation);
    }
    @Test void rankAndRecipesComposeWithoutMutatingDefinitionAndDisappearOnUnequip(){
        var s=skill();var c=character();s.growth.maxRank=2;s.growth.damagePerRank=.25;c.skillRanks.put(s.id,2);
        s.cooldownTicks=100;s.costs.put("mana",10d);s.effects.get(0).amount=8;s.effects.get(0).coefficient=0;
        var r=s.recipes.get(0);r.damageBonus=.5;r.cooldownReduction=20;r.costReduction=.5;r.rangeBonus=2;r.initiallyLearned=true;
        assertEquals("",change(c,s,0,SkillRecipeChange.Action.ACTIVATE));String base=SkillCodec.encode(s);var effective=SkillRecipes.effective(c,s);
        assertEquals(15,effective.effects.get(0).amount);assertEquals(80,effective.cooldownTicks);assertEquals(5,effective.costs.get("mana"));assertEquals(18,effective.range);assertEquals(base,SkillCodec.encode(s));
        assertEquals("",change(c,s,0,SkillRecipeChange.Action.DEACTIVATE));assertEquals(10,SkillRecipes.effective(c,s).effects.get(0).amount);
    }
    @Test void persistedCollectionsSurviveMissingDefinitionsAndSuspendBelowRequiredLevel(){
        var s=skill();var c=character();s.recipes.get(0).initiallyLearned=true;s.recipes.get(0).minimumLevel=100;
        assertEquals("",change(c,s,0,SkillRecipeChange.Action.ACTIVATE));
        var restored=SkillCodec.GSON.fromJson(SkillCodec.GSON.toJson(c.recipes),SkillRecipeState.class);restored.sanitize();
        assertEquals(List.of("r0"),restored.active(s,130));assertTrue(restored.active(s,99).isEmpty());
        var recipe=s.recipes.remove(0);assertTrue(restored.active(s).isEmpty());s.recipes.add(recipe);assertEquals(List.of("r0"),restored.active(s));
    }
    @Test void criticalBonusAffectsOnlyEligibleEffectsAndCannotBypassFixedDamageRestrictions(){
        var s=skill();s.recipes.get(0).criticalChanceBonus=1;var effective=SkillRecipe.apply(s,List.of("r0"));var fx=effective.effects.get(0);fx.canCrit=true;
        var stats=new CombatStats();var rules=new RpgRules();
        assertTrue(CombatMath.damage(fx,stats,stats,rules,false,false,.99).critical());
        fx.damageKind=SkillDefinition.DamageKind.FIXED;assertFalse(CombatMath.damage(fx,stats,stats,rules,false,false,0).critical());assertEquals(0,CombatMath.damage(fx,stats,stats,rules,true,false,0).amount());
    }
    @Test void validationRejectsDuplicateIdsNonfiniteModifiersAndTooManyPages(){
        var s=skill();s.recipes.get(1).id="r0";assertFalse(SkillRecipe.validate(s.recipes).isEmpty());
        s=skill();s.recipes.get(0).damageBonus=Double.NaN;assertFalse(SkillRecipe.validate(s.recipes).isEmpty());
        assertFalse(SkillRecipe.validate(Collections.nCopies(33,new SkillRecipe())).isEmpty());
    }
    @Test void oldDefinitionsAndProgressRemainReadableWithNoActiveRecipeBonuses(){
        var s=SkillCodec.decode("{\"id\":\"test:legacy\"}");var c=SkillCodec.GSON.fromJson("{}",PlayerProgress.Character.class);
        assertTrue(s.recipes.isEmpty());assertTrue(c.recipes.books.isEmpty());assertEquals(s.cooldownTicks,SkillRecipes.effective(c,s).cooldownTicks);
    }
    @Test void physicalBookLearnsWithoutCultivationAndDoesNotAutomaticallyEquip(){
        var s=skill();var c=character();c.cultivation=0;
        var reading=new SkillRecipes.Reading(s.id,"r0",2,0);
        assertEquals("",SkillRecipes.readBook(c,s,2,reading,null,""));
        assertEquals(0,c.cultivation);assertTrue(c.recipes.learned(s,s.recipes.get(0)));assertTrue(c.recipes.active(s).isEmpty());
        String saved=SkillCodec.GSON.toJson(c);
        assertFalse(SkillRecipes.readBook(c,s,2,reading,null,"").isEmpty());assertEquals(saved,SkillCodec.GSON.toJson(c));
        assertFalse(change(c,s,1,SkillRecipeChange.Action.LEARN).isEmpty(),"Paid learning must still charge cultivation");
    }
    @Test void readingRejectsChangedDefinitionsMissingRecipesAndConcurrentProgressBeforeMutation(){
        for(int condition=0;condition<6;condition++){
            var s=skill();var c=character();
            var reading=new SkillRecipes.Reading(s.id,condition==0?"missing":"r0",condition==1?1:2,condition==2?1:0);
            if(condition==3)s.recipes.get(0).minimumLevel=131;
            if(condition==4){s.growth.initiallyLearned=false;c.skillRanks.clear();}
            String before=SkillCodec.GSON.toJson(c);
            assertFalse(SkillRecipes.readBook(c,s,2,reading,null,condition==5?"combat":"").isEmpty());assertEquals(before,SkillCodec.GSON.toJson(c));
        }
    }
    @Test void physicalBookDoesNotBypassUnlockConditionsOrAlreadyLearnedPages(){
        var s=skill();var c=character();var group=new SkillRequirements.Group();var requirement=new SkillRequirements.Predicate();
        requirement.kind=SkillRequirements.Kind.LEVEL;requirement.minimum=131;group.predicates.add(requirement);s.recipes.get(0).unlock.groups.add(group);
        var context=new SkillRequirements.Context(){
            public int buffStacks(String k){return 0;}public double resource(String k){return 0;}public double healthRatio(){return 1;}
            public int level(){return 130;}public int rank(String k){return 1;}public boolean tag(String k){return false;}
            public String heldItem(){return "";}public double distance(){return 0;}
        };
        var reading=new SkillRecipes.Reading(s.id,"r0",2,0);String before=SkillCodec.GSON.toJson(c);
        assertFalse(SkillRecipes.readBook(c,s,2,reading,context,"").isEmpty());assertEquals(before,SkillCodec.GSON.toJson(c));
        s.recipes.get(0).unlock.groups.clear();s.recipes.get(0).initiallyLearned=true;
        assertFalse(SkillRecipes.readBook(c,s,2,reading,context,"").isEmpty());assertEquals(before,SkillCodec.GSON.toJson(c));
    }

}
