package com.ultimate_kevin.mirror_moon_engine.rpg.model;

import java.util.Map;

/** GetAllEquipDiamondInfo counts worn, eligible sockets and only the active physical sword. */
public final class Jx3SocketSummary {
    private Jx3SocketSummary() {}
    public record Total(int count, int intensity) {}

    public static Total calculate(Jx3SocketRules rules, Map<Jx3EquipmentSlot, Jx3EquipmentCatalog.Entry> worn,
                                  Jx3SocketState saved, boolean heavySword) {
        int count = 0, intensity = 0;
        for (var row : worn.entrySet()) {
            var position = row.getKey();
            if (position == Jx3EquipmentSlot.ARROW || position == Jx3EquipmentSlot.BIG_SWORD && !heavySword
                    || position == Jx3EquipmentSlot.MELEE_WEAPON && heavySword) continue;
            var item = row.getValue();
            if (item == null) continue;
            for (int i = 0; i < 3; i++) {
                int level = rules.effectiveLevel(item, i, saved.progress(position, i));
                if (level > 0) { count++; intensity += level; }
            }
        }
        return new Total(count, intensity);
    }
}
