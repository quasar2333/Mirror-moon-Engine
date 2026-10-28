package com.ultimate_kevin.mirror_moon_engine.mixin;

import com.ultimate_kevin.mirror_moon_engine.rpg.model.RpgAttributeLimits;
import net.minecraft.world.entity.ai.attributes.*;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;
import java.util.UUID;

/** Raise the health range only for instances carrying the engine's existing health modifier. */
@Mixin(AttributeInstance.class)
public abstract class RpgHealthRangeMixin {
    @Shadow public abstract AttributeModifier getModifier(UUID id);
    @Redirect(method="calculateValue",at=@At(value="INVOKE",target="Lnet/minecraft/world/entity/ai/attributes/Attribute;sanitizeValue(D)D"))
    private double mirrorMoon$rpgHealthRange(Attribute attribute,double value){
        if(attribute==Attributes.MAX_HEALTH&&getModifier(RpgAttributeLimits.HEALTH_ID)!=null&&Double.isFinite(value))
            return Math.max(1,Math.min(RpgAttributeLimits.MAXIMUM_HEALTH,value));
        return attribute.sanitizeValue(value);
    }
}
