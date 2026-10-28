package com.ultimate_kevin.mirror_moon_engine.rpg.client;

import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.systems.RenderSystem;
import com.ultimate_kevin.mirror_moon_engine.rpg.model.SkillCodec;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.ResourceLocation;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL13;
import java.nio.file.Files;
import java.util.LinkedHashMap;
import java.util.function.Consumer;

/** Read actual loaded marker pixels before changing the production renderer. */
public final class Jx3MapMarkerValidation {
    private static boolean opened,captured;
    private static void capture()throws Exception{
        var mc=Minecraft.getInstance();var root=mc.gameDirectory.toPath().getParent().resolve("build/ui-port/map-marker-probe");Files.createDirectories(root);
        var sprite=Jx3UiSkin.sprite("minimap/self");var id=new ResourceLocation(sprite.texture);
        var resource=mc.getResourceManager().getResourceOrThrow(id);
        try(var in=resource.open()){Files.write(root.resolve("loaded-source.png"),in.readAllBytes());}
        int active=GL11.glGetInteger(GL13.GL_ACTIVE_TEXTURE);RenderSystem.activeTexture(GL13.GL_TEXTURE0);
        int previous=GL11.glGetInteger(GL11.GL_TEXTURE_BINDING_2D);
        var data=new LinkedHashMap<String,Object>();data.put("sprite",sprite);data.put("pack",resource.sourcePackId());
        try{
            int texture=mc.getTextureManager().getTexture(id).getId();RenderSystem.bindTexture(texture);
            int width=GL11.glGetTexLevelParameteri(GL11.GL_TEXTURE_2D,0,GL11.GL_TEXTURE_WIDTH),height=GL11.glGetTexLevelParameteri(GL11.GL_TEXTURE_2D,0,GL11.GL_TEXTURE_HEIGHT);
            data.put("gpuWidth",width);data.put("gpuHeight",height);data.put("gpuInternalFormat",GL11.glGetTexLevelParameteri(GL11.GL_TEXTURE_2D,0,GL11.GL_TEXTURE_INTERNAL_FORMAT));
            try(var pixels=new NativeImage(width,height,true)){pixels.downloadTexture(0,false);pixels.writeToFile(root.resolve("loaded-gpu.png"));}
        }finally{RenderSystem.bindTexture(previous);RenderSystem.activeTexture(active);}
        Files.writeString(root.resolve("metrics.json"),SkillCodec.GSON.toJson(data));
    }
    private static final class Probe extends net.minecraft.client.gui.screens.Screen {
        Probe(){super(net.minecraft.network.chat.Component.literal("Map marker source probe"));}
        @Override public boolean isPauseScreen(){return false;}
        @Override public void render(net.minecraft.client.gui.GuiGraphics g,int x,int y,float partial){
            g.pose().pushPose();float scale=(float)(1/Minecraft.getInstance().getWindow().getGuiScale());g.pose().scale(scale,scale,1);g.setColor(1,1,1,1);
            g.fill(0,0,1800,1000,0xFF234567);g.flush();
            Jx3UiSkin.draw(g,"minimap/self",40,50,173,138);
            Jx3MaskedSprite.draw(g,"minimap/self",280,50,173,138,Jx3MaskedSprite.bounds(g,245,0,250,250));
            g.pose().pushPose();g.pose().translate(650,150,0);g.pose().mulPose(new org.joml.Quaternionf().rotationZ((float)Math.PI/2));
            Jx3UiSkin.draw(g,"minimap/self",-86,-69,173,138);g.pose().popPose();
            Jx3OriginalImage.draw(g,"minimap/self",0,255,800,50,173,138,1);
            g.flush();g.pose().popPose();
        }
    }
    public static boolean tick(int tick,Consumer<String> shot)throws Exception{
        var mc=Minecraft.getInstance();if(tick>300)throw new IllegalStateException("Marker probe timed out");
        if(tick>=10&&!opened){opened=true;Jx3MiddleMapScreen.open();}
        if(tick>=45&&!captured&&mc.screen instanceof Jx3DesktopScreen<?>){capture();captured=true;shot.accept("jx3-map-marker-probe.png");}
        if(tick==65&&captured){mc.screen.onClose();mc.setScreen(new Probe());}
        if(tick==85)shot.accept("jx3-map-marker-paths.png");
        if(tick>=105&&captured){mc.screen.onClose();Files.writeString(mc.gameDirectory.toPath().getParent().resolve("build/jx3-map-marker-client-result.txt"),"PASS\nLoaded source/GPU atlas and four drawing paths captured for diagnosis only; no visual acceptance.\n");return true;}
        return false;
    }
}
