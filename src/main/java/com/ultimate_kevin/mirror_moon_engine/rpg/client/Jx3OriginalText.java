package com.ultimate_kevin.mirror_moon_engine.rpg.client;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.Font;
import net.minecraft.network.chat.Style;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.StringDecomposer;
import java.util.ArrayList;
import java.util.List;

/** Original FontScheme, HAlign and VAlign in the half-size design canvas. */
public final class Jx3OriginalText {
    private Jx3OriginalText() {}

    static Jx3TextLine.Fitted line(Jx3Layout layout,String section,String value,float width) {
        var font=Jx3UiSkin.font(layout.number(section,"FontScheme",0));
        double gap=spacing(layout,section);
        return Jx3TextLine.fit(value,width,layout.number(section,"ShowAll",1)!=0,
                layout.number(section,"AutoEtc",0)!=0,
                limit -> prefix(font,value,width,limit,gap),text -> measure(font,text,gap));
    }

    private static double spacing(Jx3Layout layout,String section) {
        return Jx3TextSpacing.sourceGap(layout.decimal(section,"FontSpacing",0));
    }

    private static List<Integer> glyphEnds(String value) {
        var ends=new ArrayList<Integer>();
        StringDecomposer.iterateFormatted(value,Style.EMPTY,(index,style,codepoint)->{
            ends.add(index+Character.charCount(codepoint));return true;
        });
        return ends;
    }

    private static double measure(Font font,String value,double gap) {
        float advance=font.getSplitter().stringWidth(value);
        return gap==0?advance:Jx3TextSpacing.width(advance,glyphEnds(value).size(),gap);
    }

    private static String prefix(Font font,String value,float width,int coarseWidth,double gap) {
        return gap==0?font.plainSubstrByWidth(value,coarseWidth):
                Jx3TextSpacing.prefix(value,width,glyphEnds(value),text->measure(font,text,gap));
    }

    private static void drawText(GuiGraphics graphics,Font font,String value,float x,float y,int color,double gap) {
        if(gap==0){graphics.drawString(font,value,x,y,color,false);return;}
        float[] cursor={x};
        StringDecomposer.iterateFormatted(value,Style.EMPTY,(index,style,codepoint)->{
            var glyph=FormattedCharSequence.codepoint(codepoint,style);
            graphics.drawString(font,glyph,cursor[0],y,color,false);
            cursor[0]+=(float)(font.getSplitter().stringWidth(glyph)+gap);return true;
        });
    }

    static Jx3TextFlow.Flow flow(Jx3Layout layout, String section, String value, float width, float height) {
        int scheme = layout.number(section, "FontScheme", 0);
        var font = Jx3UiSkin.font(scheme);
        double gap=spacing(layout,section);
        return Jx3TextFlow.horizontal(value, width, height, Jx3UiSkin.fontHeight(scheme),
                layout.decimal(section, "RowSpacing", 0) * .5,
                layout.number(section, "ShowAll", 1) != 0, layout.number(section, "AutoEtc", 0) != 0,
                (text,limit)->prefix(font,text,width,limit,gap),text->measure(font,text,gap));
    }

    static boolean vertical(Jx3Layout layout, String section) {
        return layout.number(section,"Vertical",0)!=0 || Jx3UiSkin.fontVertical(layout.number(section,"FontScheme",0));
    }

    private static double verticalLength(String value, float advance, double gap) {
        int count=glyphEnds(value).size();
        return Jx3TextSpacing.width(count*advance,count,gap);
    }

    static Jx3TextLine.Fitted verticalLine(Jx3Layout layout, String section, String value, float limit) {
        float advance=Jx3UiSkin.verticalAdvance(layout.number(section,"FontScheme",0));
        double gap=spacing(layout,section);
        return Jx3TextLine.fit(value,limit,layout.number(section,"ShowAll",1)!=0,
                layout.number(section,"AutoEtc",0)!=0,
                ignored->Jx3TextSpacing.prefix(value,limit,glyphEnds(value),text->verticalLength(text,advance,gap)),
                text->verticalLength(text,advance,gap));
    }

    static Jx3TextFlow.Flow columns(Jx3Layout layout, String section, String value, float width, float height) {
        int scheme=layout.number(section,"FontScheme",0);
        float advance=Jx3UiSkin.verticalAdvance(scheme);
        double gap=spacing(layout,section);
        return Jx3TextColumns.flow(value,width,height,Jx3UiSkin.columnWidth(scheme),
                layout.decimal(section,"RowSpacing",0)*.5,layout.number(section,"ShowAll",1)!=0,
                layout.number(section,"AutoEtc",0)!=0,
                (text,ignored)->Jx3TextSpacing.prefix(text,height,glyphEnds(text),part->verticalLength(part,advance,gap)),
                text->verticalLength(text,advance,gap));
    }

