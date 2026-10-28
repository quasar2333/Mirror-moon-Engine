package com.ultimate_kevin.mirror_moon_engine.rpg.model;

/** UISetting_ActionBar.lua defaults; display counts never delete server bindings. */
public final class Jx3CustomBarSettings {
    public int count=16,lines=1;
    public Jx3ActionBarGrid grid(){return new Jx3ActionBarGrid(count,lines);}
}
