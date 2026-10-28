package com.ultimate_kevin.mirror_moon_engine.rpg.model;

import java.util.List;
import java.util.Map;

/** Literal CraftIntroduce content. Browsing it cannot learn or execute a profession. */
public record Jx3CraftGuideCatalog(int format, List<Entry> entries, Map<String, String> strings) {
    public record Product(String name, String description, String sprite) {}
    public record Entry(int id, int type, String name, String typeName, String description, int related,
                        String icon, String background, String title, String category, String nameSprite,
                        List<Product> products) {}
    public Entry entry(int id) { return entries.stream().filter(e -> e.id() == id).findFirst().orElse(null); }
    public List<Entry> category(int type) { return entries.stream().filter(e -> e.type() == type).toList(); }
    public List<Integer> categories() { return entries.stream().map(Entry::type).distinct().sorted().toList(); }
    public Entry related(Entry entry) { return entry(entry.related()); }
    private static boolean sprite(String value) { return value != null && value.matches("craft_intro/[a-z0-9_]+") ; }
    public void validate() {
        if (format != 1 || entries == null || entries.size() != 12 || strings == null
                || entries.stream().map(Entry::id).distinct().count() != 12)
            throw new IllegalArgumentException("原技艺介绍表无效");
        for (var entry : entries) {
            if (entry.id() <= 0 || entry.type() < 1 || entry.type() > 3 || entry.name() == null || entry.name().isBlank()
                    || !sprite(entry.icon()) || !sprite(entry.background()) || !sprite(entry.title())
                    || !sprite(entry.category()) || !sprite(entry.nameSprite()) || entry.products() == null
                    || entry.products().size() > 6) throw new IllegalArgumentException("原技艺介绍条目无效");
            Jx3GuideText.parse(entry.description());
            for (var product : entry.products()) {
                if (product.name() == null || product.name().isBlank() || !sprite(product.sprite()))
                    throw new IllegalArgumentException("原技艺产物无效");
                Jx3GuideText.parse(product.description());
            }
        }
        for (String key : List.of("STR_TITLE", "STR_PRODUCT", "STR_SKILL", "STR_I_KNOW"))
            if (!strings.containsKey(key) || strings.get(key).isBlank()) throw new IllegalArgumentException("原介绍文字缺失");
    }
}
