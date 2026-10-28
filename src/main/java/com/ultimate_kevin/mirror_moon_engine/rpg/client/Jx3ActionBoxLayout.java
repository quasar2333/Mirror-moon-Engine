package com.ultimate_kevin.mirror_moon_engine.rpg.client;

import java.nio.charset.StandardCharsets;
import net.minecraft.client.gui.GuiGraphics;

/** ActionBar.Init's generated44px Box,46px advance and15/23 text templates. */
final class Jx3ActionBoxLayout {
    static final int STEP=com.ultimate_kevin.mirror_moon_engine.rpg.model.Jx3ActionBarGeometry.STEP;
    private static final Jx3Layout TEXT=Jx3Layout.read(("[ActionBar]\n._WndType=WndFrame\nWidth=48\nHeight=50\n"
            +"[Key]\n._WndType=Text\n._Parent=ActionBar\nWidth=44\nHeight=20\nFontScheme=15\n"
            +"[Count]\n._WndType=Text\n._Parent=ActionBar\nWidth=44\nHeight=20\nFontScheme=15\nHAlign=2\nVAlign=2\n"
            +"[Cooldown]\n._WndType=Text\n._Parent=ActionBar\nWidth=44\nHeight=44\nFontScheme=23\nHAlign=1\nVAlign=1\n")
            .getBytes(StandardCharsets.US_ASCII));
    private static final Jx3Layout FLASH=TEXT.withFontScheme("Cooldown",235);
    private Jx3ActionBoxLayout() {}
    static Jx3ControlLayout.Box object(int column){return new Jx3ControlLayout.Box(column*STEP+1.5,1,22,22);}
    static Jx3ControlLayout.Box cooldownText(int column){return new Jx3ControlLayout.Box(column*STEP+2,1.5,22,22);}
    static Jx3ControlLayout.Box key(int column){return new Jx3ControlLayout.Box(column*STEP+1.5,1,22,10);}
    static Jx3ControlLayout.Box count(int column){return new Jx3ControlLayout.Box(column*STEP+1.5,14,22,10);}
    static int column(double x,double y,int count){
        int column=(int)Math.floor((x-1.5)/STEP);
        return column>=0&&column<count&&object(column).contains(x,y)?column:-1;
    }
    static int cooldownFont(double ticks){double seconds=ticks/20;return seconds>0&&seconds<4&&seconds%1>.5?235:23;}
    static void text(GuiGraphics graphics,String section,String text,Jx3ControlLayout.Box box,int scheme){
        Jx3OriginalText.drawColoredLineBox(graphics,scheme==235?FLASH:TEXT,section,text,
                (float)box.x(),(float)box.y(),(float)box.width(),(float)box.height(),Jx3UiSkin.textColor(scheme,"",0xFFFFFFFF));
    }
    static void charges(GuiGraphics graphics,String text,Jx3ControlLayout.Box box){
        text+=" "; // Box.UpdateSkillBoxObject appends one space before RIGHT_BOTTOM placement.
        var face=Jx3UiSkin.font(15);
        graphics.drawString(face,text,(float)(box.x()+box.width()-face.getSplitter().stringWidth(text)),
                (float)(box.y()+box.height()-Jx3UiSkin.fontHeight(15)),Jx3UiSkin.textColor(15,"",0xFFFFFFFF),false);
    }
}
