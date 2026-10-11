package com.ultimate_kevin.mirror_moon_engine.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraftforge.client.settings.KeyMappingLookup;
import net.minecraft.client.KeyMapping;

/** Routes a shared mouse binding without executing an extra gameplay action. */
@Mixin(KeyMapping.class)
public interface KeyBindingAccessor {
    @Accessor("MAP")
    static KeyMappingLookup mirrorMoon$getKeyToBindings() {
        throw new AssertionError();
    }

}
