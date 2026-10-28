package com.ultimate_kevin.mirror_moon_engine.rpg;

import com.ultimate_kevin.mirror_moon_engine.rpg.model.HudLayout;
import com.ultimate_kevin.mirror_moon_engine.rpg.model.SkillCodec;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class ChatSettingsTest {
    @Test void oldSavedLayoutsRemainReadableWithDefaultChannel() {
        var saved=SkillCodec.GSON.fromJson("{\"jx3LayoutVersion\":2,\"backpackX\":0.6,\"backpackY\":0.3}",HudLayout.class);
        assertDoesNotThrow(saved::validate);assertEquals("全部",saved.chatChannel);assertEquals(.6,saved.backpackX);
    }
    @Test void selectedChannelAndPlacementSurviveSavedLayoutRoundTrip() {
        var original=new HudLayout();original.chatChannel="队伍";original.parts.get(HudLayout.Part.CHAT).x=.7;
        var restored=SkillCodec.GSON.fromJson(SkillCodec.GSON.toJson(original),HudLayout.class);
        restored.validate();assertEquals("常用",restored.chatChannel);assertEquals(java.util.Set.of("队伍"),restored.chatCommonChannels);assertEquals(.7,restored.parts.get(HudLayout.Part.CHAT).x);
        restored.reset();assertEquals("全部",restored.chatChannel);
    }
    @Test void InvalidOrNullChannelsCannotReplaceSavedSettings() {
        var layout=new HudLayout();layout.chatChannel="未知";assertThrows(IllegalArgumentException.class,layout::validate);
        layout.chatChannel=null;assertThrows(IllegalArgumentException.class,layout::validate);
    }
}
