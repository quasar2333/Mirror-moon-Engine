package com.ultimate_kevin.mirror_moon_engine.rpg.client;

import com.ultimate_kevin.mirror_moon_engine.mixin.EditBoxSelectionAccessor;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.network.chat.Component;

/** Original WndEdit paint and metrics over the native Unicode editing/scrolling state. */
class Jx3OriginalEditBox extends EditBox {
    private final Jx3Layout source;
    private final String section;
    private final int scheme;
    private Component placeholder;

    Jx3OriginalEditBox(Jx3Layout source,String section,Jx3Layout.Rect at,Component title){
        super(Jx3UiSkin.font(source.number(section,"FontScheme",18)),at.x(),at.y(),at.width(),at.height(),title);
        this.source=source;this.section=section;scheme=source.number(section,"FontScheme",18);
        setBordered(false);int maximum=source.number(section,"MaxLen",32);setMaxLength(maximum<0?Integer.MAX_VALUE:maximum);
    }
    @Override public void setHint(Component hint){super.setHint(hint);placeholder=hint;}
    @Override public void setHighlightPos(int position){
        super.setHighlightPos(position);
        // Native edits may retain a nonzero displayPos after replacing a long value with a short one.
        if(source!=null&&Jx3UiSkin.font(scheme).width(getValue())<=getInnerWidth())
            ((EditBoxSelectionAccessor)(Object)this).mirrorMoon$setDisplayPos(0);
    }
    @Override public void setWidth(int width){
        super.setWidth(width);
        if(source!=null)setHighlightPos(((EditBoxSelectionAccessor)(Object)this).mirrorMoon$highlightPos());
    }
    @Override public int getScreenX(int position){
        if(source==null||position<0||position>getValue().length())return super.getScreenX(position);
        int start=Math.min(getValue().length(),((EditBoxSelectionAccessor)(Object)this).mirrorMoon$displayPos());
        return getX()+Math.min(getInnerWidth(),Jx3UiSkin.font(scheme).width(getValue().substring(start,Math.max(start,position))));
    }
    private int number(String name,int fallback){return source.number(section,name,fallback);}
    private int color(String name,int font,int fallback){return Jx3UiSkin.textColor(font,source.value(section,name,""),fallback);}
    int backgroundColor(String name){
        // WndEdit loads background colors separately from FontScheme. Missing names start at zero.
        int value=color(name,-1,0);
        return number(name+"Alpha",value>>>24)<<24|value&0xFFFFFF;
    }
    private void drawRun(GuiGraphics graphics,EditBoxSelectionAccessor state,int from,int to,float x,float y){
        if(from==to)return;
        graphics.drawString(Jx3UiSkin.font(scheme),state.mirrorMoon$formatter().apply(getValue().substring(from,to),from),x,y,
                color("FontColor",scheme,0xFFF0F0F0),false);
    }
    @Override public void renderWidget(GuiGraphics graphics,int mx,int my,float partial){
        if(!visible)return;
        var face=Jx3UiSkin.font(scheme);var state=(EditBoxSelectionAccessor)(Object)this;
        int start=Math.min(getValue().length(),state.mirrorMoon$displayPos());
        String text=face.plainSubstrByWidth(getValue().substring(start),getWidth());
        int end=start+text.length();
        int vertical=number("ContentVAlign",0);float available=getHeight()-Jx3UiSkin.fontHeight(scheme);
        float top=getY()+(vertical==1?available/2:vertical==2?available:0);
        int line=Math.max(1,Math.round(Jx3UiSkin.fontHeight(scheme)));
        Jx3GuiGraphics.localScissor(graphics,getX(),getY(),getX()+getWidth(),getY()+getHeight());
        try{
            if(isFocused())graphics.fill(getX(),getY(),getX()+getWidth(),getY()+getHeight(),backgroundColor("FocusBgColor"));
            int cursor=getCursorPosition(),highlight=state.mirrorMoon$highlightPos();
            int from=Math.max(start,Math.min(end,Math.min(cursor,highlight)));
            int to=Math.max(start,Math.min(end,Math.max(cursor,highlight)));
            int left=face.width(getValue().substring(start,from)),right=face.width(getValue().substring(start,to));
            if(isFocused()&&left!=right)graphics.fill(getX()+left,Math.round(top),getX()+right,Math.round(top)+line,
                    backgroundColor("SelectBgColor"));
            if(isFocused()&&from<to){
                // Disjoint runs keep antialiased glyph edges from being composited twice.
                drawRun(graphics,state,start,from,getX(),top);
                graphics.drawString(Jx3UiSkin.font(number("SelFontScheme",scheme)),getValue().substring(from,to),getX()+left,top,
                        Jx3UiSkin.textColor(number("SelFontScheme",scheme),"",0xFFF0F0F0),false);
                drawRun(graphics,state,to,end,getX()+right,top);
            }else drawRun(graphics,state,start,end,getX(),top);
            if(isFocused()&&cursor==getValue().length()&&end==getValue().length()&&cursor==highlight&&state.mirrorMoon$suggestion()!=null)
                graphics.drawString(face,state.mirrorMoon$suggestion(),getX()+face.width(text),top,0xFF808080,false);
            if(getValue().isEmpty()&&placeholder!=null){
                int hint=number("PlaceholderFontScheme",scheme);var font=Jx3UiSkin.font(hint);
                float gap=getHeight()-Jx3UiSkin.fontHeight(hint),y=getY()+(vertical==1?gap/2:vertical==2?gap:0);
                graphics.drawString(font,font.plainSubstrByWidth(placeholder.getString(),getWidth()),getX(),y,Jx3UiSkin.textColor(hint,"",0xFFF0F0F0),false);
            }
            if(isFocused()&&cursor==highlight&&cursor>=start&&cursor<=end&&System.nanoTime()/500_000_000L%2==0){
                int x=getX()+Math.min(getWidth()-1,face.width(getValue().substring(start,cursor)));
                graphics.fill(x,Math.round(top),x+1,Math.round(top)+line,Jx3UiSkin.textColor(number("CaretFontScheme",scheme),"",0xFFF0F0F0));
            }
        }finally{graphics.disableScissor();}
    }
}
