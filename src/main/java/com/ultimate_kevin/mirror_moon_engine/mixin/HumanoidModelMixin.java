package com.ultimate_kevin.mirror_moon_engine.mixin;

import com.ultimate_kevin.mirror_moon_engine.rpg.client.PlayerAnimations;
import net.minecraft.client.model.*;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(HumanoidModel.class)
public abstract class HumanoidModelMixin {
    @Inject(method="setupAnim(Lnet/minecraft/world/entity/LivingEntity;FFFFF)V",at=@At("HEAD"))
    private void mirrorMoon$reset(LivingEntity entity,float swing,float amount,float age,float yaw,float pitch,CallbackInfo ci){PlayerAnimations.reset((HumanoidModel<?>)(Object)this);}
    @Inject(method="setupAnim(Lnet/minecraft/world/entity/LivingEntity;FFFFF)V",at=@At("TAIL"))
    private void mirrorMoon$motion(LivingEntity entity,float swing,float amount,float age,float yaw,float pitch,CallbackInfo ci){
        var model=(HumanoidModel<?>)(Object)this;
        if(!(model instanceof PlayerModel<?>)&&!(model instanceof AbstractZombieModel<?>)&&!(model instanceof SkeletonModel<?>))PlayerAnimations.apply(model,entity,age);
    }
}
