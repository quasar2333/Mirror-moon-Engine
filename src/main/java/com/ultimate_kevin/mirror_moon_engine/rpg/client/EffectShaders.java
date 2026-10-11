package com.ultimate_kevin.mirror_moon_engine.rpg.client;

import com.mojang.blaze3d.vertex.*;
import com.ultimate_kevin.mirror_moon_engine.MirrorMoonEngine;
import com.ultimate_kevin.mirror_moon_engine.rpg.model.SkillDefinition.Material;
import net.minecraft.client.renderer.*;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RegisterShadersEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import java.io.IOException;
import java.util.*;

/** Built-in GLSL examples, selectable in the editor; vanilla-compatible without an external shader pack. */
@net.minecraftforge.fml.common.Mod.EventBusSubscriber(modid=MirrorMoonEngine.MOD_ID,value=Dist.CLIENT,bus=net.minecraftforge.fml.common.Mod.EventBusSubscriber.Bus.MOD)
public final class EffectShaders extends RenderType {
    private static final Map<Material,ShaderInstance> SHADERS=new EnumMap<>(Material.class);
    private static final Map<Material,RenderType> TYPES=new EnumMap<>(Material.class);
    private static ShaderInstance jadeUi,glowShader,trailShader,trailGlowShader;
    private static RenderType trail,trailGlow;
    private static RenderType glow;
    private static RenderType ui;
    private EffectShaders(){super("mirror_effect",DefaultVertexFormat.POSITION_COLOR,VertexFormat.Mode.QUADS,256,false,false,()->{},()->{});}
    @SubscribeEvent public static void register(RegisterShadersEvent event)throws IOException {
        for(Material m:Material.values())event.registerShader(new ShaderInstance(event.getResourceProvider(),new ResourceLocation(MirrorMoonEngine.MOD_ID,"rpg_"+m.name().toLowerCase(Locale.ROOT)),DefaultVertexFormat.POSITION_COLOR_TEX),shader->SHADERS.put(m,shader));
        event.registerShader(new ShaderInstance(event.getResourceProvider(),new ResourceLocation(MirrorMoonEngine.MOD_ID,"rpg_glow"),DefaultVertexFormat.POSITION_COLOR_TEX),shader->glowShader=shader);
        event.registerShader(new ShaderInstance(event.getResourceProvider(),new ResourceLocation(MirrorMoonEngine.MOD_ID,"ui_jade"),DefaultVertexFormat.POSITION_COLOR),shader->jadeUi=shader);
        event.registerShader(new ShaderInstance(event.getResourceProvider(),new ResourceLocation(MirrorMoonEngine.MOD_ID,"rpg_trail"),DefaultVertexFormat.POSITION_COLOR_TEX),shader->trailShader=shader);
        event.registerShader(new ShaderInstance(event.getResourceProvider(),new ResourceLocation(MirrorMoonEngine.MOD_ID,"rpg_trail_glow"),DefaultVertexFormat.POSITION_COLOR_TEX),shader->trailGlowShader=shader);
    }
    public static boolean ready(){return SHADERS.size()==Material.values().length;}
    public static boolean uiReady(){return jadeUi!=null;}
    public static boolean trailReady(){return trailShader!=null&&trailGlowShader!=null;}
    public static RenderType trailType(boolean halo){
        if(halo){if(trailGlow==null)trailGlow=trailRenderType("mirror_trail_glow",true);return trailGlow;}
        if(trail==null)trail=trailRenderType("mirror_trail",false);return trail;
    }
    private static RenderType trailRenderType(String name,boolean halo){return create(name,DefaultVertexFormat.POSITION_COLOR_TEX,VertexFormat.Mode.QUADS,262144,false,true,
        CompositeState.builder().setShaderState(new ShaderStateShard(()->halo?trailGlowShader:trailShader))
            .setTransparencyState(halo?LIGHTNING_TRANSPARENCY:TRANSLUCENT_TRANSPARENCY).setCullState(NO_CULL)
            .setDepthTestState(LEQUAL_DEPTH_TEST).setWriteMaskState(COLOR_WRITE).createCompositeState(false));}
    public static RenderType uiType(){
        if(jadeUi==null)return RenderType.gui();
        if(ui==null)ui=create("mirror_ui_jade",DefaultVertexFormat.POSITION_COLOR,VertexFormat.Mode.QUADS,262144,false,false,
            CompositeState.builder().setShaderState(new ShaderStateShard(()->jadeUi)).setTransparencyState(TRANSLUCENT_TRANSPARENCY).setCullState(NO_CULL).setDepthTestState(LEQUAL_DEPTH_TEST).setWriteMaskState(COLOR_WRITE).createCompositeState(false));
        return ui;
    }
    public static RenderType glowType(){if(glow==null)glow=create("mirror_glow",DefaultVertexFormat.POSITION_COLOR_TEX,VertexFormat.Mode.QUADS,262144,false,true,CompositeState.builder().setShaderState(new ShaderStateShard(()->glowShader==null?GameRenderer.getPositionColorShader():glowShader)).setTransparencyState(LIGHTNING_TRANSPARENCY).setCullState(NO_CULL).setDepthTestState(LEQUAL_DEPTH_TEST).setWriteMaskState(COLOR_WRITE).createCompositeState(false));return glow;}
    public static RenderType type(Material m){
        return TYPES.computeIfAbsent(m,k->create("mirror_"+k.name(),DefaultVertexFormat.POSITION_COLOR_TEX,VertexFormat.Mode.QUADS,262144,false,true,
            CompositeState.builder().setShaderState(new ShaderStateShard(()->SHADERS.getOrDefault(k,GameRenderer.getPositionColorShader()))).setTransparencyState(TRANSLUCENT_TRANSPARENCY).setCullState(NO_CULL).setDepthTestState(LEQUAL_DEPTH_TEST).setWriteMaskState(COLOR_WRITE).createCompositeState(false)));
    }
}
