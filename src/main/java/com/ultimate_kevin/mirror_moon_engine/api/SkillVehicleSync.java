package com.ultimate_kevin.mirror_moon_engine.api;

import net.minecraft.world.entity.Entity;

/** Refresh vanilla's vehicle position anchor after authoritative skill movement. */
public interface SkillVehicleSync {
    void mirrorMoon$vehiclePosition(Entity vehicle);
}
