package com.ultimate_kevin.mirror_moon_engine.rpg;

import com.ultimate_kevin.mirror_moon_engine.rpg.model.*;
import com.ultimate_kevin.mirror_moon_engine.rpg.runtime.*;
import org.junit.jupiter.api.Test;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;

class CombatPresetTalentsTest {
    private static Map<String,SkillDefinition> library() {
        var result=new LinkedHashMap<String,SkillDefinition>();
        for(int i=0;i<2;i++){
            var heart=new SkillDefinition();heart.id=i==0?"test:heart_a":"test:heart_b";heart.ui.schoolId=1;
            heart.kungfu.mountId=i==0?10026:10062;heart.ui.mountKungfuId=heart.kungfu.mountId;result.put(heart.id,heart);
        }
        for(String id:List.of("a1","a2","b1")){
            var s=new SkillDefinition();s.id="test:"+id;s.ui.schoolId=1;s.ui.mountKungfuId=id.startsWith("a")?10026:10062;
            s.kungfu.required=id.startsWith("a")?"test:heart_a":"test:heart_b";s.growth.talentGroup="shared_pool";
            s.ui.originalSkillId=id.equals("a1")?24896:id.equals("a2")?30654:0;result.put(s.id,s);
        }return result;
    }
    private static PlayerProgress.Character character(Map<String,SkillDefinition> library) {
        var c=new PlayerProgress.Character();c.stats.level=130;c.cultivation=1000;c.activeKungfu="test:heart_a";
        c.talents.put("shared_pool","test:a1");c.talentPlans.put(2,new LinkedHashMap<>(Map.of("shared_pool","test:a2")));
        c.loadout.set(0,"test:a1");c.loadout.set(127,"test:a1");HeartTalentPlans.capture(c,library);return c;
    }
    @Test void crossHeartPresetUsesTargetHeartBookAndChargesOnlyItsChangedPoints()throws Exception {
        var lib=library();var c=character(lib);
        HeartTalentPlans.activate(c,"test:heart_b",lib);c.talentPlan=4;c.talents.put("shared_pool","test:b1");HeartTalentPlans.capture(c,lib);
        c.talentPlans.put(2,new LinkedHashMap<>(Map.of("shared_pool","test:b1")));String before=SkillCodec.GSON.toJson(c);
        var prepared=CombatPresetTalents.prepare(c,"test:heart_a",2,lib,Jx3TalentRules.bundled());
        assertTrue(prepared.valid(),prepared.failure());assertEquals(300,prepared.cost());assertEquals(before,SkillCodec.GSON.toJson(c));
        var slots=List.copyOf(c.loadout);prepared.commit(c);assertEquals("test:heart_a",c.activeKungfu);assertEquals(2,c.talentPlan);
        assertEquals("test:a2",c.talents.get("shared_pool"));assertEquals(700,c.cultivation);assertEquals(slots,c.loadout);
        assertEquals(4,c.heartTalentPlans.get("test:heart_b").current);assertEquals("test:b1",c.heartTalentPlans.get("test:heart_b").plans.get(4).get("shared_pool"));
        assertEquals("test:a1",c.heartTalentPlans.get("test:heart_a").plans.get(1).get("shared_pool"));
        before=SkillCodec.GSON.toJson(c);assertThrows(IllegalStateException.class,()->prepared.commit(c));assertEquals(before,SkillCodec.GSON.toJson(c));
    }
    @Test void unspecifiedPlanRestoresEachHeartsCurrentNumberAndNeverRechargesAnUnchangedPlan()throws Exception {
        var lib=library();var c=character(lib);
        CombatPresetTalents.prepare(c,"test:heart_a",2,lib,Jx3TalentRules.bundled()).commit(c);
        var b=CombatPresetTalents.prepare(c,"test:heart_b",0,lib,Jx3TalentRules.bundled());assertTrue(b.valid(),b.failure());assertEquals(0,b.cost());b.commit(c);
        c.talentPlan=4;c.talents.put("shared_pool","test:b1");HeartTalentPlans.capture(c,lib);
        var a=CombatPresetTalents.prepare(c,"test:heart_a",0,lib,Jx3TalentRules.bundled());assertTrue(a.valid(),a.failure());assertEquals(0,a.cost());a.commit(c);
        assertEquals(2,c.talentPlan);assertEquals("test:a2",c.talents.get("shared_pool"));assertEquals(700,c.cultivation);
        var unchanged=CombatPresetTalents.prepare(c,"test:heart_a",2,lib,Jx3TalentRules.bundled());assertEquals(0,unchanged.cost());unchanged.commit(c);
        assertEquals(700,c.cultivation);
    }
    @Test void emptyNumberedPlansExistWithoutAnOldGlobalSaveButStillRespectTheDesktopGate()throws Exception {
        var lib=library();var c=character(lib);var rules=Jx3TalentRules.bundled();
        var empty=CombatPresetTalents.prepare(c,"test:heart_a",5,lib,rules);assertTrue(empty.valid(),empty.failure());empty.commit(c);
        assertEquals(5,c.talentPlan);assertTrue(c.talents.isEmpty());assertEquals(1000,c.cultivation);
        c.stats.level=79;String before=SkillCodec.GSON.toJson(c);
        assertFalse(CombatPresetTalents.prepare(c,"test:heart_a",2,lib,rules).valid());assertEquals(before,SkillCodec.GSON.toJson(c));
        assertTrue(CombatPresetTalents.prepare(c,"test:heart_b",0,lib,rules).valid());
    }
    @Test void insufficientWalletAndUnknownOldReferencesRejectWithoutCreatingOrOverwritingBooks()throws Exception {
        var lib=library();var rules=Jx3TalentRules.bundled();
        for(int mode=0;mode<3;mode++){
            var c=character(lib);if(mode==0)c.cultivation=299;
            if(mode==1){c.heartTalentPlans.clear();c.talentPlans.get(2).put("unloaded","absent:skill");}
            if(mode==2){c.heartTalentPlans.get(c.activeKungfu).plans.get(2).put("unloaded","absent:skill");}
            String before=SkillCodec.GSON.toJson(c);var prepared=CombatPresetTalents.prepare(c,"test:heart_a",2,lib,rules);
            assertFalse(prepared.valid());assertThrows(IllegalStateException.class,()->prepared.commit(c));assertEquals(before,SkillCodec.GSON.toJson(c));
        }
    }
    @Test void explicitUnscopedLegacyTalentsSurviveFirstAdoptionWithoutPullingInAnotherHeartsChoices()throws Exception {
        var lib=library();var global=new SkillDefinition();global.id="test:legacy";global.growth.talentGroup="legacy";lib.put(global.id,global);
        var c=new PlayerProgress.Character();c.stats.level=130;c.cultivation=53;
        c.talentPlans.put(5,new LinkedHashMap<>(Map.of("legacy",global.id,"shared_pool","test:b1")));
        var prepared=CombatPresetTalents.prepare(c,"test:heart_a",5,lib,Jx3TalentRules.bundled());assertTrue(prepared.valid(),prepared.failure());prepared.commit(c);
        assertEquals(Map.of("legacy",global.id),c.talents);assertEquals(5,c.talentPlan);assertEquals(53,c.cultivation);
        assertEquals("test:b1",c.heartTalentPlans.get("test:heart_b").plans.get(5).get("shared_pool"));
        assertEquals(global.id,c.heartTalentPlans.get("").plans.get(5).get("legacy"));
    }
    @Test void laterWalletLevelRanksAndSavedPlanChangesInvalidatePreparedOperationsBeforeMutation()throws Exception {
        var rules=Jx3TalentRules.bundled();
        for(int mode=0;mode<5;mode++){
            var lib=library();var c=character(lib);var prepared=CombatPresetTalents.prepare(c,"test:heart_a",2,lib,rules);assertTrue(prepared.valid());
            if(mode==0)c.cultivation=999;if(mode==1)c.stats.level=79;if(mode==2)c.skillRanks.put("test:a2",0);
            if(mode==3)c.heartTalentPlans.get(c.activeKungfu).plans.get(2).put("shared_pool","test:a1");
            if(mode==4)lib.get("test:a2").ui.originalSkillId=999999;
            String before=SkillCodec.GSON.toJson(c);assertThrows(IllegalStateException.class,()->prepared.commit(c));assertEquals(before,SkillCodec.GSON.toJson(c));
        }
    }
    @Test void incompleteMixedPlansCannotBeActivatedByThePresetEntry()throws Exception {
        var lib=library();var c=character(lib);var mixed=new SkillDefinition();mixed.id="test:mixed";mixed.ui.schoolId=1;mixed.ui.mountKungfuId=10026;
        mixed.kungfu.required="test:heart_a";mixed.growth.talentGroup="mixed";mixed.growth.talentChoices=3;mixed.ui.talentKind=SkillUi.TalentKind.MIXED;lib.put(mixed.id,mixed);
        c.heartTalentPlans.get(c.activeKungfu).plans.get(2).put("mixed#0",mixed.id);String before=SkillCodec.GSON.toJson(c);
        assertFalse(CombatPresetTalents.prepare(c,c.activeKungfu,2,lib,Jx3TalentRules.bundled()).valid());assertEquals(before,SkillCodec.GSON.toJson(c));
    }
    @Test void aMalformedForeignHeartBookCannotBeRestoredThroughTheUnspecifiedPlanEntry()throws Exception {
        var lib=library();var c=character(lib);var bad=new HeartTalentPlans.Book();bad.current=4;
        bad.plans.put(4,new LinkedHashMap<>(Map.of("shared_pool","test:a1")));c.heartTalentPlans.put("test:heart_b",bad);
        String before=SkillCodec.GSON.toJson(c);
        assertFalse(CombatPresetTalents.prepare(c,"test:heart_b",0,lib,Jx3TalentRules.bundled()).valid());assertEquals(before,SkillCodec.GSON.toJson(c));
    }
}
