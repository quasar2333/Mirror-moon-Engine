package com.ultimate_kevin.mirror_moon_engine.mixin;

import com.mojang.blaze3d.font.GlyphProvider;
import com.ultimate_kevin.mirror_moon_engine.rpg.client.font.Jx3FreeTypeGlyphProvider;
import net.minecraft.client.gui.font.providers.TrueTypeGlyphProviderDefinition;
import net.minecraft.server.packs.resources.ResourceManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import java.io.IOException;

@Mixin(TrueTypeGlyphProviderDefinition.class)
public abstract class OriginalTrueTypeProviderMixin {
    @Inject(method = "load", at = @At("HEAD"), cancellable = true)
    private void mirrorMoon$originalGlyphs(ResourceManager resources, CallbackInfoReturnable<GlyphProvider> callback) throws IOException {
        var definition = (TrueTypeGlyphProviderDefinition) (Object) this;
        // Other packs' fonts and explicitly customized skip lists retain their existing provider.
        if (!definition.skip().isEmpty()) return;
        var provider = Jx3FreeTypeGlyphProvider.load(resources, definition.location(), definition.size(), definition.oversample());
        if (provider != null) callback.setReturnValue(provider);
    }
}
