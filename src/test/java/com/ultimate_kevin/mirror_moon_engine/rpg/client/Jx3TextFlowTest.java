package com.ultimate_kevin.mirror_moon_engine.rpg.client;

import java.util.List;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class Jx3TextFlowTest {
    private static Jx3TextFlow.Flow flow(String value, double width, double height, double fontHeight,
                                         double spacing, boolean showAll, boolean autoEtc, double advance) {
        return Jx3TextFlow.horizontal(value, width, height, fontHeight, spacing, showAll, autoEtc,
                (text, limit) -> text.substring(0, text.offsetByCodePoints(0,
                        Math.min(text.codePointCount(0,text.length()), (int) (limit / advance)))),
                text -> text.codePointCount(0,text.length()) * advance);
    }
    private static List<String> text(Jx3TextFlow.Flow flow) {
        return flow.rows().stream().map(Jx3TextLine.Fitted::text).toList();
    }

    @Test void fractionalFitAndSourceRoundedNegativeSpacingDetermineTheWholeBlockHeight() {
        var result=flow("ABCDE",4.5,100,7.26,-.76,true,false,1.5);
        assertEquals(List.of("ABC","DE"),text(result));
        assertEquals(7.5,result.lineHeight());assertEquals(-1,result.rowSpacing());
        assertEquals(14,result.height());assertFalse(result.truncated());
    }
    @Test void explicitEmptyLinesRemainButFinalLineFeedDoesNotInventAnotherRow() {
        assertEquals(List.of("A","","B"),text(flow("A\n\nB\n",20,100,1,0,true,false,1)));
    }
    @Test void oneClosingMarkCanExtendThePreviousRowPastItsWidth() {
        var result=flow("AB!?C",2,100,1,0,true,false,1);
        assertEquals(List.of("AB!","?C"),text(result));
        assertEquals(3,result.rows().get(0).alignmentWidth());
    }
    @Test void originalPunctuationSetDoesNotTreatEveryAsciiMarkAsClosing() {
        assertEquals(List.of("AB",";C"),text(flow("AB;C",2,100,1,0,true,false,1)));
        assertTrue(Jx3TextFlow.closingPunctuation(0x3002));
        assertFalse(Jx3TextFlow.closingPunctuation('('));
    }
    @Test void pulledClosingMarkDoesNotConsumeTheFollowingLineFeedInTheSameSourceIteration() {
        assertEquals(List.of("AB,","","C"),text(flow("AB,\nC",2,100,1,0,true,false,1)));
    }
    @Test void showAllStillWrapsWidthButIgnoresTheHeightLimit() {
        assertEquals(List.of("AB","CD","E"),text(flow("ABCDE",2,0,1,0,true,false,1)));
    }
    @Test void firstRowIsRetainedBeforeHeightCheckAndNextRowUsesSourceTolerance() {
        assertEquals(List.of("AB"),text(flow("ABCDE",2,0,1,0,false,false,1)));
        assertEquals(List.of("AB","CD"),text(flow("ABCDE",2,1.46,1,-.5,false,false,1)));
        assertEquals(List.of("AB"),text(flow("ABCDE",2,1.44,1,-.5,false,false,1)));
    }
    @Test void heightTruncationReplacesTheLastVisibleGlyphWithoutChangingItsAlignedWidth() {
        var result=flow("ABCDE",2,1,1,0,false,true,1);
        assertEquals(List.of("A\u2026"),text(result));
        assertEquals(2,result.rows().get(0).alignmentWidth());assertTrue(result.truncated());
    }
    @Test void emptyNewlineRowMayReceiveEllipsisButNoFittedRowCannot() {
        assertEquals(List.of("\u2026"),text(flow("\nAB",2,0,1,0,false,true,1)));
        assertTrue(flow("AB",.5,100,1,0,true,true,1).rows().isEmpty());
    }
    @Test void wrappedSupplementaryCharactersRemainWhole() {
        assertEquals(List.of("\ud83d\ude00","A","B"),text(flow("\ud83d\ude00AB",1,100,1,0,true,false,1)));
    }
    @Test void undefinedGeometryIsRejected() {
        assertThrows(IllegalArgumentException.class,()->flow("A",Double.NaN,100,1,0,true,false,1));
        assertThrows(IllegalArgumentException.class,()->flow("A",1,100,0,0,true,false,1));
    }
}
