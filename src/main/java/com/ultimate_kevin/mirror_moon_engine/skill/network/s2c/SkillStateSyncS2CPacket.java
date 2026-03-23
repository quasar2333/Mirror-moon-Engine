package com.ultimate_kevin.mirror_moon_engine.skill.network.s2c;

import com.ultimate_kevin.mirror_moon_engine.skill.client.ClientSkillData;
import com.ultimate_kevin.mirror_moon_engine.skill.player.SkillPlayerData;
import com.ultimate_kevin.mirror_moon_engine.skill.runtime.SkillRuntimeSnapshot;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.networking.v1.PacketByteBufs;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.PacketByteBuf;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.Identifier;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * 服务端→客户端：完整技能状态快照同步（含 Buff 列表）
 */
public final class SkillStateSyncS2CPacket {

    public static final Identifier ID = new Identifier("mirror_moon_engine", "skill_state_sync");

    private SkillStateSyncS2CPacket() {
    }

    public static void send(ServerPlayerEntity player, SkillPlayerData data, long currentTick) {
        if (player == null || data == null) return;
        ServerPlayNetworking.send(player, ID, create(data.createRuntimeSnapshot(currentTick)));
    }

    public static PacketByteBuf create(SkillRuntimeSnapshot snapshot) {
        PacketByteBuf buf = PacketByteBufs.create();
        write(buf, snapshot);
        return buf;
    }

    public static void write(PacketByteBuf buf, SkillRuntimeSnapshot snapshot) {
        SkillRuntimeSnapshot safeSnapshot = snapshot == null ? SkillRuntimeSnapshot.EMPTY : snapshot;

        buf.writeString(safeSnapshot.activeCharacterId(), 256);

        buf.writeVarInt(safeSnapshot.unlockedSkills().size());
        for (String skillId : safeSnapshot.unlockedSkills()) {
            buf.writeString(skillId, 256);
        }

        buf.writeVarInt(safeSnapshot.equippedSkillSlots().size());
        for (Map.Entry<Integer, String> entry : safeSnapshot.equippedSkillSlots().entrySet()) {
            buf.writeVarInt(entry.getKey());
            buf.writeString(entry.getValue(), 256);
        }

        buf.writeVarInt(safeSnapshot.gcdRemainingTicks());

        buf.writeVarInt(safeSnapshot.skillCooldowns().size());
        for (Map.Entry<String, SkillRuntimeSnapshot.SkillCooldown> entry : safeSnapshot.skillCooldowns().entrySet()) {
            buf.writeString(entry.getKey(), 256);
            buf.writeVarInt(entry.getValue().remainingTicks());
            buf.writeVarInt(entry.getValue().totalTicks());
        }

        // 蓝量同步
        buf.writeFloat(safeSnapshot.currentMana());
        buf.writeFloat(safeSnapshot.maxMana());

        // Buff 同步
        List<SkillRuntimeSnapshot.BuffSnapshot> buffs = safeSnapshot.activeBuffs();
        buf.writeVarInt(buffs.size());
        for (SkillRuntimeSnapshot.BuffSnapshot bs : buffs) {
            buf.writeString(bs.buffId(), 256);
            buf.writeString(bs.name(), 256);
            buf.writeString(bs.categoryName(), 64);
            buf.writeVarInt(bs.remainingTicks());
            buf.writeVarInt(bs.durationTicks());
            buf.writeVarInt(bs.currentStacks());
            buf.writeVarInt(bs.maxStacks());
        }
    }

    public static SkillRuntimeSnapshot read(PacketByteBuf buf) {
        String activeCharacterId = buf.readString(256);

        int unlockedCount = buf.readVarInt();
        Set<String> unlockedSkills = new LinkedHashSet<>();
        for (int index = 0; index < unlockedCount; index++) {
            unlockedSkills.add(buf.readString(256));
        }

        int slotCount = buf.readVarInt();
        Map<Integer, String> equippedSkillSlots = new LinkedHashMap<>();
        for (int index = 0; index < slotCount; index++) {
            equippedSkillSlots.put(buf.readVarInt(), buf.readString(256));
        }

        int gcdRemainingTicks = buf.readVarInt();

        int cooldownCount = buf.readVarInt();
        Map<String, SkillRuntimeSnapshot.SkillCooldown> skillCooldowns = new LinkedHashMap<>();
        for (int index = 0; index < cooldownCount; index++) {
            String skillId = buf.readString(256);
            skillCooldowns.put(skillId, new SkillRuntimeSnapshot.SkillCooldown(buf.readVarInt(), buf.readVarInt()));
        }

        // 蓝量
        float currentMana = buf.readFloat();
        float maxMana = buf.readFloat();

        // Buff
        int buffCount = buf.readVarInt();
        List<SkillRuntimeSnapshot.BuffSnapshot> activeBuffs = new ArrayList<>();
        for (int i = 0; i < buffCount; i++) {
            activeBuffs.add(new SkillRuntimeSnapshot.BuffSnapshot(
                    buf.readString(256),  // buffId
                    buf.readString(256),  // name
                    buf.readString(64),   // categoryName
                    buf.readVarInt(),     // remainingTicks
                    buf.readVarInt(),     // durationTicks
                    buf.readVarInt(),     // currentStacks
                    buf.readVarInt()      // maxStacks
            ));
        }

        return new SkillRuntimeSnapshot(activeCharacterId, unlockedSkills, equippedSkillSlots,
                gcdRemainingTicks, skillCooldowns, currentMana, maxMana, activeBuffs);
    }

    @Environment(EnvType.CLIENT)
    public static void registerClientReceiver() {
        ClientPlayNetworking.registerGlobalReceiver(ID, (client, handler, buf, responseSender) -> {
            SkillRuntimeSnapshot snapshot = read(buf);
            client.execute(() -> ClientSkillData.getInstance().applySnapshot(snapshot));
        });
    }
}
