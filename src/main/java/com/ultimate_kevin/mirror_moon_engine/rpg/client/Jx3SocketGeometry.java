package com.ultimate_kevin.mirror_moon_engine.rpg.client;

import com.ultimate_kevin.mirror_moon_engine.rpg.model.Jx3EquipmentSlot;
import java.util.LinkedHashMap;
import java.util.Map;

/** RefinePanel's vertical slot container and KGUI PosType9 (right of, vertically centered on the preceding item). */
public final class Jx3SocketGeometry {
    private Jx3SocketGeometry() {}

    public static Jx3Layout row(Jx3Layout source,int count,int index) {
        if(count<0||count>3||index<0||index>=Math.max(1,count))throw new IllegalArgumentException("Invalid native socket row");
        var changes=new LinkedHashMap<String,Map<String,Integer>>();
        int title=source.number("Wnd_Title","Height",32),sum=source.number("Wnd_DiamondSum","Height",26),slots=source.number("Wnd_Slots","Height",162);
        int height=source.number("Wnd_Slot","Height",52),container=source.number("WndContainer_Slot","Height",169);
        changes.put("Wnd_Title",Map.of("Top",0));changes.put("Wnd_DiamondSum",Map.of("Top",title));
        changes.put("Wnd_Slots",Map.of("Top",title+sum));changes.put("Wnd_DiamondALL",Map.of("Top",title+sum+slots));
        changes.put("Wnd_Slot",Map.of("Top",Math.max(0,(container-count*height)/2)+index*height));
        changes.put("Text_DiamondSumNum",after(source,"Text_NumTitle","Text_DiamondSumNum"));
        changes.put("Text_DiamondSumLevel",after(source,"Text_LevelTitle","Text_DiamondSumLevel"));
        return source.withNumbers(changes);
    }

    private static Map<String,Integer> after(Jx3Layout source,String previous,String current) {
        if(source.number(current,"PosType",0)!=9||!source.value(previous,"._Parent","").equals(source.value(current,"._Parent","")))
            throw new IllegalArgumentException("Native socket summary flow changed");
        return Map.of("Left",source.number(previous,"Left",0)+source.number(previous,"Width",0),
                "Top",source.number(previous,"Top",0)+(source.number(previous,"Height",0)-source.number(current,"Height",0))/2);
    }

    public static String titleKey(Jx3EquipmentSlot position,boolean cangjian) {
        // RefinePanel.UpdateDiamondEqName aliases BIG_SWORD before looking up the role's equipment-box list.
        return "REFINE_SLOT_NAME_"+(cangjian&&(position==Jx3EquipmentSlot.MELEE_WEAPON||position==Jx3EquipmentSlot.BIG_SWORD)?"CANG_MELEE_WEAPON":position.name());
    }
}
