package com.ultimate_kevin.mirror_moon_engine.rpg.model;

import java.text.Normalizer;
import java.util.Locale;

public final class Jx3BagSearch {
    private Jx3BagSearch() {}
    public static String normalize(String value) {
        return Normalizer.normalize(value, Normalizer.Form.NFKC).strip().toLowerCase(Locale.ROOT);
    }
}
