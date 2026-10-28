package com.ultimate_kevin.mirror_moon_engine.rpg;

import com.ultimate_kevin.mirror_moon_engine.rpg.model.*;
import com.ultimate_kevin.mirror_moon_engine.rpg.runtime.*;
import org.junit.jupiter.api.Test;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;

class TalentSelectionsTest {
    private static SkillDefinition mixed(String id){var s=new SkillDefinition();s.id="test:"+id;s.name=id;s.growth.talentGroup="pool";s.growth.talentChoices=3;s.growth.initiallyLearned=false;s.growth.learnCost=3;s.ui.talentKind=SkillUi.TalentKind.MIXED;return s;}
    private static Map<String,SkillDefinition> library(){var result=new LinkedHashMap<String,SkillDefinition>();for(String id:List.of("a","b","c","d")){var s=mixed(id);result.put(s.id,s);}return result;}
    private static SkillRequirements.Context context(int buffs){return new SkillRequirements.Context(){public int buffStacks(String key){return buffs;}public double resource(String key){return 100;}public double healthRatio(){return 1;}public int level(){return 130;}public int rank(String id){return 1;}public boolean tag(String key){return false;}public String heldItem(){return "minecraft:air";}public double distance(){return 0;}};}
    private static PlayerProgress.Character character(){var c=new PlayerProgress.Character();c.cultivation=30;c.stats.level=130;return c;}
    @Test void selectsThreeAndPaysAggregateLearningExactlyOnceWithoutChangingOtherPools(){
        var c=character();c.talents.put("other","test:other");var lib=library();var prepared=TalentSelections.prepare(c,"pool",List.of(),List.of("test:a","test:b","test:c"),lib,context(0));
        assertTrue(prepared.valid());assertEquals(30,c.cultivation);assertTrue(c.skillRanks.isEmpty());prepared.commit(c);
        assertEquals(21,c.cultivation);assertEquals("test:other",c.talents.get("other"));assertEquals(List.of("test:a","test:b","test:c"),TalentSelections.selected(c.talents,"pool"));
        assertTrue(SkillLearning.active(c,lib.get("test:a")));assertFalse(SkillLearning.active(c,lib.get("test:d")));
        var next=TalentSelections.prepare(c,"pool",List.of("test:c","test:b","test:a"),List.of("test:d","test:b","test:c"),lib,context(0));assertTrue(next.valid());assertEquals(3,next.cost());next.commit(c);assertEquals(18,c.cultivation);
    }
    @Test void rejectsDuplicatesForeignPoolMissingEntriesAndStaleRequestsWithoutMutation(){
        var c=character();var lib=library();String before=SkillCodec.GSON.toJson(c);
        for(var ids:List.of(List.of("test:a","test:a","test:c"),List.of("test:a","test:b"),List.of("test:a","test:b","test:missing"),List.of("test:a","test:b","test:c","test:d")))assertFalse(TalentSelections.prepare(c,"pool",List.of(),ids,lib,context(0)).valid());
        lib.get("test:c").growth.talentGroup="another";assertFalse(TalentSelections.prepare(c,"pool",List.of(),List.of("test:a","test:b","test:c"),lib,context(0)).valid());
        assertFalse(TalentSelections.prepare(c,"pool",List.of("test:a"),List.of("test:a","test:b","test:d"),lib,context(0)).valid());assertEquals(before,SkillCodec.GSON.toJson(c));
    }
    @Test void aggregateCostAndConsumedBuffsAreCheckedBeforeAnyRankOrSelectionChanges(){
        var c=character();c.cultivation=8;var lib=library();assertFalse(TalentSelections.prepare(c,"pool",List.of(),List.of("test:a","test:b","test:c"),lib,context(0)).valid());assertTrue(c.skillRanks.isEmpty());assertEquals(8,c.cultivation);
        c.cultivation=30;for(var s:lib.values()){var group=new SkillRequirements.Group();var need=new SkillRequirements.Predicate();need.key="seal";need.minimum=1;need.consume=true;group.predicates.add(need);s.growth.unlock.groups.add(group);}
        assertFalse(TalentSelections.prepare(c,"pool",List.of(),List.of("test:a","test:b","test:c"),lib,context(2)).valid());var ok=TalentSelections.prepare(c,"pool",List.of(),List.of("test:a","test:b","test:c"),lib,context(3));assertTrue(ok.valid());assertEquals(Map.of("seal",3),ok.buffs());assertTrue(c.skillRanks.isEmpty());
    }
    @Test void changedPoolDefinitionAndWrongHeartAreRejected(){var lib=library();var c=character();lib.get("test:d").ui.mountKungfuId=10026;assertFalse(TalentSelections.prepare(c,"pool",List.of(),List.of("test:a","test:b","test:c"),lib,context(0)).valid());lib.get("test:d").ui.mountKungfuId=0;lib.get("test:d").growth.talentChoices=1;assertFalse(TalentSelections.prepare(c,"pool",List.of(),List.of("test:a","test:b","test:c"),lib,context(0)).valid());}
    @Test void oldSingleChoiceAndMixedPlanSurviveCharacterNbtRoundTrip(){
        var data=new PlayerProgress();var id=UUID.randomUUID();var c=data.character(id,new RpgRules());c.cultivation=30;c.stats.level=130;var lib=library();c.talents.put("legacy","test:legacy");TalentSelections.prepare(c,"pool",List.of(),List.of("test:c","test:a","test:b"),lib,context(0)).commit(c);c.talentPlans.put(2,new LinkedHashMap<>(c.talents));c.talentPlan=2;
        var restored=PlayerProgress.load(data.save(new net.minecraft.nbt.CompoundTag())).character(id,new RpgRules());assertEquals(c.talents,restored.talents);assertEquals(c.talentPlans,restored.talentPlans);assertEquals(List.of("test:c","test:a","test:b"),TalentSelections.selected(restored.talents,"pool"));
        data.removeSkillBindings("test:a");assertFalse(c.talents.containsValue("test:a"));assertFalse(c.talentPlans.get(2).containsValue("test:a"));
    }
    @Test void planValidationRejectsRepeatedSkillsAndChangedLimitsAndSingleActivationKeepsOldFormat(){
        var c=character();var lib=library();var p=TalentSelections.prepare(c,"pool",List.of(),List.of("test:a","test:b","test:c"),lib,context(0));p.commit(c);assertTrue(TalentSelections.validPlan(c,c.talents,lib));c.talents.put("pool#1","test:a");assertFalse(TalentSelections.validPlan(c,c.talents,lib));
        var single=new SkillDefinition();single.growth.talentGroup="old";single.id="test:old";assertTrue(TalentSelections.activate(c.talents,single));assertEquals(single.id,c.talents.get("old"));assertTrue(SkillLearning.active(c,single));
    }
    @Test void codecPreservesOldDefaultsAndRequiresMixedPoolMetadataToAgree(){var old=SkillCodec.GSON.fromJson("{}",SkillDefinition.class);assertEquals(1,old.growth.talentChoices);assertEquals(SkillUi.TalentKind.LEGACY,old.ui.talentKind);var mixed=mixed("a");assertTrue(SkillCodec.validate(mixed).isEmpty());mixed.growth.talentChoices=1;assertFalse(SkillCodec.validate(mixed).isEmpty());}
    @Test void plansRejectChangedPoolLimitsRegardlessOfMapIterationOrder(){
        var c=character();var lib=library();TalentSelections.prepare(c,"pool",List.of(),List.of("test:a","test:b","test:c"),lib,context(0)).commit(c);
        lib.get("test:d").growth.talentChoices=1;assertFalse(TalentSelections.validPlan(c,c.talents,lib));
        lib.get("test:d").growth.talentChoices=3;lib.get("test:a").growth.talentChoices=1;
        for(var ids:List.of(List.of("test:a","test:b","test:c"),List.of("test:c","test:b","test:a"))){var plan=new LinkedHashMap<String,String>();plan.put("pool","test:a");int slot=0;for(String id:ids)if(!id.equals("test:a"))plan.put("pool#"+(slot++),id);assertFalse(TalentSelections.validPlan(c,plan,lib));}
    }
}
