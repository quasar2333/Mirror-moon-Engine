package com.ultimate_kevin.mirror_moon_engine.mixin;
import com.ultimate_kevin.mirror_moon_engine.rpg.client.PlayerAnimations;
import net.minecraft.client.model.*;
import net.minecraft.world.entity.Mob;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
@Mixin(SkeletonModel.class)
public abstract class SkeletonModelMixin {
    @Inject(method="setupAnim(Lnet/minecraft/world/entity/Mob;FFFFF)V",at=@At("TAIL"))
    private void mirrorMoon$motion(Mob entity,float swing,float amount,float age,float yaw,float pitch,CallbackInfo ci){PlayerAnimations.apply((HumanoidModel<?>)(Object)this,entity,age);}
}
