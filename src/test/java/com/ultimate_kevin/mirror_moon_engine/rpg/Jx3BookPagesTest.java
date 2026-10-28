package com.ultimate_kevin.mirror_moon_engine.rpg;

import com.ultimate_kevin.mirror_moon_engine.rpg.model.Jx3BookPages;
import org.junit.jupiter.api.Test;
import java.util.List;
import static org.junit.jupiter.api.Assertions.*;

class Jx3BookPagesTest {
    @Test void overflowRetainsEveryLineAndAuthoredPageTargets() {
        var pages=Jx3BookPages.paginate(List.of(List.of("甲","乙","丙"),List.<String>of(),List.of("丁")),2);
        assertEquals(List.of("甲","乙","丙","丁"),pages.stream().flatMap(p->p.lines().stream()).toList());
        assertEquals(List.of(0,0,1,2),pages.stream().map(Jx3BookPages.Page::sourcePage).toList());
        assertTrue(pages.get(2).lines().isEmpty());
        assertThrows(UnsupportedOperationException.class,()->pages.get(0).lines().add("改"));
    }
    @Test void emptyBookHasOneReadableBlankPage() {
        assertEquals(1,Jx3BookPages.paginate(List.of(),20).size());
        assertThrows(IllegalArgumentException.class,()->Jx3BookPages.paginate(List.of(),0));
    }
    @Test void oddAndEvenBooksNavigateOnlyValidTwoPageSpreads() {
        for(int total=1;total<=100;total++)for(int requested=-2;requested<=total+2;requested++) {
            int first=Jx3BookPages.spread(requested,total);
            assertEquals(0,first%2);assertTrue(first>=0&&first<total);
        }
        assertEquals(2,Jx3BookPages.spread(4,4));
        assertEquals(4,Jx3BookPages.spread(4,5));
    }
    @Test void chinesePageNumbersKeepInternalZeroes() {
        assertEquals("一",Jx3BookPages.number(1));assertEquals("十",Jx3BookPages.number(10));
        assertEquals("十一",Jx3BookPages.number(11));assertEquals("二十",Jx3BookPages.number(20));
        assertEquals("一百零一",Jx3BookPages.number(101));assertEquals("一千零一十",Jx3BookPages.number(1010));
    }
}
