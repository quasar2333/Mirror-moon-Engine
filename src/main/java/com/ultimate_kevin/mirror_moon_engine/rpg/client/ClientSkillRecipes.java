package com.ultimate_kevin.mirror_moon_engine.rpg.client;

import com.ultimate_kevin.mirror_moon_engine.rpg.model.*;
import java.util.*;

/** Display uses the server's effective selections, including eligibility and currently published IDs. */
final class ClientSkillRecipes {
    private ClientSkillRecipes() {}
    static List<String> active(String skill){
        var all=RpgClient.state.getAsJsonObject("activeRecipes");
        if(all==null||!all.has(skill))return List.of();
        var ids=new ArrayList<String>();all.getAsJsonArray(skill).forEach(id->ids.add(id.getAsString()));return List.copyOf(ids);
    }
    static SkillDefinition effective(SkillDefinition skill,int rank){return SkillRecipe.apply(SkillGrowth.atRank(skill,rank),active(skill.id));}
    static List<String> tooltip(SkillDefinition skill,int rank){return SkillTooltipText.basic(skill,rank,RpgClient.rules.resources,active(skill.id));}
}
