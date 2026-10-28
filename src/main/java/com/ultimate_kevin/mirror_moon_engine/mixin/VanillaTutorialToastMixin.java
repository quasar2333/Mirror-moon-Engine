package com.ultimate_kevin.mirror_moon_engine.mixin;

import com.ultimate_kevin.mirror_moon_engine.rpg.client.Jx3Notifications;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.toasts.*;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** The RPG interface replaces Minecraft's recipe hints and basic-control tutorial. */
@Mixin({RecipeToast.class,TutorialToast.class})
public abstract class VanillaTutorialToastMixin {
    @Inject(method="render",at=@At("HEAD"),cancellable=true)
    private void mirrorMoon$hide(GuiGraphics graphics,ToastComponent component,long elapsed,CallbackInfoReturnable<Toast.Visibility> result){
        if(Jx3Notifications.ready())result.setReturnValue(Toast.Visibility.HIDE);
    }
}
