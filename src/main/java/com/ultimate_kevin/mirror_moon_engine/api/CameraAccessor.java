package com.ultimate_kevin.mirror_moon_engine.api;

import net.minecraft.util.math.Vec3d;

public abstract interface CameraAccessor {
     void setPosInterfae(Vec3d vec3d);
     Vec3d getPosBeforeModulation();
}