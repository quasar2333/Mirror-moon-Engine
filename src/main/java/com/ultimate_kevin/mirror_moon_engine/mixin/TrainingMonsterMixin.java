package com.ultimate_kevin.mirror_moon_engine.mixin;

import net.minecraft.world.entity.monster.Monster;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Command-created practice actors remain usable in peaceful test worlds. */
@Mixin(Monster.class)
public abstract class TrainingMonsterMixin {
    @Inject(method="shouldDespawnInPeaceful",at=@At("HEAD"),cancellable=true)
    private void mirrorMoon$keepPracticeActor(CallbackInfoReturnable<Boolean> result) {
        if(((Monster)(Object)this).getTags().contains("mirror_moon_training"))result.setReturnValue(false);
    }
}
