package com.ultimate_kevin.mirror_moon_engine.api;

import net.minecraft.client.render.chunk.ChunkOcclusionData;

public abstract interface BuiltChunkAccessor {
     void setNeedsImportantRebuild(boolean bool);
}