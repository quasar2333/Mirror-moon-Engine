package com.ultimate_kevin.mirror_moon_engine.rpg.client;

import com.ultimate_kevin.mirror_moon_engine.rpg.model.Jx3AttributeText.Fragment;
import java.util.List;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class Jx3MessageTextTest {
    private static String text(Jx3MessageText.Row row){
        var text=new StringBuilder();
        row.parts().forEach(part->part.text().accept((index,style,character)->{text.appendCodePoint(character);return true;}));
        return text.toString();
    }

    @Test void wrappingRetainsTheFontSchemeOnBothSidesOfABreak(){
        var flow=Jx3MessageText.layout(List.of(new Fragment("AB",0),new Fragment("甲乙",196)),15,.5f,
                (scheme,character,style)->scheme==0?4:6,scheme->scheme==0?9:8.5);
        assertEquals(List.of("AB甲","乙"),flow.rows().stream().map(Jx3MessageTextTest::text).toList());
        assertEquals(List.of(0,196),flow.rows().get(0).parts().stream().map(Jx3MessageText.Part::scheme).toList());
        assertEquals(196,flow.rows().get(1).parts().get(0).scheme());
        assertEquals(14,flow.width());assertEquals(18,flow.height());
    }

    @Test void aMixedLineUsesItsTallestFontAndKeepsFractionalAdvance(){
        var flow=Jx3MessageText.layout(List.of(new Fragment("A",18),new Fragment("甲",0)),100,.5f,
                (scheme,character,style)->scheme==18?4.5f:8,scheme->scheme==18?8.5:9);
        assertEquals(12.5f,flow.width());assertEquals(9,flow.height());
        assertEquals(4.5f,flow.rows().get(0).parts().get(0).width());
    }

    @Test void explicitLineBreaksPreserveEmptyRowsAndTheirSpacing(){
        var flow=Jx3MessageText.layout(List.of(new Fragment("A\n\nB",18)),100,.5f,
                (scheme,character,style)->4.5f,scheme->8.5);
        assertEquals(List.of("A","","B"),flow.rows().stream().map(Jx3MessageTextTest::text).toList());
        assertEquals(26.5f,flow.height());
    }

    @Test void supplementaryCharactersAreNotSplitIntoSurrogates(){
        var flow=Jx3MessageText.layout(List.of(new Fragment("A😀B",224)),1,0,
                (scheme,character,style)->1,scheme->8);
        assertEquals(List.of("A","😀","B"),flow.rows().stream().map(Jx3MessageTextTest::text).toList());
        assertTrue(flow.rows().stream().allMatch(row->row.parts().get(0).scheme()==224));
    }

    @Test void inlineColorAndResetKeepTheOriginalFontScheme(){
        var flow=Jx3MessageText.layout(List.of(new Fragment("A§cB§rC",18)),100,0,
                (scheme,character,style)->1,scheme->8.5);
        var colors=new java.util.ArrayList<Integer>();
        flow.rows().get(0).parts().get(0).text().accept((index,style,character)->{
            colors.add(style.getColor()==null?null:style.getColor().getValue());return true;
        });
        assertEquals("ABC",text(flow.rows().get(0)));assertEquals(18,flow.rows().get(0).parts().get(0).scheme());
        assertNull(colors.get(0));assertEquals(0xFF5555,colors.get(1));assertNull(colors.get(2));
    }
}
