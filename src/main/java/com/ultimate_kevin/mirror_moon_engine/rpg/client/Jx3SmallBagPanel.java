package com.ultimate_kevin.mirror_moon_engine.rpg.client;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import java.util.*;
import java.util.function.Consumer;
import org.lwjgl.glfw.GLFW;

/** Original custom-item SmallBag popup. Every selectable row still refers to its real, untouched bag cell. */
final class Jx3SmallBagPanel {
    record Entry(int address,int fingerprint,ItemStack item,boolean enabled,boolean inUse) {
        Entry(int address,int fingerprint,ItemStack item,boolean enabled){this(address,fingerprint,item,enabled,false);}
    }
    private final Jx3Layout source;
    private final String prefix;
    private final boolean miniature;
    private final int columns;
    private final Jx3Layout.Rect anchor;
    private final int canvasWidth,canvasHeight;
    private final Consumer<Entry> accept;
    private final Runnable close;
    private final EditBox search;
    private Jx3SmallBagGeometry geometry;
    private List<Entry> all=List.of(),visible=List.of();
    private int scroll;
    private boolean scrollDragging;
    private double scrollGrab;
    private Entry pressed;
    private final Map<Integer,Long> inUseSince=new HashMap<>();

    Jx3SmallBagPanel(Jx3Layout.Rect anchor,int width,int height,List<Entry> entries,Consumer<Entry> accept,Runnable close){
        this(anchor,width,height,entries,accept,close,false);
    }
    Jx3SmallBagPanel(Jx3Layout.Rect anchor,int width,int height,List<Entry> entries,Consumer<Entry> accept,Runnable close,boolean miniature){
        this.miniature=miniature;prefix=miniature?"small_bag_min":"small_bag";source=Jx3UiSkin.layout(prefix);columns=miniature?4:5;
        if(source==null)throw new IllegalStateException("Original SmallBag layout unavailable");
        this.anchor=anchor;canvasWidth=width;canvasHeight=height;this.accept=accept;this.close=close;
        update(entries);
        var box=rect("Edit_Search");
        search=new Jx3OriginalEditBox(source,"Edit_Search",box,Component.empty());
        search.setHint(Component.literal(Jx3UiSkin.originalText("STR_SERCHRESULT2","")));
        search.setResponder(value->{scroll=0;filter(value);});
    }
    private static int px(int value){return Math.round(value*.5f);}
    void update(List<Entry> entries){
        all=List.copyOf(entries);var active=new HashSet<Integer>();
        for(var entry:all)if(entry.inUse&&!entry.item.isEmpty()){active.add(entry.address);inUseSince.putIfAbsent(entry.address,System.nanoTime()/1_000_000L);}
        inUseSince.keySet().retainAll(active);
        geometry=Jx3SmallBagGeometry.of(source,all.size(),anchor,canvasWidth,canvasHeight);filter(search==null?"":search.getValue());if(search!=null){var at=rect("Edit_Search");search.setPosition(at.x(),at.y());}
    }
    private void filter(String query){String text=query.toLowerCase(Locale.ROOT);visible=all.stream().filter(entry->entry.item.getHoverName().getString().toLowerCase(Locale.ROOT).contains(text)).toList();scroll=Math.max(0,Math.min(scroll,scrollLimit()));}
    private int scrollLimit(){return Math.max(0,px((visible.size()+columns-1)/columns*source.number("Handle_Mode","Height",67))-geometry.listHeight());}
    private Jx3Layout.Rect scrollTrack(){var clip=rect("Handle_Box");var at=rect("ScrollBar_Box");int maximum=source.number("Handle_Box","Height",75)*3+source.number("Wnd_Title","Height",30)/2+1;int padding=maximum-source.number("ScrollBar_Box","Height",224);return new Jx3Layout.Rect(at.x(),clip.y()+px(source.number("ScrollBar_Box","Top",8)),px(source.number("Btn_Box","Width",12)),Math.max(1,clip.height()-px(padding)));}
    private Jx3Layout.Rect scrollThumb(){var track=scrollTrack();int height=Math.min(track.height(),px(source.number("Btn_Box","Height",60)));int y=track.y()+(scrollLimit()==0?0:Math.round(scroll*(track.height()-height)/(float)scrollLimit()));return new Jx3Layout.Rect(track.x(),y,track.width(),height);}
    private Jx3Layout.Rect rect(String section){var b=geometry.layout().rectangle(section,0,0);return new Jx3Layout.Rect(geometry.x()+px(b.x()),geometry.y()+px(b.y()),px(b.width()),px(b.height()));}
    private Jx3Layout.Rect row(int index){var start=rect("Handle_Box");var box=source.within("Box","Handle_Mode",59,59);return new Jx3Layout.Rect(start.x()+px(index%columns*source.number("Handle_Mode","Width",67)+box.x()),start.y()+px(index/columns*source.number("Handle_Mode","Height",67)+box.y())-scroll,px(box.width()),px(box.height()));}
    private void image(GuiGraphics graphics,String section){var at=rect(section);draw(graphics,section,at);}
    private void draw(GuiGraphics graphics,String section,Jx3Layout.Rect at){Jx3OriginalImage.draw(graphics,prefix+"/"+section.toLowerCase(Locale.ROOT),source.number(section,"ImageType",0),source.number(section,"Alpha",255),at.x(),at.y(),at.width(),at.height(),.5f);}
    Jx3Layout.Rect bounds(){return new Jx3Layout.Rect(geometry.x(),geometry.y(),geometry.width(),geometry.height());}
    boolean focused(){return search.isFocused();}
    boolean contains(double x,double y){return bounds().contains(x,y);}
    void render(GuiGraphics graphics,int mx,int my,float partial){
        if(Jx3ScreenLayers.defer(graphics,source,()->render(graphics,mx,my,partial)))return;
        graphics.flush();graphics.pose().pushPose();graphics.pose().translate(0,0,750);
        image(graphics,"Image_BagBg");
        String arrow=geometry.downward()?"Image_ArrowUp":"Image_ArrowDown";var at=rect(arrow);draw(graphics,arrow,new Jx3Layout.Rect(geometry.arrowX(),at.y(),at.width(),at.height()));
        if(!miniature){image(graphics,"Image_Bg1");image(graphics,"Image_EditSearch");search.render(graphics,mx,my,partial);}
        if(!search.getValue().isEmpty()){var clear=rect("Btn_ClearSearch");Jx3UiSkin.drawState(graphics,"small_bag/btn_clearsearch",clear.contains(mx,my)?"hover":"normal",clear.x(),clear.y(),clear.width(),clear.height());}
        var clip=rect("Handle_Box");Entry hovered=null;
        Jx3GuiGraphics.localScissor(graphics,clip.x(),clip.y(),clip.x()+clip.width(),clip.y()+clip.height());
        for(int i=0;i<visible.size();i++){
            var r=row(i);if(r.y()+r.height()<=clip.y()||r.y()>=clip.y()+clip.height())continue;var entry=visible.get(i);
            Jx3UiSkin.drawItemIcon(graphics,entry.item,r.x(),r.y(),r.width());Jx3UiSkin.draw(graphics,Jx3UiSkin.itemQuality(entry.item),r.x(),r.y(),r.width(),r.height());
            if(!entry.enabled&&!entry.item.isEmpty())Jx3UiSkin.draw(graphics,"box/disable",r.x(),r.y(),r.width(),r.height());
            if(pressed!=null&&pressed.address==entry.address)Jx3UiSkin.draw(graphics,"box/pressed",r.x(),r.y(),r.width(),r.height());
            if(r.contains(mx,my)&&clip.contains(mx,my))Jx3UiSkin.draw(graphics,entry.item.isEmpty()?"box/no_object_mouse_over":"box/mouse_over",r.x(),r.y(),r.width(),r.height());
            String state=inUseFrame(entry.address);if(state!=null)Jx3UiSkin.draw(graphics,state,r.x(),r.y(),r.width(),r.height());
            if(entry.item.getCount()>1){String count=Integer.toString(entry.item.getCount());var face=Jx3UiSkin.font(18);graphics.drawString(face,count,r.x()+r.width()-face.width(count),r.y()+r.height()-Math.round(Jx3UiSkin.fontHeight(18)),0xFFFFFFFF,false);}
            if(r.contains(mx,my)&&clip.contains(mx,my))hovered=entry;
        }
        graphics.disableScissor();
        if(scrollLimit()>0){var thumb=scrollThumb();Jx3UiSkin.drawState(graphics,"small_bag/btn_box",scrollDragging?"pressed":thumb.contains(mx,my)?"hover":"normal",thumb.x(),thumb.y(),thumb.width(),thumb.height());}
        if(visible.isEmpty())Jx3OriginalText.draw(graphics,geometry.layout(),"Text_Tips",Jx3UiSkin.originalText("STR_SMALL_BAG_EMPTY_2","").replace("<D0>",Jx3UiSkin.originalText("STR_DIAMOND","")),geometry.x(),geometry.y(),0xFFC0C0C0);
        graphics.flush();graphics.pose().popPose();
        if(hovered!=null&&!hovered.item.isEmpty())graphics.renderTooltip(Jx3UiSkin.font(18),hovered.item,mx,my);
    }
    void click(double x,double y,int button){
        pressed=null;
        if(!contains(x,y)){close.run();return;}
        if(!miniature&&search.isMouseOver(x,y)){if(search.mouseClicked(x,y,button))search.setFocused(true);return;}search.setFocused(false);
        if(button==0&&scrollLimit()>0&&scrollThumb().contains(x,y)){scrollDragging=true;scrollGrab=y-scrollThumb().y();return;}
        if(button==0&&!search.getValue().isEmpty()&&rect("Btn_ClearSearch").contains(x,y)){search.setValue("");return;}
        if(button==0&&rect("Handle_Box").contains(x,y))for(int i=0;i<visible.size();i++)if(row(i).contains(x,y)){var entry=visible.get(i);if(entry.enabled)pressed=entry;return;}
    }
    boolean key(int key,int scan,int modifiers){if(key==GLFW.GLFW_KEY_ESCAPE){close.run();return true;}if(search.isFocused()){search.keyPressed(key,scan,modifiers);return true;}return false;}
    boolean typed(char value,int modifiers){return search.isFocused()&&search.charTyped(value,modifiers);}
    void scroll(double amount){scroll=Math.max(0,scroll-(int)Math.round(amount*px(source.number("Handle_Mode","Height",67))));filter(search.getValue());}
    void drag(double y){if(scrollDragging){var track=scrollTrack();var thumb=scrollThumb();int range=track.height()-thumb.height();if(range>0)scroll=Math.max(0,Math.min(scrollLimit(),(int)Math.round((y-scrollGrab-track.y())*scrollLimit()/range)));}}
    void release(double x,double y,int button){
        scrollDragging=false;var pending=pressed;pressed=null;
        if(button!=0||pending==null||!rect("Handle_Box").contains(x,y))return;
        for(int i=0;i<visible.size();i++){var entry=visible.get(i);if(entry.address==pending.address&&entry.fingerprint==pending.fingerprint&&ItemStack.isSameItemSameTags(entry.item,pending.item)&&entry.enabled&&row(i).contains(x,y)){accept.accept(entry);return;}}
    }
    Set<Integer> inUseAddresses(){return Set.copyOf(inUseSince.keySet());}
    String inUseFrame(int address){var start=inUseSince.get(address);return start==null?null:Jx3UiSkin.animationFrame("box/in_use",System.nanoTime()/1_000_000L-start);}
    boolean pressed(){return pressed!=null;}
    Jx3Layout.Rect entryHit(int address){for(int i=0;i<visible.size();i++)if(visible.get(i).address==address)return row(i);return new Jx3Layout.Rect(-10000,-10000,0,0);}
    Jx3Layout.Rect searchHit(){return rect("Edit_Search");}
    int size(){return visible.size();}
    int enabledCount(){return (int)visible.stream().filter(Entry::enabled).count();}
    String query(){return search.getValue();}
    Jx3Layout.Rect thumbHit(){return scrollThumb();}
}
