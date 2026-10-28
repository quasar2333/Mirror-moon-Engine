package com.ultimate_kevin.mirror_moon_engine.rpg;

import com.ultimate_kevin.mirror_moon_engine.rpg.model.Jx3GuideText;
import org.junit.jupiter.api.Test;
import java.util.List;
import static org.junit.jupiter.api.Assertions.*;

class Jx3GuideTextTest {
    @Test void helpBodyInheritsOnlyTheExplicitlySuppliedDefault(){
        String help="<text>text=\"临时标记追踪规则\\n\" font=65 </text><text>text=\"抵达后清除。\"</text>";
        assertEquals(List.of(new Jx3GuideText.Fragment("临时标记追踪规则\n",65),new Jx3GuideText.Fragment("抵达后清除。",18)),Jx3GuideText.parse(help,18));
        assertThrows(IllegalArgumentException.class,()->Jx3GuideText.parse(help));
    }
    private static final Jx3GuideText.Metrics METRICS = new Jx3GuideText.Metrics() {
        public double width(int font, String text) { return text.codePointCount(0, text.length()) * 5; }
        public double height(int font) { return 8; }
    };
    @Test void nativeTeachingBreaksDoNotAppearAsLiteralSlashes() {
        String token = "\\".repeat(3) + "n";
        var fragments = Jx3GuideText.parse("<text>text=\"甲" + token + "乙\" font=162</text>");
        assertEquals("甲\n乙", fragments.get(0).text());
        var flow = Jx3GuideText.flow(fragments, 20, METRICS);
        assertEquals(List.of(new Jx3GuideText.Run("甲", 162, 0, 0), new Jx3GuideText.Run("乙", 162, 0, 8)), flow.runs());
        assertEquals(16, flow.height());
    }
    @Test void fontChangesKeepTheSameLineAndWrapAtTheSharedWidth() {
        var fragments = Jx3GuideText.parse("<text>text=\"【灭】\" font=164</text><text>text=\"获得战意\" font=162</text>");
        var flow = Jx3GuideText.flow(fragments, 20, METRICS);
        assertEquals(List.of(new Jx3GuideText.Run("【灭】", 164, 0, 0), new Jx3GuideText.Run("获", 162, 15, 0),
                new Jx3GuideText.Run("得战意", 162, 0, 8)), flow.runs());
        assertEquals(20, flow.width());
    }
    @Test void supplementaryCharactersRemainWholeAndTrailingBreakKeepsOneLine() {
        var flow = Jx3GuideText.flow(List.of(new Jx3GuideText.Fragment("甲😀\n", 162)), 10, METRICS);
        assertEquals("甲😀", flow.runs().get(0).text()); assertEquals(8, flow.height());
        assertEquals(0, Jx3GuideText.flow(List.of(), 10, METRICS).height());
    }
    @Test void markupCannotRunCodeOrSilentlyDiscardUnsupportedTags() {
        assertThrows(IllegalArgumentException.class, () -> Jx3GuideText.parse("<script>grant()</script>"));
        assertThrows(IllegalArgumentException.class, () -> Jx3GuideText.parse("ignored<text>text=\"甲\" font=162</text>"));
        assertThrows(IllegalArgumentException.class, () -> Jx3GuideText.flow(List.of(), 0, METRICS));
    }
    @Test void originalUnescapedQuotesStayVisibleInsideTheTextNode() {
        var fragments = Jx3GuideText.parse("<text>text=\"快速积攒\"锐意\"，满\"锐意\"下施展\" font=162</text>");
        assertEquals("快速积攒\"锐意\"，满\"锐意\"下施展", fragments.get(0).text());
    }
}
