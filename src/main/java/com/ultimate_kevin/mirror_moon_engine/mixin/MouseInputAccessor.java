package com.ultimate_kevin.mirror_moon_engine.mixin;

import net.minecraft.client.MouseHandler;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

/** Allows the opt-in client fixture to exercise the normal GLFW input callback. */
@Mixin(MouseHandler.class)
public interface MouseInputAccessor {
    @Invoker("onMove") void mirrorMoon$onMove(long window,double x,double y);
    @Invoker("onScroll") void mirrorMoon$onScroll(long window,double x,double y);
    @Invoker("onPress") void mirrorMoon$onPress(long window,int button,int action,int modifiers);
}
