package com.ultimate_kevin.mirror_moon_engine.rpg.model;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.Charset;
import java.util.Arrays;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Original definitions and UI identities. Does not invent prices, attributes or item eligibility. */
public final class Jx3EquipmentCatalog {
    @FunctionalInterface public interface Source { InputStream open(String path) throws IOException; }
    private static final Charset CODE_PAGE = Charset.forName("GB18030");
    private static final Map<Integer, String> TABLES = Map.of(
            6, "settings/item/Custom_Weapon.tab", 7, "settings/item/Custom_Armor.tab", 8, "settings/item/Custom_Trinket.tab");
    private final Source source;
    private final Map<Integer, Jx3TableIndex> tables = new HashMap<>();
    private Jx3TableIndex names;
    private final Map<Long, Entry> cache = new LinkedHashMap<>(128, .75f, true) {
        @Override protected boolean removeEldestEntry(Map.Entry<Long, Entry> eldest) { return size() > 2048; }
    };

    public record Entry(int table, int id, int uiId, Map<String, String> original, Map<String, String> display) {
        public Entry {
            original = Map.copyOf(original); display = Map.copyOf(display);
        }
        public String value(String column) {
            // ID zero is an invalid item, not a declaration of table defaults.
            return original.getOrDefault(column, "");
        }
        public int integer(String column) {
            String value = value(column); return value.isEmpty() ? 0 : Integer.parseInt(value);
        }
        public String name() { return display.getOrDefault("Name", ""); }
        public int iconId() {
            String value = display.getOrDefault("IconID", ""); return value.isEmpty() ? 0 : Integer.parseInt(value);
        }
        public boolean displayAvailable() { return !name().isBlank() && iconId() > 0; }
        public List<Jx3EquipmentSlot> positions() {
            int subtype = integer("SubType");
            return Arrays.stream(Jx3EquipmentSlot.values()).filter(slot -> slot.accepts(table, subtype)).toList();
        }
    }

    public Jx3EquipmentCatalog(Source source) { this.source = source; }

    private Jx3TableIndex read(String path, String key) throws IOException {
        try (var input = source.open(path)) {
            if (input == null) throw new IOException("Missing original equipment table: " + path);
            return new Jx3TableIndex(input, CODE_PAGE, key);
        }
    }
    private Jx3TableIndex table(int number) throws IOException {
        String path = TABLES.get(number);
        if (path == null) throw new IllegalArgumentException("Unknown original equipment table");
        var data = tables.get(number);
        if (data == null) {data = read(path, "ID"); tables.put(number, data);}
        return data;
    }
    public synchronized int size(int table) throws IOException { return table(table).size(); }

    public synchronized Entry find(int table, int id) throws IOException {
        if (!TABLES.containsKey(table) || id <= 0 || id > 1_000_000) return null;
        long key = ((long) table << 32) | id;
        var cached = cache.get(key);
        if (cached != null) return cached;
        var data = table(table); var row = data.row(id);
        if (row.isEmpty()) return null;
        if (names == null) names = read("UI/Scheme/Case/Item.txt", "ItemID");
        String identity = row.getOrDefault("UiID", "");
        int uiId = identity.isEmpty() ? 0 : Integer.parseInt(identity);
        var result = new Entry(table, id, uiId, row, names.row(uiId));
        cache.put(key, result); return result;
    }
}
