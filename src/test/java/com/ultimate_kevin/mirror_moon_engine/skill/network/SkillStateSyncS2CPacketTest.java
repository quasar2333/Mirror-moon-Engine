package com.ultimate_kevin.mirror_moon_engine.skill.network;

import com.ultimate_kevin.mirror_moon_engine.skill.network.s2c.SkillStateSyncS2CPacket;
import com.ultimate_kevin.mirror_moon_engine.skill.runtime.SkillRuntimeSnapshot;
import net.fabricmc.fabric.api.networking.v1.PacketByteBufs;
import net.minecraft.network.PacketByteBuf;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;

class SkillStateSyncS2CPacketTest {

    @Test
    void encodesAndDecodesRuntimeSnapshotRoundTrip() {
        SkillRuntimeSnapshot snapshot = new SkillRuntimeSnapshot(
                "demo_character",
                Set.of("mm:fire_slash"),
                Map.of(0, "mm:fire_slash"),
                15,
                Map.of("mm:fire_slash", new SkillRuntimeSnapshot.SkillCooldown(30, 40)),
                85f, 100f, List.of()
        );
        PacketByteBuf buf = PacketByteBufs.create();

        SkillStateSyncS2CPacket.write(buf, snapshot);

        SkillRuntimeSnapshot decoded = SkillStateSyncS2CPacket.read(buf);

        assertEquals(snapshot, decoded);
    }
}
