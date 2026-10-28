package com.ultimate_kevin.mirror_moon_engine.rpg.runtime;

import com.ultimate_kevin.mirror_moon_engine.rpg.model.SkillDefinition;
import net.minecraft.world.entity.LivingEntity;
import java.util.*;

/** Existing vanilla effect synchronization, also exposed to the original UI/party data. */
public final class NativeEffectSnapshot {
    private NativeEffectSnapshot() {}
    public static List<Map<String,Object>> read(LivingEntity entity) {
        var result=new ArrayList<Map<String,Object>>();
        for(var effect:entity.getActiveEffects().stream().sorted(Comparator.comparing(e ->
                net.minecraftforge.registries.ForgeRegistries.MOB_EFFECTS.getKey(e.getEffect()).toString())).toList()) {
            if(!effect.showIcon())continue;
            var type=effect.getEffect();var id=net.minecraftforge.registries.ForgeRegistries.MOB_EFFECTS.getKey(type).toString();
            var value=new LinkedHashMap<String,Object>();
            value.put("key","vanilla:"+id);value.put("nativeEffect",id);value.put("translationKey",type.getDescriptionId());
            value.put("name",type.getDisplayName().getString());value.put("type",SkillDefinition.EffectType.BUFF);
            value.put("remaining",Math.max(0,effect.getDuration()));value.put("stacks",effect.getAmplifier()+1);
            value.put("cancelable",type.getCategory()==net.minecraft.world.effect.MobEffectCategory.BENEFICIAL);
            value.put("value",0);value.put("persistent",effect.isInfiniteDuration());value.put("negative",type.getCategory()==net.minecraft.world.effect.MobEffectCategory.HARMFUL);
            result.add(value);
        }
        return result;
    }
}
