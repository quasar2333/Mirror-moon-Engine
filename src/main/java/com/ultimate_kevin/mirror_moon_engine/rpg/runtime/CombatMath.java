package com.ultimate_kevin.mirror_moon_engine.rpg.runtime;

import com.ultimate_kevin.mirror_moon_engine.rpg.model.*;
import static com.ultimate_kevin.mirror_moon_engine.rpg.model.CombatStats.clamp;

public final class CombatMath {
    private CombatMath() {}
    public record Result(double amount,boolean critical) {}
    public static Result damage(SkillDefinition.Effect fx,CombatStats source,CombatStats target,
                                RpgRules rules,boolean playerTarget,boolean boss,double roll) {
        boolean fixed=fx.damageKind==SkillDefinition.DamageKind.FIXED;
        if(fixed && playerTarget) return new Result(0,false);
        boolean crit=!fixed && fx.canCrit && roll<source.criticalChance(rules);
        double normal=fx.amount+source.power(fx.damageKind,rules)*fx.coefficient;
        if(crit) normal*=Math.max(1,source.critMultiplier-target.critResistance);
        double extra=playerTarget?0:source.fixedAttack*fx.fixedCoefficient;
        double penetration=(fx.damageKind==SkillDefinition.DamageKind.PHYSICAL?source.strength:source.intellect)*rules.primaryToPenetration;
        double armor=fixed?1:rules.armorConstant/(rules.armorConstant+Math.max(0,target.defense-penetration));
        double levelScale=1/(1+Math.max(0,source.level-1)*rules.levelCompression);
        double pvp=playerTarget?1-clamp(target.playerResistance,0,0.9):1;
        double pve=boss&&!playerTarget?1+Math.max(0,source.bossBonus):1;
        return new Result(Math.max(0,(normal*armor+extra)*levelScale*pvp*pve),crit);
    }
    public static Result heal(SkillDefinition.Effect fx,CombatStats source,RpgRules rules,double reduction,double roll) {
        boolean crit=fx.canCrit&&roll<source.criticalChance(rules);
        return new Result(Math.max(0,(fx.amount+source.power(SkillDefinition.DamageKind.SPELL,rules)*fx.coefficient)
                *(crit?Math.max(1,source.critMultiplier):1)*(1-clamp(reduction,0,0.95))),crit);
    }
    public static int controlDuration(SkillDefinition.EffectType type,int ticks,double tenacity) {
        return type==SkillDefinition.EffectType.STUN || type==SkillDefinition.EffectType.SLOW
                ?Math.max(1,(int)Math.ceil(ticks*(1-clamp(tenacity,0,0.9)))):ticks;
    }
}
