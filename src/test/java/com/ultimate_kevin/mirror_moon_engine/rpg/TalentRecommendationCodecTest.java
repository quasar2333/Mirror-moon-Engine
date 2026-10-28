package com.ultimate_kevin.mirror_moon_engine.rpg;

import com.ultimate_kevin.mirror_moon_engine.rpg.model.TalentRecommendation;
import com.ultimate_kevin.mirror_moon_engine.rpg.network.TalentRecommendationCodec;
import io.netty.buffer.Unpooled;
import net.minecraft.network.FriendlyByteBuf;
import org.junit.jupiter.api.Test;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;

class TalentRecommendationCodecTest {
    @Test void packetRoundTripRetainsTheQuoteSnapshotAndNoOriginalGameId() {
        var request = new TalentRecommendation(UUID.randomUUID(), "test:heart", 5, TalentRecommendation.fingerprint(Map.of("p#0", "test:a")), 18,
                List.of("test:a", "test:b"), Map.of("test:heart", 2, "test:a", 4, "test:b", 9), true);
        var bytes = new FriendlyByteBuf(Unpooled.buffer());
        try { TalentRecommendationCodec.write(bytes, request); assertEquals(request, TalentRecommendationCodec.read(bytes)); assertEquals(0, bytes.readableBytes()); }
        finally { bytes.release(); }
    }
    @Test void excessiveCollectionsAndDuplicateRevisionKeysAreRejectedOnTheWire() {
        for (boolean duplicate : List.of(false, true)) {
            var b = new FriendlyByteBuf(Unpooled.buffer());
            try {
                b.writeUUID(UUID.randomUUID()); b.writeUtf("test:heart"); b.writeVarInt(1); b.writeUtf(TalentRecommendation.fingerprint(Map.of())); b.writeVarLong(0); b.writeBoolean(false);
                b.writeVarInt(duplicate ? 1 : TalentRecommendation.MAX_CHOICES + 1);
                if (duplicate) { b.writeUtf("test:a"); b.writeVarInt(2); b.writeUtf("test:heart"); b.writeVarInt(1); b.writeUtf("test:heart"); b.writeVarInt(2); }
                assertThrows(IllegalArgumentException.class, () -> TalentRecommendationCodec.read(b));
            } finally { b.release(); }
        }
    }
}
