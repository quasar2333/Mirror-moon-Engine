package com.ultimate_kevin.mirror_moon_engine.rpg.model;

/** CharacterPanel.GetEquipBox's fourteen native positions; both rings accept the same subtype. */
public enum Jx3EquipmentSlot {
    HELM("Box_Helm", "Image_Helm", 7, 3),
    CHEST("Box_Chest", "Image_Chest", 7, 2),
    BANGLE("Box_Bangle", "Image_Bangle", 7, 10),
    WAIST("Box_Waist", "Image_Waist", 7, 6),
    PANTS("Box_Pants", "Image_Pants", 7, 8),
    BOOTS("Box_Boots", "Image_Boots", 7, 9),
    AMULET("Box_Amulet", "Image_Amulet", 8, 4),
    PENDANT("Box_Pendant", "Image_Pendant", 8, 5),
    LEFT_RING("Box_LeftRing", "Image_LeftRing", 8, 7),
    RIGHT_RING("Box_RightRing", "Image_RightRing", 8, 7),
    MELEE_WEAPON("Box_MeleeWeapon", "Image_MeleeWeapon", 6, 0),
    RANGE_WEAPON("Box_RangeWeapon", "Image_RangeWeapon", 6, 1),
    ARROW("Box_AmmoPouch", "Image_AmmoPouch", 6, 13),
    BIG_SWORD("Box_HeavySword", "Image_HeavySword", 6, 0);

    public final String box, image;
    private final int table, subtype;
    Jx3EquipmentSlot(String box, String image, int table, int subtype) {
        this.box = box; this.image = image; this.table = table; this.subtype = subtype;
    }
    public boolean accepts(int table, int subtype) { return this.table == table && this.subtype == subtype; }
    public String box(boolean cangjian) {
        if (!cangjian) return box;
        return switch (this) {
            case MELEE_WEAPON -> "Box_LightSword";
            case RANGE_WEAPON -> "Box_RangeWeaponCJ";
            case ARROW -> "Box_AmmoPouchCJ";
            default -> box;
        };
    }
}
