package com.ultimate_kevin.mirror_moon_engine.rpg.client;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import java.util.Locale;

/** Shared original panel geometry; subclasses supply real game/settings actions. */
public abstract class Jx3OriginalPanelScreen extends Jx3ScaledScreen {
    protected final String skin;
    protected final Jx3Layout original;
    protected final Screen parent;
    protected int left,top;
    protected Jx3OriginalPanelScreen(String skin,String title,Screen parent) {
        super(Component.literal(title));this.skin=skin;this.parent=parent;original=Jx3UiSkin.layout(skin);
        if(original==null)throw new IllegalStateException("缺少原窗口："+skin);
    }
    protected static int half(int pixels){return (int)Math.round(pixels*.5);}
    @Override protected int minimumCanvasWidth(){return half(original.width())+4;}
    @Override protected int minimumCanvasHeight(){return half(original.height())+4;}
    protected void center(){font=Jx3UiSkin.font(18);left=Math.max(0,(width-half(original.width()))/2);top=Math.max(0,(height-half(original.height()))/2);if(original.anchor()!=null){var at=original.anchor().position(width,height,half(original.width()),half(original.height()),0,.5);left=at.x();top=at.y();}}
    protected Jx3Layout.Rect rect(String section){var r=original.rectangle(section,0,0);return new Jx3Layout.Rect(left+half(r.x()),top+half(r.y()),half(r.width()),half(r.height()));}
    protected Jx3OriginalButton button(String section,String title,Runnable action) {
        var r=rect(section);return addRenderableWidget(new Jx3OriginalButton(r.x(),r.y(),r.width(),r.height(),skin+"/"+section.toLowerCase(Locale.ROOT),title,original.number(section,"NormalFont",18),action));
    }
    protected void label(GuiGraphics graphics,String section,String value){Jx3OriginalText.draw(graphics,original,section,value,left,top,0xFFFFFFFF);}
    protected void slider(String track,String thumb,double value,java.util.function.DoubleConsumer change) {
        var r=rect(track);
        addRenderableWidget(new net.minecraft.client.gui.components.AbstractSliderButton(r.x(),r.y(),r.width(),Math.max(7,r.height()),Component.empty(),value) {
            @Override protected void updateMessage(){}
            @Override protected void applyValue(){change.accept(value);}
            @Override public void renderWidget(GuiGraphics graphics,int mx,int my,float partial){
                Jx3UiSkin.draw(graphics,skin+"/"+track.toLowerCase(Locale.ROOT),getX(),getY(),getWidth(),half(12));
                int width=half(original.number(thumb,"Width",40));
                Jx3UiSkin.drawState(graphics,skin+"/"+thumb.toLowerCase(Locale.ROOT),isHoveredOrFocused()?"hover":"normal",getX()+(int)Math.round(value*(getWidth()-width)),getY(),width,half(12));
            }
        });
    }
    protected void checkBox(String section,java.util.function.BooleanSupplier value,Runnable toggle) {
        var r=rect(section);
        addRenderableWidget(new net.minecraft.client.gui.components.AbstractButton(r.x(),r.y(),r.width(),r.height(),Component.literal(section)) {
            @Override public void onPress(){toggle.run();}
            @Override protected void renderWidget(GuiGraphics graphics,int mx,int my,float partial){String state=value.getAsBoolean()?(isHoveredOrFocused()?"checked_hover":"checked"):(isHoveredOrFocused()?"hover":"normal");Jx3UiSkin.drawState(graphics,skin+"/"+section.toLowerCase(Locale.ROOT),state,getX(),getY(),half(original.number(section,"ImageWidth",20)),half(original.number(section,"ImageHeight",20)));}
            @Override protected void updateWidgetNarration(net.minecraft.client.gui.narration.NarrationElementOutput output){defaultButtonNarrationText(output);}
        });
    }
    protected void image(GuiGraphics graphics,String section){var r=rect(section);Jx3UiSkin.draw(graphics,skin+"/"+section.toLowerCase(Locale.ROOT),r.x(),r.y(),r.width(),r.height());}
    protected void background(GuiGraphics graphics){
        for(String section:original.names()) {
            String holder=original.value(section,"._Parent","");
            if(original.value(section,"._WndType","").equals("Image")&&holder.startsWith("Handle_Bg_")
                    &&original.number(section,"LockShowAndHide",0)==0&&original.number(section,"ImageType",0)!=16)image(graphics,section);
        }
    }
    @Override public boolean isPauseScreen(){return false;}
    @Override public void onClose(){minecraft.setScreen(parent);}
}
