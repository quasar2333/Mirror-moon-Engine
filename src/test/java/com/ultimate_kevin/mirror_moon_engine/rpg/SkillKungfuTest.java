package com.ultimate_kevin.mirror_moon_engine.rpg;

import com.ultimate_kevin.mirror_moon_engine.rpg.model.*;
import com.ultimate_kevin.mirror_moon_engine.rpg.runtime.*;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class SkillKungfuTest {
    @Test void providedExamplesUseTheExistingPortableSkillPackageFormat() throws Exception {
        var directory=java.nio.file.Path.of("examples/workshop/kungfu");
        var a=com.ultimate_kevin.mirror_moon_engine.rpg.asset.SkillPackage.read(directory.resolve("heart_a.zip")).skill();
        var b=com.ultimate_kevin.mirror_moon_engine.rpg.asset.SkillPackage.read(directory.resolve("heart_b.zip")).skill();
        assertTrue(a.kungfu.heart()&&b.kungfu.heart());assertEquals(10026,a.kungfu.mountId);assertEquals(10062,b.kungfu.mountId);
        for(String suffix:java.util.List.of("a","b")){
            var member=com.ultimate_kevin.mirror_moon_engine.rpg.asset.SkillPackage.read(directory.resolve("skill_"+suffix+".zip"));
            assertEquals("example:heart_"+suffix,member.skill().kungfu.required);assertTrue(member.models().isEmpty()&&member.icons().isEmpty());
        }
    }
    private static SkillDefinition heart(){
        var s=new SkillDefinition();s.id="test:heart";s.name="心法";s.kungfu.mountId=10026;s.ui.mountKungfuId=10026;s.ui.schoolId=1;
        s.effects.clear();s.participatesInGcd=false;s.targetMode=SkillDefinition.TargetMode.SELF;return s;
    }
    @Test void oldUiGroupingDoesNotBecomeGameplayMembership(){
        var s=SkillCodec.decode("{\"id\":\"test:legacy\",\"ui\":{\"schoolId\":1,\"mountKungfuId\":10026}}");
        var c=new PlayerProgress.Character();assertFalse(s.kungfu.heart());assertTrue(s.kungfu.required.isEmpty());assertEquals("",SkillLearning.castFailure(c,s));
    }
    @Test void explicitLearnedHeartHasNoCastTimelineAndCannotBeEquippedAsAnAttack(){
        var s=heart();assertTrue(SkillCodec.validate(s).isEmpty());var copy=SkillCodec.copy(s);assertEquals(10026,copy.kungfu.mountId);assertTrue(copy.effects.isEmpty());
        assertTrue(SkillLearning.castFailure(new PlayerProgress.Character(),copy).contains("武学"));
        copy.effects.add(new SkillDefinition.Effect());assertFalse(SkillCodec.validate(copy).isEmpty());
    }
    @Test void membershipGatesOnlyOptedInSkillsAndRetainsTalentSelection(){
        var c=new PlayerProgress.Character();var s=new SkillDefinition();s.id="test:member";s.kungfu.required="test:heart";s.growth.talentGroup="pool";c.talents.put("pool",s.id);
        assertTrue(TalentSelections.active(c.talents,s));assertFalse(SkillLearning.active(c,s));assertTrue(SkillLearning.castFailure(c,s).contains("所属心法"));
        c.activeKungfu="test:heart";assertTrue(SkillLearning.active(c,s));assertEquals("",SkillLearning.castFailure(c,s));
        c.activeKungfu="test:other";assertFalse(SkillLearning.active(c,s));assertEquals(s.id,c.talents.get("pool"));
        s.kungfu.required="";assertTrue(SkillLearning.active(c,s));
    }
    @Test void activationChecksLearningLevelActorStateAndCooldownWithoutChangingProgress(){
        var s=heart();var c=new PlayerProgress.Character();c.cultivation=73;
        assertEquals("",KungfuActivation.failure(c,s,false,false,true,0));
        assertFalse(KungfuActivation.failure(c,s,true,false,true,0).isEmpty());assertFalse(KungfuActivation.failure(c,s,false,true,true,0).isEmpty());
        assertFalse(KungfuActivation.failure(c,s,false,false,false,0).isEmpty());assertFalse(KungfuActivation.failure(c,s,false,false,true,9).isEmpty());
        s.growth.initiallyLearned=false;assertTrue(KungfuActivation.failure(c,s,false,false,true,0).contains("习得"));
        c.skillRanks.put(s.id,1);s.growth.minimumLevel=2;assertTrue(KungfuActivation.failure(c,s,false,false,true,0).contains("等级"));
        c.stats.level=2;c.activeKungfu=s.id;assertTrue(KungfuActivation.failure(c,s,false,false,true,0).contains("已启用"));assertEquals(73,c.cultivation);
    }
    @Test void heartMetadataRejectsCyclesUnsafeReferencesAndAmbiguousMode(){
        var s=new SkillDefinition();s.kungfu.required="../heart";assertFalse(SkillCodec.validate(s).isEmpty());
        s.kungfu.required=s.id;assertFalse(SkillCodec.validate(s).isEmpty());s.kungfu=null;assertFalse(SkillCodec.validate(s).isEmpty());
        s=heart();s.kungfu.required="test:other";assertFalse(SkillCodec.validate(s).isEmpty());s=heart();s.ui.mountKungfuId=10062;assertFalse(SkillCodec.validate(s).isEmpty());
        s=heart();s.participatesInGcd=true;assertFalse(SkillCodec.validate(s).isEmpty());s=heart();s.charges=2;assertFalse(SkillCodec.validate(s).isEmpty());
        s=heart();s.effects.add(new SkillDefinition.Effect());assertFalse(SkillCodec.validate(s).isEmpty());
    }
}
