package com.ultimate_kevin.mirror_moon_engine.mixin;

import com.ultimate_kevin.mirror_moon_engine.rpg.client.PlayerAnimations;
import net.minecraft.client.model.*;
import net.minecraft.world.entity.monster.Monster;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Apply after the concrete zombie/skeleton arm pose, via their LivingEntity bridge. */
@Mixin(AbstractZombieModel.class)
public abstract class NpcHumanoidModelMixin {
    @Inject(method="setupAnim(Lnet/minecraft/world/entity/monster/Monster;FFFFF)V",at=@At("TAIL"))
    private void mirrorMoon$motion(Monster entity,float swing,float amount,float age,float yaw,float pitch,CallbackInfo ci){PlayerAnimations.apply((HumanoidModel<?>)(Object)this,entity,age);}
}
