package com.ultimate_kevin.mirror_moon_engine.rpg.runtime;

import com.ultimate_kevin.mirror_moon_engine.rpg.model.*;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import java.util.*;

final class Combatant {
    LivingEntity entity;
    CombatStats stats;
    RpgEquipmentStats equipmentStats;
    final Map<String,Double> resources;
    final SkillClock clock=new SkillClock();
    final Map<String,Buff> buffs=new LinkedHashMap<>();
    final LightfootState lightfoot=new LightfootState();
    final CombatState combat=new CombatState();
    LivingEntity speedCarrier;
    static final class LightfootState {
        boolean forward,armed,mounted;int stage;float yaw,pitch;
        long lastTap=-100,lastKeep=-100,lastJump=-100,lastSprint=-100,lastBranch=-100;
        final Set<String> sprintBuffs=new HashSet<>();
    }
    long lastLearn=-100,lastInventory=-100,lastRequest=-100, lastLibrary=-100, lastPublish=-100,lastMapPing=-100,lastKungfuBar=-100,lastPresets=-100;
    Combatant(LivingEntity entity,CombatStats stats,Map<String,Double> resources) {
        this.entity=entity;this.stats=stats;this.resources=resources;
    }
    boolean has(SkillDefinition.EffectType type) { return buffs.values().stream().anyMatch(b->b.effect.type==type&&b.expires>entity.level().getGameTime()); }
    double sum(SkillDefinition.EffectType type) { return buffs.values().stream().filter(b->b.effect.type==type&&b.expires>entity.level().getGameTime()).mapToDouble(b->b.value*b.stacks).sum(); }
    boolean controlled() { return has(SkillDefinition.EffectType.STUN)||has(SkillDefinition.EffectType.KNOCKDOWN); }
    static final class Buff {
        String key,name; SkillDefinition.Effect effect;
        String skill="",icon=""; int iconId;
        boolean sourcePlayer;
        UUID source; long expires,nextPulse; int stacks=1,pulseInterval;
        double value; CombatStats sourceStats;
        Vec3 anchor;
    }
}
