package com.ultimate_kevin.mirror_moon_engine.rpg;

import com.ultimate_kevin.mirror_moon_engine.rpg.model.Jx3TalentRules;
import org.junit.jupiter.api.Test;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;

class Jx3TalentRulesTest {
    @Test void originalTablesKeepDesktopLevelsHeartsColorsAndAllChoiceIndices() throws Exception {
        var rules = Jx3TalentRules.bundled();
        assertEquals(80, rules.desktopLevel()); assertEquals(0, rules.mobileLevel());
        assertEquals(32, rules.hearts().size()); assertEquals(288, rules.points().size());
        assertEquals(1920, rules.points().stream().mapToInt(p -> p.choices().size()).sum());
        assertEquals(6, rules.heart(10026).talentGroup()); assertEquals(3, rules.heart(10026).force());
        assertEquals(9, rules.forHeart(10026).size()); assertEquals(108, rules.point(1).requiredLevel());
        assertEquals(30654, rules.point(1).choice(2).skillId()); assertEquals(1, rules.point(1).choice(2).color());
        assertEquals(4, rules.point(25).choice(4).color());
        assertNull(rules.point(1).choice(5)); assertEquals(44401, rules.point(8).choice(12).skillId());
        assertTrue(rules.points().stream().allMatch(p -> p.cost() == 300 && !p.free()));
        assertNull(rules.heart(10821)); // Teaching data contains a heart absent from MainKungfuInfo; do not invent it.
    }
    @Test void unchangedChoicesAndMovingExistingMixedChoicesBetweenPointsAreFree() throws Exception {
        var rules = Jx3TalentRules.bundled();
        var before = Map.of(1, 2, 2, 1, 8, 3, 9, 5, 10, 10);
        assertEquals(0, rules.changeCost(10026, before, before));
        assertEquals(0, rules.changeCost(10026, before, Map.of(1, 2, 2, 1, 8, 10, 9, 3, 10, 5)));
        assertEquals(0, rules.changeCost(10026, before, Map.of()));
        assertEquals(0, rules.changeCost(10026, before, Map.of(1, 0, 8, 0)));
    }
    @Test void feesCountOnlyChangedRegularPointsAndNewMixedIndices() throws Exception {
        var rules = Jx3TalentRules.bundled();
        var before = Map.of(1, 1, 2, 1, 8, 3, 9, 5, 10, 10);
        assertEquals(600, rules.changeCost(10026, before, Map.of(1, 2, 2, 1, 8, 10, 9, 3, 10, 12)));
        var all = Map.of(1, 1, 2, 1, 3, 3, 4, 4, 5, 3, 6, 2, 8, 3, 9, 5, 10, 10);
        assertEquals(2700, rules.changeCost(10026, Map.of(), all));
        assertEquals(0, rules.changeCost(10026, all, all));
        // This is a quote, not an authorization: an invalid duplicate target still counts both source rows.
        assertEquals(600, rules.changeCost(10026, Map.of(), Map.of(8, 2, 9, 2)));
    }
    @Test void pointOwnershipIndicesAndUnmappedHeartsCannotUseAnotherHeartsQuote() throws Exception {
        var rules = Jx3TalentRules.bundled();
        assertThrows(IllegalArgumentException.class, () -> rules.changeCost(10026, Map.of(), Map.of(1, 5)));
        assertThrows(IllegalArgumentException.class, () -> rules.changeCost(10026, Map.of(99999, 1), Map.of()));
        assertThrows(IllegalArgumentException.class, () -> rules.changeCost(10062, Map.of(), Map.of(1, 1)));
        assertThrows(IllegalArgumentException.class, () -> rules.changeCost(10821, Map.of(), Map.of()));
    }
    @Test void optionalFreeFlagAndMissingFieldZeroDefaultFollowTheNativeLoader() throws Exception {
        var data = Map.of("main_kungfu_info.tab", "KungfuID\tKungfuIndex\tForceID\tTalentGroup\n10026\t6\t3\t6\n",
                "ten_extra_point.tab", "PointID\tForceID\tKungFuID\tType\tCostTrain\tCostNothing\tPointRequireLevel\tSkillID1\n1\t3\t6\t2\t300\t1\t108\t24896\n",
                "game_world_constants.ini", "[MISC]\nChangeTalentLevelLimit=80\nChangeTalentLevelLimitMobile=0\n");
        var rules = new Jx3TalentRules(name -> new ByteArrayInputStream(data.get(name).getBytes(StandardCharsets.US_ASCII)));
        assertEquals(0, rules.changeCost(10026, Map.of(), Map.of(1, 1)));
        assertEquals(0, rules.point(1).choice(1).requiredQuest()); assertEquals(0, rules.point(1).choice(1).color());
        assertThrows(UnsupportedOperationException.class, () -> rules.point(1).choices().clear());
    }
    @Test void malformedOriginalTablesFailWithoutCreatingSubstituteData() {
        assertThrows(IOException.class, () -> new Jx3TalentRules(name -> null));
        assertThrows(IOException.class, () -> new Jx3TalentRules(name -> new ByteArrayInputStream("wrong\n".getBytes(StandardCharsets.US_ASCII))));
    }
}
