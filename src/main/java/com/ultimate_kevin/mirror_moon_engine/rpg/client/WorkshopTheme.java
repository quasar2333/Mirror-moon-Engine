package com.ultimate_kevin.mirror_moon_engine.rpg.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;

/** Ink, silk, carved bronze and jade: one material system shared by every RPG surface. */
public final class WorkshopTheme {
    public static final int BG=0xFF0D171C,PANEL=0xF0152026,RAISED=0xFF263A3E,LINE=0xFF4A6261;
    public static final int TEXT=0xFFF3EAD7,MUTED=0xFFB7C9C3,JADE=0xFF94DFC4,GOLD=0xFFE0C38B,RED=0xFFF19686;
    public static final int BRONZE=0xFF85724E,SHADOW=0xFF070D12;
    public static final ResourceLocation BACKDROP=new ResourceLocation("mirror_moon_engine","textures/gui/workshop.png");
    private WorkshopTheme(){}
    public static void background(GuiGraphics g,int w,int h){
        if(Jx3UiSkin.draw(g,"background",0,0,w,h))return;
        int sw=(int)Math.min(1672,941*w/(double)Math.max(1,h)),sh=(int)Math.min(941,1672*h/(double)Math.max(1,w));
        g.blit(BACKDROP,0,0,w,h,(1672-sw)/2f,(941-sh)/2f,sw,sh,1672,941);
        g.fillGradient(0,0,w,h,0x38121D22,0x080C191D);
        g.fillGradient(0,0,w,Math.max(1,h/5),0x64101A20,0x00101A20);
        frame(g,6,6,w-12,h-12,0x506E674B);
    }
    public static void panel(GuiGraphics g,int x,int y,int w,int h){
        if(Jx3UiSkin.draw(g,"panel",x,y,w,h))return;
        g.fill(x-2,y+3,x+w+2,y+h+4,0x44000000);
        g.fillGradient(x+2,y,x+w-2,y+h,0xF0243438,0xF00C181F);
        g.fillGradient(x,y+3,x+w,y+h-3,0xF0203034,0xF00C181F);
        g.fill(EffectShaders.uiType(),x+3,y+3,x+w-3,y+h-3,0x1113382C);
        g.fillGradient(x+3,y+3,x+w-3,y+Math.min(48,h/3),0x1259B59B,0x0059B59B);
        frame(g,x+1,y+1,w-2,h-2,0xFF596A60);frame(g,x+3,y+3,w-6,h-6,0x305B7E71);
        g.fill(x+12,y+2,x+w-12,y+3,0x508FAD8D);
        corner(g,x+1,y+1,1,1);corner(g,x+w-2,y+1,-1,1);corner(g,x+1,y+h-2,1,-1);corner(g,x+w-2,y+h-2,-1,-1);
    }
    public static void glowFrame(GuiGraphics g,int x,int y,int w,int h,int color){
        frame(g,x,y,w,h,color&0xFFFFFF|0x88000000);int perimeter=2*(w+h),head=(int)(System.nanoTime()/10000000L)%Math.max(1,perimeter);
        for(int i=0;i<24;i++){int at=Math.floorMod(head-i,perimeter),alpha=220-i*8,c=(color&0xFFFFFF)|(Math.max(0,alpha)<<24),px,py;
            if(at<w){px=x+at;py=y;}else if(at<w+h){px=x+w-1;py=y+at-w;}else if(at<2*w+h){px=x+w-1-(at-w-h);py=y+h-1;}else{px=x;py=y+h-1-(at-2*w-h);}g.fill(px,py,px+1,py+1,c);
        }
    }
    public static void frame(GuiGraphics g,int x,int y,int w,int h,int color){g.fill(x,y,x+w,y+1,color);g.fill(x,y+h-1,x+w,y+h,color);g.fill(x,y,x+1,y+h,color);g.fill(x+w-1,y,x+w,y+h,color);}
    private static void corner(GuiGraphics g,int x,int y,int sx,int sy){line(g,x,y,x+sx*9,y,GOLD);line(g,x,y,x,y+sy*9,GOLD);line(g,x+sx*3,y+sy*3,x+sx*7,y+sy*3,BRONZE);line(g,x+sx*3,y+sy*3,x+sx*3,y+sy*7,BRONZE);}
    public static void divider(GuiGraphics g,int x,int y,int w){g.fillGradient(x,y,x+w/2,y+1,0x2077613E,0xFFAF935D);g.fill(x+w/2,y,x+w,y+1,0x7077613E);diamond(g,x+w/2,y,3,GOLD);}
    public static void diamond(GuiGraphics g,int x,int y,int r,int color){for(int row=-r;row<=r;row++){int w=r-Math.abs(row);g.fill(x-w,y+row,x+w+1,y+row+1,color);}}
    public static void text(GuiGraphics g,String text,int x,int y,int color){g.drawString(UiFonts.get(),text,x,y,color,false);}
    public static void title(GuiGraphics g,String text,int x,int y){g.pose().pushPose();g.pose().translate(x,y,0);g.pose().scale(1.25f,1.25f,1);g.drawString(UiFonts.get(),text,0,0,GOLD,false);g.pose().popPose();}
    public static void line(GuiGraphics g,int x1,int y1,int x2,int y2,int color){int dx=Math.abs(x2-x1),dy=-Math.abs(y2-y1),sx=x1<x2?1:-1,sy=y1<y2?1:-1,err=dx+dy;while(true){g.fill(x1,y1,x1+1,y1+1,color);if(x1==x2&&y1==y2)break;int e=2*err;if(e>=dy){err+=dy;x1+=sx;}if(e<=dx){err+=dx;y1+=sy;}}}
    public static void ring(GuiGraphics g,double x,double y,double rx,double ry,double angle,int color){for(int i=0;i<80;i++){double a=angle+i*Math.PI/40,b=angle+(i+1)*Math.PI/40;line(g,(int)(x+Math.cos(a)*rx),(int)(y+Math.sin(a)*ry),(int)(x+Math.cos(b)*rx),(int)(y+Math.sin(b)*ry),color);}}
    public static void meter(GuiGraphics g,int x,int y,int w,int h,double ratio,int color){g.fill(x-1,y-1,x+w+1,y+h+1,SHADOW);g.fill(x,y,x+w,y+h,0xEE142329);int end=x+(int)(w*Math.max(0,Math.min(1,ratio)));if(end>x){g.fillGradient(x,y,end,y+h,shade(color,.85f),shade(color,.35f));g.fill(x,y,end,y+1,color&0xFFFFFF|0xA0000000);if(h>=7)g.fillGradient(x,y+1,end,y+Math.max(2,h/2),0x32FFEDD2,0x00FFEDD2);g.fill(end-1,y,end,y+h,0xCAFFEBC2);}frame(g,x-1,y-1,w+2,h+2,BRONZE);}
    private static int shade(int c,float n){return c&0xFF000000|((int)((c>>16&255)*n)<<16)|((int)((c>>8&255)*n)<<8)|(int)((c&255)*n);}
    public static EditBox edit(Font font,int x,int y,int w,int h,String label){
        var box=new EditBox(font,x+6,y+5,w-12,h-10,Component.literal(label)){
            @Override public void renderWidget(GuiGraphics g,int mx,int my,float dt){int ox=getX()-6,oy=getY()-5;if(!Jx3UiSkin.drawState(g,"search",isFocused()?"focused":"normal",ox,oy,width+12,height+10)){g.fillGradient(ox,oy,ox+width+12,oy+height+10,0xFF09151C,0xFF15242B);frame(g,ox,oy,width+12,height+10,isFocused()?JADE:LINE);if(isFocused())glowFrame(g,ox,oy,width+12,height+10,JADE);g.fill(ox+1,oy+1,ox+width+11,oy+2,SHADOW);}super.renderWidget(g,mx,my,dt);}
        };box.setBordered(false);box.setTextColor(TEXT);box.setTextColorUneditable(MUTED);return box;
    }
    public static Button button(int x,int y,int w,int h,String label,boolean primary,Runnable click){return new Button(x,y,w,h,Component.literal(label),b->click.run(),java.util.function.Supplier::get){
        private float warmth;private boolean pressed;
        @Override public boolean mouseClicked(double mx,double my,int key){boolean handled=super.mouseClicked(mx,my,key);pressed=handled;return handled;}
        @Override public boolean mouseReleased(double mx,double my,int key){pressed=false;return super.mouseReleased(mx,my,key);}
        @Override public void renderWidget(GuiGraphics g,int mx,int my,float dt){boolean hover=isHoveredOrFocused();warmth+=( (hover?1:0)-warmth)*.18f;
            String state=!active?"disabled":pressed?"pressed":hover?"hover":"normal";
            boolean original=Jx3UiSkin.drawState(g,primary?"button_primary":"button",state,getX(),getY(),width,height);
            if(!original&&primary)original=Jx3UiSkin.drawState(g,"button",state,getX(),getY(),width,height);
            if(!original){
            int top=primary?0xFF29634E:0xFF2B3C3C,bottom=primary?0xFF123629:0xFF17272B;if(!active){top=0xFF202A2C;bottom=0xFF172023;}
            g.fill(getX()+1,getY()+height,getX()+width,getY()+height+1,0x65000000);
            g.fillGradient(getX()+1,getY()+1,getX()+width-1,getY()+height-1,top,bottom);
            if(primary&&active)g.fill(EffectShaders.uiType(),getX()+2,getY()+2,getX()+width-2,getY()+height-2,0x201A6D4D);
            if(warmth>.01f)g.fill(getX()+1,getY()+1,getX()+width-1,getY()+height-1,((int)(warmth*40)<<24)|0x70E3B1);
            frame(g,getX(),getY(),width,height,active?(primary?BRONZE:hover?JADE:LINE):0xFF374746);
            g.fill(getX()+3,getY()+2,getX()+width-3,getY()+3,primary?0x709BCD96:0x305E8275);
            if(primary&&active){if(hover)glowFrame(g,getX(),getY(),width,height,JADE);g.fillGradient(getX()+4,getY()+3,getX()+width-4,getY()+height/2,0x244FC695,0x004FC695);}
            }
            var font=UiFonts.get();String text=font.plainSubstrByWidth(getMessage().getString(),width-10);g.drawString(font,text,getX()+(width-font.width(text))/2,getY()+(height-UiFonts.height())/2,active?TEXT:MUTED,false);
        }
    };}
}
