package com.ultimate_kevin.mirror_moon_engine.rpg.client;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.*;
import com.ultimate_kevin.mirror_moon_engine.MirrorMoonEngine;
import com.ultimate_kevin.mirror_moon_engine.rpg.model.Jx3ParticleMaterials;
import com.ultimate_kevin.mirror_moon_engine.rpg.model.Jx3SelectionCurves;
import com.ultimate_kevin.mirror_moon_engine.rpg.model.UiSkinDefinition;
import net.minecraft.client.renderer.*;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RegisterShadersEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import org.lwjgl.opengl.GL11;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Two original colour/mask layers with the verified selection-size samples.
 * This adapter implements this billboard profile, not all original PSS shaders.
 */
@net.minecraftforge.fml.common.Mod.EventBusSubscriber(modid=MirrorMoonEngine.MOD_ID,bus=net.minecraftforge.fml.common.Mod.EventBusSubscriber.Bus.MOD,value=Dist.CLIENT)
public final class Jx3SelectionRenderer extends RenderType {
    private static ShaderInstance shader;
    private static final Map<String,RenderType> TYPES=new HashMap<>();
    private static final TransparencyStateShard PREMULTIPLIED=new TransparencyStateShard("jx3_selection_alpha",()->{
        RenderSystem.enableBlend();RenderSystem.blendFunc(GL11.GL_ONE,GL11.GL_ONE_MINUS_SRC_ALPHA);
    },()->{RenderSystem.disableBlend();RenderSystem.defaultBlendFunc();});
    private static long renderedLayers;
    private static float lastWidth;
    private Jx3SelectionRenderer(){super("jx3_selection",DefaultVertexFormat.POSITION_COLOR_TEX,VertexFormat.Mode.QUADS,256,false,true,()->{},()->{});}
    @SubscribeEvent public static void register(RegisterShadersEvent event)throws java.io.IOException {
        TYPES.clear();
        event.registerShader(new ShaderInstance(event.getResourceProvider(),new ResourceLocation(MirrorMoonEngine.MOD_ID,"jx3_selection_layer"),DefaultVertexFormat.POSITION_COLOR_TEX),value->shader=value);
    }
    public static boolean ready(){return shader!=null&&Jx3UiSkin.has("world/target_mask")&&Jx3UiSkin.selectionCurves().size()==2&&Jx3UiSkin.particleMaterials("target/brackets").size()==2;}
    static long renderedLayers(){return renderedLayers;}
    static float lastWidth(){return lastWidth;}
    private static float parameter(Jx3ParticleMaterials.Material material,String name,float fallback){
        return material.parameters.stream().filter(p->p.name().equals(name)&&!p.values().isEmpty()).map(p->p.values().get(0)).findFirst().orElse(fallback);
    }
    private static RenderType type(UiSkinDefinition.Sprite color,UiSkinDefinition.Sprite mask,boolean depth){
        String key=color.texture+'|'+mask.texture+'|'+depth;
        return TYPES.computeIfAbsent(key,ignored->create("jx3_selection_layer",DefaultVertexFormat.POSITION_COLOR_TEX,VertexFormat.Mode.QUADS,256,false,true,
                CompositeState.builder().setShaderState(new ShaderStateShard(()->shader))
                        .setTextureState(MultiTextureStateShard.builder().add(new ResourceLocation(color.texture),true,false).add(new ResourceLocation(mask.texture),true,false).build())
                        .setTransparencyState(PREMULTIPLIED).setDepthTestState(depth?LEQUAL_DEPTH_TEST:NO_DEPTH_TEST)
                        .setWriteMaskState(COLOR_WRITE).setCullState(NO_CULL).createCompositeState(false)));
    }
    public static void draw(PoseStack pose,MultiBufferSource.BufferSource buffers,UiSkinDefinition.Sprite sprite,float half,double seconds){
        var mask=Jx3UiSkin.sprite("world/target_mask");
        var materials=Jx3UiSkin.particleMaterials("target/brackets");
        List<Jx3SelectionCurves.Layer> layers=Jx3UiSkin.selectionCurves();
        for(int index=0;index<layers.size();index++){
            var layer=layers.get(index);var material=materials.get(index);var size=layer.sizeAt(seconds);
            float width=half*size.x(),height=half*size.y();lastWidth=width;
            shader.getUniform("ColorBounds").set(sprite.u/(float)sprite.textureWidth,sprite.v/(float)sprite.textureHeight,sprite.width/(float)sprite.textureWidth,sprite.height/(float)sprite.textureHeight);
            shader.getUniform("MaskBounds").set(mask.u/(float)mask.textureWidth,mask.v/(float)mask.textureHeight,mask.width/(float)mask.textureWidth,mask.height/(float)mask.textureHeight);
            shader.getUniform("MaskRotation").set(parameter(material,"通道UV旋转",0));
            shader.getUniform("Brightness").set(parameter(material,"亮度",1));
            var type=type(sprite,mask,parameter(material,"关闭深度<-->开启深度",0)>0);
            var vertices=buffers.getBuffer(type);var color=layer.color();
            float u0=sprite.u/(float)sprite.textureWidth,v0=sprite.v/(float)sprite.textureHeight;
            float u1=(sprite.u+sprite.width)/(float)sprite.textureWidth,v1=(sprite.v+sprite.height)/(float)sprite.textureHeight;
            vertex(pose,vertices,-width,-height,u1,v1,color);vertex(pose,vertices,-width,height,u1,v0,color);
            vertex(pose,vertices,width,height,u0,v0,color);vertex(pose,vertices,width,-height,u0,v1,color);
            // Flush each original layer before updating its material uniforms.
            buffers.endBatch(type);renderedLayers++;
        }
    }
    private static void vertex(PoseStack pose,VertexConsumer vertices,float x,float y,float u,float v,Jx3SelectionCurves.Color color){
        vertices.vertex(pose.last().pose(),x,y,0).color(color.red(),color.green(),color.blue(),color.alpha()).uv(u,v).endVertex();
    }
}
