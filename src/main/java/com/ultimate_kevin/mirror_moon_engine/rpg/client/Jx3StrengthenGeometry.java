package com.ultimate_kevin.mirror_moon_engine.rpg.client;

import com.ultimate_kevin.mirror_moon_engine.rpg.model.Jx3EquipmentSlot;
import com.ultimate_kevin.mirror_moon_engine.rpg.model.Jx3RefiningRules;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** CharacterPanel.GetStrengthenHandle mappings and KGUI PosType10 (below the previous item). */
public record Jx3StrengthenGeometry(Jx3Layout layout, int width, int height) {
    public static Jx3StrengthenGeometry of(Jx3Layout source) {
        var changes = new LinkedHashMap<String, Map<String, Integer>>();
        // These source AutoSize handles omit dimensions; use their original normal frame extent.
        for (String stem : List.of("RangeWeaponSt", "LightSwordSt", "HeavySwordSt", "RangeWeaponCJSt")) {
            int width = source.number("Image_" + stem + "Normal", "Width", 0);
            int height = source.number("Image_" + stem + "Normal", "Height", 0);
            changes.put("Handle_" + stem, Map.of("Width", width, "Height", height));
        }
        int objectWidth = source.number("Box_HeavySwordSt", "Width", 0);
        int objectHeight = source.number("Box_HeavySwordSt", "Height", 0);
        if (source.number("Box_LightSwordSt", "Width", 0) == 0)
            changes.put("Box_LightSwordSt", Map.of("Width", objectWidth, "Height", objectHeight));
        var measured = source.withNumbers(changes);
        for (String parent : List.of("Handle_AllStrengthen", "HandleCangJianSt")) {
            int x = 0, y = 0, previousHeight = 0;
            for (String name : measured.names()) {
                if (!measured.value(name, "._Parent", "").equals(parent)) continue;
                int type = measured.number(name, "PosType", 0);
                if (type == 10) {
                    y += previousHeight;
                    var row = new LinkedHashMap<>(changes.getOrDefault(name, Map.of()));
                    row.put("Left", x); row.put("Top", y); changes.put(name, row);
                } else {
                    x = measured.number(name, "Left", 0); y = measured.number(name, "Top", 0);
                }
                previousHeight = measured.number(name, "Height", 0);
            }
        }
        var layout = source.withNumbers(changes);
        var role = source.rectangle("Wnd_Role", 0, 0);
        return new Jx3StrengthenGeometry(layout, role.x() + role.width(), 500);
    }

    public static List<Jx3EquipmentSlot> positions(boolean cangjian) {
        return java.util.Arrays.stream(Jx3EquipmentSlot.values())
                .filter(slot -> slot != Jx3EquipmentSlot.ARROW && (slot != Jx3EquipmentSlot.BIG_SWORD || cangjian)).toList();
    }

    public static String stem(Jx3EquipmentSlot slot, boolean cangjian) {
        if (slot == Jx3EquipmentSlot.ARROW) throw new IllegalArgumentException("Ammunition is not refinable");
        if (slot == Jx3EquipmentSlot.MELEE_WEAPON && cangjian) return "LightSwordSt";
        if (slot == Jx3EquipmentSlot.RANGE_WEAPON && cangjian) return "RangeWeaponCJSt";
        return slot.box.substring(4) + "St";
    }

    /** UpdateBoxQuality.SetText also resizes the two original AutoSize level labels. */
    Jx3ControlLayout.Box levelText(String stem, double measuredWidth, double measuredHeight) {
        String handle = "Handle_" + stem;
        var origin = layout.rectangle(handle, 0, 0);
        return Jx3ControlLayout.plainText(layout, handle, "Text_" + stem,
                measuredWidth * 2, measuredHeight * 2).text().offset(origin.x(), origin.y()).half();
    }

    /** Original IsMaxRefine/GetEquipFontColor uses level6, including on the level8 weapon slot. */
    public static int levelColor(Jx3RefiningRules.Progress progress, int maximumQuality) {
        if (progress.quality() != maximumQuality) return 0xFFFFFFFF;
        return progress.level() >= 6 ? 0xFFFFFF00 : 0xFF00C848;
    }
}
