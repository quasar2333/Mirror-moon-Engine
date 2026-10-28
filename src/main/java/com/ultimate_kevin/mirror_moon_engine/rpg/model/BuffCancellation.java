package com.ultimate_kevin.mirror_moon_engine.rpg.model;

/** Recipient cancellation is distinct from skill-driven dispelling or effect removal. */
public final class BuffCancellation {
    private BuffCancellation() {}
    public static boolean allowed(SkillDefinition.Effect effect) {
        if(effect==null||!effect.cancelable)return false;
        return switch(effect.type) {
            case HOT,SPEED,SHIELD,RESISTANCE -> effect.amount>=0&&effect.coefficient>=0;
            case INVULNERABLE,CONTROL_IMMUNITY,BUFF -> true;
            default -> false;
        };
    }
}
