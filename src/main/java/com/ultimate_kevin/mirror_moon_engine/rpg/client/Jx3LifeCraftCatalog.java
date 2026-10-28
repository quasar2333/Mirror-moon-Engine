package com.ultimate_kevin.mirror_moon_engine.rpg.client;

import com.ultimate_kevin.mirror_moon_engine.rpg.model.SkillCodec;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.Comparator;
import java.util.List;

/** Original CraftPanel identities and order; no fabricated proficiency or energy. */
final class Jx3LifeCraftCatalog {
    record Entry(int id, int craftId, int type, int order, int iconId, String name, String description) {
        boolean available() { return type == 2 && com.ultimate_kevin.mirror_moon_engine.rpg.model.Jx3LifeCraftAction.manufacturing(id); }
        String shortcutSprite() { return "life_craft/shortcut_" + iconId; }
        String sprite(String state) { return "life_craft/profession_" + id + "_" + state; }
    }
    private record Catalog(int format, List<Entry> entries) {}
    private static List<Entry> entries = List.of();
    private static com.ultimate_kevin.mirror_moon_engine.rpg.model.Jx3CraftGuideCatalog guide;
    static com.ultimate_kevin.mirror_moon_engine.rpg.model.Jx3CraftGuideCatalog guide() { return guide; }
    static List<Entry> entries() { return entries; }
    static Entry entry(int id) { return entries.stream().filter(entry -> entry.id() == id).findFirst().orElse(null); }
    static void reload(ResourceManager resources) throws java.io.IOException {
        entries = List.of(); guide = null;
        try (var reader = new InputStreamReader(resources.getResourceOrThrow(new ResourceLocation(
                "mirror_moon_engine", "ui/jx3_life_craft.json")).open(), StandardCharsets.UTF_8)) {
            var catalog = SkillCodec.GSON.fromJson(reader, Catalog.class);
            if (catalog == null || catalog.format() != 1 || catalog.entries() == null || catalog.entries().size() != 12
                    || catalog.entries().stream().map(Entry::id).distinct().count() != 12)
                throw new IllegalArgumentException("原生活技艺表无效");
            for (var entry : catalog.entries()) for (String state : List.of("normal", "hover", "pressed", "disabled"))
                if (entry.name() == null || entry.name().isBlank() || Jx3UiSkin.sprite(entry.sprite(state)) == null)
                    throw new IllegalArgumentException("原生活技艺图标缺失：" + entry.id());
            for (var entry : catalog.entries()) if (entry.available() && Jx3UiSkin.sprite(entry.shortcutSprite()) == null)
                throw new IllegalArgumentException("原生活技艺快捷图标缺失：" + entry.iconId());
            try (var input = new InputStreamReader(resources.getResourceOrThrow(new ResourceLocation(
                    "mirror_moon_engine", "ui/jx3_craft_intro.json")).open(), StandardCharsets.UTF_8)) {
                var help = SkillCodec.GSON.fromJson(input, com.ultimate_kevin.mirror_moon_engine.rpg.model.Jx3CraftGuideCatalog.class);
                help.validate();
                for (var entry : help.entries()) {
                    for (String sprite : List.of(entry.icon(), entry.background(), entry.title(), entry.category(), entry.nameSprite()))
                        if (Jx3UiSkin.sprite(sprite) == null) throw new IllegalArgumentException("原技艺介绍图片缺失：" + sprite);
                    for (var product : entry.products()) if (Jx3UiSkin.sprite(product.sprite()) == null)
                        throw new IllegalArgumentException("原技艺产物图片缺失：" + product.sprite());
                }
                guide = help;
            }
            entries = catalog.entries().stream().sorted(Comparator.comparingInt(Entry::order)).toList();
        }
    }
}
