package com.ultimate_kevin.mirror_moon_engine.skill.client;

import com.ultimate_kevin.mirror_moon_engine.skill.runtime.SkillRuntimeSnapshot;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class ClientSkillDataSyncTest {

    @Test
    void applySnapshotReplacesClientSkillStateWithoutLeavingStaleEntries() {
        ClientSkillData data = ClientSkillData.getInstance();
        data.clear();

        data.applySnapshot(new SkillRuntimeSnapshot(
                "demo_character",
                Set.of("mm:fire_slash"),
                Map.of(0, "mm:fire_slash"),
                12,
                Map.of("mm:fire_slash", new SkillRuntimeSnapshot.SkillCooldown(30, 40)),
                80f, 100f, List.of()
        ));

        data.applySnapshot(new SkillRuntimeSnapshot(
                "demo_character",
                Set.of(),
                Map.of(),
                0,
                Map.of(),
                100f, 100f, List.of()
        ));

        assertEquals("demo_character", data.getCharacterId());
        assertFalse(data.isSkillUnlocked("mm:fire_slash"));
        assertEquals("", data.getSkillInSlot(0));
        assertEquals(0, data.getSkillCdRemaining("mm:fire_slash"));
        assertEquals(0, data.getGcdRemainingTicks());
    }

    @Test
    void tickDecrementsSnapshotDrivenCooldownsAndGcd() {
        ClientSkillData data = ClientSkillData.getInstance();
        data.clear();

        data.applySnapshot(new SkillRuntimeSnapshot(
                "demo_character",
                Set.of("mm:fire_slash"),
                Map.of(0, "mm:fire_slash"),
                3,
                Map.of("mm:fire_slash", new SkillRuntimeSnapshot.SkillCooldown(5, 5)),
                100f, 100f, List.of()
        ));

        data.tick();
        data.tick();

        assertEquals(1, data.getGcdRemainingTicks());
        assertEquals(3, data.getSkillCdRemaining("mm:fire_slash"));
        assertEquals(5, data.getSkillCdTotal("mm:fire_slash"));

        data.tick();
        data.tick();
        data.tick();

        assertEquals(0, data.getGcdRemainingTicks());
        assertEquals(0, data.getSkillCdRemaining("mm:fire_slash"));
        assertEquals(5, data.getSkillCdTotal("mm:fire_slash"));
        assertFalse(data.isOnCooldown("mm:fire_slash"));
        assertTrue(data.isGcdReady());
    }
}
