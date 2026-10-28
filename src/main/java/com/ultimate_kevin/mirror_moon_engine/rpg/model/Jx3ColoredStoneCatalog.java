package com.ultimate_kevin.mirror_moon_engine.rpg.model;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.*;

/** Original COLOR_DIAMOND materials; their DetailType is distinct from ordinary diamond levels. */
public final class Jx3ColoredStoneCatalog {
    private static final String ROOT = "/assets/mirror_moon_engine/ui/refining/";
    private static Jx3ColoredStoneCatalog installed;
    private final Map<Integer, Jx3StoneCatalog.Entry> items;
    private final Map<Integer, Jx3StoneCatalog.Entry> enchants;

    public Jx3ColoredStoneCatalog(InputStream manifest, Jx3EquipmentCatalog.Source source) throws IOException {
        if (manifest == null) throw new IOException("Original colored stone manifest is missing");
        byte[] json = manifest.readNBytes(512 * 1024 + 1);
        if (json.length > 512 * 1024) throw new IOException("Original colored stone manifest exceeds the limit");
        var spec = JsonParser.parseString(new String(json, StandardCharsets.UTF_8)).getAsJsonObject();
        if (spec.get("format").getAsInt() != 1 || !spec.get("clientVersion").getAsString().equals("1.5.0.9976"))
            throw new IOException("Unknown original colored stone source format");
        var other = read(spec.getAsJsonObject("other"), "other_colored_stones.tab", "ID", source);
        var display = read(spec.getAsJsonObject("ui"), "colored_stone_items.txt", "ItemID", source);
        var defaults = other.row(0);
        if (defaults.isEmpty()) throw new IOException("Original material defaults are missing");
        var values = new LinkedHashMap<Integer, Jx3StoneCatalog.Entry>();
        var byEnchant = new LinkedHashMap<Integer, Jx3StoneCatalog.Entry>();
        for (var selected : spec.getAsJsonObject("other").getAsJsonArray("ids")) {
            int id = selected.getAsInt();
            if (id == 0) continue;
            if (id < 1 || id > 1_000_000 || values.size() >= 10_000) throw new IOException("Invalid colored stone identity");
            var row = other.row(id);
            if (row.isEmpty()) throw new IOException("Missing original colored stone row");
            var effective = new LinkedHashMap<>(row);
            defaults.forEach((key, value) -> { if (effective.getOrDefault(key, "").isBlank()) effective.put(key, value); });
            int level = number(effective, "DetailType"), stackable = number(effective, "CanStack");
            int maximum = stackable == 0 ? 1 : number(effective, "MaxDurability");
            int enchant = number(effective, "EnchantID");
            if (number(effective, "Genre") != 11 || level > 6 || stackable > 1 || maximum < 1 || maximum > 65535 || enchant < 1)
                throw new IOException("Invalid original colored stone definition");
            var ui = display.row(number(effective, "UiID"));
            var item = new Jx3StoneCatalog.Entry(id, 11, level, number(effective, "Quality"), number(effective, "BindType"), maximum,
                    ui.getOrDefault("Name", ""), number(ui, "IconID"), row, effective, ui);
            if (!item.displayAvailable() || values.putIfAbsent(id, item) != null || byEnchant.putIfAbsent(enchant, item) != null)
                throw new IOException("Missing or ambiguous original colored stone display/enchant identity");
        }
        if (values.size() != 8741 || other.size() != values.size() + 1) throw new IOException("Incomplete original colored stones");
        items = Map.copyOf(values);
        enchants = Map.copyOf(byEnchant);
    }

    private static int number(Map<String, String> row, String key) throws IOException {
        String value = row.getOrDefault(key, "");
        if (value.isBlank()) return 0;
        if (!value.matches("[0-9]{1,7}")) throw new IOException("Invalid original colored stone field: " + key);
        return Integer.parseInt(value);
    }

    private static Jx3TableIndex read(JsonObject spec, String name, String identity, Jx3EquipmentCatalog.Source source) throws IOException {
        if (!name.equals(spec.get("resource").getAsString())) throw new IOException("Unexpected original colored stone resource");
        int size = spec.get("bytes").getAsInt();
        String digest = spec.get("sha256").getAsString();
        if (size < 1 || size > 8 * 1024 * 1024 || !digest.matches("[a-f0-9]{64}")) throw new IOException("Invalid colored stone source reference");
        try (var input = source.open(name)) {
            if (input == null) throw new IOException("Bundled original colored stone rows are missing");
            byte[] bytes = input.readNBytes(size + 1);
            try {
                if (bytes.length != size || !HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(bytes)).equals(digest))
                    throw new IOException("Original colored stone bytes changed");
            } catch (java.security.NoSuchAlgorithmException impossible) { throw new IOException(impossible); }
            return new Jx3TableIndex(new ByteArrayInputStream(bytes), Charset.forName("GB18030"), identity);
        }
    }

    public static synchronized Jx3ColoredStoneCatalog bundled() throws IOException {
        if (installed == null) try (var input = Jx3ColoredStoneCatalog.class.getResourceAsStream(ROOT + "colored_stones.json")) {
            installed = new Jx3ColoredStoneCatalog(input, name -> Jx3ColoredStoneCatalog.class.getResourceAsStream(ROOT + name));
        }
        return installed;
    }
    public Jx3StoneCatalog.Entry find(int id) { return items.get(id); }
    public Jx3StoneCatalog.Entry enchant(int id) { return enchants.get(id); }
    public List<Jx3StoneCatalog.Entry> all() { return items.values().stream().sorted(Comparator.comparingInt(Jx3StoneCatalog.Entry::id)).toList(); }
}
