package com.ultimate_kevin.mirror_moon_engine.rpg.client;

import net.minecraft.network.chat.Style;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.StringDecomposer;
import java.util.ArrayList;
import java.util.List;
import java.util.function.ToDoubleFunction;

/** Caption Span uses the native horizontal text-format gap, not line or bar spacing. */
final class Jx3CaptionText {
    record Glyph(int codepoint,Style style,float x) {
        FormattedCharSequence sequence(){return FormattedCharSequence.codepoint(codepoint,style);}
        FormattedCharSequence outlined(int color){return FormattedCharSequence.codepoint(codepoint,style.withColor(color&0xFFFFFF));}
    }
    record Layout(List<Glyph> glyphs,float width){}
    private Jx3CaptionText(){}
    static Layout layout(String value,int sourceSpan,ToDoubleFunction<FormattedCharSequence> advance){
        if(sourceSpan<0||sourceSpan>4)throw new IllegalArgumentException("原姓名字距无效");
        double gap=Jx3TextSpacing.sourceGap(sourceSpan);double[] x={0};var glyphs=new ArrayList<Glyph>();
        StringDecomposer.iterateFormatted(value,Style.EMPTY,(index,style,codepoint)->{
            if(!glyphs.isEmpty())x[0]+=gap;
            var glyph=new Glyph(codepoint,style,(float)x[0]);double width=advance.applyAsDouble(glyph.sequence());
            if(!Double.isFinite(width)||width<0)throw new IllegalArgumentException("原姓名字形宽度无效");
            glyphs.add(glyph);x[0]+=width;return true;
        });
        return new Layout(List.copyOf(glyphs),(float)x[0]);
    }
}
