package com.ultimate_kevin.mirror_moon_engine.rpg;

import com.ultimate_kevin.mirror_moon_engine.rpg.model.*;
import org.junit.jupiter.api.Test;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;

class Jx3ShopFiltersTest {
    @Test void alternativesWithinASelectorAreCombinedWithOtherSelectors(){
        var goods=Map.of("SchoolSelector",List.of("天策","纯阳"),"QualitySelector",List.of("珍奇"));
        assertTrue(Jx3ShopFilters.matches(goods,Map.of()));
        assertTrue(Jx3ShopFilters.matches(goods,Map.of("SchoolSelector",Set.of("纯阳","少林"),"QualitySelector",Set.of("珍奇"))));
        assertFalse(Jx3ShopFilters.matches(goods,Map.of("SchoolSelector",Set.of("纯阳"),"QualitySelector",Set.of("卓越"))));
        assertFalse(Jx3ShopFilters.matches(Map.of(),Map.of("SchoolSelector",Set.of("天策"))));
        assertTrue(Jx3ShopFilters.matches(goods,Map.of("SchoolSelector",Set.of())));
    }
    @Test void optionsKeepFirstCatalogOrderWithoutDuplicates(){
        assertEquals(List.of("天策","纯阳","少林"),Jx3ShopFilters.options(List.of(Map.of("SchoolSelector",List.of("天策","纯阳")),Map.of("SchoolSelector",List.of("天策","少林"))),"SchoolSelector"));
    }
    @Test void stepFirstReachesThresholdThenAddsAndClampsAtTheTransactionLimit(){
        assertEquals(10,Jx3ShopFilters.step(1,10,50));assertEquals(20,Jx3ShopFilters.step(10,10,50));
        assertEquals(7,Jx3ShopFilters.step(6,3,7));assertEquals(2,Jx3ShopFilters.step(1,10,2));
        assertEquals(9999,Jx3ShopFilters.step(Integer.MAX_VALUE,Integer.MAX_VALUE,9999));
        assertThrows(IllegalArgumentException.class,()->Jx3ShopFilters.step(1,0,9999));
    }
    @Test void unsupportedOrAmbiguousMetadataAndInvalidPurchaseLimitsAreRejected(){
        assertThrows(IllegalArgumentException.class,()->Jx3ShopFilters.validate(Map.of("clientPrice",List.of("1"))));
        assertThrows(IllegalArgumentException.class,()->Jx3ShopFilters.validate(Map.of("SchoolSelector",List.of("天策","天策"))));
        assertThrows(IllegalArgumentException.class,()->Jx3ShopFilters.validate(Map.of("SchoolSelector",List.of("\n"))));
        var definition=new ShopDefinition();definition.id="test:shop";definition.name="shop";var g=new ShopDefinition.Goods();g.key="one";g.item="minecraft:apple";definition.goods.add(g);
        definition.validate();assertEquals(10,g.buyStep);assertEquals(9999,g.buyLimit);
        g.buyLimit=0;assertThrows(IllegalArgumentException.class,definition::validate);g.buyLimit=7;g.buyStep=-1;assertThrows(IllegalArgumentException.class,definition::validate);
    }
    @Test void numericRangesFollowNativeDistinctThresholdAndContiguousGrouping(){
        assertEquals(16,Jx3ShopFilters.ranges(java.util.stream.IntStream.rangeClosed(1,16).boxed().toList(),List.of()).size());
        var seventeen=Jx3ShopFilters.ranges(java.util.stream.IntStream.rangeClosed(1,17).boxed().toList(),List.of());
        assertEquals(9,seventeen.size());assertEquals(new Jx3ShopFilters.Range(1,2),seventeen.get(0).range());assertEquals(new Jx3ShopFilters.Range(17,17),seventeen.get(8).range());
        var values=new ArrayList<>(java.util.stream.IntStream.rangeClosed(1,21).boxed().toList());values.add(1);Collections.reverse(values);
        var twentyOne=Jx3ShopFilters.ranges(values,List.of());assertEquals(7,twentyOne.size());assertEquals(new Jx3ShopFilters.Range(19,21),twentyOne.get(6).range());
        assertEquals("4~6",new Jx3ShopFilters.Range(4,6).caption());assertEquals("0",new Jx3ShopFilters.Range(0,0).caption());
    }
    @Test void numericAlternativesUseInclusiveBoundsAndSkipOnlyTheirOwnFacet(){
        var selected=Map.of("RequireLevelSelector",Set.of(new Jx3ShopFilters.Range(4,6),new Jx3ShopFilters.Range(10,10)),"ScoreSelector",Set.of(new Jx3ShopFilters.Range(200,300)));
        assertTrue(Jx3ShopFilters.matchesNumbers(Map.of("RequireLevelSelector",4,"ScoreSelector",300),selected,""));
        assertFalse(Jx3ShopFilters.matchesNumbers(Map.of("RequireLevelSelector",7,"ScoreSelector",300),selected,""));
        assertFalse(Jx3ShopFilters.matchesNumbers(Map.of("ScoreSelector",300),selected,""));
        assertTrue(Jx3ShopFilters.matchesNumbers(Map.of("ScoreSelector",300),selected,"RequireLevelSelector"));
        assertFalse(Jx3ShopFilters.matchesNumbers(Map.of("RequireLevelSelector",4,"ScoreSelector",301),selected,"RequireLevelSelector"));
        assertTrue(Jx3ShopFilters.matches(Map.of("QualitySelector",List.of("珍奇")),Map.of("SchoolSelector",Set.of("天策"),"QualitySelector",Set.of("珍奇")),"SchoolSelector"));
    }
    @Test void changingOtherFacetsRetainsNativeRangeSelectionsAndPointKinds(){
        var old=new Jx3ShopFilters.Range(4,6);
        var points=Jx3ShopFilters.ranges(List.of(1,4,5,6,9),List.of(old));
        assertEquals(List.of(new Jx3ShopFilters.Range(4,4),new Jx3ShopFilters.Range(5,5),new Jx3ShopFilters.Range(6,6)),points.stream().filter(Jx3ShopFilters.RangeOption::selected).map(Jx3ShopFilters.RangeOption::range).toList());
        var absentPoint=Jx3ShopFilters.ranges(List.of(1,9),List.of(new Jx3ShopFilters.Range(4,4)));
        assertEquals(List.of(1,4,9),absentPoint.stream().map(o->o.range().min()).toList());assertTrue(absentPoint.get(1).selected());
        assertTrue(Jx3ShopFilters.ranges(List.of(),List.of(old)).isEmpty());
    }
    @Test void allOriginalTypesAcceptBoundedAuthoredMetadataAndOldDefinitionsStayOptional(){
        Jx3ShopFilters.validate(Map.of("SkillSelector",List.of("锻造"),"HaveReadSelector",List.of("未阅读"),"CollectFurniture",List.of("未收集")));
        Jx3ShopFilters.validateNumbers(Map.of("RequireLevelSelector",0,"LevelSelector",100,"ScoreSelector",Jx3ShopFilters.MAX_VALUE));
        assertThrows(IllegalArgumentException.class,()->Jx3ShopFilters.validateNumbers(Map.of("clientPrice",1)));
        assertThrows(IllegalArgumentException.class,()->Jx3ShopFilters.validateNumbers(Map.of("LevelSelector",-1)));
        assertThrows(IllegalArgumentException.class,()->Jx3ShopFilters.validateNumbers(Map.of("ScoreSelector",Jx3ShopFilters.MAX_VALUE+1)));
        assertThrows(IllegalArgumentException.class,()->new Jx3ShopFilters.Range(5,4));
        var old=SkillCodec.GSON.fromJson("{\"format\":1,\"id\":\"test:old\",\"name\":\"old\",\"goods\":[{\"key\":\"one\",\"item\":\"minecraft:apple\"}]}",ShopDefinition.class);old.validate();assertTrue(old.goods.get(0).numericSelectors.isEmpty());
    }
}
