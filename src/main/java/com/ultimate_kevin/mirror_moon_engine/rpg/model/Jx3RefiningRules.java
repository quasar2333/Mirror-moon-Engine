package com.ultimate_kevin.mirror_moon_engine.rpg.model;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.Charset;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/** Original RefinePanel slot identities and raw 9976 server tables. No game script is evaluated. */
public final class Jx3RefiningRules {
    private static final Charset SOURCE_CHARSET = Charset.forName("GB18030");
    public static final int PROBABILITY_SCALE = 1048576;
    private static final String ROOT = "/assets/mirror_moon_engine/ui/refining/";
    private static Jx3RefiningRules installed;
    private final Map<Integer, Box> boxes;
    private final Map<String, Strengthable> attributes;
    private final Map<String, String> constants;
    private final int initialVigor;

    public record GemSlot(int position, int maximumQuality) {}
    public record Box(int nativeId, int maximumLevel, int maximumQuality, String name, List<GemSlot> gems) {
        public Box { gems = List.copyOf(gems); }
    }
    public record Strengthable(boolean firstValue, boolean secondValue) {}
    /** Progress belongs to a slot. Its recorded quality is retained across item replacements. */
    public record Progress(int level, int quality) {
        public Progress {
            if (level < 0 || level > 8 || quality < 0 || quality > 1_000_000)
                throw new IllegalArgumentException("Invalid original slot refinement progress");
        }
    }

    public Jx3RefiningRules(Jx3EquipmentCatalog.Source source) throws IOException {
        var strengths = table(source, "equip_box_strength.tab", List.of("BoxID", "MaxStrengthLevel", "Level", "BoxName"));
        var enchantments = table(source, "equip_box_enchant.tab", List.of("BoxID", "EnchantPos", "Level", "BoxName"));
        var gemSlots = new HashMap<Integer, Map<Integer, GemSlot>>();
        for (var row : enchantments) {
            int box = number(row, "BoxID", 0, 12), slot = number(row, "EnchantPos", 0, 2);
            var slots = gemSlots.computeIfAbsent(box, ignored -> new LinkedHashMap<>());
            if (slots.putIfAbsent(slot, new GemSlot(slot, number(row, "Level", 1, 1_000_000))) != null)
                throw new IOException("Duplicate original gem slot");
        }
        var parsed = new LinkedHashMap<Integer, Box>();
        for (var row : strengths) {
            int id = number(row, "BoxID", 0, 12);
            var gems = new ArrayList<>(gemSlots.getOrDefault(id, Map.of()).values());
            gems.sort(java.util.Comparator.comparingInt(GemSlot::position));
            for (int i = 0; i < gems.size(); i++) if (gems.get(i).position() != i)
                throw new IOException("Original gem positions are not contiguous");
            var box = new Box(id, number(row, "MaxStrengthLevel", 1, 8), number(row, "Level", 1, 1_000_000), row.get("BoxName"), gems);
            if (box.name().isBlank() || parsed.putIfAbsent(id, box) != null) throw new IOException("Invalid original refining box");
        }
        if (parsed.size() != 13) throw new IOException("Original refining requires thirteen native box definitions");
        boxes = Map.copyOf(parsed);
        var allowed = new LinkedHashMap<String, Strengthable>();
        for (var row : table(source, "strengthable_attrib.tab", List.of("AttribType", "Value1Strable", "Value2Strable"))) {
            String type = row.get("AttribType");
            if (!type.matches("at[A-Za-z0-9_]{1,100}") || allowed.putIfAbsent(type,
                    new Strengthable(number(row, "Value1Strable", 0, 1) == 1, number(row, "Value2Strable", 0, 1) == 1)) != null)
                throw new IOException("Invalid original strengthen attribute");
        }
        attributes = Map.copyOf(allowed);
        var settings = new LinkedHashMap<String, String>();
        boolean refining = false;
        String section="",starter=null;
        for (String raw : text(source, "game_world_constants.ini").lines().toList()) {
            String line = raw.strip();
            if (line.startsWith("[")) { section=line;refining = line.equals("[FIVE_ELEMENT]"); continue; }
            if(section.equals("[MISC]")&&line.startsWith("NewPlayerStamina=")){
                if(starter!=null)throw new IOException("Duplicate original initial vigor");
                starter=line.substring(line.indexOf('=')+1).split(";",2)[0].strip();
            }
            if (!refining || line.isEmpty() || line.startsWith(";")) continue;
            int split = line.indexOf('=');
            if (split <= 0) throw new IOException("Invalid original refining constant");
            String key = line.substring(0, split).strip(), value = line.substring(split + 1).split(";", 2)[0].strip();
            if (settings.putIfAbsent(key, value) != null) throw new IOException("Duplicate original refining constant");
        }
        constants = Map.copyOf(settings);
        if(starter==null||!starter.matches("[0-9]{1,7}"))throw new IOException("Missing original initial vigor");
        initialVigor=Integer.parseInt(starter);
        if (integerConstant("MaxDiamondLevel") < 1 || integerConstant("MaxDiamondLevel") > 10
                || integerConstant("StrengthEquipCostVigor") < 0)
            throw new IOException("Invalid original refining limits");
    }

