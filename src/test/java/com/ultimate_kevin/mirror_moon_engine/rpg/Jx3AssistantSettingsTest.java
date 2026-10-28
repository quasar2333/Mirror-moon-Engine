package com.ultimate_kevin.mirror_moon_engine.rpg;

import com.ultimate_kevin.mirror_moon_engine.rpg.model.*;
import java.util.List;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class Jx3AssistantSettingsTest {
    @Test void modeIsSharedByOneCharacterButDoesNotLeakToAnotherCharacterOrServer() {
        var value=new Jx3AssistantSettings();value.setCustomized("character/server_a",true);
        assertTrue(value.customized("character/server_a"));
        assertFalse(value.customized("character/server_b"));
        assertFalse(value.customized("other/server_a"));
    }
    @Test void originalThirteenSlotsCompactEmptyCellsButKeepIntentionalRepeatedSkills() {
        var value=new Jx3AssistantSettings();
        value.setQueue("character/heart/1",List.of("test:a","","test:b","test:a"));
        assertEquals(List.of("test:a","test:b","test:a"),value.queue("character/heart/1"));
        assertThrows(UnsupportedOperationException.class,()->value.queue("character/heart/1").clear());
    }

    @Test void differentHeartsAndTalentPlansRetainIndependentQueues() {
        var value=new Jx3AssistantSettings();
        value.setQueue("character/heart_a/1",List.of("test:a"));
        value.setQueue("character/heart_a/2",List.of("test:b"));
        value.setQueue("character/heart_b/1",List.of("test:c"));
        value.setQueue("character/heart_a/2",List.of(""));
        assertEquals(List.of("test:a"),value.queue("character/heart_a/1"));
        assertEquals(List.of(),value.queue("character/heart_a/2"));
        assertEquals(List.of("test:c"),value.queue("character/heart_b/1"));
    }

    @Test void legacyAndExplicitNullPreferencesKeepQuickCastChoicesAndInitializeTheAssistant() {
        for(String json:List.of("{\"defaultQuickGroundCast\":true}","{\"defaultQuickGroundCast\":true,\"assistant\":null}")){
            var value=SkillCodec.GSON.fromJson(json,CastPreferences.class);value.validate();
            assertTrue(value.quickGroundCast("test:ground"));assertFalse(value.assistant.customized);
            assertTrue(value.assistant.queues.isEmpty());
        }
    }

    @Test void originalQueueCapacityAndSafeIdentifiersAreEnforced() {
        var value=new Jx3AssistantSettings();
        value.setQueue("character/heart/1",java.util.Collections.nCopies(13,"test:a"));
        assertEquals(13,value.queue("character/heart/1").size());
        assertThrows(IllegalArgumentException.class,()->value.setQueue("character/heart/1",java.util.Collections.nCopies(14,"test:a")));
        assertThrows(IllegalArgumentException.class,()->value.setQueue("invalid profile",List.of("test:a")));
        assertThrows(IllegalArgumentException.class,()->value.setQueue("character/heart/1",List.of("invalid")));
    }
}
