package com.ultimate_kevin.mirror_moon_engine.rpg.client;

/** Original UI/Script/force.lua GetForceFontColor branch order and RGB values. */
final class Jx3ForceNameColor {
    private Jx3ForceNameColor() {}

    static int resolve(boolean self,boolean party,boolean fakeAlly,boolean enemy,
                       boolean neutral,boolean ally,boolean softMode) {
        if(self)return 0xFFFFFF00;
        if(party)return 0xFF7E7EFF;
        if(fakeAlly)return 0xFF00C848;
        if(enemy)return softMode?0xFFFF5656:0xFFFF0000;
        if(neutral)return 0xFFFFFF00;
        if(ally)return 0xFF00C848;
        return softMode?0xFFFF5656:0xFFFF0000;
    }
}
