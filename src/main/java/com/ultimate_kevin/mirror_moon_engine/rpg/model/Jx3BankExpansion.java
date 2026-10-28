package com.ultimate_kevin.mirror_moon_engine.rpg.model;

/** ITEM.BankPackagePrice in the original 9976 GameWorldConstList.ini, in copper. */
public final class Jx3BankExpansion {
    public static final int MAX_PACKAGES = 5;
    private static final long[] PRICES = {2000, 10000, 50000, 100000, 100000};
    private Jx3BankExpansion() {}
    public static long nextPrice(int purchased) {
        if (purchased < 0 || purchased >= MAX_PACKAGES) throw new IllegalArgumentException("Bank package count");
        return PRICES[purchased];
    }
}
