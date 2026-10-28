package com.ultimate_kevin.mirror_moon_engine;

import net.minecraftforge.fml.common.Mod;

@Mod(MirrorMoonEngine.MOD_ID)
public final class MirrorMoonEngine {
    public static final String MOD_ID = "mirror_moon_engine";
    public MirrorMoonEngine() {
        com.ultimate_kevin.mirror_moon_engine.rpg.runtime.RpgBagRegistry.register(net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext.get().getModEventBus());
        com.ultimate_kevin.mirror_moon_engine.rpg.network.RpgNetwork.register();
    }
}
