package com.ultimate_kevin.mirror_moon_engine.skill.client;

import com.ultimate_kevin.mirror_moon_engine.skill.runtime.SkillRuntimeSnapshot;
import org.junit.jupiter.api.Test;

import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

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
                Map.of("mm:fire_slash", new SkillRuntimeSnapshot.SkillCooldown(30, 40))
        ));

        data.applySnapshot(new SkillRuntimeSnapshot(
                "demo_character",
                Set.of(),
                Map.of(),
                0,
                Map.of()
        ));

        assertEquals("demo_character", data.getCharacterId());
        assertFalse(data.isSkillUnlocked("mm:fire_slash"));
        assertEquals("", data.getSkillInSlot(0));
        assertEquals(0, data.getSkillCdRemaining("mm:fire_slash"));
        assertEquals(0, data.getGcdRemainingTicks());
    }
}
