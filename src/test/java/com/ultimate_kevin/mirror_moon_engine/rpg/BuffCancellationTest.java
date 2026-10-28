package com.ultimate_kevin.mirror_moon_engine.rpg;

import com.ultimate_kevin.mirror_moon_engine.rpg.model.*;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class BuffCancellationTest {
    @Test void harmfulAndInstantEffectsCannotBeDismissed(){
        for(var type:java.util.List.of(SkillDefinition.EffectType.STUN,SkillDefinition.EffectType.DOT,SkillDefinition.EffectType.SLOW,SkillDefinition.EffectType.SILENCE,SkillDefinition.EffectType.DISARM,SkillDefinition.EffectType.HEALING_REDUCTION,SkillDefinition.EffectType.VULNERABILITY,SkillDefinition.EffectType.DAMAGE)){
            var effect=new SkillDefinition.Effect();effect.type=type;assertFalse(BuffCancellation.allowed(effect),type.name());
        }
    }
    @Test void skillAuthorCanKeepBeneficialEffectUncancelable(){
        var effect=new SkillDefinition.Effect();effect.type=SkillDefinition.EffectType.SHIELD;
        assertTrue(BuffCancellation.allowed(effect));effect.cancelable=false;assertFalse(BuffCancellation.allowed(effect));
    }
    @Test void oldDefinitionsDefaultToCancelableButNegativeModifiersDoNot(){
        var effect=SkillCodec.GSON.fromJson("{type:'SPEED',amount:0.2}",SkillDefinition.Effect.class);
        assertTrue(BuffCancellation.allowed(effect));effect.amount=-.2;assertFalse(BuffCancellation.allowed(effect));
    }
}
