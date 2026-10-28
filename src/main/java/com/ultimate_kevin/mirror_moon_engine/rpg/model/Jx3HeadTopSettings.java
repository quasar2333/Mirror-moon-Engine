package com.ultimate_kevin.mirror_moon_engine.rpg.model;

import java.util.Set;

/** Original caption pixel units; defaults retain the preceding installed appearance. */
public final class Jx3HeadTopSettings {
    public int size=24,border=1,span=0,width=62,height=6,barBorder=1,color=0;
    public String preset="CheckBox_Custom";

    public void validate(){
        if(size<20||size>32||border<0||border>4||span<0||span>4||width<50||width>200
                ||height<5||height>40||barBorder<1||barBorder>2||color<0||color>0xFFFFFF
                ||preset==null||!Set.of("CheckBox_Custom","CheckBox_Default","CheckBox_Clear","CheckBox_Simple").contains(preset))
            throw new IllegalArgumentException("头顶文字设置无效");
    }
}
