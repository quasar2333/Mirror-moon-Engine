package com.ultimate_kevin.mirror_moon_engine.rpg;

import com.ultimate_kevin.mirror_moon_engine.rpg.asset.*;
import com.ultimate_kevin.mirror_moon_engine.rpg.model.*;
import org.junit.jupiter.api.Test;
import java.nio.file.*;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;
import static com.ultimate_kevin.mirror_moon_engine.rpg.model.SkillDefinition.*;

class FormCatalogTest {
    private static final Path ROOT=Path.of("src/main/resources");
    @Test void fiftyReusableFormsAndThreeRecipesHavePlayableEditablePlayerClips()throws Exception{
        String[] paths=SkillCodec.GSON.fromJson(Files.readString(ROOT.resolve("assets/mirror_moon_engine/workshop/forms.json")),String[].class);
        assertEquals(53,paths.length);var identities=new HashSet<String>();var signatures=new HashSet<String>();var clips=new HashSet<String>();var categories=new HashSet<String>();
        for(String path:paths){var s=SkillCodec.decode(Files.readString(ROOT.resolve("data/mirror_moon_engine/rpg/skills/"+path+".json")));assertTrue(identities.add(s.id));
            assertFalse(s.motion.asset.isBlank());var rig=AssetBundle.read(ROOT.resolve("assets/mirror_moon_engine/workshop/"+s.motion.asset+".mma")).model();var clip=rig.animations.get(s.motion.animation);assertNotNull(clip,s.id);assertTrue(clips.add(s.motion.animation));assertEquals(6,clip.bones().size(),s.id);assertTrue(clip.length()>.4,s.id);
            assertTrue(clip.bones().get("right_arm").rotation().frames().size()>=5);assertNotEquals(clip.bones().get("body").rotation().sample(0),clip.bones().get("body").rotation().sample(clip.length()*.25f));
            categories.add(s.category);signatures.add(SkillCodec.GSON.toJson(s.visual)+SkillCodec.GSON.toJson(s.effects));
        }
        assertEquals(53,signatures.size());assertTrue(categories.size()>=10);
    }
    @Test void composerKeepsIndependentStylesAndRemapsSourceEvents(){
        var draft=new SkillDefinition();var module=new SkillDefinition();module.visual.shape=VisualShape.LIGHTNING;module.visual.color="AB00FF";
        var heal=new Effect();heal.type=EffectType.HEAL;heal.trigger=Trigger.ON_HIT;heal.source=0;heal.recipient=Recipient.CASTER;module.effects.add(heal);
        SkillComposer.append(draft,module,Trigger.ON_HIT,0);assertEquals(3,draft.effects.size());assertEquals(0,draft.effects.get(1).source);assertEquals(1,draft.effects.get(2).source);assertEquals("AB00FF",draft.effects.get(1).style.color);assertTrue(SkillCodec.validate(draft).isEmpty());
        draft.effects.get(1).style.color="FFFFFF";assertEquals("AB00FF",module.visual.color);
    }
    @Test void triggerCyclesAndInvalidMaterialParametersAreRejected(){
        var s=new SkillDefinition();s.effects.get(0).trigger=Trigger.ON_HIT;assertFalse(SkillCodec.validate(s).isEmpty());
        s=new SkillDefinition();s.visual.speed=Double.NaN;assertFalse(SkillCodec.validate(s).isEmpty());
        s=new SkillDefinition();s.visual.opacity=1.1;assertFalse(SkillCodec.validate(s).isEmpty());
        s=new SkillDefinition();s.effects.get(0).type=EffectType.COMMAND;s.effects.get(0).command="say a\nsay b";assertFalse(SkillCodec.validate(s).isEmpty());
    }
    @Test void oldDefinitionsReceiveCompatibleVisualAndTriggerDefaults(){
        var s=SkillCodec.decode("{\"id\":\"test:legacy\",\"effects\":[{\"type\":\"DAMAGE\"}],\"visual\":{\"scale\":2}}");assertEquals(Trigger.TIMELINE,s.effects.get(0).trigger);assertEquals(Trajectory.STATIC,s.visual.trajectory);assertEquals(Material.JADE,s.visual.material);assertEquals(2,s.visual.scale);
        assertEquals(2,s.visual.endScale,"Old fixed-size visuals must not begin shrinking");
    }
    @Test void appendedAnyHitListenerIsScopedToItsOwnModule(){
        var draft=new SkillDefinition();var module=new SkillDefinition();var heal=new Effect();heal.type=EffectType.HEAL;heal.trigger=Trigger.ON_HIT;heal.source=-1;module.effects.add(heal);
        SkillComposer.append(draft,module,Trigger.ON_HIT,0);assertEquals(1,draft.effects.get(2).sourceMin);assertTrue(SkillCodec.validate(draft).isEmpty());
    }
    @Test void fiftyThreePlayerClipsFitAnExportablePortablePackage()throws Exception{
        var s=SkillCodec.decode(Files.readString(ROOT.resolve("data/mirror_moon_engine/rpg/skills/forms/slash_thunder_heal.json")));var bundle=AssetBundle.read(ROOT.resolve("assets/mirror_moon_engine/workshop/"+s.motion.asset+".mma"));Path temp=Files.createTempDirectory("form-package").resolve("combo.zip");new SkillPackage(s,Map.of(bundle.id(),bundle),Map.of()).write(temp);var imported=SkillPackage.read(temp);assertEquals(s.motion.animation,imported.skill().motion.animation);assertEquals(53,imported.models().get(bundle.id()).model().animations.size());assertEquals(Trigger.ON_HIT,imported.skill().effects.get(1).trigger);
    }
}
