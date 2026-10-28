package com.ultimate_kevin.mirror_moon_engine.rpg.client;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.GraphicsStatus;
import java.util.List;

/** VideoSettingPanel's original custom-preset cards over real renderer options. */
public final class Jx3GraphicsSettingsScreen extends Jx3OriginalPanelScreen {
    private boolean fullscreen,vsync;
    private int distance,fps;
    private GraphicsStatus quality;
    public Jx3GraphicsSettingsScreen(Screen parent){super("video","画面设置",parent);var o=net.minecraft.client.Minecraft.getInstance().options;fullscreen=o.fullscreen().get();vsync=o.enableVsync().get();distance=o.renderDistance().get();fps=o.framerateLimit().get();quality=o.graphicsMode().get();}
    @Override protected void initContents(){
        center();left=Math.max(0,width-half(original.width()+35));
        button("Btn_Apply","应用",this::apply);button("Btn_Close","",this::onClose);
        button("Btn_Recommended","推荐",()->{distance=12;fps=120;quality=GraphicsStatus.FANCY;vsync=true;rebuildWidgets();});
        var actions=List.<Runnable>of(()->fullscreen=!fullscreen,()->vsync=!vsync,()->distance=distance>=24?8:distance+4,
                ()->fps=fps>=240?60:fps+60,()->quality=quality==GraphicsStatus.FAST?GraphicsStatus.FANCY:GraphicsStatus.FAST);
        for(int i=0;i<actions.size();i++){int index=i;addRenderableWidget(new Jx3OriginalButton(left+half(20),top+half(125)+i*half(75),half(288),half(65),"video/image_btnnew_noma","",()->{actions.get(index).run();rebuildWidgets();}));}
    }
    private void apply(){var o=minecraft.options;if(fullscreen!=minecraft.getWindow().isFullscreen())minecraft.getWindow().toggleFullScreen();o.fullscreen().set(fullscreen);o.enableVsync().set(vsync);o.renderDistance().set(distance);o.framerateLimit().set(fps);o.graphicsMode().set(quality);o.save();minecraft.levelRenderer.allChanged();}
    @Override protected void renderContents(GuiGraphics graphics,int mx,int my,float partial){
        Jx3UiSkin.draw(graphics,"video/image_bg_set",left,top,half(322),half(884));
        graphics.drawString(Jx3UiSkin.font(2),"画面设置",left+half(25),top+half(30),0xFFFFFFFF,false);
        super.renderContents(graphics,mx,my,partial);
        String[] labels={"全屏："+(fullscreen?"开启":"关闭"),"垂直同步："+(vsync?"开启":"关闭"),"视距："+distance,"帧率上限："+fps,"画质："+(quality==GraphicsStatus.FAST?"流畅":"精致")};
        for(int i=0;i<labels.length;i++)graphics.drawString(Jx3UiSkin.font(18),labels[i],left+half(35),top+half(145)+i*half(75),0xFFFFFFFF,false);
    }
}