    public static synchronized Jx3RefiningRules bundled() throws IOException {
        if (installed == null) installed = new Jx3RefiningRules(name -> Jx3RefiningRules.class.getResourceAsStream(ROOT + name));
        return installed;
    }

    /** CharacterPanel and RefinePanel explicitly alias the heavy sword to the melee slot. */
    public static int nativeBox(Jx3EquipmentSlot slot) {
        return switch (Objects.requireNonNull(slot)) {
            case MELEE_WEAPON, BIG_SWORD -> 0;
            case RANGE_WEAPON -> 2;
            case CHEST -> 3;
            case HELM -> 4;
            case AMULET -> 5;
            case LEFT_RING -> 6;
            case RIGHT_RING -> 7;
            case WAIST -> 8;
            case PENDANT -> 9;
            case PANTS -> 10;
            case BOOTS -> 11;
            case BANGLE -> 12;
            case ARROW -> throw new IllegalArgumentException("The original ammunition position cannot be refined");
        };
    }

    public Box box(Jx3EquipmentSlot slot) { return boxes.get(nativeBox(slot)); }
    public Strengthable strengthable(String type) { return attributes.getOrDefault(type, new Strengthable(false, false)); }
    public int attributeCount() { return attributes.size(); }
    public Map<String, String> constants() { return constants; }
    public int initialVigor(){return initialVigor;}

    public int integerConstant(String key) throws IOException {
        String value = constants.get(key);
        if (value == null || !value.matches("[0-9]{1,9}")) throw new IOException("Missing original integer refining constant: " + key);
        return Integer.parseInt(value);
    }

    /** The original INI loader stores floats and the manager subsequently promotes them to doubles. */
    public double floatConstant(String key, float sourceDefault) throws IOException {
        String raw = constants.get(key);
        try {
            float value = raw == null ? sourceDefault : Float.parseFloat(raw);
            if (!Float.isFinite(value) || value <= 0) throw new NumberFormatException();
            return value;
        } catch (NumberFormatException invalid) {
            throw new IOException("Invalid original floating refining constant: " + key, invalid);
        }
    }

    /** The native Lua wrapper resets the effective level when the recorded quality is outdated. */
    public int effectiveLevel(Jx3EquipmentSlot slot, Progress progress) {
        return progress.quality() < box(slot).maximumQuality() ? 0 : progress.level();
    }

    public boolean atMaximum(Jx3EquipmentSlot slot, Progress progress) {
        return effectiveLevel(slot, progress) >= box(slot).maximumLevel();
    }

    /** Original RefinePanel CanExpandRefine captures level 6, melee level 5 and maximum level 8. */
    public int maximumMaterialCount(Jx3EquipmentSlot slot, Progress progress) {
        int level = effectiveLevel(slot, progress);
        return box(slot).maximumLevel() == 8 && (level >= 6 || nativeBox(slot) == 0 && level == 5) ? 128 : 16;
    }

    public int vigorCost(Jx3EquipmentSlot slot, Progress progress) throws IOException {
        if (atMaximum(slot, progress)) throw new IllegalArgumentException("Original slot refinement is already at its limit");
        return Math.multiplyExact(integerConstant("StrengthEquipCostVigor"), effectiveLevel(slot, progress) + 1);
    }

    private static int number(Map<String, String> row, String key, int minimum, int maximum) throws IOException {
        String raw = row.get(key);
        if (raw == null || !raw.matches("[0-9]{1,7}")) throw new IOException("Invalid original refining field: " + key);
        int value = Integer.parseInt(raw);
        if (value < minimum || value > maximum) throw new IOException("Original refining field exceeds its bound: " + key);
        return value;
    }

    private static String text(Jx3EquipmentCatalog.Source source, String name) throws IOException {
        try (InputStream input = source.open(name)) {
            if (input == null) throw new IOException("Missing original refining source: " + name);
            byte[] bytes = input.readNBytes(262145);
            if (bytes.length > 262144) throw new IOException("Original refining source exceeds the read limit");
            return new String(bytes, SOURCE_CHARSET);
        }
    }

    private static List<Map<String, String>> table(Jx3EquipmentCatalog.Source source, String name, List<String> expected) throws IOException {
        var lines = text(source, name).lines().filter(line -> !line.isBlank()).toList();
        if (lines.isEmpty() || lines.size() > 1024 || !Jx3TableIndex.fields(lines.get(0)).equals(expected))
            throw new IOException("Unexpected original refining table header: " + name);
        var result = new ArrayList<Map<String, String>>();
        for (int line = 1; line < lines.size(); line++) {
            var values = Jx3TableIndex.fields(lines.get(line));
            if (values.size() != expected.size()) throw new IOException("Original refining row has different columns");
            var row = new LinkedHashMap<String, String>();
            for (int i = 0; i < expected.size(); i++) row.put(expected.get(i), values.get(i));
            result.add(Map.copyOf(row));
        }
        return List.copyOf(result);
    }
}
