package com.ultimate_kevin.mirror_moon_engine.rpg.model;

import java.util.*;

/** A confirmation over authored IDs and immutable server snapshots, not native gameplay IDs. */
public record TalentPlanChange(UUID requestId,String heart,int from,int to,String current,String target,
                               long cost,Map<String,Integer> revisions,boolean replaceShortcuts) {
    public TalentPlanChange {
        revisions=Map.copyOf(revisions);
        if(requestId==null||heart==null||!heart.isEmpty()&&!SkillKungfu.identifier(heart)||from<1||from>5||to<1||to>5||from==to
                ||current==null||!current.matches("[a-f0-9]{64}")||target==null||!target.matches("[a-f0-9]{64}")
                ||cost<0||cost>128_000_000_000L||revisions.size()>257||revisions.entrySet().stream().anyMatch(e->!SkillKungfu.identifier(e.getKey())||e.getValue()<0))
            throw new IllegalArgumentException("奇穴方案确认请求无效");
    }
}
