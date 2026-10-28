package com.ultimate_kevin.mirror_moon_engine.rpg.model;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.HexFormat;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Original refining materials, including the faulty diamond returned by extraction. */
public final class Jx3StoneCatalog {
    private static final Charset SOURCE_CHARSET = Charset.forName("GB18030");
    private static final String ROOT = "/assets/mirror_moon_engine/ui/refining/";
    private static Jx3StoneCatalog installed;
    private final Map<Integer, Entry> items;

    public record Entry(int id, int genre, int level, int quality, int binding, int maximumStack, String name, int icon,
                        Map<String, String> original, Map<String, String> effective, Map<String, String> display) {
        public Entry { original = Map.copyOf(original); effective = Map.copyOf(effective); display = Map.copyOf(display); }
        public boolean displayAvailable() { return !name.isBlank() && icon > 0; }
        /** Current selected stone definitions use native NEVER_BIND=1 or BIND_ON_PICKED=3. */
        public boolean bound() { return binding == 3; }
        public boolean refinable() { return genre == 10 && level > 0; }
    }

    public Jx3StoneCatalog(InputStream manifest, Jx3EquipmentCatalog.Source source) throws IOException {
        if (manifest == null) throw new IOException("Original stone sources are missing");
        byte[] json = manifest.readNBytes(65537);
        if (json.length > 65536) throw new IOException("Original stone manifest exceeds the read limit");
        var specification = JsonParser.parseString(new String(json, StandardCharsets.UTF_8)).getAsJsonObject();
        if (specification.get("format").getAsInt() != 1 || !specification.get("clientVersion").getAsString().equals("1.5.0.9976"))
            throw new IOException("Unknown original stone source format");
        var otherSpec = specification.getAsJsonObject("other");
        var uiSpec = specification.getAsJsonObject("ui");
        var other = read(otherSpec, "other_stones.tab", "ID", source);
        var ui = read(uiSpec, "stone_items.txt", "ItemID", source);
        var defaults = other.row(0);
        if (defaults.isEmpty()) throw new IOException("Original stone defaults are missing");
        var parsed = new LinkedHashMap<Integer, Entry>();
        for (var value : otherSpec.getAsJsonArray("ids")) {
            int id = value.getAsInt();
            if (id == 0) continue;
            if (id < 1 || id > 1_000_000 || parsed.size() >= 1024) throw new IOException("Invalid original stone identity");
            var row = other.row(id);
            if (row.isEmpty()) throw new IOException("Missing original selected stone row");
            var effective = new LinkedHashMap<>(row);
            for (var field : defaults.entrySet()) if (effective.getOrDefault(field.getKey(), "").isBlank())
                effective.put(field.getKey(), field.getValue());
            int genre = number(effective, "Genre");
            if ((genre != 10 && !(id == 6413 && genre == 3)) || number(effective, "CanStack") != 1)
                throw new IOException("Unsupported original refining material");
            int level = number(effective, "DetailType"), maximum = number(effective, "MaxDurability");
            if ((genre == 10 ? level < 1 || level > 10 : level != 0) || maximum < 1 || maximum > 65535)
                throw new IOException("Invalid original stone stack or level");
            var display = ui.row(number(effective, "UiID"));
            var item = new Entry(id, genre, level, number(effective, "Quality"), number(effective, "BindType"), maximum,
                    display.getOrDefault("Name", ""), number(display, "IconID"), row, effective, display);
            if (parsed.putIfAbsent(id, item) != null) throw new IOException("Duplicate original stone row reference");
        }
        if (other.size() != parsed.size() + 1) throw new IOException("Unreferenced original stone table rows");
        items = Map.copyOf(parsed);
    }

    private static int number(Map<String, String> row, String key) throws IOException {
        String raw = row.getOrDefault(key, "");
        if (raw.isBlank()) return 0;
        if (!raw.matches("[0-9]{1,7}")) throw new IOException("Invalid original stone field: " + key);
        return Integer.parseInt(raw);
    }

    private static Jx3TableIndex read(JsonObject specification, String name, String identity, Jx3EquipmentCatalog.Source source) throws IOException {
        if (!specification.get("resource").getAsString().equals(name)) throw new IOException("Unexpected original stone resource");
        int size = specification.get("bytes").getAsInt();
        String expected = specification.get("sha256").getAsString();
        if (size < 1 || size > 1024 * 1024 || !expected.matches("[a-f0-9]{64}")) throw new IOException("Invalid original stone source reference");
        try (var input = source.open(name)) {
            if (input == null) throw new IOException("Missing bundled original stone table");
            byte[] bytes = input.readNBytes(1024 * 1024 + 1);
            try {
                if (bytes.length != size || !HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(bytes)).equals(expected))
                    throw new IOException("Original stone table bytes changed");
            } catch (java.security.NoSuchAlgorithmException impossible) { throw new IOException(impossible); }
            return new Jx3TableIndex(new java.io.ByteArrayInputStream(bytes), SOURCE_CHARSET, identity);
        }
    }

    public static synchronized Jx3StoneCatalog bundled() throws IOException {
        if (installed == null) try (var manifest = Jx3StoneCatalog.class.getResourceAsStream(ROOT + "stones.json")) {
            installed = new Jx3StoneCatalog(manifest, path -> Jx3StoneCatalog.class.getResourceAsStream(ROOT + path));
        }
        return installed;
    }
    public Entry find(int id) { return items.get(id); }
    public List<Entry> all() {
        var result = new ArrayList<>(items.values());
        result.sort(java.util.Comparator.comparingInt(Entry::id));
        return List.copyOf(result);
    }
}
