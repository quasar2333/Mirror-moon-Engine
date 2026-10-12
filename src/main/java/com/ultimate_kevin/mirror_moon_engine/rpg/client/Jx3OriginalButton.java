package com.ultimate_kevin.mirror_moon_engine.rpg.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractButton;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.network.chat.Component;

/** A native clickable widget drawn exclusively from imported original control states. */
public final class Jx3OriginalButton extends AbstractButton {
    private final String sprite;
    private final Runnable action;
    public Jx3OriginalButton(int x,int y,int width,int height,String sprite,String label,Runnable action){
        super(x,y,width,height,Component.literal(label));this.sprite=sprite;this.action=action;
    }
    @Override public void onPress(){action.run();}
    @Override protected void renderWidget(GuiGraphics g,int mx,int my,float dt){
        Jx3UiSkin.drawState(g,sprite,!active?"disabled":isHoveredOrFocused()?"hover":"normal",getX(),getY(),width,height);
        if(!getMessage().getString().isEmpty()){
            var font=Jx3UiSkin.backpackFont(Minecraft.getInstance().font);String text=font.plainSubstrByWidth(getMessage().getString(),Math.max(1,width-2));
            g.drawString(font,text,getX()+(width-font.width(text))/2,getY()+(height-font.lineHeight)/2,active?0xFFFFFFFF:0xFF888888,false);
        }
    }
    @Override protected void updateWidgetNarration(NarrationElementOutput output){defaultButtonNarrationText(output);}
}
