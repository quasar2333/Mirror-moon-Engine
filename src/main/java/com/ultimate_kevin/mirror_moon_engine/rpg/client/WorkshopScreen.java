package com.ultimate_kevin.mirror_moon_engine.rpg.client;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/** One coordinate system keeps authoring legible across window sizes and GUI scales. */
public abstract class WorkshopScreen extends Screen {
    protected float scale,ox,oy;
    protected WorkshopScreen(String title){super(Component.literal(title));}
    @Override protected void init(){font=UiFonts.authoring();scale=Math.min(width/1000f,height/600f);ox=(width-1000*scale)/2;oy=(height-600*scale)/2;}
    protected double vx(double x){return (x-ox)/scale;}protected double vy(double y){return (y-oy)/scale;}
    protected abstract void canvas(GuiGraphics g,int mx,int my,float partial);
    @Override public void render(GuiGraphics g,int mx,int my,float dt){WorkshopTheme.background(g,width,height);g.pose().pushPose();g.pose().translate(ox,oy,0);g.pose().scale(scale,scale,1);canvas(g,(int)vx(mx),(int)vy(my),dt);super.render(g,(int)vx(mx),(int)vy(my),dt);g.pose().popPose();}
    protected void scissor(GuiGraphics g,int x,int y,int right,int bottom){g.enableScissor((int)(ox+x*scale),(int)(oy+y*scale),(int)(ox+right*scale),(int)(oy+bottom*scale));}
    @Override public boolean mouseClicked(double x,double y,int button){return super.mouseClicked(vx(x),vy(y),button);}
    @Override public boolean mouseReleased(double x,double y,int button){return super.mouseReleased(vx(x),vy(y),button);}
    @Override public boolean mouseDragged(double x,double y,int button,double dx,double dy){return super.mouseDragged(vx(x),vy(y),button,dx/scale,dy/scale);}
    @Override public boolean mouseScrolled(double x,double y,double amount){return super.mouseScrolled(vx(x),vy(y),amount);}
    @Override public boolean isPauseScreen(){return false;}
}
