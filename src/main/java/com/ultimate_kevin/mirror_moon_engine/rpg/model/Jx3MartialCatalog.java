package com.ultimate_kevin.mirror_moon_engine.rpg.model;

import java.util.*;

/** Names, ordering and backgrounds read from the original school/heart tables in the private pack. */
public final class Jx3MartialCatalog {
    public Map<String, String> schools = new LinkedHashMap<>();
    public Map<String, Heart> hearts = new LinkedHashMap<>();
    public Map<String, String> groups = new LinkedHashMap<>();

    public static final class Heart {
        public String name;
        public int schoolId, alpha, iconId;
        public boolean sectioned;
        public List<Integer> groups = new ArrayList<>();
        public List<String> backgrounds = new ArrayList<>();
    }

    public Heart heart(int id) { return hearts.get(Integer.toString(id)); }
    public String school(int id) { return schools.getOrDefault(Integer.toString(id), id==0?"江湖":id==999?"流派":"门派 " + id); }
    public String group(SkillDefinition skill) {
        String name=groups.get(Integer.toString(skill.ui.kungfuId));return name==null||name.isBlank()?skill.category:name;
    }

    public void validate(Map<String, UiSkinDefinition.Sprite> sprites) {
        if (schools == null || hearts == null || groups == null || schools.size() > 128 || hearts.size() > 128 || groups.size() > 1024)
            throw new IllegalArgumentException("原武学表大小无效");
        schools.forEach(Jx3MartialCatalog::validateName);
        groups.forEach(Jx3MartialCatalog::validateName);
        hearts.forEach((id, heart) -> {
            if (heart == null) throw new IllegalArgumentException("原心法无效");
            validateName(id, heart.name);
            if (!schools.containsKey(Integer.toString(heart.schoolId)) || heart.alpha < 0 || heart.alpha > 255 || heart.iconId < 0 || heart.iconId > 999999
                    || heart.groups == null || heart.groups.size() > 16 || heart.groups.stream().anyMatch(value -> value == null || value < 0)
                    || heart.backgrounds == null || heart.backgrounds.size() != 5
                    || heart.backgrounds.stream().anyMatch(value -> value == null || !value.isEmpty() && !sprites.containsKey(value)))
                throw new IllegalArgumentException("原心法背景或分组无效");
        });
    }

    private static void validateName(String id, String name) {
        if (id == null || !id.matches("[0-9]{1,6}") || name == null || name.length() > 64 || name.chars().anyMatch(c -> c < 32))
            throw new IllegalArgumentException("原武学名称无效");
    }

    public record Page(int schoolId, boolean monster) {}
    public List<Page> pages(Collection<SkillDefinition> skills) {
        var ids = new TreeSet<Integer>();
        ids.add(0);
        skills.stream().filter(skill -> skill.ui.page == SkillUi.Page.SCHOOL).forEach(skill -> ids.add(skill.ui.schoolId));
        ids.remove(999);
        var result = new ArrayList<Page>();
        ids.forEach(id -> result.add(new Page(id, false)));
        // Original SECOND_SCHOOL_TOTAL and MONSTER pages have separate contents.
        result.add(new Page(999, false));
        result.add(new Page(0, true));
        return List.copyOf(result);
    }

    public boolean belongs(SkillDefinition skill, Page page, int heartId) {
        if (page.monster()) return skill.ui.page == SkillUi.Page.MONSTER && skill.ui.mountKungfuId == heartId;
        return skill.ui.page == SkillUi.Page.SCHOOL && skill.ui.schoolId == page.schoolId() && skill.ui.mountKungfuId == heartId;
    }

    public List<Integer> heartIds(Collection<SkillDefinition> skills, Page page) {
        var result = new TreeSet<Integer>();
        skills.stream().filter(skill -> page.monster() ? skill.ui.page == SkillUi.Page.MONSTER
                : skill.ui.page == SkillUi.Page.SCHOOL && skill.ui.schoolId == page.schoolId()).forEach(skill -> result.add(skill.ui.mountKungfuId));
        if (result.isEmpty()) result.add(0);
        return List.copyOf(result);
    }
}
