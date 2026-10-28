package com.ultimate_kevin.mirror_moon_engine.mixin;

import com.ultimate_kevin.mirror_moon_engine.rpg.client.Jx3Notifications;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.toasts.SystemToast;
import net.minecraft.client.gui.components.toasts.Toast;
import net.minecraft.client.gui.components.toasts.ToastComponent;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import java.util.List;

/** Retains warning content and its native lifetime while replacing the artwork and font. */
@Mixin(SystemToast.class)
public abstract class SystemToastMixin {
    @Shadow @Final private SystemToast.SystemToastIds id;
    @Shadow private Component title;
    @Shadow private List<FormattedCharSequence> messageLines;
    @Shadow private long lastChanged;
    @Shadow private boolean changed;
    @Inject(method="width",at=@At("HEAD"),cancellable=true)
    private void mirrorMoon$width(CallbackInfoReturnable<Integer> result){if(Jx3Notifications.ready())result.setReturnValue(Jx3Notifications.toastWidth());}
    @Inject(method="height",at=@At("HEAD"),cancellable=true)
    private void mirrorMoon$height(CallbackInfoReturnable<Integer> result){if(Jx3Notifications.ready())result.setReturnValue(Jx3Notifications.toastHeight(messageLines));}
    @Inject(method="render",at=@At("HEAD"),cancellable=true)
    private void mirrorMoon$render(GuiGraphics graphics,ToastComponent component,long elapsed,CallbackInfoReturnable<Toast.Visibility> result){
        if(!Jx3Notifications.ready())return;
        if(changed){lastChanged=elapsed;changed=false;}
        Jx3Notifications.toast(graphics,title,messageLines);
        long duration=((SystemToastIdAccessor)(Object)id).mirrorMoon$displayTime();
        result.setReturnValue(elapsed-lastChanged<duration*component.getNotificationDisplayTimeMultiplier()?Toast.Visibility.SHOW:Toast.Visibility.HIDE);
    }
}
