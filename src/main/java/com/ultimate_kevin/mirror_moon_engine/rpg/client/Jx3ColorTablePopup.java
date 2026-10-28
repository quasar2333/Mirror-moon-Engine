package com.ultimate_kevin.mirror_moon_engine.rpg.client;

import com.ultimate_kevin.mirror_moon_engine.rpg.model.Jx3ColorTableGeometry;
import net.minecraft.client.gui.GuiGraphics;
import java.util.ArrayList;
import java.util.List;
import java.util.function.IntConsumer;

/** ColorTablePanel.ini/Lua's original palette, hover frame, preview and RGB label. */
final class Jx3ColorTablePopup {
    private final Jx3Layout original;
    private final List<Integer> palette;
    private final IntConsumer selected;
    private final Jx3ColorTableGeometry geometry;
    private int hovered=-1;
    Jx3ColorTablePopup(double x,double y,int screenWidth,int screenHeight,int columns,List<Integer> palette,IntConsumer selected){
        original=Jx3UiSkin.layout("colortable");this.palette=List.copyOf(palette);this.selected=selected;
        var cell=original.within("Shadow_Color","Handle_Color",26,26);
        var slot=original.within("Handle_ColorSpace","Handle_Color",29,29);
        geometry=new Jx3ColorTableGeometry(Jx3ColorTableGeometry.place(x,y,original.width()*.5,original.height()*.5,screenWidth,screenHeight),
                cell.x()*.5,cell.y()*.5,cell.width()*.5,cell.height()*.5,slot.width()*.5,slot.height()*.5,columns,palette.size());
    }
    static boolean ready(){return Jx3UiSkin.layout("colortable")!=null&&Jx3UiSkin.has("colortable/image_color")&&Jx3UiSkin.has("colortable/image_cover");}
    Jx3ColorTableGeometry geometry(){return geometry;}
    int hovered(){return hovered;}
    String preview(){return hovered<0?"":rgb(palette.get(hovered));}
    static String rgb(int color){return "r="+(color>>16&255)+", g="+(color>>8&255)+", b="+(color&255)+".";}
    boolean choose(double x,double y,int button){
        int index=geometry.itemAt(x,y);if(button!=0||index<0)return false;
        selected.accept(palette.get(index));return true;
    }
    void render(GuiGraphics graphics,int mouseX,int mouseY){
        if(Jx3ScreenLayers.defer(graphics,Jx3UiSkin.layout("colortable"),()->render(graphics,mouseX,mouseY)))return;
        var bounds=geometry.bounds();hovered=geometry.itemAt(mouseX,mouseY);
        Jx3OriginalImage.draw(graphics,"colortable/image_color",original.number("Image_Color","ImageType",0),original.number("Image_Color","Alpha",255),
                (float)bounds.x(),(float)bounds.y(),(float)bounds.width(),(float)bounds.height(),.5f);
        var fills=new ArrayList<Jx3OriginalShadow.Fill>();
        int alpha=original.number("Shadow_Color","Alpha",255)<<24;
        for(int i=0;i<palette.size();i++){
            var cell=geometry.cell(i);fills.add(new Jx3OriginalShadow.Fill((float)cell.x(),(float)cell.y(),(float)cell.width(),(float)cell.height(),alpha|palette.get(i)));
        }
        Jx3OriginalShadow.draw(graphics,fills);
        if(hovered<0)return;
        var cell=geometry.cell(hovered);
        Jx3OriginalImage.draw(graphics,"colortable/image_cover",original.number("Image_COver","ImageType",0),original.number("Image_COver","Alpha",255),
                (float)cell.x(),(float)cell.y(),(float)cell.width(),(float)cell.height(),.5f);
        var preview=original.within("Shadow_CCOver","Handle_Color",30,30);
        Jx3OriginalShadow.draw(graphics,new Jx3OriginalShadow.Fill((float)(bounds.x()+preview.x()*.5),(float)(bounds.y()+preview.y()*.5),
                preview.width()*.5f,preview.height()*.5f,(original.number("Shadow_CCOver","Alpha",255)<<24)|palette.get(hovered)));
        var text=original.within("Text_RGB","Handle_Color",180,20);
        Jx3OriginalText.drawBox(graphics,original,"Text_RGB",preview(),(float)(bounds.x()+text.x()*.5),(float)(bounds.y()+text.y()*.5),text.width()*.5f,text.height()*.5f,0xFFFFFFFF);
    }
}
