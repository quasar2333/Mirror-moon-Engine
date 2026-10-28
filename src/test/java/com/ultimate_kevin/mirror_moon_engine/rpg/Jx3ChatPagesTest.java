package com.ultimate_kevin.mirror_moon_engine.rpg;

import com.ultimate_kevin.mirror_moon_engine.rpg.model.*;
import org.junit.jupiter.api.Test;
import java.util.Set;
import static org.junit.jupiter.api.Assertions.*;

class Jx3ChatPagesTest {
    @Test void recentContainsOnlyTheChosenPrivateConversationInEitherDirection() {
        assertTrue(Jx3ChatPages.accepts("最近", "密聊", "alice", "alice", Set.of()));
        assertFalse(Jx3ChatPages.accepts("最近", "密聊", "bob", "alice", Set.of()));
        assertFalse(Jx3ChatPages.accepts("最近", "世界", "alice", "alice", Set.of()));
        assertFalse(Jx3ChatPages.accepts("最近", "密聊", "", "", Set.of()));
    }
    @Test void commonIsAChannelGroupAndMapIsAnIndependentServerMessageType() {
        assertTrue(Jx3ChatPages.accepts("常用", "队伍", "", "", Jx3ChatPages.DEFAULT_COMMON));
        assertFalse(Jx3ChatPages.accepts("常用", "世界", "", "", Jx3ChatPages.DEFAULT_COMMON));
        assertTrue(Jx3ChatPages.accepts("常用", "地图", "", "", Set.of("地图")));
        assertEquals("地图", Jx3ChatPages.category("mirror_moon_engine:map", false));
        assertEquals("密聊", Jx3ChatPages.category("minecraft:msg_command_outgoing", false));
        assertEquals("密聊", Jx3ChatPages.category("minecraft:msg_command_incoming", false));
        assertEquals("队伍", Jx3ChatPages.category("minecraft:team_msg_command_incoming", false));
        assertEquals("世界", Jx3ChatPages.category("other:team_announcement", false));
    }
    @Test void oldTeamAndSystemFiltersMigrateWithoutBroadeningTheirSavedScope() {
        for (String channel : new String[] {"队伍", "系统"}) {
            var layout = HudLayoutMigration.read("{\"chatChannel\":\"" + channel + "\",\"uiScale\":0.8}");
            assertEquals("常用", layout.chatChannel); assertEquals(Set.of(channel), layout.chatCommonChannels);
            var saved = HudLayoutMigration.read(SkillCodec.GSON.toJson(layout));
            assertEquals(layout.chatCommonChannels, saved.chatCommonChannels); assertEquals(1, saved.uiScale);
        }
        var layout = new HudLayout(); layout.chatCommonChannels = Set.of("未知");
        assertThrows(IllegalArgumentException.class, layout::validate);
    }
    @Test void changingSendHeadersKeepsTheDraftAndSafelyQuotesRecipientNames() {
        String text = "保留未发送的草稿";
        String map = Jx3ChatInput.switchChannel(text, "地图", "");
        assertEquals("/mirror map " + text, map);
        String privateDraft = Jx3ChatInput.switchChannel(map, "密聊", "玩家 甲");
        assertEquals("/msg \"玩家 甲\" " + text, privateDraft);
        assertEquals("/msg Bob " + text, Jx3ChatInput.switchChannel(privateDraft, "密聊", "Bob"));
        assertEquals(text, Jx3ChatInput.switchChannel(privateDraft, "世界", ""));
        assertEquals("/tp Alice Bob", Jx3ChatInput.switchChannel("/tp Alice Bob", "地图", ""));
        assertFalse(Jx3ChatPages.sendTarget("Alice\nBob"));
    }
}
