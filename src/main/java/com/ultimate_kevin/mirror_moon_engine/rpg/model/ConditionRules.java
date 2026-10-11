package com.ultimate_kevin.mirror_moon_engine.rpg.model;

import java.util.*;

/** Event predicates are data, shared by authoring checks and server execution. */
public final class ConditionRules {
    private ConditionRules(){}
    public static boolean matches(SkillDefinition.Condition c,double health,double distance,Map<String,Double> resources,Set<String> buffs,Set<String> tags,double roll){
        return roll<c.chance&&health>=c.healthMin&&health<=c.healthMax&&distance>=c.distanceMin&&distance<=c.distanceMax
            &&(c.requiresBuff.isEmpty()||buffs.contains(c.requiresBuff))&&(c.forbidsBuff.isEmpty()||!buffs.contains(c.forbidsBuff))
            &&(c.resource.isEmpty()||resources.getOrDefault(c.resource,0d)>=c.resourceMin)&&(c.entityTag.isEmpty()||tags.contains(c.entityTag));
    }
}
