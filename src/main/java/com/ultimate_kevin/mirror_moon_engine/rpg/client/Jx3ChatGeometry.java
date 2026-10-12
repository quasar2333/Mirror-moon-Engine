package com.ultimate_kevin.mirror_moon_engine.rpg.client;

import java.util.*;

/** Adapts verified ChatPanel_Base.Resize/UpdateHandleMsg and EditBox.AdjustPos equations. */
public final class Jx3ChatGeometry {
    private Jx3ChatGeometry() {}
    public static Jx3Layout resize(Jx3Layout source,int width,int height,boolean search) {
        if(width<200 || height<120 || width>8192 || height>8192)throw new IllegalArgumentException("聊天尺寸不符合原最小窗口限制");
        var updates=new LinkedHashMap<String,Map<String,Integer>>();
        int dragWidth=source.number("Btn_DragTopRight","Width",16);
        int endWidth=source.number("Btn_End","Width",18);
        int searchWidth=width-source.number("Handle_Message","Left",25)
                -source.number("Image_SearchAreaBg","Left",2)*2-dragWidth;
        updates.put(source.root(),Map.of("Width",source.number("Wnd_Message","Left",0)+width,
                "Height",source.number("Wnd_Message","Top",26)+height));
        updates.put("Wnd_Message",Map.of("Width",width,"Height",height));
        updates.put("Handle_Total",Map.of("Width",width,"Height",height));
        updates.put("Shadow_Back",Map.of("Width",width-source.number("Shadow_Back","Left",4),"Height",height));
        updates.put("Image_TitleBg",Map.of("Width",width-source.number("Image_TitleBg","Left",4)));
        updates.put("CheckBox_Title",Map.of("Top",0));
        updates.put("CheckBox_Search",Map.of("Left",width-source.number("CheckBox_Search","Width",24)-dragWidth));
        updates.put("Wnd_Search",Map.of("Width",searchWidth));
        updates.put("Image_SearchAreaBg",Map.of("Width",searchWidth));
        updates.put("Image_SearchBg",Map.of("Width",searchWidth));
        updates.put("Edit_Search",Map.of("Width",searchWidth-source.number("Btn_ClearSearch","Width",16)
                -source.number("Edit_Search","Left",5)*2));
        updates.put("Btn_ClearSearch",Map.of("Left",searchWidth-source.number("Btn_ClearSearch","Width",16)));
        int areaY=search?source.number("Wnd_Search","Top",0)+source.number("Wnd_Search","Height",27):0;
        updates.put("Handle_Message",Map.of("Top",areaY,"Width",width-source.number("Handle_Message","Left",25),"Height",height-areaY));
        for(String name:List.of("Scroll_Msg","Handle_ScrollBg","Image_ScrollBg")) updates.put(name,Map.of("Height",height-endWidth*4));
        updates.put("Btn_End",Map.of("Top",height-endWidth));
        updates.put("Btn_PageDown",Map.of("Top",height-endWidth*2));
        return source.withNumbers(updates);
    }
    public static Jx3Layout input(Jx3Layout source,int width) {
        int delta=width-source.width();
        if(width<1 || source.number("Edit_Input","Width",260)+delta<1)throw new IllegalArgumentException("原聊天输入框宽度不足");
        var updates=new LinkedHashMap<String,Map<String,Integer>>();
        updates.put(source.root(),Map.of("Width",width));
        updates.put("Edit_Input",Map.of("Width",source.number("Edit_Input","Width",260)+delta));
        updates.put("Btn_Enter",Map.of("Left",source.number("Btn_Enter","Left",370)+delta));
        updates.put("Image_BgC",Map.of("Width",width-4));
        return source.withNumbers(updates);
    }
}
