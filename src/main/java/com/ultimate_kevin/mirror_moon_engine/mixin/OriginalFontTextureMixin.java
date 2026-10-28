package com.ultimate_kevin.mirror_moon_engine.mixin;

import com.mojang.blaze3d.font.SheetGlyphInfo;
import com.ultimate_kevin.mirror_moon_engine.rpg.client.font.Jx3FreeTypeGlyphProvider;
import net.minecraft.client.gui.font.FontTexture;
import net.minecraft.client.gui.font.glyphs.BakedGlyph;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Give verified original grayscale glyphs an atlas-position-independent draw path. */
@Mixin(FontTexture.class)
public abstract class OriginalFontTextureMixin {
    @Inject(method="add",at=@At("RETURN"),cancellable=true)
    private void mirrorMoon$originalGlyph(SheetGlyphInfo glyph,CallbackInfoReturnable<BakedGlyph> callback){
        if(callback.getReturnValue()!=null&&glyph instanceof Jx3FreeTypeGlyphProvider.OriginalSheet original)
            callback.setReturnValue(new com.ultimate_kevin.mirror_moon_engine.rpg.client.font.Jx3BakedGlyph(callback.getReturnValue(),original));
    }
}
