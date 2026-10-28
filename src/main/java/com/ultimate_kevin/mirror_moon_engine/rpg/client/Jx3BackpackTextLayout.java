package com.ultimate_kevin.mirror_moon_engine.rpg.client;

import java.util.Map;

/** BigBagPanel.UpdateSize changes these bounds in source pixels before text alignment. */
final class Jx3BackpackTextLayout {
    private Jx3BackpackTextLayout() {}

    static Jx3Layout resized(Jx3Layout source, int sourceWidth, int sourceHeight) {
        int moneyWidth = 0;
        for (String child : source.names()) {
            if (source.value(child, "._Parent", "").equals("Handle_Money")) {
                // This original handle has three fixed, absolutely positioned children.
                if (source.number(child, "PosType", 0) != 0)
                    throw new IllegalArgumentException("Money child requires original flow layout: " + child);
                moneyWidth = Math.max(moneyWidth, source.number(child, "Left", 0)
                        + source.number(child, "Width", 0));
            }
        }
        var changes=new java.util.LinkedHashMap<String,Map<String,Integer>>();
        changes.put("Text_Title",Map.of("Width",sourceWidth));
        changes.put("Handle_Money",Map.of("Left",sourceWidth-moneyWidth-23,"Top",sourceHeight-40));
        if(source.contains("Image_Bg_Title"))changes.put("Image_Bg_Title",Map.of("Width",sourceWidth));
        if(source.contains("Image_HBg"))changes.put("Image_HBg",Map.of("Width",sourceWidth,
                "Height",sourceHeight-source.number("Image_HBg","Top",33)));
        if(source.contains("Image_TextureR"))changes.put("Image_TextureR",Map.of("Left",sourceWidth-source.number("Image_TextureR","Width",172)));
        int titleHeight=source.number("Image_Bg_Title","Height",33);
        for(String section:java.util.List.of("Image_Line","Image_Line_1"))if(source.contains(section)) {
            var resized=Jx3ControlLayout.stretch(source,section,Jx3ControlLayout.within(source,section,source.root()),sourceWidth,titleHeight);
            // UpdateSize subtracts168 from the sub-filter line for the ordinary, non-extended bag.
            changes.put(section,Map.of("Width",(int)resized.width()-(section.equals("Image_Line_1")?168:0),"Height",(int)resized.height()));
        }
        return source.withNumbers(changes);
    }
}