    private static void drawColumn(GuiGraphics graphics, Font font, String value, float x, float y,
                                   int color, float advance, double gap) {
        float[] cursor={y};
        StringDecomposer.iterateFormatted(value,Style.EMPTY,(index,style,codepoint)->{
            graphics.drawString(font,FormattedCharSequence.codepoint(codepoint,style),x,cursor[0],color,false);
            cursor[0]+=(float)(advance+gap);return true;
        });
    }

    public static void draw(GuiGraphics graphics, Jx3Layout layout, String section,
                            String value, int originX, int originY, int color) {
        if(!layout.contains(section))return;
        var box = layout.rectangle(section, 0, 0);
        drawBox(graphics, layout, section, value, (float) (originX + box.x() * .5),
                (float) (originY + box.y() * .5), box.width() * .5f, box.height() * .5f, color);
    }

    public static void drawBox(GuiGraphics graphics, Jx3Layout layout, String section, String value,
                               float x, float y, float width, float height, int color) {
        int scheme = layout.number(section, "FontScheme", 0);
        var font = Jx3UiSkin.font(scheme);
        if (vertical(layout,section)) {
            int textColor=Jx3UiSkin.textColor(scheme,layout.value(section,"FontColor",""),color);
            float advance=Jx3UiSkin.verticalAdvance(scheme);
            double gap=spacing(layout,section);
            if(layout.number(section,"MultiLine",0)==0){
                // KGUI passes the control's width limit to its single-line extent API even in vertical mode.
                var line=verticalLine(layout,section,value,width);
                float columnX=Jx3TextLine.origin(x,width,Jx3UiSkin.columnWidth(scheme),layout.number(section,"HAlign",0));
                float columnY=Jx3TextLine.origin(y,height,line.alignmentWidth(),layout.number(section,"VAlign",0));
                drawColumn(graphics,font,line.text(),columnX,columnY,textColor,advance,gap);
            }else{
                var columns=columns(layout,section,value,width,height);
                for(int index=0;index<columns.rows().size();index++){
                    var column=columns.rows().get(index);
                    float columnX=Jx3TextColumns.x(x,width,columns,layout.number(section,"HAlign",0),layout.number(section,"VertLtoR",0)!=0,index);
                    float columnY=Jx3TextLine.origin(y,height,column.alignmentWidth(),layout.number(section,"VAlign",0));
                    drawColumn(graphics,font,column.text(),columnX,columnY,textColor,advance,gap);
                }
            }
            return;
        }
        if (layout.number(section,"MultiLine",0)==0) {
            drawColoredLineBox(graphics,layout,section,value,x,y,width,height,
                    Jx3UiSkin.textColor(scheme,layout.value(section,"FontColor",""),color));
            return;
        }
        if (layout.number(section,"MultiLine",0)!=0) {
            var flow = flow(layout, section, value, width, height);
            float rowY = Jx3TextLine.origin(y, height, flow.height(), layout.number(section,"VAlign",0));
            int textColor = Jx3UiSkin.textColor(scheme, layout.value(section,"FontColor",""), color);
            for (var row : flow.rows()) {
                float rowX = Jx3TextLine.origin(x, width, row.alignmentWidth(), layout.number(section,"HAlign",0));
                drawText(graphics,font,row.text(),rowX,rowY,textColor,spacing(layout,section));
                rowY += (float) (flow.lineHeight() + flow.rowSpacing());
            }
            return;
        }
    }

    /** SetFontColor overrides the scheme's body color while preserving its face and border. */
    static void drawColoredLineBox(GuiGraphics graphics,Jx3Layout layout,String section,String value,
                                   float x,float y,float width,float height,int color) {
        int scheme=layout.number(section,"FontScheme",0);
        var line=line(layout,section,value,width);
        x=Jx3TextLine.origin(x,width,line.alignmentWidth(),layout.number(section,"HAlign",0));
        y=Jx3TextLine.origin(y,height,Jx3UiSkin.fontHeight(scheme),layout.number(section,"VAlign",0));
        drawText(graphics,Jx3UiSkin.font(scheme),line.text(),x,y,color,spacing(layout,section));
    }

    /** Explicit original clipping/AutoEtc mode for authored names in fixed skill cells. */
    static void drawEllipsizedBox(GuiGraphics graphics, Jx3Layout layout, String section, String value,
                                  float x, float y, float width, float height, int color) {
        int scheme = layout.number(section, "FontScheme", 0);
        var font = Jx3UiSkin.font(scheme);
        double gap=spacing(layout,section);
        var line = Jx3TextLine.fit(value, width, false, true,
                limit -> prefix(font,value,width,limit,gap),text->measure(font,text,gap));
        x = Jx3TextLine.origin(x, width, line.alignmentWidth(), layout.number(section, "HAlign", 0));
        y = Jx3TextLine.origin(y, height, Jx3UiSkin.fontHeight(scheme), layout.number(section, "VAlign", 0));
        drawText(graphics,font,line.text(),x,y,Jx3UiSkin.textColor(scheme,layout.value(section,"FontColor",""),color),gap);
    }
}
