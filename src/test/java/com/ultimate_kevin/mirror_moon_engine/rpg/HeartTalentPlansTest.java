package com.ultimate_kevin.mirror_moon_engine.rpg;

import com.ultimate_kevin.mirror_moon_engine.rpg.model.*;
import com.ultimate_kevin.mirror_moon_engine.rpg.runtime.*;
import org.junit.jupiter.api.Test;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;

class HeartTalentPlansTest {
    private static SkillDefinition heart(String id,int mount){
        var s=new SkillDefinition();s.id="test:"+id;s.ui.schoolId=1;s.kungfu.mountId=mount;s.ui.mountKungfuId=mount;return s;
    }
    private static SkillDefinition talent(String id,String heart,int mount,String pool){
        var s=new SkillDefinition();s.id="test:"+id;s.ui.schoolId=1;s.ui.mountKungfuId=mount;s.kungfu.required="test:"+heart;s.growth.talentGroup=pool;return s;
    }
    private static Map<String,SkillDefinition> library(){
        var list=List.of(heart("a",10026),heart("b",10062),talent("a1","a",10026,"pool"),talent("a2","a",10026,"pool"),talent("b1","b",10062,"pool"));
        var result=new LinkedHashMap<String,SkillDefinition>();list.forEach(s->result.put(s.id,s));return result;
    }
    private static PlayerProgress.Character character(){
        var c=new PlayerProgress.Character();c.activeKungfu="test:a";c.talentPlan=2;c.talents.put("pool","test:a1");
        c.talentPlans.put(1,new LinkedHashMap<>(Map.of("pool","test:a2")));c.talentPlans.put(2,new LinkedHashMap<>(c.talents));
        c.cultivation=500;c.loadout.set(0,"test:a1");return c;
    }
    @Test void lazilyImportsLegacyPlansWithoutChangingSelectionsWalletOrBindings(){
        var c=character();String before=SkillCodec.GSON.toJson(c);var lib=library();
        assertEquals(Map.of("pool","test:a2"),HeartTalentPlans.preview(c,"test:a",1,lib));
        assertEquals(2,HeartTalentPlans.current(c,"test:a",lib));
        var copy=SkillCodec.GSON.fromJson(before,PlayerProgress.Character.class);c.heartTalentPlans.clear();assertEquals(SkillCodec.GSON.toJson(copy),SkillCodec.GSON.toJson(c));
    }
    @Test void switchingHeartsPreservesDifferentChoicesAndCurrentPlanNumbersEvenForSamePoolName(){
        var c=character();var lib=library();var bindings=List.copyOf(c.loadout);
        HeartTalentPlans.activate(c,"test:b",lib);assertEquals(1,c.talentPlan);assertFalse(c.talents.containsKey("pool"));
        c.talents.put("pool","test:b1");c.talentPlan=5;HeartTalentPlans.capture(c,lib);
        HeartTalentPlans.activate(c,"test:a",lib);assertEquals(2,c.talentPlan);assertEquals("test:a1",c.talents.get("pool"));
        HeartTalentPlans.activate(c,"test:b",lib);assertEquals(5,c.talentPlan);assertEquals("test:b1",c.talents.get("pool"));
        assertEquals(500,c.cultivation);assertEquals(bindings,c.loadout);assertNull(c.clock);
    }
    @Test void enablingEmptyPlanAndEditingCurrentPlanAutosavesWithoutOverwritingAnotherPlan(){
        var c=character();var lib=library();
        HeartTalentPlans.enable(c,"test:a",3,Map.of(),lib);assertEquals(3,c.talentPlan);assertTrue(c.talents.isEmpty());
        c.talents.put("pool","test:a2");assertTrue(HeartTalentPlans.capture(c,lib));assertFalse(HeartTalentPlans.capture(c,lib));
        assertEquals(Map.of("pool","test:a2"),HeartTalentPlans.preview(c,"test:a",3,lib));
        assertEquals(Map.of("pool","test:a1"),HeartTalentPlans.preview(c,"test:a",2,lib));
        HeartTalentPlans.enable(c,"test:a",2,HeartTalentPlans.preview(c,"test:a",2,lib),lib);assertEquals("test:a1",c.talents.get("pool"));
    }
    @Test void preservesUnknownOldPlanReferencesAndAllowsLaterLegacyPlanImports(){
        var c=character();var lib=library();c.talentPlans.get(2).put("future","absent:skill");
        HeartTalentPlans.capture(c,lib);assertEquals("absent:skill",c.talentPlans.get(2).get("future"));
        c.talentPlans.put(4,new LinkedHashMap<>(Map.of("pool","test:a2")));
        assertEquals(Map.of("pool","test:a2"),HeartTalentPlans.preview(c,"test:a",4,lib));
        c.heartTalentPlans.get("test:a").plans.get(2).put("future","absent:skill");HeartTalentPlans.capture(c,lib);
        assertEquals("absent:skill",c.heartTalentPlans.get("test:a").plans.get(2).get("future"));
    }
    @Test void differentHeartEnableAndInvalidPreviewNumbersCannotOverwriteAnything(){
        var c=character();var lib=library();String before=SkillCodec.GSON.toJson(c);
        assertThrows(IllegalStateException.class,()->HeartTalentPlans.enable(c,"test:b",2,Map.of(),lib));
        assertThrows(IllegalArgumentException.class,()->HeartTalentPlans.preview(c,"test:a",6,lib));
        assertThrows(IllegalArgumentException.class,()->HeartTalentPlans.preview(c,"test:unknown",1,lib));
        assertEquals(before,SkillCodec.GSON.toJson(c));
    }
    @Test void unknownReferencesRemainVisibleInImportedAndLaterLegacyPlansUntilTheyCanBeResolved(){
        var c=character();var lib=library();c.talentPlans.get(1).put("future","absent:skill");String before=SkillCodec.GSON.toJson(c);
        assertEquals("absent:skill",HeartTalentPlans.preview(c,"test:a",1,lib).get("future"));assertEquals(before,SkillCodec.GSON.toJson(c));
        HeartTalentPlans.capture(c,lib);c.talentPlans.put(4,new LinkedHashMap<>(Map.of("future","absent:later")));
        assertEquals("absent:later",HeartTalentPlans.preview(c,"test:a",4,lib).get("future"));
    }
    @Test void capturesOtherHeartsLegacyPlansBeforeTheSharedLegacyNumberIsOverwritten(){
        var c=character();var lib=library();c.talentPlans.put(5,new LinkedHashMap<>(Map.of("pool","test:b1")));
        HeartTalentPlans.capture(c,lib);HeartTalentPlans.enable(c,"test:a",5,Map.of(),lib);
        assertTrue(c.talentPlans.get(5).isEmpty());
        assertEquals("test:b1",HeartTalentPlans.preview(c,"test:b",5,lib).get("pool"));
        HeartTalentPlans.activate(c,"test:b",lib);HeartTalentPlans.enable(c,"test:b",5,HeartTalentPlans.preview(c,"test:b",5,lib),lib);
        assertEquals("test:b1",c.talents.get("pool"));
    }
    @Test void addedBookDataRoundTripsAlongsideOldMapsAndOtherCharacterFields(){
        var c=character();var lib=library();HeartTalentPlans.capture(c,lib);HeartTalentPlans.activate(c,"test:b",lib);
        c.talents.put("pool","test:b1");HeartTalentPlans.capture(c,lib);
        var saved=SkillCodec.GSON.fromJson(SkillCodec.GSON.toJson(c),PlayerProgress.Character.class);HeartTalentPlans.sanitize(saved);
        HeartTalentPlans.activate(saved,"test:a",lib);assertEquals(2,saved.talentPlan);assertEquals("test:a1",saved.talents.get("pool"));
        assertEquals(500,saved.cultivation);assertEquals(c.loadout,saved.loadout);
        saved.heartTalentPlans=null;HeartTalentPlans.sanitize(saved);assertTrue(saved.heartTalentPlans.isEmpty());
    }
    @Test void migratingAnOldGlobalPlanRestoresOtherHeartsAtTheirExistingGlobalPlanNumber(){
        var c=character();var lib=library();var other=lib.get("test:b1");other.growth.talentGroup="other";
        c.talentPlans.get(2).put("other",other.id);c.talents.put("other",other.id);
        HeartTalentPlans.activate(c,"test:b",lib);assertEquals(2,c.talentPlan);assertEquals(other.id,c.talents.get("other"));
        assertFalse(c.talents.containsKey("pool"));
        HeartTalentPlans.activate(c,"test:a",lib);assertEquals(2,c.talentPlan);assertEquals("test:a1",c.talents.get("pool"));
    }
    @Test void sanitizingNewBookFieldsDoesNotDiscardUnknownValidReferencesOrOldLegacyMaps(){
        var c=character();String old=SkillCodec.GSON.toJson(c.talentPlans);var book=new HeartTalentPlans.Book();book.current=9;
        book.plans=Map.of(5,Map.of("future","absent:skill"),6,Map.of("bad","broken"));c.heartTalentPlans.put("test:heart",book);
        HeartTalentPlans.sanitize(c);assertEquals(5,book.current);assertEquals(Map.of("future","absent:skill"),book.plans.get(5));
        assertFalse(book.plans.containsKey(6));assertEquals(old,SkillCodec.GSON.toJson(c.talentPlans));
    }
}
