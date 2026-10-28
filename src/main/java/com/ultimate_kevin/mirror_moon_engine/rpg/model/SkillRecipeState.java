package com.ultimate_kevin.mirror_moon_engine.rpg.model;

import java.util.*;

/** Character-owned recipe collection, retained even when an authored definition is temporarily absent. */
public final class SkillRecipeState {
    public static final int MAX_ACTIVE=4;
    public static final class Book {
        public long revision;
        public Set<String> learned=new LinkedHashSet<>(),active=new LinkedHashSet<>();
    }
    public Map<String,Book> books=new LinkedHashMap<>();
    public void sanitize(){
        if(books==null)books=new LinkedHashMap<>();
        books.entrySet().removeIf(e->!SkillKungfu.identifier(e.getKey())||e.getValue()==null);
        for(var b:books.values()){
            b.revision=Math.max(0,b.revision);
            if(b.learned==null)b.learned=new LinkedHashSet<>();if(b.active==null)b.active=new LinkedHashSet<>();
            b.learned.removeIf(id->!SkillRecipe.identifier(id));b.active.removeIf(id->!SkillRecipe.identifier(id));
            if(b.active.size()>MAX_ACTIVE)b.active=new LinkedHashSet<>(b.active.stream().limit(MAX_ACTIVE).toList());
        }
    }
    public Book view(String skill){return books.getOrDefault(skill,new Book());}
    public boolean learned(SkillDefinition skill,SkillRecipe recipe){return recipe.initiallyLearned||view(skill.id).learned.contains(recipe.id);}
    public List<String> active(SkillDefinition skill){
        return active(skill,Integer.MAX_VALUE);
    }
    public List<String> active(SkillDefinition skill,int level){
        var selected=view(skill.id).active;
        return skill.recipes.stream().filter(r->selected.contains(r.id)&&learned(skill,r)&&level>=r.minimumLevel).limit(MAX_ACTIVE).map(r->r.id).toList();
    }
    public Map<String,List<String>> snapshot(Collection<SkillDefinition> definitions,int level){
        var result=new LinkedHashMap<String,List<String>>();for(var skill:definitions){var values=active(skill,level);if(!values.isEmpty())result.put(skill.id,values);}return result;
    }
}
