package com.ultimate_kevin.mirror_moon_engine.rpg.model;

/** Item.lua GetItemFontColorByQuality, lines1453–1472 of the 9976 source. */
public final class Jx3EquipmentQuality {
    private Jx3EquipmentQuality() {}
    public static int color(int quality){
        return switch(quality){
            case 1->0xFAFAFA;
            case 2->0x00D24B;
            case 3->0x007EFF;
            case 4->0xFF2DFF;
            case 5->0xFFA500;
            default->0xA9A9A9;
        };
    }
}
