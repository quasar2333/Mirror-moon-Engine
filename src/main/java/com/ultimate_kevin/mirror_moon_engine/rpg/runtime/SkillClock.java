package com.ultimate_kevin.mirror_moon_engine.rpg.runtime;

import com.ultimate_kevin.mirror_moon_engine.rpg.model.SkillDefinition;
import java.util.ArrayDeque;
import java.util.HashMap;
import java.util.Map;

/** Server tick clock. Charge recovery is sequential; the actor's two GCD clocks are independent. */
public final class SkillClock {
    private final Map<String, ArrayDeque<Long>> recovery = new HashMap<>();
    private long normalReady, movementReady;
    public record Snapshot(Map<String,java.util.List<Long>> recovery,long normalReady,long movementReady) {}
    public Snapshot snapshot() {
        Map<String,java.util.List<Long>> values=new HashMap<>();
        recovery.forEach((id,q)->values.put(id,new java.util.ArrayList<>(q)));
        return new Snapshot(values,normalReady,movementReady);
    }
    public void restore(Snapshot value) {
        clear();
        if(value==null || value.recovery()==null) return;
        value.recovery().forEach((id,times)->recovery.put(id,new ArrayDeque<>(times)));
        normalReady=value.normalReady(); movementReady=value.movementReady();
    }

    public boolean gcdReady(SkillDefinition.GcdGroup group,long tick) {
        return switch(group) { case NONE -> true; case NORMAL -> tick>=normalReady; case MOVEMENT -> tick>=movementReady; };
    }
    public long gcdRemaining(SkillDefinition.GcdGroup group,long tick) {
        return Math.max(0,switch(group) { case NONE -> tick; case NORMAL -> normalReady; case MOVEMENT -> movementReady; }-tick);
    }
    public int charges(SkillDefinition s,long tick) {
        var q=recovery.computeIfAbsent(s.id,k->new ArrayDeque<>());
        while(!q.isEmpty() && q.peekFirst()<=tick) q.removeFirst();
        return Math.max(0,s.charges-q.size());
    }
    public long recoveryRemaining(SkillDefinition s,long tick) {
        charges(s,tick); var q=recovery.get(s.id);
        return q.isEmpty()?0:Math.max(0,q.peekFirst()-tick);
    }
    public void commit(SkillDefinition s,long tick,int adjustedGcd) {
        if(charges(s,tick)==0 || !gcdReady(s.cooldownGroup(),tick)) throw new IllegalStateException("技能尚未就绪");
        var q=recovery.get(s.id);
        if(s.cooldownTicks>0) q.addLast(Math.max(tick,q.isEmpty()?tick:q.peekLast())+s.cooldownTicks);
        if(s.cooldownGroup()==SkillDefinition.GcdGroup.NORMAL) normalReady=tick+adjustedGcd;
        if(s.cooldownGroup()==SkillDefinition.GcdGroup.MOVEMENT) movementReady=tick+adjustedGcd;
    }
    public void reset(String id) { recovery.remove(id); }
    public void clear() { recovery.clear(); normalReady=movementReady=0; }
}
