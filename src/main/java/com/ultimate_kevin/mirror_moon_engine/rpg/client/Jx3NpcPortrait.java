package com.ultimate_kevin.mirror_moon_engine.rpg.client;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobType;

/** Original force.lua GetNpcHeadImage fallback; specific model portrait files remain separate. */
final class Jx3NpcPortrait {
    enum Species { HUMANOID, BEAST, MECHANICAL, UNDEAD, GHOST, PLANT, LEGENDARY, CRITTER, OTHER, FELLOW_PET, UNKNOWN }
    private Jx3NpcPortrait() {}

    static int frame(Species species,boolean enemy) {
        int frame=switch(species){
            case HUMANOID,OTHER,FELLOW_PET->47;
            case BEAST->50;
            case MECHANICAL->52;
            case UNDEAD->54;
            case GHOST->67;
            case PLANT->69;
            case LEGENDARY->60;
            case CRITTER->65;
            case UNKNOWN->64;
        };
        return frame==47&&enemy?57:frame;
    }

    /** UI taxonomy for existing native entities, not a replacement for original NPC definitions. */
    static Species species(LivingEntity entity) {
        if(entity.getMobType()==MobType.UNDEAD)return Species.UNDEAD;
        if(entity instanceof net.minecraft.world.entity.npc.AbstractVillager
                ||entity instanceof net.minecraft.world.entity.raid.Raider)return Species.HUMANOID;
        if(entity instanceof net.minecraft.world.entity.animal.AbstractGolem)return Species.MECHANICAL;
        if(entity instanceof net.minecraft.world.entity.monster.Vex)return Species.GHOST;
        if(entity instanceof net.minecraft.world.entity.boss.enderdragon.EnderDragon)return Species.LEGENDARY;
        if(entity instanceof net.minecraft.world.entity.ambient.AmbientCreature)return Species.CRITTER;
        if(entity instanceof net.minecraft.world.entity.animal.Animal
                ||entity instanceof net.minecraft.world.entity.animal.WaterAnimal
                ||entity.getMobType()==MobType.ARTHROPOD)return Species.BEAST;
        return Species.UNKNOWN;
    }
}
