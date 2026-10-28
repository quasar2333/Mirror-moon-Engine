package com.ultimate_kevin.mirror_moon_engine.rpg.model;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.Charset;
import java.util.*;

/** Original desktop point metadata and GetChangeSetCostTrain calculation; no skill authority. */
public final class Jx3TalentRules {
    private static final String ROOT = "/assets/mirror_moon_engine/ui/talents/";
    private static final Charset SOURCE_CHARSET = Charset.forName("GB18030");
    private static Jx3TalentRules installed;
    private final Map<Integer, Heart> hearts;
    private final Map<Integer, Point> points;
    private final int desktopLevel, mobileLevel;

    @FunctionalInterface public interface Source { InputStream open(String path) throws IOException; }
    public record Heart(int id, int index, int force, int talentGroup) {}
    public record Choice(int index, int skillId, int skillLevel, int requiredLevel, int requiredQuest, int color) {}
    public record Point(int id, int force, int group, int type, int cost, boolean free, int requiredLevel,
                        List<Choice> choices) {
        public Point { choices = List.copyOf(choices); }
        public Choice choice(int index) { return choices.stream().filter(c -> c.index() == index).findFirst().orElse(null); }
        public boolean mixed() { return type == 3; }
    }

    public Jx3TalentRules(Source source) throws IOException {
        var heartRows = table(source, "main_kungfu_info.tab", Set.of("KungfuID", "KungfuIndex", "ForceID", "TalentGroup"));
        var parsedHearts = new LinkedHashMap<Integer, Heart>();
        for (var row : heartRows) {
            var heart = new Heart(number(row, "KungfuID", 1, 999999), number(row, "KungfuIndex", 0, 999999),
                    number(row, "ForceID", 0, 999999), number(row, "TalentGroup", 1, 999999));
            if (parsedHearts.putIfAbsent(heart.id(), heart) != null) throw new IOException("Duplicate original talent heart");
        }
        var pointRows = table(source, "ten_extra_point.tab", Set.of("PointID", "ForceID", "KungFuID", "Type", "CostTrain", "PointRequireLevel"));
        var parsedPoints = new LinkedHashMap<Integer, Point>();
        for (var row : pointRows) {
            var choices = new ArrayList<Choice>();
            // LoadNewTalentSkill iterates twelve positions, preserving their one-based indices.
            for (int index = 1; index <= 12; index++) {
                int id = number(row, "SkillID" + index, 0, 999999);
                if (id == 0) continue;
                choices.add(new Choice(index, id, number(row, "SkillLevel" + index, 0, 10000),
                        number(row, "RequireLevel" + index, 0, 10000), number(row, "RequireQuestID" + index, 0, 999999),
                        number(row, "SkillColor" + index, 0, 4)));
            }
            var point = new Point(number(row, "PointID", 1, 999999), number(row, "ForceID", 0, 999999),
                    number(row, "KungFuID", 1, 999999), number(row, "Type", 0, 3), number(row, "CostTrain", 0, 1_000_000_000),
                    number(row, "CostNothing", 0, 1) != 0, number(row, "PointRequireLevel", 0, 10000), choices);
            if (choices.isEmpty() || parsedPoints.putIfAbsent(point.id(), point) != null) throw new IOException("Invalid original talent point");
        }
        for (var heart : parsedHearts.values()) {
            var matching = parsedPoints.values().stream().filter(p -> p.group() == heart.talentGroup()).toList();
            if (matching.isEmpty() || matching.stream().anyMatch(p -> p.force() != 0 && p.force() != heart.force()))
                throw new IOException("Original heart and point groups disagree");
        }
        hearts = Map.copyOf(parsedHearts); points = Map.copyOf(parsedPoints);
        var limits = new HashMap<String, Integer>(); String section = "";
        for (String raw : text(source, "game_world_constants.ini").lines().toList()) {
            String line = raw.strip();
            if (line.startsWith("[")) section = line;
            if (!section.equals("[MISC]") || !line.contains("=")) continue;
            String key = line.substring(0, line.indexOf('=')).strip();
            if (!key.equals("ChangeTalentLevelLimit") && !key.equals("ChangeTalentLevelLimitMobile")) continue;
            String value = line.substring(line.indexOf('=') + 1).split(";", 2)[0].strip();
            if (!value.matches("[0-9]{1,5}") || Integer.parseInt(value) > 10000 || limits.putIfAbsent(key, Integer.parseInt(value)) != null)
                throw new IOException("Invalid original talent page level");
        }
        if (limits.size() != 2) throw new IOException("Missing original talent page levels");
        desktopLevel = limits.get("ChangeTalentLevelLimit"); mobileLevel = limits.get("ChangeTalentLevelLimitMobile");
    }
    public static synchronized Jx3TalentRules bundled() throws IOException {
        if (installed == null) installed = new Jx3TalentRules(name -> Jx3TalentRules.class.getResourceAsStream(ROOT + name));
        return installed;
    }
    public Heart heart(int id) { return hearts.get(id); }
    public Point point(int id) { return points.get(id); }
    public int desktopLevel() { return desktopLevel; }
    public int mobileLevel() { return mobileLevel; }
    public Collection<Heart> hearts() { return hearts.values(); }
    public Collection<Point> points() { return points.values(); }
    public List<Point> forHeart(int heartId) {
        var heart = hearts.get(heartId);
        if (heart == null) throw new IllegalArgumentException("Original talent heart is not mapped");
        return points.values().stream().filter(p -> p.group() == heart.talentGroup()).sorted(Comparator.comparingInt(Point::id)).toList();
    }
    private Map<Integer, Point> validate(int heartId, Map<Integer, Integer> selections) {
        if (selections == null || selections.size() > 128) throw new IllegalArgumentException("Invalid native talent selection snapshot");
        var allowed = new HashMap<Integer, Point>(); for (var p : forHeart(heartId)) allowed.put(p.id(), p);
        for (var entry : selections.entrySet()) {
            var point = allowed.get(entry.getKey()); var index = entry.getValue();
            if (point == null || index == null || index < 0 || index != 0 && point.choice(index) == null)
                throw new IllegalArgumentException("Selection does not belong to this original heart/point");
        }
        return allowed;
    }
    /** Fee calculation only. Permission/quest/duplicate-choice checks belong to the server transaction. */
    public long changeCost(int heartId, Map<Integer, Integer> current, Map<Integer, Integer> target) {
        var allowed = validate(heartId, current); validate(heartId, target);
        var mixedBefore = new HashSet<Integer>();
        current.forEach((id, index) -> { if (allowed.get(id).mixed()) mixedBefore.add(index); });
        long cost = 0;
        for (var entry : target.entrySet()) {
            var point = allowed.get(entry.getKey()); int index = entry.getValue();
            if (index == 0 || point.free()) continue;
            if (point.mixed() ? !mixedBefore.contains(index) : index != current.getOrDefault(point.id(), 0)) cost += point.cost();
        }
        return cost;
    }
    private static int number(Map<String, String> row, String key, int minimum, int maximum) throws IOException {
        String raw = row.getOrDefault(key, ""); if (raw.isBlank()) raw = "0";
        if (!raw.matches("[0-9]{1,10}")) throw new IOException("Invalid original talent integer: " + key);
        long value = Long.parseLong(raw);
        if (value < minimum || value > maximum) throw new IOException("Original talent integer outside bounds: " + key);
        return (int) value;
    }
    private static String text(Source source, String name) throws IOException {
        try (var input = source.open(name)) {
            if (input == null) throw new IOException("Missing original talent table: " + name);
            byte[] raw = input.readNBytes(3 * 1024 * 1024 + 1);
            if (raw.length == 0 || raw.length > 3 * 1024 * 1024) throw new IOException("Original talent source size outside bounds");
            return new String(raw, SOURCE_CHARSET);
        }
    }
    private static List<Map<String, String>> table(Source source, String name, Set<String> required) throws IOException {
        String[] lines = text(source, name).split("\\R", -1); String[] header = lines[0].split("\t", -1);
        var columns = new HashSet<>(List.of(header));
        if (columns.size() != header.length || !columns.containsAll(required) || lines.length > 4097)
            throw new IOException("Invalid original talent table header");
        var result = new ArrayList<Map<String, String>>();
        for (int i = 1; i < lines.length; i++) {
            if (lines[i].isBlank()) continue;
            String[] values = lines[i].split("\t", -1);
            if (values.length > header.length) throw new IOException("Original talent row is too wide");
            var row = new LinkedHashMap<String, String>();
            for (int j = 0; j < header.length; j++) row.put(header[j], j < values.length ? values[j] : "");
            result.add(row);
        }
        return result;
    }
}
