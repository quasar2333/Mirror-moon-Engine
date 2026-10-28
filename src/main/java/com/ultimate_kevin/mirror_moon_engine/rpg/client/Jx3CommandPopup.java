package com.ultimate_kevin.mirror_moon_engine.rpg.client;

import com.ultimate_kevin.mirror_moon_engine.mixin.CommandSuggestionListAccessor;
import com.ultimate_kevin.mirror_moon_engine.mixin.CommandSuggestionsAccessor;
import com.ultimate_kevin.mirror_moon_engine.rpg.model.HudLayout;
import com.ultimate_kevin.mirror_moon_engine.rpg.model.Jx3PopupGeometry;
import com.ultimate_kevin.mirror_moon_engine.rpg.model.Jx3PixelScroll;
import com.ultimate_kevin.mirror_moon_engine.rpg.model.Jx3ScrollGeometry;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.CommandSuggestions;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentUtils;
import java.util.ArrayList;
import java.util.List;

/** Original PopupMenuPanel surfaces over the real command list, selection, replacement and narration. */
final class Jx3CommandPopup {
    private record Layout(Jx3PopupGeometry box,float scale,int rowHeight,int offset,int rows,CommandSuggestions.SuggestionsList list,Jx3PixelScroll pixels){}
    private Layout last;
    private CommandSuggestions.SuggestionsList hoveredList;
    private Layout dragged;
    private double grabOffset,wheelRemainder;
    private Jx3PixelScroll contentScroll;
    private CommandSuggestions.SuggestionsList pixelList;
    private int mirroredOffset;
    private boolean revealSelected;
    private double lastMouseX=Double.NaN,lastMouseY=Double.NaN;
    static Jx3PopupGeometry place(int x,int y,int contentWidth,int rowHeight,int rows,int width,int height){
        if(width<20||height<rowHeight+10||rows<1)return null;
        return Jx3PopupGeometry.place(x,y,Math.min(contentWidth,width-10),0,rowHeight,
                Math.min(rows,(height-10)/rowHeight),true,width,height);
    }
    void clear(){last=null;dragged=null;hoveredList=null;contentScroll=null;pixelList=null;revealSelected=false;wheelRemainder=0;lastMouseX=lastMouseY=Double.NaN;}
    private Layout layout(CommandSuggestions suggestions,EditBox input,HudLayout.Rect frame,int width,int height){
        var state=(CommandSuggestionsAccessor)(Object)suggestions;var list=state.mirrorMoon$list();
        int row=Math.max(1,Math.round(Jx3UiSkin.layout("popup").number("Handle_Item","Height",24)/2f));
        var face=Jx3UiSkin.font(18);int content=0,rows,offset=0,anchor=state.mirrorMoon$usagePosition();
        if(list!=null){
            var items=(CommandSuggestionListAccessor)(Object)list;var entries=items.mirrorMoon$entries();
            if(entries.isEmpty())return null;
            rows=Math.min(entries.size(),state.mirrorMoon$lineLimit());
            offset=Math.max(0,Math.min(items.mirrorMoon$offset(),entries.size()-rows));items.mirrorMoon$setOffset(offset);
            for(var entry:entries)content=Math.max(content,face.width(entry.getText()));
            anchor=input.getScreenX(entries.get(0).getRange().getStart());
        }else{
            var usage=state.mirrorMoon$usage();if(usage.isEmpty())return null;
            rows=usage.size();for(var line:usage)content=Math.max(content,face.width(line));
        }
        float scale=frame.scale();
        var box=place(Math.round(frame.x()/scale+anchor),Math.round(frame.y()/scale+input.getY()),content,row,rows,
                (int)Math.floor(width/scale),(int)Math.floor(height/scale));
        if(box==null)return null;
        if(list==null){contentScroll=null;pixelList=null;revealSelected=false;wheelRemainder=0;return new Layout(box,scale,row,0,box.rows(),null,null);}
        var items=(CommandSuggestionListAccessor)(Object)list;
        int count=items.mirrorMoon$entries().size(),sourceRow=Jx3UiSkin.layout("popup").number("Handle_Item","Height",24);
        if(pixelList!=list||contentScroll==null){
            contentScroll=new Jx3PixelScroll(count,box.rows(),sourceRow,Jx3PixelScroll.DEFAULT_STEP_LENGTH,0).atNativeOffset(offset);
            pixelList=list;wheelRemainder=0;
        }else{
            contentScroll=new Jx3PixelScroll(count,box.rows(),sourceRow,Jx3PixelScroll.DEFAULT_STEP_LENGTH,contentScroll.position());
            if(!revealSelected&&offset!=mirroredOffset)contentScroll=contentScroll.atNativeOffset(offset);
        }
        if(revealSelected){contentScroll=contentScroll.reveal(items.mirrorMoon$current());revealSelected=false;}
        mirroredOffset=Math.min(count-box.rows(),contentScroll.firstRow());items.mirrorMoon$setOffset(mirroredOffset);
        return new Layout(box,scale,row,contentScroll.firstRow(),box.rows(),list,contentScroll);
    }
    private static Jx3Layout.Rect screenRect(Layout layout,double x,double y,double width,double height){
        int left=(int)Math.round(x*layout.scale()),top=(int)Math.round(y*layout.scale());
        return new Jx3Layout.Rect(left,top,(int)Math.round((x+width)*layout.scale())-left,(int)Math.round((y+height)*layout.scale())-top);
    }
    void revealSelection(){revealSelected=true;}
    int pageRows(){return last==null?0:last.rows();}
    int pixelOffset(){return candidates()?last.pixels().sourceOffset():0;}
    int scrollPosition(){return candidates()?last.pixels().position():0;}
    int scrollMaximum(){return candidates()?last.pixels().maximum():0;}
    private void position(int step){
        contentScroll=last.pixels().atStep(step);
        mirroredOffset=Math.min(count()-last.rows(),contentScroll.firstRow());
        ((CommandSuggestionListAccessor)(Object)last.list()).mirrorMoon$setOffset(mirroredOffset);
        last=new Layout(last.box(),last.scale(),last.rowHeight(),contentScroll.firstRow(),last.rows(),last.list(),contentScroll);
    }
    private int itemAt(double x,double y){
        if(!candidates())return -1;var box=last.box();
        if(x<box.x()+box.padding()||x>=box.x()+box.width()-box.padding())return -1;
        return last.pixels().rowAt((y-box.y()-box.padding())*2);
    }
    Jx3Layout.Rect bounds(){return last==null?null:screenRect(last,last.box().x(),last.box().y(),last.box().width(),last.box().height());}
    private Jx3ScrollGeometry scrollBar(){
        if(!candidates())return null;
        var source=Jx3UiSkin.layout("popup");var box=last.box();
        double width=source.number("ScrollBar_Item","Width",2)/2d;
        // PopupMenu.lua AppendChildMenu places the rail at (panelWidth-railWidth,0)
        // and sets its height to the final, padded panel height.
        return Jx3ScrollGeometry.vertical(box.x()+box.width()-width,box.y(),width,box.height(),
                last.pixels().maximum(),source.number("ScrollBar_Item","PageStepCount",8),last.pixels().position(),source.number("ScrollBar_Item","AutoHideSlideButton",0)!=0,
                source.number("ScrollBar_Item","AutoResizeSlideButton",0)!=0,source.number("Btn_Item","Height",26)/2d);
    }
    Jx3ScrollGeometry.Rect scrollTrack(){var bar=scrollBar();return bar==null||bar.thumb()==null?null:bar.track().scaled(last.scale());}
    Jx3ScrollGeometry.Rect scrollThumb(){var bar=scrollBar();return bar==null||bar.thumb()==null?null:bar.thumb().scaled(last.scale());}
    boolean dragging(){return dragged!=null;}
    boolean candidates(){return last!=null&&last.list()!=null;}
    int offset(){return candidates()?((CommandSuggestionListAccessor)(Object)last.list()).mirrorMoon$offset():0;}
    int count(){return candidates()?((CommandSuggestionListAccessor)(Object)last.list()).mirrorMoon$entries().size():0;}
    List<String> visible(){
        if(!candidates())return List.of();var entries=((CommandSuggestionListAccessor)(Object)last.list()).mirrorMoon$entries();
        return entries.subList(last.pixels().firstRow(),last.pixels().lastRowExclusive()).stream().map(v->v.getText()).toList();
    }
    String selected(){
        if(!candidates())return "";var state=(CommandSuggestionListAccessor)(Object)last.list();return state.mirrorMoon$entries().get(state.mirrorMoon$current()).getText();
    }
    Jx3Layout.Rect rowHit(String label){
        if(!candidates())return null;var labels=visible();int relative=labels.indexOf(label);if(relative<0)return null;
        int index=last.pixels().firstRow()+relative;var box=last.box();
        double clipTop=box.y()+box.padding(),clipBottom=clipTop+last.rows()*last.rowHeight();
        double rowTop=clipTop+last.pixels().rowTop(index)/2d,top=Math.max(clipTop,rowTop),bottom=Math.min(clipBottom,rowTop+last.rowHeight());
        return bottom<=top?null:screenRect(last,box.x()+box.padding(),top,box.itemWidth(),bottom-top);
    }
    boolean click(CommandSuggestions suggestions,EditBox input,HudLayout.Rect frame,int width,int height,double x,double y,int button){
        last=layout(suggestions,input,frame,width,height);if(!candidates())return false;
        var box=last.box();double mx=x/last.scale(),my=y/last.scale();
        if(mx<box.x()||my<box.y()||mx>=box.x()+box.width()||my>=box.y()+box.height())return false;
        var bar=scrollBar();
        if(bar!=null&&bar.thumb()!=null&&bar.track().contains(mx,my)){
            if(button==0){
                if(bar.thumb().contains(mx,my)){dragged=last;grabOffset=my-bar.thumb().y();}
                else position(bar.pagedPosition(my));
            }
            return true;
        }
        int row=itemAt(mx,my);if(button==0&&row>=0){last.list().select(row);last.list().useSuggestion();}return true;
    }
    boolean drag(CommandSuggestions suggestions,EditBox input,HudLayout.Rect frame,int width,int height,double x,double y,int button){
        if(dragged==null||button!=0)return false;
        last=layout(suggestions,input,frame,width,height);
        if(!candidates()||last.list()!=dragged.list()||last.scale()!=dragged.scale()||!last.box().equals(dragged.box())){dragged=null;return true;}
        var bar=scrollBar();
        if(bar==null||bar.thumb()==null){dragged=null;return true;}
        position(bar.draggedPosition(y/last.scale(),grabOffset));
        return true;
    }
    boolean release(int button){if(dragged==null||button!=0)return false;dragged=null;return true;}
    boolean scroll(CommandSuggestions suggestions,EditBox input,HudLayout.Rect frame,int width,int height,double x,double y,double amount){
        last=layout(suggestions,input,frame,width,height);if(!candidates())return false;
        var box=last.box();double mx=x/last.scale(),my=y/last.scale();
        if(mx<box.x()||my<box.y()||mx>=box.x()+box.width()||my>=box.y()+box.height())return false;
        wheelRemainder+=amount;int steps=(int)wheelRemainder;wheelRemainder-=steps;
        position((int)Math.max(0,Math.min(last.pixels().maximum(),(long)last.pixels().position()-steps)));return true;
    }
    void render(GuiGraphics graphics,CommandSuggestions suggestions,EditBox input,HudLayout.Rect frame,int width,int height,double mouseX,double mouseY){
        boolean keyboardReveal=revealSelected;
        last=layout(suggestions,input,frame,width,height);
        if(dragged!=null&&(last==null||last.list()!=dragged.list()||last.scale()!=dragged.scale()||!last.box().equals(dragged.box())))dragged=null;
        if(last==null)return;
        var box=last.box();var face=Jx3UiSkin.font(18);double mx=mouseX/last.scale(),my=mouseY/last.scale();
        int hovered=itemAt(mx,my);
        if(!keyboardReveal&&dragged==null&&last.list()!=null&&(last.list()!=hoveredList||mx!=lastMouseX||my!=lastMouseY)&&hovered>=0){
            last.list().select(hovered);
            // Native selection would snap a partially visible last row into view.
            // Pointer hover keeps the original Handle offset; keyboard reveal is explicit.
            ((CommandSuggestionListAccessor)(Object)last.list()).mirrorMoon$setOffset(mirroredOffset);
        }
        hoveredList=last.list();lastMouseX=mx;lastMouseY=my;
        graphics.flush();graphics.pose().pushPose();graphics.pose().scale(last.scale(),last.scale(),1);graphics.pose().translate(0,0,650);
        try{
            var original=Jx3UiSkin.layout("popup");
            Jx3OriginalImage.draw(graphics,"popup/image_bg",original.number("Image_Bg","ImageType",10),original.number("Image_Bg","Alpha",255),box.x(),box.y(),box.width(),box.height(),.5f);
            int x=box.x()+box.padding(),top=box.y()+box.padding();
            Jx3GuiGraphics.localScissor(graphics,x,top,x+box.itemWidth(),top+last.rows()*last.rowHeight());
            try{
                int first=last.list()==null?0:last.pixels().firstRow(),end=last.list()==null?last.rows():last.pixels().lastRowExclusive();
                for(int index=first;index<end;index++){
                    float y=top+(last.list()==null?index*last.rowHeight():last.pixels().rowTop(index)/2f);
                    float textY=y+(last.rowHeight()-Jx3UiSkin.fontHeight(18))/2f;
                    if(last.list()!=null){
                        var state=(CommandSuggestionListAccessor)(Object)last.list();
                        if(index==state.mirrorMoon$current())Jx3OriginalImage.draw(graphics,"popup/image_over",original.number("Image_Over","ImageType",0),original.number("Image_Over","Alpha",255),x,y,box.itemWidth(),last.rowHeight(),.5f);
                        graphics.drawString(face,face.plainSubstrByWidth(state.mirrorMoon$entries().get(index).getText(),box.itemWidth()),x,textY,Jx3UiSkin.textColor(18,"",0xFFF0F0F0),false);
                    }else{
                        var usage=((CommandSuggestionsAccessor)(Object)suggestions).mirrorMoon$usage();
                        graphics.drawString(face,usage.get(last.rows()-1-index),x,textY,Jx3UiSkin.textColor(18,"",0xFFF0F0F0),false);
                    }
                }
            }finally{graphics.disableScissor();}
            // Btn_Item has Image=""/Frame=-1 in the original panel. KGUI's button
            // constructor keeps its image handle at -1, so this rail and thumb
            // accept input without painting a replacement texture or color.
        }finally{graphics.flush();graphics.pose().popPose();}
        if(hovered>=0){
            var entry=((CommandSuggestionListAccessor)(Object)last.list()).mirrorMoon$entries().get(hovered);
            var lines=new ArrayList<Component>();if(face.width(entry.getText())>box.itemWidth())lines.add(Component.literal(entry.getText()));
            if(entry.getTooltip()!=null)lines.add(ComponentUtils.fromMessage(entry.getTooltip()));
            if(!lines.isEmpty())Jx3Tooltip.skill(graphics,face,lines,(int)mouseX,(int)mouseY,"command:"+entry.getText());
        }
    }
}
