package com.ultimate_kevin.mirror_moon_engine.rpg.model;

/** Original craft.txt profession IDs with an implemented manufacturing entry. */
public final class Jx3LifeCraftAction {
    private Jx3LifeCraftAction() {}

    public static boolean manufacturing(int profession) {
        return profession == 4 || profession == 5 || profession == 6 || profession == 7 || profession == 15;
    }
}
