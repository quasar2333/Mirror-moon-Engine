package com.ultimate_kevin.mirror_moon_engine.validation;

/** Separate opt-in test mod; the normal release jar is installed unchanged. */
@net.minecraftforge.fml.common.Mod("mirror_moon_jx3_validation")
public final class Jx3ValidationBootstrap {
    public Jx3ValidationBootstrap() {
        net.minecraftforge.fml.DistExecutor.unsafeRunWhenOn(net.minecraftforge.api.distmarker.Dist.CLIENT,
                () -> () -> {
                    net.minecraftforge.common.MinecraftForge.EVENT_BUS.register(InstalledJx3Capture.class);
                    net.minecraftforge.common.MinecraftForge.EVENT_BUS.register(Jx3NetworkClientValidation.class);
                    net.minecraftforge.common.MinecraftForge.EVENT_BUS.register(Jx3ChatValidation.class);
                    net.minecraftforge.common.MinecraftForge.EVENT_BUS.register(Jx3MeshValidation.class);
                });
        net.minecraftforge.fml.DistExecutor.unsafeRunWhenOn(net.minecraftforge.api.distmarker.Dist.DEDICATED_SERVER,
                () -> () -> net.minecraftforge.common.MinecraftForge.EVENT_BUS.register(Jx3NetworkServerValidation.class));
    }
}
