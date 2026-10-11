package com.ultimate_kevin.mirror_moon_engine.rpg;

import com.ultimate_kevin.mirror_moon_engine.rpg.model.*;
import com.ultimate_kevin.mirror_moon_engine.rpg.runtime.PlayerProgress;
import net.minecraft.nbt.CompoundTag;
import org.junit.jupiter.api.Test;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;
import static com.ultimate_kevin.mirror_moon_engine.rpg.model.SkillDefinition.*;

class MountedVigorTest {
    @Test void oldFourResourceRulesGainAnIndependentPoolWithoutLosingCustomValues(){
        var old=new RuleDocument();old.combat.resources.remove("mounted_stamina");old.combat.resources.put("rage",new RpgRules.Resource("怒气",30,9,1));old.combat.resources.put("stamina",new RpgRules.Resource("精气",140,37,6));
        var tree=SkillCodec.GSON.toJsonTree(old).getAsJsonObject();tree.getAsJsonObject("combat").getAsJsonObject("lightfoot").remove("mountedResource");
        var migrated=RuleDocument.decode(tree.toString());assertEquals(5,migrated.combat.resources.size());assertEquals(old.combat.resources.get("rage"),migrated.combat.resources.get("rage"));
        assertEquals(new RpgRules.Resource("坐骑气力",140,37,6),migrated.combat.resources.get("mounted_stamina"));assertEquals(old.combat.resources.get("stamina"),migrated.combat.resources.get("stamina"));
        assertEquals(migrated.encode(),RuleDocument.decode(migrated.encode()).encode());
    }
    @Test void mountedBindingsRedirectLegacyCostsAndUpkeepButLeaveOtherSkillsAndTheLibraryUntouched(){
        var rules=new LightfootRules();var s=new SkillDefinition();s.id=rules.mountedGlide;s.costs.put("stamina",18d);s.costs.put("mana",7d);s.costs.put("mounted_stamina",2d);var fx=s.effects.get(0);fx.type=EffectType.DASH;fx.movement.mode=TravelMode.GLIDE;fx.movement.upkeepResource="stamina";fx.movement.upkeepCost=8;
        var cast=rules.mountedCast(s);assertEquals(Map.of("mana",7d,"mounted_stamina",20d),cast.costs);assertEquals("mounted_stamina",cast.effects.get(0).movement.upkeepResource);
        assertEquals(18,s.costs.get("stamina"));assertEquals("stamina",s.effects.get(0).movement.upkeepResource);
        s.id="test:normal_attack";assertSame(s,rules.mountedCast(s));assertEquals(18,s.costs.get("stamina"));
    }
    @Test void customPoolsAreEditableAndMustBeDifferentExistingResources(){
        var rules=new RpgRules();rules.resources.put("mount_qi",new RpgRules.Resource("驭风",70,10,3));rules.lightfoot.mountedResource="mount_qi";assertDoesNotThrow(rules::validate);
        var s=new SkillDefinition();s.id=rules.lightfoot.mountedStages.get(0);s.costs.put("stamina",12d);s.costs.put("mounted_stamina",2d);s.effects.get(0).type=EffectType.DASH;s.effects.get(0).movement.upkeepResource="mounted_stamina";
        var custom=rules.lightfoot.mountedCast(s);assertEquals(14,custom.costs.get("mount_qi"));assertEquals("mount_qi",custom.effects.get(0).movement.upkeepResource);
        rules.lightfoot.mountedResource="stamina";assertThrows(IllegalArgumentException.class,rules::validate);rules.lightfoot.mountedResource="unknown";assertThrows(IllegalArgumentException.class,rules::validate);
    }
    @Test void existingCharactersKeepWalkingVigorAndSavedMountVigorAcrossReload(){
        var rules=new RpgRules();var data=new PlayerProgress();var id=UUID.randomUUID();var c=data.character(id,rules);c.resources.put("stamina",19d);c.resources.remove("mounted_stamina");
        assertEquals(19,data.character(id,rules).resources.get("stamina"));assertEquals(100,c.resources.get("mounted_stamina"));c.resources.put("mounted_stamina",41d);
        var restored=PlayerProgress.load(data.save(new CompoundTag())).character(id,rules);assertEquals(19,restored.resources.get("stamina"));assertEquals(41,restored.resources.get("mounted_stamina"));
    }
    @Test void mountHudIsAddedToOldLayoutsWithoutMovingExistingPanels(){
        var h=new HudLayout();h.parts.remove(HudLayout.Part.MOUNT_RESOURCE);h.parts.get(HudLayout.Part.RESOURCE2).x=.31;h.validate();
        var mount=h.parts.get(HudLayout.Part.MOUNT_RESOURCE);mount.x=.62;mount.dragOutsideEdit=true;var restored=SkillCodec.GSON.fromJson(SkillCodec.GSON.toJson(h),HudLayout.class);restored.validate();
        assertEquals(.31,restored.parts.get(HudLayout.Part.RESOURCE2).x);assertEquals(.62,restored.parts.get(HudLayout.Part.MOUNT_RESOURCE).x);assertTrue(restored.parts.get(HudLayout.Part.MOUNT_RESOURCE).dragOutsideEdit);
    }
}
