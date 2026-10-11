package com.ultimate_kevin.mirror_moon_engine.rpg.model;

import java.util.*;
import static com.ultimate_kevin.mirror_moon_engine.rpg.model.SkillDefinition.*;

/** Reuses library forms as editable events; source indices are remapped, never copied blindly. */
public final class SkillComposer {
    private SkillComposer(){}
    public static void append(SkillDefinition draft,SkillDefinition module,Trigger trigger,int source) {
        var checked=SkillCodec.copy(module);int offset=draft.effects.size();
        if(offset+checked.effects.size()+(checked.motion.asset.isEmpty()?0:1)>64)throw new IllegalArgumentException("组合最多 64 个事件");
        if((trigger==Trigger.ON_HIT||trigger==Trigger.ON_CRIT)&&(source<0||source>=offset||!isHit(draft.effects.get(source))))throw new IllegalArgumentException("请选择一个伤害或飞行物作为命中来源");
        if(trigger==Trigger.ON_ARRIVE&&(source<0||source>=offset||draft.effects.get(source).type!=EffectType.DASH))throw new IllegalArgumentException("请选择一个位移事件作为抵达来源");
        var groups=new HashMap<String,String>();var usedGroups=new HashSet<String>();draft.effects.forEach(f->usedGroups.add(f.condition.branch));
        if(!checked.motion.asset.isEmpty()){
            var animation=new Effect();animation.type=EffectType.ANIMATION;animation.recipient=Recipient.CASTER;animation.motion=checked.motion;animation.trigger=trigger;animation.source=trigger==Trigger.ON_HIT||trigger==Trigger.ON_CRIT||trigger==Trigger.ON_ARRIVE?source:-1;animation.once=true;draft.effects.add(animation);offset++;
        }
        for(var fx:checked.effects){
            if(fx.style==null)fx.style=SkillCodec.GSON.fromJson(SkillCodec.GSON.toJson(checked.visual),Visual.class);
            if(fx.visual==VisualShape.BURST&&fx.type!=EffectType.DAMAGE)fx.visual=checked.visual.shape;
            if(fx.selection.policy==TargetPolicy.INHERIT){var t=fx.selection;t.policy=checked.targetMode==TargetMode.SELF?TargetPolicy.CENTER_CASTER:TargetPolicy.CENTER_HIT;t.shape=checked.shape;t.range=checked.range;t.radius=checked.radius;t.angle=checked.angle;t.maxTargets=checked.maxTargets;}
            if(fx.selection.shape==Shape.BONE){if(fx.boneMotion==null)fx.boneMotion=SkillCodec.GSON.fromJson(SkillCodec.GSON.toJson(checked.motion),Motion.class);if(fx.hitbox==null)fx.hitbox=SkillCodec.GSON.fromJson(SkillCodec.GSON.toJson(checked.hitbox),Hitbox.class);}
            if(!fx.condition.branch.isEmpty()){String original=fx.condition.branch;String mapped=groups.get(original);if(mapped==null){int n=groups.size();do{mapped="module_"+offset+"_"+n++;}while(usedGroups.contains(mapped));groups.put(original,mapped);usedGroups.add(mapped);}fx.condition.branch=mapped;}
            if(fx.trigger==Trigger.TIMELINE||fx.trigger==Trigger.ON_END){if(fx.trigger==Trigger.ON_END)fx.at+=checked.durationTicks;fx.trigger=trigger;fx.source=trigger==Trigger.ON_HIT||trigger==Trigger.ON_CRIT||trigger==Trigger.ON_ARRIVE?source:-1;}
            else {if(fx.source>=0)fx.source+=offset;fx.sourceMin+=offset;}
            draft.effects.add(fx);
        }
        draft.durationTicks=Math.max(Math.max(draft.durationTicks,checked.durationTicks),draft.effects.stream().mapToInt(f->f.at+f.repeatFor+1).max().orElse(1));
    }
    public static boolean isHit(Effect fx){return fx.type==EffectType.DAMAGE||fx.type==EffectType.PROJECTILE;}
}
