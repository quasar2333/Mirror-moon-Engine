package com.ultimate_kevin.mirror_moon_engine.rpg.model;

import com.google.gson.JsonArray;

/** Player.UpdateHFData / Target.UpdateLM: health and damage absorption share one scale. */
public record Jx3DamageShield(double remaining, double healthFraction, double combinedFraction) {
    public static Jx3DamageShield resolve(double health, double maximum, JsonArray buffs) {
        double shield=0;
        if(buffs!=null)for(var entry:buffs) {
            var buff=entry.getAsJsonObject();
            if(!buff.has("type")||!"SHIELD".equals(buff.get("type").getAsString())
                    ||!buff.has("remaining")||buff.get("remaining").getAsDouble()<=0||!buff.has("value"))continue;
            double value=buff.get("value").getAsDouble();
            // The runtime consumes b.value once, regardless of b.stacks. Never multiply it here.
            if(Double.isFinite(value)&&value>0)shield+=value;
        }
        if(!Double.isFinite(maximum)||maximum<=0)return new Jx3DamageShield(0,0,0);
        health=Double.isFinite(health)?Math.max(0,Math.min(maximum,health)):0;
        double scale=Math.max(maximum,health+shield);
        return new Jx3DamageShield(shield,health/scale,(health+shield)/scale);
    }

    public boolean visible() { return remaining>0; }
}
