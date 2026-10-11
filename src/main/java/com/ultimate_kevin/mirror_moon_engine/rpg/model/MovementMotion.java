package com.ultimate_kevin.mirror_moon_engine.rpg.model;

import static com.ultimate_kevin.mirror_moon_engine.rpg.model.SkillDefinition.*;

/** The same authored clip and timing are used by the server and the workshop preview. */
public final class MovementMotion {
    private MovementMotion() {}
    public static Motion source(SkillDefinition skill,Effect effect) {
        return effect.motion!=null?effect.motion:effect.movement.matchAnimation?skill.motion:null;
    }
    public static Motion fit(Motion source,Movement movement,double clipLength) {
        var result=SkillCodec.GSON.fromJson(SkillCodec.GSON.toJson(source),Motion.class);
        if(movement.mode!=TravelMode.TRAVEL||!movement.matchAnimation)return result;
        double end=source.trimEnd>0?Math.min(clipLength,source.trimEnd):clipLength;
        double length=Math.max(.001,end-source.trimStart),seconds=Math.max(1,movement.ticks)/20.0;
        result.speed=length/seconds;
        result.blendIn=Math.min(source.blendIn,seconds*.15);
        result.blendOut=Math.min(source.blendOut,.08);
        return result;
    }
}
