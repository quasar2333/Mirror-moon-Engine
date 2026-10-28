package com.ultimate_kevin.mirror_moon_engine.rpg.network;

import com.ultimate_kevin.mirror_moon_engine.rpg.model.TalentRecommendation;
import net.minecraft.network.FriendlyByteBuf;
import java.util.*;

/** Bounded packet39; existing packet layouts are unchanged. */
public final class TalentRecommendationCodec {
    private TalentRecommendationCodec() {}
    public static void write(FriendlyByteBuf b, TalentRecommendation value) {
        b.writeUUID(value.requestId()); b.writeUtf(value.heart(), 96); b.writeVarInt(value.plan());
        b.writeUtf(value.selections(), 64); b.writeVarLong(value.cost()); b.writeBoolean(value.replaceShortcuts());
        b.writeVarInt(value.chosen().size()); for (String id : value.chosen()) b.writeUtf(id, 96);
        b.writeVarInt(value.revisions().size());
        new TreeMap<>(value.revisions()).forEach((id, revision) -> { b.writeUtf(id, 96); b.writeVarInt(revision); });
    }
    public static TalentRecommendation read(FriendlyByteBuf b) {
        var id = b.readUUID(); String heart = b.readUtf(96); int plan = b.readVarInt();
        String selections = b.readUtf(64); long cost = b.readVarLong(); boolean replace = b.readBoolean();
        int size = b.readVarInt(); if (size < 1 || size > TalentRecommendation.MAX_CHOICES) throw new IllegalArgumentException("推荐奇穴数量无效");
        var chosen = new ArrayList<String>(size); for (int i = 0; i < size; i++) chosen.add(b.readUtf(96));
        size = b.readVarInt(); if (size < 1 || size > TalentRecommendation.MAX_CHOICES + 1) throw new IllegalArgumentException("武学版本数量无效");
        var revisions = new LinkedHashMap<String, Integer>();
        for (int i = 0; i < size; i++) if (revisions.putIfAbsent(b.readUtf(96), b.readVarInt()) != null) throw new IllegalArgumentException("武学版本重复");
        return new TalentRecommendation(id, heart, plan, selections, cost, chosen, revisions, replace);
    }
}
