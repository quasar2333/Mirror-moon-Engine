package com.ultimate_kevin.mirror_moon_engine.mixin;

import net.minecraft.client.KeyboardHandler;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

/** Opt-in native fixture uses the same callback as actual keyboard input. */
@Mixin(KeyboardHandler.class)
public interface KeyboardInputAccessor {
    @Invoker("keyPress") void mirrorMoon$keyPress(long window, int key, int scan, int action, int modifiers);
    @Invoker("charTyped") void mirrorMoon$charTyped(long window, int character, int modifiers);
}
