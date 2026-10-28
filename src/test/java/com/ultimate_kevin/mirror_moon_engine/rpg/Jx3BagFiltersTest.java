package com.ultimate_kevin.mirror_moon_engine.rpg;

import com.ultimate_kevin.mirror_moon_engine.rpg.model.Jx3BagFilters;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class Jx3BagFiltersTest {
    @Test void actualOriginalTableRetainsAllMainAndSubcategoriesInTheirOwnOrder() throws Exception {
        String source=System.getenv("JX3_MATERIAL_RESOURCES");org.junit.jupiter.api.Assumptions.assumeTrue(source!=null);
        var path=Path.of(source,"UI/Scheme/Case/BigBagFilterSetting.txt");var filters=Jx3BagFilters.read(Files.readAllBytes(path));
        assertEquals(java.util.List.of("任务","装备","外观","货币","消耗品","通用","家园","玩法"),filters.stream().filter(f->f.subcategory()==0).map(Jx3BagFilters.Filter::label).toList());
        assertEquals(java.util.List.of("武器","防具","首饰","其他"),filters.stream().filter(f->f.category()==2&&f.subcategory()!=0).map(Jx3BagFilters.Filter::label).toList());
        assertEquals(100,filters.stream().filter(f->f.label().equals("寻宝")).findFirst().orElseThrow().normalFrame());
    }
    @Test void malformedOrOversizedTablesAreRejected() {
        assertThrows(IllegalArgumentException.class,()->Jx3BagFilters.read("category\tlabel".getBytes()));
        assertThrows(IllegalArgumentException.class,()->Jx3BagFilters.read(new byte[65537]));
    }
}
