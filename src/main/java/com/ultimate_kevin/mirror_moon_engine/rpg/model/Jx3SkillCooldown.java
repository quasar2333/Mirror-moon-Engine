package com.ultimate_kevin.mirror_moon_engine.rpg.model;

/** Original Box charge extent stays separate from the ordinary skill/GCD mask. */
public record Jx3SkillCooldown(int charges, boolean charged, double recoveryProgress,
                               double maskProgress, double countdownTicks, boolean exhausted) {
    public static Jx3SkillCooldown resolve(int maximum, int available, double recovery,
                                          double interval, double gcd, double gcdInterval, double elapsed) {
        maximum=Math.max(1,maximum);
        available=Math.max(0,Math.min(maximum,available));
        double time=Math.max(0,elapsed),left=Math.max(0,recovery-time),shared=Math.max(0,gcd-time);
        boolean charged=maximum>1,exhausted=available==0;
        double progress=available==maximum?1:fraction(left,interval);
        // A remaining charge can still be used while the next one recovers. Only
        // exhaustion gets the normal cooldown text; the shared GCD keeps its mask.
        double countdown=exhausted?left:0;
        double mask=countdown>0?fraction(left,interval):fraction(shared,gcdInterval);
        return new Jx3SkillCooldown(available,charged,progress,mask,countdown,exhausted);
    }

    private static double fraction(double remaining,double total) {
        return remaining<=0?1:Math.max(0,Math.min(1,1-remaining/Math.max(1,total)));
    }
}
