package com.ultimate_kevin.mirror_moon_engine.rpg.client;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.network.chat.Component;

/** Original ExitPanel confirmation; disconnect saves through Minecraft's normal shutdown. */
public final class Jx3ExitScreen extends Jx3OriginalPanelScreen {
    private final boolean quit;
    public Jx3ExitScreen(Screen parent,boolean quit){super("exit","退出确认",parent);this.quit=quit;}
    @Override protected void initContents(){
        center();button("Btn_Cancel","取消",this::onClose);button("Btn_Sure","确定",()->{
            minecraft.level.disconnect();minecraft.clearLevel();
            if(quit)minecraft.stop();else minecraft.setScreen(new TitleScreen());
        });
    }
    @Override protected void renderContents(GuiGraphics graphics,int mx,int my,float partial){
        image(graphics,"Image_Bg_0");image(graphics,"Image_Bg_0_OrnamentCenterUp");image(graphics,"Image_Bg_0_OrnamentCenterDown");image(graphics,"Image_Warning");
        var r=rect("Text_ExitGame");var f=Jx3UiSkin.font(original.number("Text_ExitGame","FontScheme",18));
        var lines=f.split(Component.literal(quit?"确定退出游戏？":"确定返回登录界面？"),r.width());
        for(int i=0;i<lines.size();i++)graphics.drawString(f,lines.get(i),r.x(),r.y()+8+i*10,0xFFFFFFFF,false);
        super.renderContents(graphics,mx,my,partial);
    }
}
