package com.ultimate_kevin.mirror_moon_engine.rpg.client;

import com.ultimate_kevin.mirror_moon_engine.rpg.model.Jx3AttributeText;
import net.minecraft.client.StringSplitter;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.locale.Language;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.StringDecomposer;
import java.util.ArrayList;
import java.util.List;
import java.util.function.IntToDoubleFunction;

/** Retains original FontScheme identity through wrapping and per-run drawing. */
final class Jx3MessageText {
    private static final String PREFIX="message_font/";
    @FunctionalInterface interface Advance { float width(int scheme,int character,Style style); }
    record Part(int scheme,FormattedCharSequence text,float width) {}
    record Row(List<Part> parts,float width,float height) {}
    record Flow(List<Row> rows,float width,float height,float spacing) {}
    private Jx3MessageText() {}

    private static int scheme(Style style){return Integer.parseInt(style.getFont().getPath().substring(PREFIX.length()));}

    static Flow layout(List<Jx3AttributeText.Fragment> fragments,int width,float spacing,Advance advance,IntToDoubleFunction height){
        if(width<1||!Float.isFinite(spacing)||fragments==null||fragments.size()>32)throw new IllegalArgumentException("Invalid original message text");
        var message=Component.empty();int length=0;
        for(var fragment:fragments){
            if(fragment.fontScheme()<0||fragment.fontScheme()>1023||fragment.text()==null||(length+=fragment.text().length())>8192)
                throw new IllegalArgumentException("Invalid original message fragment");
            // These identifiers are local layout markers, never resource/font aliases.
            var id=new ResourceLocation("mirror_moon_engine",PREFIX+fragment.fontScheme());
            var segment=new StringBuilder();Style[] current={null};
            StringDecomposer.iterateFormatted(fragment.text(),Style.EMPTY,(index,style,character)->{
                // Legacy color/reset codes clear Style.font; restore the source scheme
                // after decoding so they cannot switch layout back to minecraft:default.
                var original=style.withFont(id);
                if(current[0]!=null&&!current[0].equals(original)){
                    message.append(Component.literal(segment.toString()).setStyle(current[0]));segment.setLength(0);
                }
                current[0]=original;segment.appendCodePoint(character);return true;
            });
            if(!segment.isEmpty())message.append(Component.literal(segment.toString()).setStyle(current[0]));
        }
        var splitter=new StringSplitter((character,style)->advance.width(scheme(style),character,style));
        var rows=new ArrayList<Row>();float maximum=0,total=0;
        for(var line:Language.getInstance().getVisualOrder(splitter.splitLines(message,width,Style.EMPTY))){
            var parts=new ArrayList<Part>();var glyphs=new ArrayList<FormattedCharSequence>();int[] current={-1};
            line.accept((index,style,character)->{
                int next=scheme(style);
                if(current[0]>=0&&current[0]!=next){add(parts,current[0],glyphs,splitter);glyphs.clear();}
                current[0]=next;glyphs.add(FormattedCharSequence.codepoint(character,style));return true;
            });
            if(current[0]>=0)add(parts,current[0],glyphs,splitter);
            float rowWidth=0,rowHeight=0;
            for(var part:parts){rowWidth+=part.width();rowHeight=Math.max(rowHeight,(float)height.applyAsDouble(part.scheme()));}
            if(parts.isEmpty())rowHeight=(float)height.applyAsDouble(18);
            rows.add(new Row(List.copyOf(parts),rowWidth,rowHeight));maximum=Math.max(maximum,rowWidth);
            total+=rowHeight+(rows.size()>1?spacing:0);
        }
        return new Flow(List.copyOf(rows),maximum,total,spacing);
    }

    private static void add(List<Part> parts,int scheme,List<FormattedCharSequence> glyphs,StringSplitter splitter){
        var text=FormattedCharSequence.composite(List.copyOf(glyphs));
        parts.add(new Part(scheme,text,splitter.stringWidth(text)));
    }

    static Flow layout(List<Jx3AttributeText.Fragment> fragments,int width,float spacing){
        return layout(fragments,width,spacing,(scheme,character,style)->Jx3UiSkin.font(scheme).getSplitter()
                .stringWidth(FormattedCharSequence.codepoint(character,style)),Jx3UiSkin::fontHeight);
    }

    static void draw(GuiGraphics graphics,Flow flow,float left,float top,float width){
        float y=top;
        for(var row:flow.rows()){
            float x=Jx3TextLine.origin(left,width,row.width(),1);
            for(var part:row.parts()){
                graphics.drawString(Jx3UiSkin.font(part.scheme()),part.text(),x,y,
                        Jx3UiSkin.textColor(part.scheme(),"",0xFFFFFFFF),false);
                x+=part.width();
            }
            y+=row.height()+flow.spacing();
        }
    }
}
