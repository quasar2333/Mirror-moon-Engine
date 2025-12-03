package com.ultimate_kevin.mirror_moon_engine.mixin;

import com.ultimate_kevin.mirror_moon_engine.api.BuiltChunkAccessor;
import com.ultimate_kevin.mirror_moon_engine.api.ChunkDataAccessor;
import com.ultimate_kevin.mirror_moon_engine.api.MinecraftClientAccessor;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.chunk.ChunkBuilder;
import net.minecraft.client.render.chunk.ChunkOcclusionData;
import net.minecraft.util.math.Direction;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ChunkBuilder.BuiltChunk.class)
public class ChunkDataMixin  implements BuiltChunkAccessor {
    @Shadow
    private boolean needsImportantRebuild;

    public void setNeedsImportantRebuild(boolean needsImportantRebuild) {
        this.needsImportantRebuild = needsImportantRebuild;
    }



}
