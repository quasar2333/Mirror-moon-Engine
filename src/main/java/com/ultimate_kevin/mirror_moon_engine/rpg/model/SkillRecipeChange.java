package com.ultimate_kevin.mirror_moon_engine.rpg.model;

import java.util.UUID;

public record SkillRecipeChange(UUID request,String skill,String recipe,Action action,int definitionRevision,long stateRevision,long cost) {
    public enum Action { LEARN,ACTIVATE,DEACTIVATE }
    public SkillRecipeChange {
        if(request==null||!SkillKungfu.identifier(skill)||!SkillRecipe.identifier(recipe)||action==null||definitionRevision<0||stateRevision<0||cost<0||cost>RpgRules.MAX_CULTIVATION)
            throw new IllegalArgumentException("秘籍操作请求无效");
    }
}
