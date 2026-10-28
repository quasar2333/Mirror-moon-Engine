package com.ultimate_kevin.mirror_moon_engine.rpg.client;

import com.ultimate_kevin.mirror_moon_engine.rpg.model.Jx3PopupGeometry;
import com.ultimate_kevin.mirror_moon_engine.rpg.model.Jx3PixelScroll;
import com.ultimate_kevin.mirror_moon_engine.rpg.model.Jx3ScrollGroup;
import com.ultimate_kevin.mirror_moon_engine.rpg.model.Jx3ScrollGeometry;
import net.minecraft.client.gui.GuiGraphics;
import java.util.*;
import java.util.function.IntPredicate;

/** Original normal PopupMenuPanel, including its icon/check/child/divider rows. */
public final class Jx3PopupMenu {
    public enum CheckStyle { NONE, CHECK, MULTI }
    public record RowStyle(String background,String hover) {}
    public static final RowStyle MAP_FLAG_STYLE=new RowStyle("map_near_flags/background","map_near_flags/hover");
    public record Entry(String label,boolean enabled,boolean checked,String icon,boolean divider,List<Entry> children,Runnable action,CheckStyle checkStyle,RowStyle style){
        public Entry{children=List.copyOf(children);Objects.requireNonNull(checkStyle);}
        public Entry(String label,boolean enabled,boolean checked,String icon,boolean divider,List<Entry> children,Runnable action,CheckStyle checkStyle){this(label,enabled,checked,icon,divider,children,action,checkStyle,null);}
        public Entry(String label,boolean enabled,boolean checked,String icon,boolean divider,List<Entry> children,Runnable action){this(label,enabled,checked,icon,divider,children,action,checked?CheckStyle.CHECK:CheckStyle.NONE);}
        public Entry withStyle(RowStyle style){return new Entry(label,enabled,checked,icon,divider,children,action,checkStyle,style);}
        public static Entry item(String text,boolean enabled,Runnable action){return new Entry(text,enabled,false,null,false,List.of(),action);}
        public static Entry header(String text,String icon){return new Entry(text,true,false,icon,false,List.of(),null);}
        public static Entry separator(){return new Entry("",false,false,null,true,List.of(),null);}
        public static Entry child(String text,List<Entry> rows){return new Entry(text,true,false,null,false,rows,null);}
        public static Entry check(String text,boolean checked,boolean enabled,Runnable action){return new Entry(text,enabled,checked,null,false,List.of(),action,CheckStyle.CHECK);}
        public static Entry multiCheck(String text,boolean checked,boolean enabled,Runnable action){return new Entry(text,enabled,checked,null,false,List.of(),action,CheckStyle.MULTI);}
    }
    private final List<Entry> entries;
    private final Jx3PopupGeometry geometry;
    private final IntPredicate checked;
    private final int checkWidth,viewportWidth,viewportHeight;
    private Jx3ScrollGroup content;
    private double wheelRemainder,grabOffset;
    private boolean dragging;
    private Jx3PopupMenu child;
    private int childIndex=-1;
    public Jx3PopupMenu(List<String> labels,int x,int y,int minimum,boolean above,int width,int height){this(labels,x,y,minimum,above,width,height,null);}
    public Jx3PopupMenu(List<String> labels,int x,int y,int minimum,boolean above,int width,int height,IntPredicate checked){
        this(x,y,minimum,above,width,height,labels.stream().map(label->Entry.item(label,true,null)).toList(),checked);
    }
    public static Jx3PopupMenu rich(List<Entry> rows,int x,int y,int width,int height){return new Jx3PopupMenu(x,y,0,false,width,height,rows,null);}
    public static Jx3PopupMenu rich(List<Entry> rows,int x,int y,int width,int height,IntPredicate checked){return new Jx3PopupMenu(x,y,0,false,width,height,rows,checked);}
    private Jx3PopupMenu(int x,int y,int minimum,boolean above,int width,int height,List<Entry> rows,IntPredicate checked){
        entries=List.copyOf(rows);this.checked=checked;viewportWidth=width;viewportHeight=height;
        var layout=Jx3UiSkin.layout("popup");
        checkWidth=px(checkColumnSourceWidth(rows,checked!=null,layout.number("Image_Check","Width",20),layout.number("Image_MCheck","Width",20)));
        int row=px(layout.number("Handle_Item","Height",24)),contentWidth=0;
        int[] heights=new int[rows.size()];
        for(int i=0;i<rows.size();i++){
            var entry=rows.get(i);heights[i]=entry.divider()?layout.number("Image_Devide","Height",17):layout.number("Handle_Item","Height",24);
            int extras=checkWidth+(entry.icon()!=null?px(layout.number("Image_Icon","Width",20)+4):0)+(!entry.children().isEmpty()?12:0);
            contentWidth=Math.max(contentWidth,Jx3UiSkin.font(18).width(entry.label())+extras);
        }
        var full=new Jx3ScrollGroup(heights,Integer.MAX_VALUE,Jx3PixelScroll.DEFAULT_STEP_LENGTH);
        int view=Jx3PopupGeometry.contentHeight(y,(full.totalHeight()+1)/2,above,height);
        content=new Jx3ScrollGroup(heights,Math.min(full.totalHeight(),view*2),Jx3PixelScroll.DEFAULT_STEP_LENGTH);
        var placed=Jx3PopupGeometry.place(x,y,Math.min(contentWidth,Math.max(10,width-10)),minimum,1,(content.viewHeight()+1)/2,above,width,height);
        geometry=new Jx3PopupGeometry(placed.x(),placed.y(),Math.min(width,placed.width()),placed.height(),placed.padding(),row,rows.size());
    }
    private static int px(int value){return (int)Math.round(value*.5);}
    static int checkColumnSourceWidth(List<Entry> rows,boolean dynamicChecked,int checkWidth,int multiWidth){
        int width=dynamicChecked?checkWidth:0;
        for(var row:rows)if(row.checkStyle()!=CheckStyle.NONE)width=Math.max(width,row.checkStyle()==CheckStyle.MULTI?multiWidth:checkWidth);
        return width==0?0:width+4;
    }
    public Jx3PopupGeometry geometry(){return geometry;}
    private boolean containsPanel(double x,double y){return x>=geometry.x()&&x<geometry.x()+geometry.width()&&y>=geometry.y()&&y<geometry.y()+geometry.height();}
    public boolean contains(double x,double y){return containsPanel(x,y)||child!=null&&child.contains(x,y);}
    public int itemAt(double x,double y){
        if(x<geometry.x()+geometry.padding()||x>=geometry.x()+geometry.width()-geometry.padding())return -1;
        return content.rowAt((y-geometry.y()-geometry.padding())*2);
    }
    public int sourceOffset(){return content.sourceOffset();}
    public int scrollMaximum(){return content.maximum();}
    public int scrollPosition(){return content.position();}
    int checkColumnWidth(){return checkWidth;}
    Jx3PopupMenu childMenu(){return child;}
    public List<String> visibleLabels(){
        var labels=new ArrayList<String>();for(int i=0;i<entries.size();i++)if(content.visible(i)&&!entries.get(i).divider())labels.add(entries.get(i).label());return List.copyOf(labels);
    }
    private Jx3ScrollGeometry bar(){
        var source=Jx3UiSkin.layout("popup");double width=source.number("ScrollBar_Item","Width",2)/2d;
        return Jx3ScrollGeometry.vertical(geometry.x()+geometry.width()-width,geometry.y(),width,geometry.height(),content.maximum(),source.number("ScrollBar_Item","PageStepCount",8),content.position(),true,true,source.number("Btn_Item","Height",26)/2d);
    }
    public Jx3ScrollGeometry.Rect scrollTrack(){var b=bar();return b.thumb()==null?null:b.track();}
    public Jx3ScrollGeometry.Rect scrollThumb(){return bar().thumb();}
    public boolean dragging(){return dragging||child!=null&&child.dragging();}
    private void position(int step){
        var next=content.atStep(step);if(next.position()!=content.position()){child=null;childIndex=-1;}content=next;
    }
    public boolean pressScroll(double x,double y,int button){
        if(child!=null&&child.contains(x,y))return child.pressScroll(x,y,button);
        var b=bar();if(b.thumb()==null||!b.track().contains(x,y))return false;
        if(button==0){
            child=null;childIndex=-1;wheelRemainder=0;
            if(b.thumb().contains(x,y)){dragging=true;grabOffset=y-b.thumb().y();}
            else position(b.pagedPosition(y));
        }
        return true;
    }
    public boolean drag(double x,double y,int button){
        if(child!=null&&child.drag(x,y,button))return true;
        if(!dragging||button!=0)return false;position(bar().draggedPosition(y,grabOffset));return true;
    }
    public boolean release(int button){
        boolean handled=child!=null&&child.release(button);
        if(dragging&&button==0){dragging=false;handled=true;}return handled;
    }
    public boolean scroll(double x,double y,double amount){
        if(child!=null&&child.contains(x,y))return child.scroll(x,y,amount);
        if(!containsPanel(x,y))return false;
        wheelRemainder+=amount;int steps=(int)wheelRemainder;wheelRemainder-=steps;
        position((int)Math.max(0,Math.min(content.maximum(),(long)content.position()-steps)));return true;
    }
    public Jx3Layout.Rect rowHit(String label){return hit(entry->entry.label().equals(label));}
    public Jx3Layout.Rect iconHit(String sprite){return hit(entry->sprite.equals(entry.icon()));}
    private Jx3Layout.Rect hit(java.util.function.Predicate<Entry> matches){
        if(child!=null){var hit=child.hit(matches);if(hit!=null)return hit;}
        for(int i=0;i<entries.size();i++)if(matches.test(entries.get(i))&&content.visible(i)){
            double top=geometry.y()+geometry.padding(),y=Math.max(0,content.rowTop(i))/2d;
            double bottom=Math.min(content.viewHeight(),content.rowTop(i)+content.rowHeight(i))/2d;
            int a=(int)Math.round(top+y),b=(int)Math.round(top+bottom);
            return new Jx3Layout.Rect(geometry.x()+geometry.padding(),a,geometry.itemWidth(),b-a);
        }
        return null;
    }
    private void child(int index){
        if(index==childIndex)return;var entry=entries.get(index);childIndex=index;
        child=rich(entry.children(),geometry.x()+geometry.width(),(int)Math.round(geometry.y()+geometry.padding()+content.rowTop(index)/2d),viewportWidth,viewportHeight);
        if(child.geometry.x()<geometry.x()+geometry.width())
            child=rich(entry.children(),Math.max(0,geometry.x()-child.geometry.width()),(int)Math.round(geometry.y()+geometry.padding()+content.rowTop(index)/2d),viewportWidth,viewportHeight);
    }
    public boolean click(double x,double y,int button){
        if(child!=null&&child.contains(x,y))return child.click(x,y,button);
        if(!containsPanel(x,y))return false;if(pressScroll(x,y,button))return true;int index=itemAt(x,y);if(button!=0||index<0)return true;
        var entry=entries.get(index);if(!entry.enabled()||entry.divider())return true;
        if(!entry.children().isEmpty()&&entry.action()==null){child(index);return true;}
        if(entry.action()!=null)entry.action().run();return true;
    }
    private static void image(GuiGraphics graphics,String sprite,String section,float x,float y,float width,float height){
        var source=Jx3UiSkin.layout("popup");Jx3OriginalImage.draw(graphics,sprite,source.number(section,"ImageType",0),source.number(section,"Alpha",255),x,y,width,height,.5f);
    }
    public void render(GuiGraphics graphics,double mouseX,double mouseY){
        if(Jx3ScreenLayers.defer(graphics,Jx3UiSkin.layout("popup"),()->render(graphics,mouseX,mouseY)))return;
        int selected=itemAt(mouseX,mouseY);
        if((child==null||!child.contains(mouseX,mouseY))&&selected>=0&&entries.get(selected).enabled()){
            if(!entries.get(selected).children().isEmpty())child(selected);
            else if(selected!=childIndex){child=null;childIndex=-1;}
        }
        graphics.flush();graphics.pose().pushPose();graphics.pose().translate(0,0,650);
        try{
            var original=Jx3UiSkin.layout("popup");
            Jx3OriginalImage.draw(graphics,"popup/image_bg",original.number("Image_Bg","ImageType",10),original.number("Image_Bg","Alpha",255),geometry.x(),geometry.y(),geometry.width(),geometry.height(),.5f);
            int left=geometry.x()+geometry.padding(),top=geometry.y()+geometry.padding();
            Jx3GuiGraphics.localScissor(graphics,left,top,left+geometry.itemWidth(),top+(content.viewHeight()+1)/2);
            try{
                for(int i=0;i<entries.size();i++){
                    if(!content.visible(i))continue;
                    var entry=entries.get(i);float y=top+content.rowTop(i)/2f,h=content.rowHeight(i)/2f;int x=left;
                    if(entry.divider()){image(graphics,"popup/image_devide","Image_Devide",x,y,geometry.itemWidth(),h);continue;}
                    if(entry.style()!=null)image(graphics,entry.style().background(),"Image_ItemBg",x,y,geometry.itemWidth(),h);
                    if(i==selected&&entry.enabled())image(graphics,entry.style()==null?"popup/image_over":entry.style().hover(),"Image_Over",x,y,geometry.itemWidth(),h);
                    if(entry.checked()||checked!=null&&checked.test(i)){
                        String section=entry.checkStyle()==CheckStyle.MULTI?"Image_MCheck":"Image_Check";
                        String sprite=entry.checkStyle()==CheckStyle.MULTI?"popup/image_mcheck":"popup/image_check";
                        float size=original.number(section,"Width",20)/2f;image(graphics,sprite,section,x,y+(h-size)/2,size,size);
                    }
                    int scheme=entry.enabled()?18:161;
                    graphics.drawString(Jx3UiSkin.font(scheme),entry.label(),x+checkWidth,y+(h-Jx3UiSkin.fontHeight(scheme))/2f,Jx3UiSkin.textColor(scheme,"",0xFFF0F0F0),false);
                    if(entry.icon()!=null){float size=original.number("Image_Icon","Width",20)/2f;float iconX=entry.label().isEmpty()?geometry.x()+(geometry.width()-size)/2:geometry.x()+geometry.width()-geometry.padding()-size;image(graphics,entry.icon(),"Image_Icon",iconX,y+(h-size)/2,size,size);}
                    if(!entry.children().isEmpty()){
                        var sprite=Jx3UiSkin.sprite("popup/image_child");if(sprite!=null){float sw=sprite.width/2f,sh=sprite.height/2f;image(graphics,"popup/image_child","Image_Child",geometry.x()+geometry.width()-geometry.padding()-sw,y+(h-sh)/2,sw,sh);}
                    }
                }
            }finally{graphics.disableScissor();}
            if(child!=null)child.render(graphics,mouseX,mouseY);
        }finally{graphics.flush();graphics.pose().popPose();}
    }
}
