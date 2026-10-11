package com.ultimate_kevin.mirror_moon_engine;

import net.minecraftforge.fml.common.Mod;

@Mod(MirrorMoonEngine.MOD_ID)
public final class MirrorMoonEngine {
    public static final String MOD_ID = "mirror_moon_engine";
    public MirrorMoonEngine() { com.ultimate_kevin.mirror_moon_engine.rpg.network.RpgNetwork.register(); }
}
