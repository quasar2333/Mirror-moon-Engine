package com.ultimate_kevin.mirror_moon_engine.rpg.model;

/** Uses the server world clock, so damage refreshes one shared, non-dispellable state. */
public final class CombatState {
    public static final String KEY="in_combat";
    public static final int QUIET_TICKS=20*20;
    private long until;
    public boolean active(long tick){return until>tick;}
    public long remaining(long tick){return Math.max(0,until-tick);}
    public void damage(long tick){until=tick+QUIET_TICKS;}
    public long snapshot(){return until;}
    public void restore(long value){until=Math.max(0,value);}
    public void clear(){until=0;}
}
