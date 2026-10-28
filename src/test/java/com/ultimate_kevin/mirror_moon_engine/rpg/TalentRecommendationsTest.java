package com.ultimate_kevin.mirror_moon_engine.rpg;

import com.ultimate_kevin.mirror_moon_engine.rpg.model.*;
import com.ultimate_kevin.mirror_moon_engine.rpg.runtime.*;
import org.junit.jupiter.api.Test;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;

class TalentRecommendationsTest {
    private static final String HEART = "test:heart";
    private static SkillDefinition talent(String id, String pool, boolean mixed) {
        var s = new SkillDefinition(); s.id = "test:" + id; s.name = id;
        s.ui.schoolId = 1; s.ui.mountKungfuId = 10026; s.kungfu.required = HEART;
        s.ui.talentKind = mixed ? SkillUi.TalentKind.MIXED : SkillUi.TalentKind.REGULAR;
        s.growth.talentGroup = pool; s.growth.talentChoices = mixed ? 3 : 1;
        s.growth.initiallyLearned = false; s.growth.learnCost = 3; return s;
    }
    private static Map<String, SkillDefinition> library() {
        var values = new LinkedHashMap<String, SkillDefinition>();
        var heart = new SkillDefinition(); heart.id = HEART; heart.ui.schoolId = 1; heart.ui.mountKungfuId = 10026; heart.kungfu.mountId = 10026;
        heart.targetMode = SkillDefinition.TargetMode.SELF; heart.effects.clear(); heart.costs.clear(); heart.participatesInGcd = false;
        values.put(HEART, heart);
        for (String id : List.of("r", "old_r")) { var s = talent(id, "regular", false); values.put(s.id, s); }
        for (String id : List.of("a", "b", "c", "d")) { var s = talent(id, "mixed", true); values.put(s.id, s); }
        var other = talent("other", "other", false); other.growth.initiallyLearned = true; values.put(other.id, other);
        return values;
    }
    private static PlayerProgress.Character character() {
        var c = new PlayerProgress.Character(); c.activeKungfu = HEART; c.stats.level = 130; c.cultivation = 30;
        c.skillRanks.put("test:old_r", 1); c.skillRanks.put("test:a", 1); c.skillRanks.put("test:b", 1); c.skillRanks.put("test:c", 1);
        c.talents.put("regular", "test:old_r"); c.talents.put("mixed#0", "test:a"); c.talents.put("mixed#1", "test:b"); c.talents.put("mixed#2", "test:c"); c.talents.put("other", "test:other");
        c.loadout.set(0, "test:old_r"); c.loadout.set(1, "test:c"); c.loadout.set(2, "test:b"); c.loadout.set(Jx3ActionBarSlots.TOTAL - 1, "test:old_r");
        return c;
    }
    private static SkillRequirements.Context context(int buffs) {
        return new SkillRequirements.Context() {
            public int buffStacks(String id) { return buffs; } public double resource(String id) { return 100; }
            public double healthRatio() { return 1; } public int level() { return 130; } public int rank(String id) { return 0; }
            public boolean tag(String id) { return false; } public String heldItem() { return "minecraft:air"; } public double distance() { return 0; }
        };
    }
    private static TalentRecommendation quote(PlayerProgress.Character c, long cost, boolean replace, String... chosen) {
        var revisions = new HashMap<String, Integer>(); revisions.put(HEART, 7); for (String id : chosen) revisions.put(id, 7);
        return new TalentRecommendation(UUID.randomUUID(), HEART, c.talentPlan, TalentRecommendation.fingerprint(c.talents), cost, List.of(chosen), revisions, replace);
    }
    private static final String[] CHOSEN = {"test:r", "test:d", "test:b", "test:a"};
    @Test void appliesOrdinaryAndMixedPoolsTogetherPaysOnceAndRetainsExistingMixedSlots() {
        var c = character(); var p = TalentRecommendations.prepare(c, quote(c, 6, true, CHOSEN), library(), id -> 7, context(0));
        assertTrue(p.valid(), p.failure()); assertEquals(30, c.cultivation); assertFalse(c.skillRanks.containsKey("test:r"));
        p.commit(c);
        assertEquals(24, c.cultivation); assertEquals(1, c.skillRanks.get("test:r")); assertEquals(1, c.skillRanks.get("test:d"));
        assertEquals("test:r", c.talents.get("regular")); assertEquals(List.of("test:a", "test:b", "test:d"), TalentSelections.selected(c.talents, "mixed"));
        assertEquals("test:other", c.talents.get("other")); assertEquals(c.talents, c.talentPlans.get(1));
        assertEquals("test:r", c.loadout.get(0)); assertEquals("test:d", c.loadout.get(1)); assertEquals("test:b", c.loadout.get(2)); assertEquals("test:r", c.loadout.get(Jx3ActionBarSlots.TOTAL - 1));
        String after = SkillCodec.GSON.toJson(c); assertThrows(IllegalStateException.class, () -> p.commit(c)); assertEquals(after, SkillCodec.GSON.toJson(c));
    }
    @Test void uncheckedReplacementKeepsEveryShortcutAndDoesNotChangeClockOrResources() {
        var c = character(); var before = List.copyOf(c.loadout); c.resources.put("mana", 71d);
        var p = TalentRecommendations.prepare(c, quote(c, 6, false, CHOSEN), library(), id -> 7, context(0));
        assertTrue(p.valid()); p.commit(c); assertEquals(before, c.loadout); assertEquals(71d, c.resources.get("mana")); assertNull(c.clock);
    }
    @Test void automaticReplacementPreservesItemShortcutsAndUnrelatedSkillsAcrossAllBars() {
        var c = character(); var item = new Jx3ItemShortcut("minecraft:stone", "0".repeat(64), "Stone");
        c.itemShortcuts.put(1, item); c.loadout.set(17, "test:unrelated");
        var p = TalentRecommendations.prepare(c, quote(c, 6, true, CHOSEN), library(), id -> 7, context(0));
        assertTrue(p.valid(), p.failure()); p.commit(c);
        assertEquals("test:c", c.loadout.get(1)); assertEquals(item, c.itemShortcuts.get(1));
        assertEquals("test:unrelated", c.loadout.get(17)); assertEquals("test:r", c.loadout.get(Jx3ActionBarSlots.TOTAL - 1));
    }
    @Test void staleHeartPlanSelectionVersionsAndQuotedPriceRejectBeforeMutation() {
        for (int condition = 0; condition < 5; condition++) {
            var c = character(); var request = quote(c, condition == 4 ? 3 : 6, true, CHOSEN);
            if (condition == 0) c.activeKungfu = "test:other_heart"; if (condition == 1) c.talentPlan = 2;
            if (condition == 2) c.talents.put("regular", "test:r");
            String before = SkillCodec.GSON.toJson(c); final int state = condition;
            var p = TalentRecommendations.prepare(c, request, library(), id -> state == 3 && id.equals("test:d") ? 8 : 7, context(0));
            assertFalse(p.valid()); assertEquals(before, SkillCodec.GSON.toJson(c));
        }
    }
    @Test void unavailableLevelsRequirementsAndAggregateCurrencyAreNeverPartiallyApplied() {
        for (int condition = 0; condition < 3; condition++) {
            var c = character(); var lib = library();
            if (condition == 0) lib.get("test:d").growth.minimumLevel = 131;
            if (condition == 1) c.cultivation = 5;
            if (condition == 2) { var group = new SkillRequirements.Group(); var p = new SkillRequirements.Predicate(); p.key = "seal"; group.predicates.add(p); lib.get("test:d").growth.unlock.groups.add(group); }
            String before = SkillCodec.GSON.toJson(c); assertFalse(TalentRecommendations.prepare(c, quote(c, 6, false, CHOSEN), lib, id -> 7, context(0)).valid()); assertEquals(before, SkillCodec.GSON.toJson(c));
        }
    }
    @Test void consumedRequirementsAreAggregatedAcrossAllNewlyLearnedPools() {
        var c = character(); var lib = library();
        for (String id : List.of("test:r", "test:d")) { var group = new SkillRequirements.Group(); var need = new SkillRequirements.Predicate(); need.key = "seal"; need.consume = true; group.predicates.add(need); lib.get(id).growth.unlock.groups.add(group); }
        var request = quote(c, 6, false, CHOSEN); String before = SkillCodec.GSON.toJson(c);
        assertFalse(TalentRecommendations.prepare(c, request, lib, id -> 7, context(1)).valid()); assertEquals(before, SkillCodec.GSON.toJson(c));
        var p = TalentRecommendations.prepare(c, request, lib, id -> 7, context(2)); assertTrue(p.valid()); assertEquals(Map.of("seal", 2), p.buffs());
    }
    @Test void foreignContextAndBrokenOrPartialPoolsRejectTheWholeRecommendation() {
        for (int condition = 0; condition < 5; condition++) {
            var c = character(); var lib = library();
            if (condition == 0) lib.get("test:d").ui.mountKungfuId = 10062;
            if (condition == 1) lib.get("test:c").ui.schoolId = 2;
            if (condition == 2) lib.get("test:d").kungfu.required = "test:other_heart";
            if (condition == 3) lib.get("test:c").growth.talentChoices = 1;
            var chosen = condition == 4 ? new String[]{"test:r", "test:a", "test:b"} : CHOSEN;
            String before = SkillCodec.GSON.toJson(c); assertFalse(TalentRecommendations.prepare(c, quote(c, condition == 4 ? 3 : 6, false, chosen), lib, id -> 7, context(0)).valid()); assertEquals(before, SkillCodec.GSON.toJson(c));
        }
    }
    @Test void unmappedOriginalIdsCannotGrantSkillsOrBypassTheOriginalChangeFee() {
        var c = character(); var lib = library(); lib.get("test:r").ui.originalSkillId = 999999;
        String before=SkillCodec.GSON.toJson(c);
        assertFalse(TalentRecommendations.prepare(c, quote(c, 6, false, CHOSEN), lib, id -> 7, context(0)).valid());
        assertEquals(before,SkillCodec.GSON.toJson(c));
        assertFalse(TalentRecommendations.prepare(c, quote(c, 0, false, "test:unknown"), lib, id -> 7, context(0)).valid());
        lib.get("test:r").growth.talentGroup = ""; assertFalse(TalentRecommendations.prepare(c, quote(c, 3, false, "test:r"), lib, id -> 7, context(0)).valid());
    }
    @Test void fingerprintIgnoresMapOrderButNotKeyValueBoundariesAndIntentIsImmutable() {
        assertEquals(TalentRecommendation.fingerprint(Map.of("a", "x", "b", "y")), TalentRecommendation.fingerprint(new LinkedHashMap<>(Map.of("b", "y", "a", "x"))));
        assertNotEquals(TalentRecommendation.fingerprint(Map.of("a", "bc")), TalentRecommendation.fingerprint(Map.of("ab", "c")));
        var c = character(); assertThrows(IllegalArgumentException.class, () -> quote(c, 0, false, "test:r", "test:r"));
        assertThrows(UnsupportedOperationException.class, () -> quote(c, 6, false, CHOSEN).chosen().clear());
    }
}
