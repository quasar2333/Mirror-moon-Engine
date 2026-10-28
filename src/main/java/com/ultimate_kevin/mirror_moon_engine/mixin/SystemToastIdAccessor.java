package com.ultimate_kevin.mirror_moon_engine.mixin;

import net.minecraft.client.gui.components.toasts.SystemToast;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(SystemToast.SystemToastIds.class)
public interface SystemToastIdAccessor {
    @Accessor("displayTime") long mirrorMoon$displayTime();
}
