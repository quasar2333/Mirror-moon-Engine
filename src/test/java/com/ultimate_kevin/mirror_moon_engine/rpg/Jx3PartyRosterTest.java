package com.ultimate_kevin.mirror_moon_engine.rpg;

import com.google.gson.JsonObject;
import com.ultimate_kevin.mirror_moon_engine.rpg.model.*;
import org.junit.jupiter.api.Test;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;

class Jx3PartyRosterTest {
    private static JsonObject member(String id,int slot,boolean online,boolean leader){var m=new JsonObject();m.addProperty("uuid",id);m.addProperty("slot",slot);m.addProperty("online",online);m.addProperty("leader",leader);return m;}
    @Test void excludesSelfAndOtherGroups(){var rows=List.of(member("a",0,true,false),member("self",6,true,false),member("b",5,true,false),member("c",9,true,false),member("d",10,true,false));assertEquals(List.of(2,3),Jx3PartyRoster.compactIndices(rows,"self"));}
    @Test void prioritizesLeaderThenOnlineMembers(){var rows=List.of(member("self",0,true,false),member("offline",1,false,false),member("online",2,true,false),member("leader",3,true,true));assertEquals(List.of(3,2,1),Jx3PartyRoster.compactIndices(rows,"self"));}
    @Test void missingSelfCannotExposeAnUnrelatedGroup(){assertEquals(List.of(),Jx3PartyRoster.compactIndices(List.of(member("other",0,true,true)),"self"));}
    @Test void changedGroupUsesFreshMembership(){var rows=List.of(member("self",0,true,false),member("old",1,true,false),member("new",5,true,false));assertEquals(List.of(1),Jx3PartyRoster.compactIndices(rows,"self"));rows.get(0).addProperty("slot",6);assertEquals(List.of(2),Jx3PartyRoster.compactIndices(rows,"self"));}
    @Test void oldSettingsKeepTheirRaidLayoutAndNewPreferencesRoundTrip(){var old=SkillCodec.GSON.fromJson("{}",HudLayout.class);assertFalse(old.partyCompact);assertTrue(old.partyKungfuIcon);old.partyCompact=true;old.partyKungfuIcon=false;old.parts.get(HudLayout.Part.PARTY).visible=false;var copy=SkillCodec.GSON.fromJson(SkillCodec.GSON.toJson(old),HudLayout.class);copy.validate();assertTrue(copy.partyCompact);assertFalse(copy.partyKungfuIcon);assertFalse(copy.parts.get(HudLayout.Part.PARTY).visible);}
}
