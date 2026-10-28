package com.ultimate_kevin.mirror_moon_engine.rpg.model;

import java.io.IOException;
import java.util.*;

/** GetFEAInfoByEnchantID's three direct attribute pairs and their original activation conditions. */
public final class Jx3ColoredStoneAttributes {
    private Jx3ColoredStoneAttributes() {}
    public record Effect(int index, Jx3EquipmentAttributes.Attribute attribute, int diamondType, int comparison, int count, int intensity) {}

    /** The existing skill backend takes one scalar magnitude. Keep the original pair intact on Effect. */
    public static Jx3EquipmentAttributes.Attribute forSkillBackend(Jx3EquipmentAttributes.Attribute value) {
        if (!value.fixed() || value.secondMinimum() != value.minimum()) return value;
        return new Jx3EquipmentAttributes.Attribute(value.type(), value.magic(), value.originalId(),
                value.minimum(), value.maximum(), 0, 0);
    }

    public static List<Effect> resolve(int enchant) throws IOException {
        if (Jx3ColoredStoneCatalog.bundled().enchant(enchant) == null) throw new IllegalArgumentException("Unknown original colored enchant");
        var row = Jx3SocketRules.bundled().enchant(enchant);
        if (row.isEmpty()) throw new IOException("Missing original colored enchant attributes");
        var result = new ArrayList<Effect>();
        for (int i = 1; i <= 3; i++) {
            String type = row.getOrDefault("Attribute" + i + "ID", "");
            if (type.isBlank() || type.equals("atInvalid")) continue;
            int first = number(row, "Attribute" + i + "Value1"), second = number(row, "Attribute" + i + "Value2");
            result.add(new Effect(i, new Jx3EquipmentAttributes.Attribute(type, true, enchant, first, first, second, second),
                    number(row, "DiamondType" + i), number(row, "Compare" + i),
                    number(row, "DiamondCount" + i), number(row, "DiamondIntensity" + i)));
        }
        return List.copyOf(result);
    }

    private static int number(Map<String, String> row, String key) {
        String value = row.getOrDefault(key, "");
        if (value.isBlank()) return 0;
        if (!value.matches("-?[0-9]{1,9}")) throw new IllegalArgumentException("Invalid original colored enchant field: " + key);
        return Integer.parseInt(value);
    }
}
