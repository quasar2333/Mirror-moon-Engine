package com.ultimate_kevin.mirror_moon_engine.rpg.model;

import java.nio.charset.StandardCharsets;
import java.util.UUID;

/** Shared by server and client attribute instances; the persistent modifier identity is unchanged. */
public final class RpgAttributeLimits {
    public static final UUID HEALTH_ID=UUID.nameUUIDFromBytes("mirror_moon_engine:health".getBytes(StandardCharsets.UTF_8));
    public static final double MAXIMUM_HEALTH=10_000_000;
    private RpgAttributeLimits() {}
}
