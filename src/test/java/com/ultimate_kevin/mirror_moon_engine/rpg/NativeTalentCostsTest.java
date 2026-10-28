package com.ultimate_kevin.mirror_moon_engine.rpg;

import com.ultimate_kevin.mirror_moon_engine.rpg.model.*;
import org.junit.jupiter.api.Test;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;

class NativeTalentCostsTest {
    private static SkillDefinition skill(String id,int original,String pool,boolean mixed){
        var s=new SkillDefinition();s.id="test:"+id;s.ui.schoolId=1;s.ui.mountKungfuId=10026;s.ui.originalSkillId=original;
        s.kungfu.required="test:heart";s.growth.talentGroup=pool;s.growth.talentChoices=mixed?3:1;return s;
    }
    private static Map<String,SkillDefinition> library(){
        var heart=new SkillDefinition();heart.id="test:heart";heart.ui.schoolId=1;heart.kungfu.mountId=10026;
        var rows=List.of(heart,skill("r1",24896,"regular",false),skill("r2",30654,"regular",false),skill("a",6781,"mixed",true),skill("b",15001,"mixed",true),skill("c",5666,"mixed",true),skill("d",44401,"mixed",true));
        var result=new LinkedHashMap<String,SkillDefinition>();rows.forEach(s->result.put(s.id,s));return result;
    }
    @Test void quotesTrustedAuthorIdsUsingOriginalPointIndicesAndStableMixedMembership() throws Exception {
        var lib=library();var heart=lib.get("test:heart");var before=Map.of("regular","test:r1","mixed#0","test:a","mixed#1","test:b","mixed#2","test:c");
        var after=Map.of("regular","test:r2","mixed#0","test:c","mixed#1","test:a","mixed#2","test:d");
        assertEquals(600,NativeTalentCosts.quote(heart,before,after,lib,Jx3TalentRules.bundled()));
        assertEquals(0,NativeTalentCosts.quote(heart,before,before,lib,Jx3TalentRules.bundled()));
    }
    @Test void unlinkedCustomDefinitionsKeepTheirExistingCostsAndMissingNativeBindingsDoNotGetGuessed() throws Exception {
        var lib=library();var custom=skill("custom",0,"custom",false);lib.put(custom.id,custom);
        assertEquals(0,NativeTalentCosts.quote(null,Map.of(),Map.of("custom",custom.id),lib,Jx3TalentRules.bundled()));
        lib.get("test:r1").ui.originalSkillId=999999;
        assertThrows(IllegalArgumentException.class,()->NativeTalentCosts.quote(lib.get("test:heart"),Map.of(),Map.of("regular","test:r1"),lib,Jx3TalentRules.bundled()));
    }
    @Test void foreignHeartSlotsAndRepeatedOriginalPointsCannotAffectTheQuote() throws Exception {
        var lib=library();var rules=Jx3TalentRules.bundled();lib.get("test:r1").ui.mountKungfuId=10062;
        assertThrows(IllegalArgumentException.class,()->NativeTalentCosts.quote(lib.get("test:heart"),Map.of(),Map.of("regular","test:r1"),lib,rules));
        lib.get("test:r1").ui.mountKungfuId=10026;
        assertThrows(IllegalArgumentException.class,()->NativeTalentCosts.quote(lib.get("test:heart"),Map.of(),Map.of("wrong","test:r1"),lib,rules));
        var duplicate=skill("duplicate",24896,"another",false);lib.put(duplicate.id,duplicate);
        assertThrows(IllegalArgumentException.class,()->NativeTalentCosts.quote(lib.get("test:heart"),Map.of(),Map.of("regular","test:r1","another",duplicate.id),lib,rules));
    }
    @Test void twoDifferentAuthorIdsCannotSelectTheSameOriginalMixedChoiceTwice()throws Exception{
        var lib=library();var duplicate=skill("duplicate_mixed",6781,"mixed",true);lib.put(duplicate.id,duplicate);
        assertThrows(IllegalArgumentException.class,()->NativeTalentCosts.quote(lib.get("test:heart"),Map.of(),
                Map.of("mixed#0","test:a","mixed#1",duplicate.id),lib,Jx3TalentRules.bundled()));
    }
}
