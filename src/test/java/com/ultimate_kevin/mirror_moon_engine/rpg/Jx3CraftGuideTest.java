package com.ultimate_kevin.mirror_moon_engine.rpg;

import com.google.gson.JsonParser;
import com.ultimate_kevin.mirror_moon_engine.rpg.model.Jx3CraftGuideCatalog;
import com.ultimate_kevin.mirror_moon_engine.rpg.model.Jx3GuideText;
import com.ultimate_kevin.mirror_moon_engine.rpg.model.SkillCodec;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.zip.ZipFile;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

class Jx3CraftGuideTest {
    @Test void compactNativeAttributesRetainFontAndLiteralQuotesWithoutExecutingMarkup() {
        var parsed = Jx3GuideText.parse("<text>text=\"制作\\n\"草药\"制品\"font=106 </text>");
        assertEquals(List.of(new Jx3GuideText.Fragment("制作\n\"草药\"制品", 106)), parsed);
        assertThrows(IllegalArgumentException.class, () -> Jx3GuideText.parse("<text>text=\"制作\"font=106 action=grant()</text>"));
    }
    @Test void bundledPagesFollowOriginalOrderAndResolveOnlyExistingRelatedPages() throws Exception {
        var reference = JsonParser.parseString(Files.readString(Path.of("handoff/jx3/embedded-ui-reference.json"))).getAsJsonObject();
        var archive = Path.of(reference.get("archive").getAsString());
        assumeTrue(Files.isRegularFile(archive), "Restore private original art archive");
        try (var zip = new ZipFile(archive.toFile())) {
            var catalog = SkillCodec.GSON.fromJson(read(zip, "ui/jx3_craft_intro.json"), Jx3CraftGuideCatalog.class);
            catalog.validate();
            assertEquals(List.of(1, 2, 3), catalog.categories());
            assertEquals(List.of(6, 7, 4, 5, 15), catalog.category(1).stream().map(Jx3CraftGuideCatalog.Entry::id).toList());
            assertEquals(List.of(1, 2, 3), catalog.category(2).stream().map(Jx3CraftGuideCatalog.Entry::id).toList());
            assertEquals(List.of(100, 200, 12, 300), catalog.category(3).stream().map(Jx3CraftGuideCatalog.Entry::id).toList());
            assertEquals(1, catalog.related(catalog.entry(6)).id());
            assertEquals(7, catalog.related(catalog.entry(2)).id());
            assertNull(catalog.related(catalog.entry(12))); // Native related14 is absent from the introduction table.
            assertNull(catalog.related(catalog.entry(300)));
            assertEquals("背包", catalog.entry(5).products().get(3).name());
            var skin = JsonParser.parseString(read(zip, "ui/jx3_skin.json")).getAsJsonObject();
            var sprites = skin.getAsJsonObject("sprites");
            for (var entry : catalog.entries()) {
                assertTrue(Jx3GuideText.parse(entry.description()).stream().allMatch(f -> f.font() == 106));
                for (String sprite : List.of(entry.icon(), entry.background(), entry.title(), entry.category(), entry.nameSprite()))
                    assertTrue(sprites.has(sprite), sprite);
                for (var product : entry.products()) assertTrue(sprites.has(product.sprite()), product.sprite());
            }
            var overview = JsonParser.parseString(read(zip, "ui/jx3_life_craft.json")).getAsJsonObject();
            for (var row : overview.getAsJsonArray("entries")) assertFalse(Jx3GuideText.parse(row.getAsJsonObject().get("description").getAsString()).isEmpty());
        }
    }
    private static String read(ZipFile zip, String path) throws Exception {
        return new String(zip.getInputStream(zip.getEntry("assets/mirror_moon_engine/" + path)).readAllBytes(), java.nio.charset.StandardCharsets.UTF_8);
    }
}
