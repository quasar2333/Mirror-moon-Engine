package com.ultimate_kevin.mirror_moon_engine.mixin;

import net.minecraft.world.inventory.Slot;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.gen.Accessor;

/** Screen coordinates only: container indices, contents and server transactions stay native. */
@Mixin(Slot.class)
public interface InventorySlotAccessor {
    @Mutable @Accessor("x") void mirrorMoon$setX(int x);
    @Mutable @Accessor("y") void mirrorMoon$setY(int y);
}
