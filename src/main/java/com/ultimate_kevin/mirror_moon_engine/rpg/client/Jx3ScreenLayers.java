package com.ultimate_kevin.mirror_moon_engine.rpg.client;

import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import org.joml.Matrix3f;
import org.joml.Matrix4f;
import org.lwjgl.opengl.GL11;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/** Original Normal -> Topmost -> Topmost1 -> Topmost2 ordering inside Minecraft's screen pass. */
public final class Jx3ScreenLayers {
    private record Window(int layer,GuiGraphics graphics,Matrix4f pose,Matrix3f normal,Runnable paint) {}
    private static final List<Window> windows=new ArrayList<>();
    private static Screen owner;
    private static boolean painting;
    private Jx3ScreenLayers() {}

    static Jx3Layout source(Screen screen){
        if(screen instanceof Jx3DesktopScreen<?> desktop)return source(desktop.front());
        if(screen instanceof Jx3OriginalPanelScreen panel)return panel.original;
        if(screen instanceof Jx3BackpackScreen<?> bag)return bag.originalWindow();
        if(screen instanceof Jx3CharacterScreen)return Jx3UiSkin.layout("character");
        if(screen instanceof Jx3SkillScreen)return Jx3UiSkin.layout("skills");
        if(screen instanceof Jx3MiddleMapScreen)return Jx3UiSkin.layout("middle_map");
        if(screen instanceof Jx3BookReaderScreen)return Jx3UiSkin.layout("reader");
        if(screen instanceof Jx3ChatScreen)return Jx3UiSkin.layout("chat");
        return null;
    }
    static int layer(Screen screen){
        var original=source(screen);
        return original==null?-1:layer(original);
    }
    private static int layer(Jx3Layout original){
        return switch(original.value(original.root(),"._Parent","")){case "Topmost"->0;case "Topmost1"->1;case "Topmost2"->2;default->-1;};
    }
    static boolean promotesCast(Screen screen){
        var mc=Minecraft.getInstance();
        if(screen==null||screen instanceof Jx3HudLayoutScreen||screen instanceof HudLayoutScreen
                ||mc.player==null||mc.level==null||mc.options.hideGui||mc.getOverlay()!=null||!RpgClient.ready||!RpgClient.connected()
                ||!Jx3UiSkin.hudReady()||!HudSettings.get().parts.get(com.ultimate_kevin.mirror_moon_engine.rpg.model.HudLayout.Part.CAST).visible)return false;
        var cast=RpgClient.state.getAsJsonObject("cast");var original=Jx3UiSkin.layout("cast");var window=source(screen instanceof Jx3DesktopScreen<?> desktop?desktop.openWindows().stream().filter(w->layer(w)<0).findFirst().orElse(null):screen);
        if(cast==null||!cast.has("total")||cast.get("total").getAsDouble()<=0||original==null||window==null)return false;
        String parent=window.value(window.root(),"._Parent","");
        return original.value(original.root(),"._Parent","").equals("Topmost")&&(parent.startsWith("Normal")||parent.startsWith("Lowest"));
    }
    public static void begin(Screen screen){windows.clear();painting=false;owner=screen instanceof Jx3DesktopScreen<?>||promotesCast(screen)?screen:null;}
    static boolean defer(GuiGraphics graphics,Jx3Layout source,Runnable paint){
        if(owner==null||painting||Minecraft.getInstance().screen!=owner||source==null)return false;
        int layer=layer(source);
        if(layer<0)return false;
        windows.add(new Window(layer,graphics,new Matrix4f(graphics.pose().last().pose()),new Matrix3f(graphics.pose().last().normal()),paint));
        return true;
    }
    static void nextLayer(GuiGraphics graphics){
        graphics.flush();
        // Local Minecraft item/entity Z values are meaningful only inside their source window.
        // Preserve scene color, discard its GUI depth before the next original window layer.
        boolean write=GL11.glGetBoolean(GL11.GL_DEPTH_WRITEMASK),scissor=GL11.glIsEnabled(GL11.GL_SCISSOR_TEST);
        RenderSystem.depthMask(true);if(scissor)GL11.glDisable(GL11.GL_SCISSOR_TEST);
        try{RenderSystem.clear(GL11.GL_DEPTH_BUFFER_BIT,Minecraft.ON_OSX);}
        finally{RenderSystem.depthMask(write);if(scissor)GL11.glEnable(GL11.GL_SCISSOR_TEST);}
    }
    public static void finish(GuiGraphics output,Screen screen){
        if(owner!=screen)return;
        painting=true;
        try{
            nextLayer(output);if(promotesCast(screen))Jx3Hud.renderScreenCast(output);
            windows.sort(Comparator.comparingInt(Window::layer));
            for(var window:windows){
                var graphics=window.graphics();nextLayer(graphics);graphics.pose().pushPose();
                graphics.pose().last().pose().set(window.pose());graphics.pose().last().normal().set(window.normal());
                try{window.paint().run();}finally{graphics.flush();graphics.pose().popPose();}
            }
        }finally{windows.clear();owner=null;painting=false;}
    }
}
