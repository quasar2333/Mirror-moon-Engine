package com.ultimate_kevin.mirror_moon_engine.rpg.client;

import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.ultimate_kevin.mirror_moon_engine.MirrorMoonEngine;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RegisterShadersEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import java.io.IOException;

@net.minecraftforge.fml.common.Mod.EventBusSubscriber(modid=MirrorMoonEngine.MOD_ID,value=Dist.CLIENT,bus=net.minecraftforge.fml.common.Mod.EventBusSubscriber.Bus.MOD)
public final class Jx3ImageShader {
    static final int QUADS = 16, STRIDE = 8;
    static ShaderInstance shader;
    private Jx3ImageShader() {}

    @SubscribeEvent public static void register(RegisterShadersEvent event) throws IOException {
        event.registerShader(new ShaderInstance(event.getResourceProvider(),
                new ResourceLocation(MirrorMoonEngine.MOD_ID, "jx3_image"),
                DefaultVertexFormat.POSITION_COLOR_TEX), value -> shader = value);
    }
}
