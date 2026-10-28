package com.ultimate_kevin.mirror_moon_engine.rpg.runtime;

import com.ultimate_kevin.mirror_moon_engine.rpg.model.*;
import java.util.*;

/** Learning and activation are single server-thread transactions over the authenticated character. */
public final class SkillRecipes {
    private SkillRecipes() {}
    public static String learnFailure(PlayerProgress.Character character,SkillDefinition skill,SkillRecipe recipe,SkillRequirements.Context context){
        String failure=bookLearnFailure(character,skill,recipe,context);
        if(!failure.isEmpty())return failure;
        return character.cultivation<recipe.learnCost?"修为不足":"";
    }
    /** A physical book pays with the item; all non-currency learning conditions still apply. */
    public static String bookLearnFailure(PlayerProgress.Character character,SkillDefinition skill,SkillRecipe recipe,SkillRequirements.Context context){
        if(SkillLearning.rank(character,skill)<1)return "请先学习对应招式";
        if(character.recipes.learned(skill,recipe))return "已研读此秘籍";
        if(character.stats.level<recipe.minimumLevel)return "需要角色等级 "+recipe.minimumLevel;
        return recipe.unlock.failure(context);
    }
    public record Reading(String skill,String recipe,int definitionRevision,long stateRevision) {}
    public static String readingFailure(PlayerProgress.Character character,SkillDefinition skill,int revision,Reading reading,SkillRequirements.Context context,String blocked){
        if(!blocked.isEmpty())return blocked;
        if(skill==null||!skill.id.equals(reading.skill())||revision!=reading.definitionRevision())return "招式资料已经变化，请重新研读";
        var state=character.recipes.view(skill.id);
        if(state.revision!=reading.stateRevision()||state.revision==Long.MAX_VALUE)return "秘籍方案已经变化，请重新研读";
        var recipe=skill.recipes.stream().filter(r->r.id.equals(reading.recipe())).findFirst().orElse(null);
        return recipe==null?"此秘籍已不在招式资料中":bookLearnFailure(character,skill,recipe,context);
    }
    /** Called only after the server has revalidated the original held inventory stack. */
    public static String readBook(PlayerProgress.Character character,SkillDefinition skill,int revision,Reading reading,SkillRequirements.Context context,String blocked){
        String failure=readingFailure(character,skill,revision,reading,context,blocked);
        if(!failure.isEmpty())return failure;
        var state=character.recipes.books.computeIfAbsent(skill.id,unused->new SkillRecipeState.Book());
        state.learned.add(reading.recipe());state.revision++;
        return "";
    }
    public static String toggleFailure(PlayerProgress.Character character,SkillDefinition skill,SkillRecipe recipe,boolean activate){
        if(!activate)return character.recipes.view(skill.id).active.contains(recipe.id)?"":"此秘籍尚未装备";
        if(SkillLearning.rank(character,skill)<1)return "请先学习对应招式";
        if(!character.recipes.learned(skill,recipe))return "请先研读此秘籍";
        if(character.stats.level<recipe.minimumLevel)return "需要角色等级 "+recipe.minimumLevel;
        if(character.recipes.view(skill.id).active.contains(recipe.id))return "此秘籍已经装备";
        return character.recipes.active(skill).size()>=SkillRecipeState.MAX_ACTIVE?"每招最多装备四本秘籍":"";
    }
    public static String change(PlayerProgress.Character character,SkillDefinition skill,int definitionRevision,SkillRecipeChange request,SkillRequirements.Context context,String blocked){
        if(!blocked.isEmpty())return blocked;
        if(skill==null||!skill.id.equals(request.skill())||definitionRevision!=request.definitionRevision())return "招式资料已经变化，请重新打开秘籍";
        var state=character.recipes.view(skill.id);
        if(state.revision!=request.stateRevision()||state.revision==Long.MAX_VALUE)return "秘籍方案已经变化，请重新选择";
        var recipe=skill.recipes.stream().filter(r->r.id.equals(request.recipe())).findFirst().orElse(null);
        if(recipe==null)return "此秘籍已不在招式资料中";
        long cost=request.action()==SkillRecipeChange.Action.LEARN?recipe.learnCost:0;
        if(request.cost()!=cost)return "秘籍研读价格已经变化";
        String failure=request.action()==SkillRecipeChange.Action.LEARN?learnFailure(character,skill,recipe,context):toggleFailure(character,skill,recipe,request.action()==SkillRecipeChange.Action.ACTIVATE);
        if(!failure.isEmpty())return failure;
        state=character.recipes.books.computeIfAbsent(skill.id,unused->new SkillRecipeState.Book());
        switch(request.action()){
            case LEARN->{character.cultivation-=cost;state.learned.add(recipe.id);}
            case ACTIVATE->{state.active.retainAll(character.recipes.active(skill));state.active.add(recipe.id);}
            case DEACTIVATE->state.active.remove(recipe.id);
        }
        state.revision++;
        return "";
    }
    public static Map<String,Object> view(PlayerProgress.Character character,SkillDefinition skill,int revision,SkillRequirements.Context context,String blocked){
        var state=character.recipes.view(skill.id);var rows=new ArrayList<Map<String,Object>>();
        for(var recipe:skill.recipes){boolean active=state.active.contains(recipe.id);rows.add(Map.of("id",recipe.id,"learned",character.recipes.learned(skill,recipe),"active",active,"cost",recipe.learnCost,
                "learnFailure",blocked.isEmpty()?learnFailure(character,skill,recipe,context):blocked,
                "toggleFailure",blocked.isEmpty()?toggleFailure(character,skill,recipe,!active):blocked));}
        return Map.of("skill",skill.id,"definitionRevision",revision,"revision",state.revision,"maximum",SkillRecipeState.MAX_ACTIVE,"rows",rows,"active",character.recipes.active(skill));
    }
    public static SkillDefinition effective(PlayerProgress.Character character,SkillDefinition skill){
        return SkillRecipe.apply(SkillGrowth.atRank(skill,SkillLearning.rank(character,skill)),character.recipes.active(skill,character.stats.level));
    }
}
