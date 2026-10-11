package com.ultimate_kevin.mirror_moon_engine.rpg;

import com.ultimate_kevin.mirror_moon_engine.rpg.asset.*;
import com.ultimate_kevin.mirror_moon_engine.rpg.model.*;
import com.ultimate_kevin.mirror_moon_engine.rpg.network.PacketJson;
import org.junit.jupiter.api.Test;
import java.nio.file.*;
import java.util.*;
import static com.ultimate_kevin.mirror_moon_engine.rpg.model.SkillDefinition.*;
import static org.junit.jupiter.api.Assertions.*;

class AuthoringSystemTest {
    private static final Path ROOT=Path.of("src/main/resources/assets/mirror_moon_engine/workshop");
    private static SkillDefinition recipe(String id)throws Exception{return SkillCodec.decode(Files.readString(ROOT.resolve("recipes/"+id+".json")));}
    @Test void hundredEditableRecipesRoundTripWithoutSpecialRuntimeTypes()throws Exception{
        String[] ids=SkillCodec.GSON.fromJson(Files.readString(ROOT.resolve("recipes.json")),String[].class);
        assertEquals(100,ids.length);var identities=new HashSet<String>();var targets=new HashSet<TargetPolicy>();var types=new HashSet<EffectType>();var categories=new HashSet<String>();
        for(String id:ids){var s=recipe(id);assertTrue(identities.add(s.id));assertFalse(s.description.isBlank());categories.add(s.category);
            String json=SkillCodec.encode(s);assertEquals(json,PacketJson.unpack(PacketJson.pack(json)));
            for(var fx:s.effects){types.add(fx.type);targets.add(fx.selection.policy);}
            for(String asset:s.modelAssets()){
                var bundle=AssetBundle.read(ROOT.resolve(asset+".mma"));
                if(asset.equals(s.motion.asset))assertTrue(bundle.model().animations.containsKey(s.motion.animation),s.id);
                for(var fx:s.effects)if(fx.motion!=null&&fx.motion.asset.equals(asset))assertTrue(bundle.model().animations.containsKey(fx.motion.animation),s.id);
            }
        }
        assertEquals(10,categories.size());assertEquals(Set.of(TargetPolicy.values()),targets);assertTrue(types.size()>=20);
    }
    @Test void conditionsCombineRequirementsAndRespectBoundaryValues(){
        var c=new Condition();c.healthMax=.5;c.distanceMax=8;c.requiresBuff="ready";c.forbidsBuff="seal";c.resource="energy";c.resourceMin=2;c.entityTag="marked";
        assertTrue(ConditionRules.matches(c,.5,8,Map.of("energy",2d),Set.of("ready"),Set.of("marked"),.9));
        assertFalse(ConditionRules.matches(c,.51,8,Map.of("energy",2d),Set.of("ready"),Set.of("marked"),.9));
        assertFalse(ConditionRules.matches(c,.5,8,Map.of("energy",1d),Set.of("ready"),Set.of("marked"),.9));
        assertFalse(ConditionRules.matches(c,.5,8,Map.of("energy",2d),Set.of("ready","seal"),Set.of("marked"),.9));
        assertFalse(ConditionRules.matches(c,.5,8,Map.of("energy",2d),Set.of("ready"),Set.of(),.9));
        c.chance=0;assertFalse(ConditionRules.matches(c,.5,8,Map.of("energy",2d),Set.of("ready"),Set.of("marked"),0));
    }
    @Test void composedModulesKeepMotionScopeBranchGroupsAndLocalEndTime()throws Exception{
        var draft=recipe("r001");draft.effects.get(0).condition.branch="choice";
        var module=recipe("r043");module.effects.get(0).condition.branch="choice";module.effects.get(1).condition.branch="choice";
        var end=new Effect();end.type=EffectType.RESOURCE;end.key="energy";end.trigger=Trigger.ON_END;end.recipient=Recipient.CASTER;end.at=4;module.effects.add(end);
        SkillComposer.append(draft,module,Trigger.ON_HIT,0);
        assertEquals(5,draft.effects.size());assertEquals(EffectType.ANIMATION,draft.effects.get(1).type);assertEquals(0,draft.effects.get(1).source);
        assertNotEquals("choice",draft.effects.get(2).condition.branch);assertEquals(draft.effects.get(2).condition.branch,draft.effects.get(3).condition.branch);
        assertEquals(Trigger.ON_HIT,draft.effects.get(4).trigger);assertEquals(module.durationTicks+4,draft.effects.get(4).at);assertTrue(SkillCodec.validate(draft).isEmpty());
        assertEquals("choice",module.effects.get(0).condition.branch);
    }
    @Test void importedAnimationInsertionDoesNotShiftNestedHitListenersToTheWrongEvent()throws Exception{
        var draft=recipe("r001");var module=recipe("r025");SkillComposer.append(draft,module,Trigger.ON_HIT,0);
        assertEquals(EffectType.ANIMATION,draft.effects.get(1).type);assertEquals(0,draft.effects.get(2).source);assertEquals(2,draft.effects.get(3).source);assertEquals(3,draft.effects.get(4).source);
        assertTrue(SkillCodec.validate(draft).isEmpty());
    }
    @Test void portablePackageRetainsPerEventAnimationsAndImportedEffectModels()throws Exception{
        var s=recipe("r091");var motion=recipe("r089").effects.get(1).motion;s.effects.get(0).motion=motion;
        var models=new LinkedHashMap<String,AssetBundle>();for(String id:s.modelAssets())models.put(id,AssetBundle.read(ROOT.resolve(id+".mma")));
        Path zip=Files.createTempDirectory("authoring-export").resolve("recipe.zip");new SkillPackage(s,models,Map.of()).write(zip);var restored=SkillPackage.read(zip);
        assertEquals(motion.animation,restored.skill().effects.get(0).motion.animation);assertEquals(s.effects.get(1).style.asset,restored.skill().effects.get(1).style.asset);
    }
    @Test void sixtyFourEventsWithIndependentConditionsAndClipsFitThePublishedWireBudget()throws Exception{
        var s=recipe("r001");var motion=s.motion;s.effects.clear();
        for(int i=0;i<64;i++){var fx=new Effect();fx.at=i;fx.motion=motion;fx.style=s.visual;fx.condition.requiresBuff="ready";fx.condition.entityTag="marked";s.effects.add(fx);}
        var checked=SkillCodec.copy(s);String json=SkillCodec.encode(checked);assertTrue(json.length()>48*1024);assertEquals(json,PacketJson.unpack(PacketJson.pack(json)));
    }
}
