package com.ultimate_kevin.mirror_moon_engine.rpg;

import com.ultimate_kevin.mirror_moon_engine.rpg.model.Jx3TableIndex;
import java.io.ByteArrayInputStream;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class Jx3TableIndexTest {
    private static Jx3TableIndex table(String value) throws Exception {
        return new Jx3TableIndex(new ByteArrayInputStream(value.getBytes(StandardCharsets.UTF_8)), StandardCharsets.UTF_8, "ID");
    }
    @Test void indexesSparseIdsAndPreservesEmptyFieldsWithoutDecodingAllRows() throws Exception {
        var data = table("ID\tName\tValue\r\n0\t默认\t0\r\n98765\t双戒指\t\r\n");
        assertEquals(2, data.size()); assertEquals("双戒指", data.row(98765).get("Name"));
        assertEquals("", data.row(98765).get("Value")); assertTrue(data.row(1).isEmpty()); assertTrue(data.row(-1).isEmpty());
        assertThrows(UnsupportedOperationException.class, () -> data.row(98765).put("Name", "changed"));
    }
    @Test void quotedTabsNewlinesAndEscapedQuotesStayInTheirOriginalRecord() throws Exception {
        var data = table("ID\tName\tValue\n1\t\"a\tb\n\"\"c\"\"\"\tlast\n2\t普通\tend");
        assertEquals(2, data.size()); assertEquals("a\tb\n\"c\"", data.row(1).get("Name"));
        assertEquals("end", data.row(2).get("Value"));
    }
    @Test void usesTheExplicitOriginalCodePageForAmbiguousChineseBytes() throws Exception {
        var gbk = Charset.forName("GB18030");
        var data = new Jx3TableIndex(new ByteArrayInputStream("ID\tName\n1\t前\n".getBytes(gbk)), gbk, "ID");
        assertEquals("前", data.row(1).get("Name"));
    }
    @Test void rejectsDuplicateIdsUnknownHeadersMalformedRecordsAndExcessiveIds() throws Exception {
        assertThrows(IllegalArgumentException.class, () -> table("ID\tName\n1\ta\n1\tb\n"));
        assertThrows(IllegalArgumentException.class, () -> table("ID\tName\tName\n1\ta\tb\n"));
        assertThrows(IllegalArgumentException.class, () -> table("Other\tName\n1\ta\n"));
        assertThrows(IllegalArgumentException.class, () -> table("ID\tName\n1\t\"truncated"));
        assertThrows(IllegalArgumentException.class, () -> table("ID\tName\n1000001\tbad\n"));
        var row = table("ID\tName\n1\ta\textra\n");
        assertThrows(IllegalArgumentException.class, () -> row.row(1));
    }
}
