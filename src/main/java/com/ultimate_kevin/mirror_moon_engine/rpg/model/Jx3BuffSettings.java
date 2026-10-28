package com.ultimate_kevin.mirror_moon_engine.rpg.model;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/** Desktop UISetting_BuffList defaults. Presentation preferences never change active effects. */
public final class Jx3BuffSettings {
    public static final List<HudLayout.Part> PARTS=List.of(HudLayout.Part.BUFFS,HudLayout.Part.DEBUFFS,HudLayout.Part.TARGET_BUFFS,HudLayout.Part.TARGET_DEBUFFS);
    public static final class ListSettings {
        public int size=40,lines=1;
        public boolean showTime=true,rightToLeft=false;
        public ListSettings() {}
        ListSettings(int size){this.size=size;}
        public int columns(){return (16+lines-1)/lines;}
        void validate(){if(size<12||size>64||lines<1||lines>16)throw new IllegalArgumentException("状态栏图标尺寸或行数无效");}
    }
    public Map<HudLayout.Part,ListSettings> lists=new EnumMap<>(HudLayout.Part.class);
    public boolean simplifyTargetDebuffs=true;
    public Jx3BuffSettings(){for(var part:PARTS)lists.put(part,defaults(part));}
    private static ListSettings defaults(HudLayout.Part part){return new ListSettings(part==HudLayout.Part.BUFFS||part==HudLayout.Part.DEBUFFS?40:35);}
    public ListSettings get(HudLayout.Part part){return lists.get(part);}
    public void validate(){
        if(lists==null)lists=new EnumMap<>(HudLayout.Part.class);
        for(var part:PARTS){if(lists.get(part)==null)lists.put(part,defaults(part));lists.get(part).validate();}
        lists.keySet().retainAll(PARTS);
        // The original target-benefit list has no direction control.
        get(HudLayout.Part.TARGET_BUFFS).rightToLeft=false;
    }
}
