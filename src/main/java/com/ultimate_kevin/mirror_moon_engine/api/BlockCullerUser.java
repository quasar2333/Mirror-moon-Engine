package com.ultimate_kevin.mirror_moon_engine.api;

import net.minecraft.util.math.BlockPos;

import java.util.List;

public interface BlockCullerUser {
    List<BlockPos> getCulledBlocks();
    void resetCulledBlocks();
}
