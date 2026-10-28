package com.ultimate_kevin.mirror_moon_engine.rpg.client;

import java.util.LinkedHashMap;
import java.util.Map;

/** BigBankPanel.UpdateSize positions, in original source pixels. */
final class Jx3BankControlLayout {
    private Jx3BankControlLayout() {}

    static Jx3Layout resized(Jx3Layout source,int width,int height) {
        var changes=new LinkedHashMap<String,Map<String,Integer>>();
        changes.put("Btn_CU",Map.of("Left",62,"Top",height-40));
        changes.put("Btn_Stack",Map.of("Left",138,"Top",height-40));
        changes.put("Btn_Close",Map.of("Left",width-39,"Top",1));
        changes.put("Wnd_Selector",Map.of("Left",width-source.number("Wnd_Selector","Width",180)+1));
        changes.put("Text_Title",Map.of("Width",width,"Height",33));
        changes.put("Image_Bg_Title",Map.of("Width",width,"Height",33));
        changes.put("Image_HBg",Map.of("Width",width,"Height",height-33));
        changes.put("Image_TextureR",Map.of("Left",width-172,"Top",0));
        for(String section:new String[]{"Image_Line","Image_Line_1"}) {
            var original=Jx3ControlLayout.within(source,section,source.value(section,"._Parent",""));
            var stretched=Jx3ControlLayout.stretch(source,section,original,width,33);
            changes.put(section,Map.of("Width",(int)stretched.width(),"Height",(int)stretched.height()));
        }
        return source.withNumbers(changes);
    }
}
