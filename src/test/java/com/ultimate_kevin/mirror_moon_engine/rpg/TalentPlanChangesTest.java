package com.ultimate_kevin.mirror_moon_engine.rpg;

import com.ultimate_kevin.mirror_moon_engine.rpg.model.*;
import com.ultimate_kevin.mirror_moon_engine.rpg.runtime.*;
import org.junit.jupiter.api.Test;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;

class TalentPlanChangesTest {
    private static Map<String,SkillDefinition> library(){
        var map=new LinkedHashMap<String,SkillDefinition>();
        var heart=new SkillDefinition();heart.id="test:heart";heart.ui.schoolId=1;heart.ui.mountKungfuId=10026;heart.kungfu.mountId=10026;
        heart.targetMode=SkillDefinition.TargetMode.SELF;heart.effects.clear();heart.participatesInGcd=false;map.put(heart.id,heart);
        String[] ids={"r1","r2","a","b","c","d"};int[] originals={24896,30654,6781,15001,5666,44401};
        for(int i=0;i<ids.length;i++){
            var s=new SkillDefinition();s.id="test:"+ids[i];s.ui.schoolId=1;s.ui.mountKungfuId=10026;s.ui.originalSkillId=originals[i];s.kungfu.required=heart.id;
            s.growth.talentGroup=i<2?"regular":"mixed";s.growth.talentChoices=i<2?1:3;s.ui.talentKind=i<2?SkillUi.TalentKind.REGULAR:SkillUi.TalentKind.MIXED;map.put(s.id,s);
        }
        return map;
    }
    private static PlayerProgress.Character character(){
        var c=new PlayerProgress.Character();c.activeKungfu="test:heart";c.stats.level=130;c.cultivation=1000;
        c.talents.putAll(Map.of("regular","test:r1","mixed#0","test:a","mixed#1","test:b","mixed#2","test:c"));
        c.talentPlans.put(2,new LinkedHashMap<>(Map.of("regular","test:r2","mixed#0","test:c","mixed#1","test:a","mixed#2","test:d")));
        c.loadout.set(0,"test:r1");c.loadout.set(1,"test:a");c.loadout.set(2,"test:b");c.loadout.set(127,"test:r1");return c;
    }
    private static TalentPlanChange request(PlayerProgress.Character c,Map<String,SkillDefinition> lib,boolean replace)throws Exception{
        var q=TalentPlanChanges.quote(c,c.activeKungfu,2,lib,id->3,Jx3TalentRules.bundled());assertTrue(q.valid(),q.failure());
        return new TalentPlanChange(UUID.randomUUID(),c.activeKungfu,c.talentPlan,2,TalentRecommendation.fingerprint(c.talents),
                TalentRecommendation.fingerprint(q.selections()),q.cost(),q.revisions(),replace);
    }
    @Test void originalFeeAndPerHeartPlanCommitOnceWhileRetainedMixedSkillsKeepTheirBindings()throws Exception{
        var c=character();var lib=library();var request=request(c,lib,true);assertEquals(600,request.cost());
        var p=TalentPlanChanges.prepare(c,request,lib,id->3,Jx3TalentRules.bundled());assertTrue(p.valid(),p.failure());
        p.commit(c);assertEquals(400,c.cultivation);assertEquals(2,c.talentPlan);
        assertEquals("test:r2",c.talents.get("regular"));assertEquals("test:r2",c.loadout.get(0));assertEquals("test:r2",c.loadout.get(127));
        assertEquals("test:a",c.loadout.get(1));assertEquals("test:d",c.loadout.get(2));
        assertEquals("test:r1",c.heartTalentPlans.get("test:heart").plans.get(1).get("regular"));
        String before=SkillCodec.GSON.toJson(c);assertThrows(IllegalStateException.class,()->p.commit(c));assertEquals(before,SkillCodec.GSON.toJson(c));
    }
    @Test void previewAndCancelledIntentDoNotCreateBooksLearnSkillsOrChargeAnything()throws Exception{
        var c=character();var lib=library();String before=SkillCodec.GSON.toJson(c);
        var request=request(c,lib,true);assertEquals(600,request.cost());
        assertEquals(before,SkillCodec.GSON.toJson(c));assertTrue(c.heartTalentPlans.isEmpty());
    }
    @Test void changedHeartPlanSelectionsTargetDefinitionsAndQuotedPriceRejectBeforeAnyMutation()throws Exception{
        for(int condition=0;condition<6;condition++){
            var c=character();var lib=library();var request=request(c,lib,true);
            if(condition==0)c.activeKungfu="test:other";
            if(condition==1)c.talentPlan=3;
            if(condition==2)c.talents.put("regular","test:r2");
            if(condition==3)c.talentPlans.get(2).put("regular","test:r1");
            if(condition==5)request=new TalentPlanChange(request.requestId(),request.heart(),request.from(),request.to(),request.current(),request.target(),0,request.revisions(),true);
            String before=SkillCodec.GSON.toJson(c);final int state=condition;
            var p=TalentPlanChanges.prepare(c,request,lib,id->state==4&&id.equals("test:r2")?4:3,Jx3TalentRules.bundled());
            assertFalse(p.valid());assertEquals(before,SkillCodec.GSON.toJson(c));
        }
    }
    @Test void desktopLevelInsufficientCurrencyUnlearnedAndPartialMixedPlanRejectTogether()throws Exception{
        for(int condition=0;condition<4;condition++){
            var c=character();var lib=library();
            if(condition==0)c.stats.level=79;
            if(condition==1)c.cultivation=599;
            if(condition==2)c.skillRanks.put("test:d",0);
            if(condition==3)c.talentPlans.get(2).remove("mixed#2");
            String before=SkillCodec.GSON.toJson(c);assertFalse(TalentPlanChanges.quote(c,c.activeKungfu,2,lib,id->3,Jx3TalentRules.bundled()).valid());
            assertEquals(before,SkillCodec.GSON.toJson(c));
        }
    }
    @Test void uncheckedReplacementAndItemShortcutsRemainUntouched()throws Exception{
        for(boolean replace:List.of(false,true)){
            var c=character();var lib=library();var item=new Jx3ItemShortcut("minecraft:stone","0".repeat(64),"Stone");c.itemShortcuts.put(0,item);
            var before=List.copyOf(c.loadout);var p=TalentPlanChanges.prepare(c,request(c,lib,replace),lib,id->3,Jx3TalentRules.bundled());p.commit(c);
            if(!replace)assertEquals(before,c.loadout);assertEquals("test:r1",c.loadout.get(0));assertEquals(item,c.itemShortcuts.get(0));
        }
    }
    @Test void preparedChangeCannotOverwriteNewerShortcutsOrTargetPlans()throws Exception{
        for(int kind=0;kind<2;kind++){
            var c=character();var lib=library();var p=TalentPlanChanges.prepare(c,request(c,lib,true),lib,id->3,Jx3TalentRules.bundled());
            if(kind==0)c.loadout.set(0,"test:a");else c.talentPlans.get(2).put("regular","test:r1");
            String before=SkillCodec.GSON.toJson(c);assertThrows(IllegalStateException.class,()->p.commit(c));assertEquals(before,SkillCodec.GSON.toJson(c));
        }
    }
    @Test void preparedChangeRevalidatesLevelHeartLearningAndDefinitionRevisionsAtCommit()throws Exception{
        for(int kind=0;kind<3;kind++){
            var c=character();var lib=library();var version=new java.util.concurrent.atomic.AtomicInteger(3);
            var p=TalentPlanChanges.prepare(c,request(c,lib,true),lib,id->version.get(),Jx3TalentRules.bundled());
            if(kind==0)c.stats.level=79;if(kind==1)c.skillRanks.put("test:heart",0);if(kind==2)version.set(4);
            String before=SkillCodec.GSON.toJson(c);assertThrows(IllegalStateException.class,()->p.commit(c));assertEquals(before,SkillCodec.GSON.toJson(c));
        }
    }
}
