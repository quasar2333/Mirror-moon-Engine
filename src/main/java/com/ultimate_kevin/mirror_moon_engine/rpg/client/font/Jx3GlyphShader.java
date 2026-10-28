package com.ultimate_kevin.mirror_moon_engine.rpg.client.font;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.ultimate_kevin.mirror_moon_engine.MirrorMoonEngine;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.font.GlyphRenderTypes;
import net.minecraft.client.gui.font.glyphs.BakedGlyph;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RegisterShadersEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import java.io.IOException;
import java.util.IdentityHashMap;
import java.util.Map;

/** Delegates texture, depth, lightmap, fog and blend states; changes glyph sampling only. */
@net.minecraftforge.fml.common.Mod.EventBusSubscriber(modid=MirrorMoonEngine.MOD_ID,value=Dist.CLIENT,bus=net.minecraftforge.fml.common.Mod.EventBusSubscriber.Bus.MOD)
public final class Jx3GlyphShader extends RenderType {
    private static ShaderInstance shader;
    private static final Map<RenderType,RenderType> TYPES=new IdentityHashMap<>();
    private Jx3GlyphShader(RenderType original){
        super("jx3_original_glyph",original.format(),original.mode(),original.bufferSize(),original.affectsCrumbling(),true,
                ()->{original.setupRenderState();RenderSystem.setShader(()->shader);},original::clearRenderState);
    }
    @SubscribeEvent public static void register(RegisterShadersEvent event)throws IOException{
        TYPES.clear();event.registerShader(new ShaderInstance(event.getResourceProvider(),new ResourceLocation(MirrorMoonEngine.MOD_ID,"jx3_glyph"),
                DefaultVertexFormat.POSITION_COLOR_TEX_LIGHTMAP),value->shader=value);
    }
    private static RenderType wrap(RenderType original){return TYPES.computeIfAbsent(original,Jx3GlyphShader::new);}
    static GlyphRenderTypes types(BakedGlyph original){
        return new GlyphRenderTypes(wrap(original.renderType(Font.DisplayMode.NORMAL)),wrap(original.renderType(Font.DisplayMode.SEE_THROUGH)),
                wrap(original.renderType(Font.DisplayMode.POLYGON_OFFSET)));
    }
}
