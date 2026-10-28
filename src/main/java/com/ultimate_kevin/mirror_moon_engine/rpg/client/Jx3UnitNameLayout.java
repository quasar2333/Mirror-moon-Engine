package com.ultimate_kevin.mirror_moon_engine.rpg.client;

/** Target12's single, implicitly autosized Text_Target in its centered HandleType=3 row. */
final class Jx3UnitNameLayout {
    private Jx3UnitNameLayout() {}

    static Jx3ControlLayout.Box target(Jx3Layout source,double textWidth,double textHeight) {
        var parent=source.rectangle("Handle_Name",0,0);
        // Missing Text width/height enables KItemText's AutoSize on SetText. ShowAll=0 then
        // takes the ordinary item branch in FormatAllItemPos, retaining that measured size.
        double width=parent.width()*.5,height=parent.height()*.5;
        int horizontal=source.number("Handle_Name","HAlign",0);
        int vertical=source.number("Handle_Name","ContentVAlign",0);
        double dx=horizontal==1?(width-textWidth)*.5:horizontal==2?width-textWidth:0;
        double dy=vertical==1?(height-textHeight)*.5:vertical==2?height-textHeight:0;
        return new Jx3ControlLayout.Box(parent.x()*.5+dx,parent.y()*.5+dy,textWidth,textHeight);
    }
}
