package com.ultimate_kevin.mirror_moon_engine.rpg.model;

import java.util.ArrayList;
import java.util.List;

/** Item.txt material descriptions contain escaped line breaks; SpiStone is expanded by ItemTip separately. */
public final class Jx3MaterialDescription {
    private Jx3MaterialDescription() {}
    public static List<Jx3AttributeText.Fragment> lines(Jx3StoneCatalog.Entry item) {
        String raw = item.display().getOrDefault("Desc", "");
        if (item.genre() == 11) raw = raw.replaceAll("<SpiStone [0-9]+>", "");
        var result = new ArrayList<Jx3AttributeText.Fragment>();
        for (var fragment : Jx3AttributeText.format(raw)) {
            String text = fragment.text().replaceAll("\\\\+n", "\n").replaceAll("\\\\+r", "\r");
            for (String line : text.lines().toList()) if (!line.isBlank())
                result.add(new Jx3AttributeText.Fragment(line, fragment.fontScheme()));
        }
        return List.copyOf(result);
    }
}
