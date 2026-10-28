package com.ultimate_kevin.mirror_moon_engine.rpg;

import com.ultimate_kevin.mirror_moon_engine.rpg.model.*;
import com.ultimate_kevin.mirror_moon_engine.rpg.runtime.*;
import org.junit.jupiter.api.Test;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;

class TalentChangeFeesTest {
    private static Map<String,SkillDefinition> library(){
        var result=new LinkedHashMap<String,SkillDefinition>();var heart=new SkillDefinition();heart.id="test:heart";heart.ui.schoolId=1;heart.ui.mountKungfuId=10026;heart.kungfu.mountId=10026;result.put(heart.id,heart);
        String[] names={"r1","r2","a","b","c","d"};int[] originals={24896,30654,6781,15001,5666,44401};
        for(int i=0;i<names.length;i++){
            var s=new SkillDefinition();s.id="test:"+names[i];s.ui.schoolId=1;s.ui.mountKungfuId=10026;s.ui.originalSkillId=originals[i];s.kungfu.required=heart.id;
            s.growth.talentGroup=i<2?"regular":"mixed";s.growth.talentChoices=i<2?1:3;s.ui.talentKind=i<2?SkillUi.TalentKind.REGULAR:SkillUi.TalentKind.MIXED;
            s.growth.initiallyLearned=false;s.growth.learnCost=3;result.put(s.id,s);
        }return result;
    }
    private static PlayerProgress.Character character(){
        var c=new PlayerProgress.Character();c.activeKungfu="test:heart";c.stats.level=130;c.cultivation=5000;
        c.talents.putAll(Map.of("regular","test:r1","mixed#0","test:a","mixed#1","test:b","mixed#2","test:c"));
        for(String id:List.of("r1","a","b","c"))c.skillRanks.put("test:"+id,1);
        c.loadout.set(0,"test:r1");c.loadout.set(127,"test:r1");c.loadout.set(1,"test:c");return c;
    }
    private static SkillRequirements.Context context(){return new SkillRequirements.Context(){
        public int buffStacks(String key){return 0;}public double resource(String key){return 100;}public double healthRatio(){return 1;}
        public int level(){return 130;}public int rank(String id){return 1;}public boolean tag(String id){return false;}public String heldItem(){return "minecraft:air";}public double distance(){return 0;}
    };}
    private static TalentRecommendation request(PlayerProgress.Character c,long cost,boolean replace){
        var ids=List.of("test:r2","test:d","test:b","test:a");var versions=new LinkedHashMap<String,Integer>();versions.put("test:heart",1);ids.forEach(id->versions.put(id,1));
        return new TalentRecommendation(UUID.randomUUID(),c.activeKungfu,c.talentPlan,TalentRecommendation.fingerprint(c.talents),cost,ids,versions,replace);
    }
    @Test void singleLearningChargesItsLearningAndOriginalChangeFeeTogetherAndKnownSwitchOnlyChangesFee()throws Exception{
        var c=character();var lib=library();var rules=Jx3TalentRules.bundled();String before=SkillCodec.GSON.toJson(c);
        var p=TalentLearning.prepare(c,lib.get("test:r2"),false,lib,context(),rules);assertTrue(p.valid(),p.failure());assertEquals(303,p.cost());assertEquals(before,SkillCodec.GSON.toJson(c));
        p.commit(c);assertEquals(4697,c.cultivation);assertEquals(1,c.skillRanks.get("test:r2"));assertEquals("test:r2",c.talents.get("regular"));
        var back=TalentLearning.prepare(c,lib.get("test:r1"),true,lib,context(),rules);assertEquals(300,back.cost());back.commit(c);assertEquals(4397,c.cultivation);
        var same=TalentLearning.prepare(c,lib.get("test:r1"),true,lib,context(),rules);assertEquals(0,same.cost());same.commit(c);assertEquals(4397,c.cultivation);
    }
    @Test void singleAggregateInsufficiencyCannotLearnOrSelectPartlyAndTheDisplayQuoteIncludesBothFees()throws Exception{
        var c=character();c.cultivation=302;var lib=library();String before=SkillCodec.GSON.toJson(c);
        var quote=TalentLearning.quote(c,lib.get("test:r2"),false,lib,context(),Jx3TalentRules.bundled());assertEquals(303,quote.cost());assertFalse(quote.failure().isEmpty());
        var p=TalentLearning.prepare(c,lib.get("test:r2"),false,lib,context(),Jx3TalentRules.bundled());assertFalse(p.valid());assertThrows(IllegalStateException.class,()->p.commit(c));assertEquals(before,SkillCodec.GSON.toJson(c));
    }
    @Test void nativeMixedPoolsCannotBePartlyChangedThroughSingleLearningOrSelection()throws Exception{
        var lib=library();var rules=Jx3TalentRules.bundled();var c=character();String before=SkillCodec.GSON.toJson(c);
        assertFalse(TalentLearning.prepare(c,lib.get("test:d"),false,lib,context(),rules).valid());assertEquals(before,SkillCodec.GSON.toJson(c));
        c.talents.remove("mixed#1");c.talents.remove("mixed#2");before=SkillCodec.GSON.toJson(c);
        assertFalse(TalentLearning.prepare(c,lib.get("test:d"),false,lib,context(),rules).valid());assertEquals(before,SkillCodec.GSON.toJson(c));
    }
    @Test void preparedSingleLearningRejectsASecondCommitAndNewerWalletRankOrSelectionState()throws Exception{
        for(int mode=0;mode<4;mode++){
            var c=character();var lib=library();var p=TalentLearning.prepare(c,lib.get("test:r2"),false,lib,context(),Jx3TalentRules.bundled());
            if(mode==0)p.commit(c);if(mode==1)c.cultivation--;if(mode==2)c.skillRanks.put("test:r2",1);if(mode==3)c.talents.put("regular","test:r2");
            String before=SkillCodec.GSON.toJson(c);assertThrows(IllegalStateException.class,()->p.commit(c));assertEquals(before,SkillCodec.GSON.toJson(c));
        }
    }
    @Test void aForeignOrUnmappedNativeSingleChoiceCannotBeLearnedForOnlyTheAuthoredLearningFee()throws Exception{
        for(int mode=0;mode<2;mode++){
            var c=character();var lib=library();if(mode==0)lib.get("test:r2").ui.mountKungfuId=10062;else lib.get("test:r2").ui.originalSkillId=999999;
            String before=SkillCodec.GSON.toJson(c);assertFalse(TalentLearning.prepare(c,lib.get("test:r2"),false,lib,context(),Jx3TalentRules.bundled()).valid());assertEquals(before,SkillCodec.GSON.toJson(c));
        }
    }
    @Test void mixedChangesChargeOnlyNewNativeMembershipPlusLearningAndReorderingRetainedChoicesIsFree()throws Exception{
        var c=character();var lib=library();var rules=Jx3TalentRules.bundled();
        var p=TalentSelections.prepare(c,"mixed",List.of("test:a","test:b","test:c"),List.of("test:d","test:b","test:a"),lib,context(),rules);
        assertTrue(p.valid(),p.failure());assertEquals(303,p.cost());p.commit(c);assertEquals(4697,c.cultivation);
        var reorder=TalentSelections.prepare(c,"mixed",List.of("test:a","test:d","test:b"),List.of("test:a","test:b","test:d"),lib,context(),rules);
        assertTrue(reorder.valid(),reorder.failure());assertEquals(0,reorder.cost());reorder.commit(c);assertEquals(4697,c.cultivation);
    }
    @Test void mixedAggregateInsufficiencyRejectsTheWholeChoiceAndLearningRequest()throws Exception{
        var c=character();c.cultivation=302;var lib=library();String before=SkillCodec.GSON.toJson(c);
        assertFalse(TalentSelections.prepare(c,"mixed",List.of("test:a","test:b","test:c"),List.of("test:a","test:b","test:d"),lib,context(),Jx3TalentRules.bundled()).valid());assertEquals(before,SkillCodec.GSON.toJson(c));
    }
    @Test void recommendationCombinesTwoLearningFeesAndTwoNativeChangesWithoutChargingRetainedMixedSkills()throws Exception{
        var c=character();var lib=library();var p=TalentRecommendations.prepare(c,request(c,606,true),lib,id->1,context(),Jx3TalentRules.bundled());
        assertTrue(p.valid(),p.failure());assertEquals(606,p.cost());p.commit(c);assertEquals(4394,c.cultivation);
        assertEquals("test:r2",c.loadout.get(0));assertEquals("test:r2",c.loadout.get(127));assertEquals("test:d",c.loadout.get(1));
        assertEquals(List.of("test:a","test:b","test:d"),TalentSelections.selected(c.talents,"mixed"));
    }
    @Test void recommendationCannotQuoteOnlyLearningAndKnownNativeSwitchesStillPayTheirChangeFees()throws Exception{
        var c=character();var lib=library();String before=SkillCodec.GSON.toJson(c);var rules=Jx3TalentRules.bundled();
        assertFalse(TalentRecommendations.prepare(c,request(c,6,true),lib,id->1,context(),rules).valid());assertEquals(before,SkillCodec.GSON.toJson(c));
        c.skillRanks.put("test:r2",1);c.skillRanks.put("test:d",1);var p=TalentRecommendations.prepare(c,request(c,600,false),lib,id->1,context(),rules);
        assertTrue(p.valid(),p.failure());p.commit(c);assertEquals(4400,c.cultivation);
    }
    @Test void clientPoolQuoteUsesTheSameNativeFeeRegardlessOfMixedPresentationOrder()throws Exception{
        var c=character();var lib=library();var heart=lib.get(c.activeKungfu);var rules=Jx3TalentRules.bundled();
        assertEquals(600,NativeTalentCosts.quoteChosen(heart,c.talents,List.of(lib.get("test:r2"),lib.get("test:d"),lib.get("test:b"),lib.get("test:a")),lib,rules));
        assertEquals(600,NativeTalentCosts.quoteChosen(heart,c.talents,List.of(lib.get("test:r2"),lib.get("test:a"),lib.get("test:d"),lib.get("test:b")),lib,rules));
    }
    @Test void oldPacketRestoreUsesTheHeartBookAndSameNativeFeeWhileSavingOnlyCopiesCurrentChoices()throws Exception{
        var c=character();var lib=library();c.skillRanks.put("test:r2",1);c.skillRanks.put("test:d",1);
        c.talentPlans.put(2,new LinkedHashMap<>(Map.of("regular","test:r2","mixed#0","test:d","mixed#1","test:a","mixed#2","test:b")));
        var rules=Jx3TalentRules.bundled();var p=LegacyTalentPlans.prepare(c,2,false,lib,rules);assertTrue(p.valid(),p.failure());assertEquals(600,p.cost());p.commit(c);
        assertEquals(4400,c.cultivation);assertEquals(2,c.talentPlan);assertEquals("test:r2",c.talents.get("regular"));
        var copy=LegacyTalentPlans.prepare(c,3,true,lib,rules);assertTrue(copy.valid(),copy.failure());assertEquals(0,copy.cost());copy.commit(c);
        assertEquals(3,c.talentPlan);assertEquals(4400,c.cultivation);assertEquals(c.heartTalentPlans.get(c.activeKungfu).plans.get(2),c.heartTalentPlans.get(c.activeKungfu).plans.get(3));
    }
    @Test void oldPacketCannotBypassDesktopLevelUnknownReferencesOrInsufficientNativeFunds()throws Exception{
        var rules=Jx3TalentRules.bundled();
        for(int mode=0;mode<3;mode++){
            var c=character();var lib=library();c.skillRanks.put("test:r2",1);c.talentPlans.put(2,new LinkedHashMap<>(Map.of("regular","test:r2")));
            if(mode==0)c.stats.level=79;if(mode==1)c.talentPlans.get(2).put("unknown","absent:skill");if(mode==2)c.cultivation=299;
            String before=SkillCodec.GSON.toJson(c);assertFalse(LegacyTalentPlans.prepare(c,2,false,lib,rules).valid());assertEquals(before,SkillCodec.GSON.toJson(c));
        }
    }
    @Test void oldSaveKeepsUnavailableCurrentReferencesAndRefusesToSilentlyPruneThem()throws Exception{
        var c=character();var lib=library();c.talents.put("unknown","absent:skill");String before=SkillCodec.GSON.toJson(c);
        assertFalse(LegacyTalentPlans.prepare(c,2,true,lib,Jx3TalentRules.bundled()).valid());assertEquals(before,SkillCodec.GSON.toJson(c));
    }
}
