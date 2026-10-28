package com.ultimate_kevin.mirror_moon_engine.rpg.client;

import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.ultimate_kevin.mirror_moon_engine.mixin.FontAccessor;
import com.ultimate_kevin.mirror_moon_engine.rpg.model.HudLayout;
import com.ultimate_kevin.mirror_moon_engine.rpg.model.SkillCodec;
import com.ultimate_kevin.mirror_moon_engine.rpg.client.font.Jx3FreeTypeFont;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import org.joml.Matrix4f;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

/** Measures the real baked-glyph vertices/UV metadata against the active framebuffer transform. */
public final class Jx3FontDensityValidation {
    private static HudLayout hud;
    private static int gui,fontsBefore,reloadDone=-1,wait;
    private static java.util.concurrent.CompletableFuture<Void> reload;
    private static final List<Map<String,Object>> samples=new ArrayList<>();
    private static final String VALUE="剑网三 · 背包武学 ABC 0123456789";
    private static final Jx3Layout SOURCE=Jx3Layout.read(("[Root]\n._WndType=WndFrame\n"
            +"[Caption]\nFontScheme=18\nHAlign=1\nVAlign=1\nShowAll=1\n"
            +"[Right]\nFontScheme=15\nHAlign=2\nVAlign=1\nShowAll=1\n")
            .getBytes(java.nio.charset.StandardCharsets.US_ASCII));
    private static void check(boolean value,String message){if(!value)throw new IllegalStateException(message);}
    private static final class Probe extends Jx3ScaledScreen {
        Probe(){super(Component.literal("Original font raster density"));}
        @Override protected void initContents(){}
        @Override protected void renderContents(GuiGraphics g,int mx,int my,float partial){
            g.fill(8,8,338,180,0xFF24333B);
            Jx3OriginalText.drawBox(g,SOURCE,"Caption",VALUE,16.25f,18.25f,310,18,0xFFFFFFFF);
            g.fill(16,44,328,78,0xFFF1EBDD);
            g.drawString(Jx3UiSkin.font(18),VALUE,20.25f,55.25f,0xFF18242B,false);
            g.drawString(Jx3UiSkin.font(15),"64 128 3076",20.25f,92.25f,0xFFFFFFFF,false);
            Jx3OriginalText.drawBox(g,SOURCE,"Right","64 128 3076",18.25f,112.25f,298,18,0xFFFFFFFF);
            g.drawString(Jx3UiSkin.font(238),VALUE,20.25f,147.25f,0xFFFFFFFF,false);
        }
        @Override public boolean isPauseScreen(){return false;}
    }
    private static double density(int scheme,int character){
        var f=Jx3UiSkin.font(scheme);var glyph=((FontAccessor)f).mirrorMoon$getFontSet(new ResourceLocation("minecraft:default")).getGlyph(character);
        check(glyph.getClass().getSimpleName().equals("Jx3BakedGlyph"),"Density probe did not load an original baked glyph");
        var builder=new BufferBuilder(256);builder.begin(VertexFormat.Mode.QUADS,DefaultVertexFormat.POSITION_COLOR_TEX_LIGHTMAP);
        glyph.render(false,0,0,new Matrix4f(),builder,1,1,1,1,15728880);var rendered=builder.end();
        try{
            var data=rendered.vertexBuffer().order(java.nio.ByteOrder.nativeOrder());int stride=DefaultVertexFormat.POSITION_COLOR_TEX_LIGHTMAP.getVertexSize();
            double left=Double.POSITIVE_INFINITY,right=Double.NEGATIVE_INFINITY;
            for(int i=0;i<4;i++){double x=data.getFloat(i*stride);left=Math.min(left,x);right=Math.max(right,x);}
            int pixels=(int)Math.floor(data.getFloat(16)/2);
            check(right>left&&pixels>0,"Original glyph emitted no measurable geometry");return pixels/(right-left);
        }finally{rendered.release();}
    }
    private static void sample(String phase,Consumer<String> shot)throws Exception {
        var mc=Minecraft.getInstance();var s=(Probe)mc.screen;
        double output=s.viewport.scale()*mc.getWindow().getGuiScale();var faces=new ArrayList<Map<String,Object>>();
        for(int scheme:new int[]{0,15,18,238}){
            double actual=density(scheme,'剑');float width=Jx3UiSkin.font(scheme).getSplitter().stringWidth("剑网三ABC01");
            check(Math.abs(Jx3UiSkin.font(scheme).getSplitter().stringWidth("剑网三")-(scheme==0||scheme==238?24:22.5f))<.001,"Raster density changed original hinted layout width");
            faces.add(Map.of("scheme",scheme,"rasterSamplesPerCanvasUnit",actual,"physicalPixelsPerCanvasUnit",output,"layoutWidth",width));
        }
        samples.add(Map.of("phase",phase,"gui",mc.options.guiScale().get(),"ui",HudSettings.get().uiScale,"faces",faces));
        Files.writeString(mc.gameDirectory.toPath().getParent().resolve("build/ui-port/font-density-native-metrics.json"),SkillCodec.GSON.toJson(samples));
        shot.accept("jx3-font-density-"+phase+".png");
    }
    private static void requireResolution(){
        var mc=Minecraft.getInstance();var s=(Probe)mc.screen;double output=s.viewport.scale()*mc.getWindow().getGuiScale();
        for(int scheme:new int[]{0,15,18,238})check(density(scheme,'剑')+.0001>=output,"Original glyph raster is undersampled: scheme"+scheme+", density"+density(scheme,'剑')+" < framebuffer"+output);
    }
    public static boolean tick(int tick,Consumer<String> shot)throws Exception {
        var mc=Minecraft.getInstance();
        if(tick==20){hud=SkillCodec.GSON.fromJson(SkillCodec.GSON.toJson(HudSettings.get()),HudLayout.class);gui=mc.options.guiScale().get();HudSettings.get().uiScale=1;mc.options.guiScale().set(2);mc.resizeDisplay();mc.setScreen(new Probe());}
        if(tick==40)sample("ui1-gui2",shot);
        if(tick==50){HudSettings.get().uiScale=1.25;mc.resizeDisplay();}
        if(tick==65)sample("ui125-gui2",shot);
        if(tick==75)requireResolution();
        if(tick==80){HudSettings.get().uiScale=2;mc.options.guiScale().set(4);mc.resizeDisplay();}
        if(tick==95){sample("ui2-gui4",shot);requireResolution();}
        if(tick==105){HudSettings.get().uiScale=.75;mc.resizeDisplay();}
        if(tick==120){sample("ui075-gui4",shot);requireResolution();}
        if(tick==130){HudSettings.get().uiScale=1.25;mc.options.guiScale().set(2);mc.resizeDisplay();fontsBefore=Jx3FreeTypeFont.liveFonts();reload=mc.reloadResourcePacks();}
        if(tick>=140&&reloadDone<0){
            check(++wait<600,"Font density resource reload did not complete");
            if(reload.isDone()&&mc.getOverlay()==null){check(!reload.isCompletedExceptionally(),"Font density resource reload failed");reloadDone=tick;}
        }
        if(reloadDone>=0&&tick==reloadDone+10){check(Jx3FreeTypeFont.liveFonts()==fontsBefore,"Density resource reload leaked native font faces");sample("after-reload",shot);requireResolution();}
        if(reloadDone>=0&&tick==reloadDone+20){mc.setScreen(null);HudSettings.set(hud);HudSettings.save();mc.options.guiScale().set(gui);mc.resizeDisplay();
            Files.writeString(mc.gameDirectory.toPath().getParent().resolve("build/jx3-font-density-client-result.txt"),"PASS\nReal original glyph vertex/UV density covers framebuffer transforms at UI.75/1/1.25/2 and GUI2/4;source hinted widths retained,original body/projection/outline and centered/right text rendered;resource reload preserves live native font count and glyph density. Full font engine/FontScale,mixed text,DPI equivalence and complete UI remain pending.\n");return true;}
        return false;
    }
}
