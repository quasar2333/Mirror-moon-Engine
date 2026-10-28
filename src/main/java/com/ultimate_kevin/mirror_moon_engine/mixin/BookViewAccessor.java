package com.ultimate_kevin.mirror_moon_engine.mixin;

import net.minecraft.client.gui.screens.inventory.BookViewScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(BookViewScreen.class)
public interface BookViewAccessor {
    @Accessor("bookAccess") BookViewScreen.BookAccess mirrorMoon$bookAccess();
    @Accessor("currentPage") int mirrorMoon$currentPage();
}
