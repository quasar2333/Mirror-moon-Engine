package com.ultimate_kevin.mirror_moon_engine.rpg.model;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Original teaching text and presentation IDs; these records never grant or cast a skill. */
public final class Jx3SkillGuideCatalog {
    public int format = 1;
    public String clientVersion = "";
    public List<Lesson> lessons = new ArrayList<>();
    public List<Recommendations> recommendations = new ArrayList<>();
    public Map<Integer, Skill> skills = new LinkedHashMap<>();

    public record Skill(String name, int iconId, int sourceLevel) {}
    public record Lesson(int id, int heartId, int minimumLevel, int maximumLevel, String title,
                         String skillTitle, List<Integer> skills, String skillDescription,
                         String talentTitle, List<List<Integer>> talents, String talentDescription,
                         List<Integer> recipes) {}
    public record Choice(String title, List<List<Integer>> talents) {}
    public record Recommendations(int id, int heartId, String title, List<Choice> choices) {}

    /** Table_GetSkillTeach filters by mounted heart and inclusive level, not the unused ForceID argument. */
    public List<Lesson> forHeart(int heartId, int level) {
        return lessons.stream().filter(row -> row.heartId() == heartId
                && level >= row.minimumLevel() && level <= row.maximumLevel()).toList();
    }

    public List<Recommendations> recommendationsForHeart(int heartId, int level) {
        if (level < 95) return List.of();
        return recommendations.stream().filter(row -> row.heartId() == heartId).toList();
    }

    private static boolean text(String text) { return text != null && text.length() <= 65536; }
    private static void ids(List<Integer> ids) {
        if (ids == null || ids.size() > 256 || ids.stream().anyMatch(id -> id == null || id < 1 || id > 999999))
            throw new IllegalArgumentException("原教学招式列表无效");
    }
    private void talents(List<List<Integer>> values) {
        if (values == null || values.size() > 48) throw new IllegalArgumentException("原教学奇穴列表无效");
        for (var value : values) {
            ids(value);
            if (value.size() != 3 || !skills.containsKey(value.get(2))) throw new IllegalArgumentException("原教学奇穴引用无效");
        }
    }

    public void validate() {
        if (format != 1 || clientVersion == null || clientVersion.isBlank() || clientVersion.length() > 160
                || lessons == null || lessons.size() > 2048 || recommendations == null || recommendations.size() > 512
                || skills == null || skills.size() > 32768) throw new IllegalArgumentException("原武学指导清单无效");
        for (var entry : skills.entrySet()) {
            var skill = entry.getValue();
            if (entry.getKey() == null || entry.getKey() < 1 || entry.getKey() > 999999 || skill == null
                    || !text(skill.name()) || skill.name().length() > 256 || skill.iconId() < 0 || skill.iconId() > 999999
                    || skill.sourceLevel() < 0 || skill.sourceLevel() > 1) throw new IllegalArgumentException("原教学招式元数据无效");
        }
        var lessonIds = new java.util.HashSet<Integer>();
        for (var row : lessons) {
            if (row == null || row.id() < 1 || !lessonIds.add(row.id()) || row.heartId() < 1 || row.heartId() > 999999
                    || row.minimumLevel() < 1 || row.maximumLevel() < row.minimumLevel() || row.maximumLevel() > 10000
                    || !text(row.title()) || !text(row.skillTitle()) || !text(row.skillDescription())
                    || !text(row.talentTitle()) || !text(row.talentDescription())) throw new IllegalArgumentException("原教学内容无效");
            ids(row.skills()); ids(row.recipes()); talents(row.talents());
            if (row.skills().stream().anyMatch(id -> !skills.containsKey(id)) || row.recipes().stream().anyMatch(id -> !skills.containsKey(id)))
                throw new IllegalArgumentException("原教学招式引用缺失");
        }
        var recommendationIds = new java.util.HashSet<Integer>();
        for (var row : recommendations) {
            if (row == null || row.id() < 1 || !recommendationIds.add(row.id()) || row.heartId() < 1 || row.heartId() > 999999
                    || !text(row.title()) || row.choices() == null || row.choices().size() > 6) throw new IllegalArgumentException("原奇穴推荐内容无效");
            for (var choice : row.choices()) {
                if (choice == null || !text(choice.title())) throw new IllegalArgumentException("原奇穴推荐标题无效");
                talents(choice.talents());
            }
        }
    }
}
