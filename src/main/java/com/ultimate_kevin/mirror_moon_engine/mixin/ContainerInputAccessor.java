package com.ultimate_kevin.mirror_moon_engine.mixin;

import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** Stops the native collect-all gesture only when the imported backpack requests it. */
@Mixin(AbstractContainerScreen.class)
public interface ContainerInputAccessor {
    @Accessor("lastClickTime") void mirrorMoon$setLastClickTime(long time);
    @Accessor("skipNextRelease") void mirrorMoon$setSkipNextRelease(boolean skip);
    @Accessor("isQuickCrafting") void mirrorMoon$setQuickCrafting(boolean crafting);
    @Accessor("isQuickCrafting") boolean mirrorMoon$isQuickCrafting();
}
