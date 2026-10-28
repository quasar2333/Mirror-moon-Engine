package com.ultimate_kevin.mirror_moon_engine.rpg.runtime;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.world.item.ItemStack;

/** Preserve native material quantities beyond the signed byte used by vanilla saves and packets. */
public final class RpgNativeStackCount {
    private static final String SAVED = "MirrorMoonNativeCount";
    private static final String WIRE = "MirrorMoonWireCount";
    private RpgNativeStackCount() {}
    public static net.minecraft.world.SimpleContainer container(int size) {
        return new net.minecraft.world.SimpleContainer(size) {
            @Override public int getMaxStackSize() { return 65535; }
        };
    }
    private static boolean nativeMaterial(ItemStack stack) { return stack.getItem() instanceof RpgNativeStoneItem; }

    public static void save(ItemStack stack, CompoundTag root) {
        if (!nativeMaterial(stack)) return;
        if (stack.getCount() > 127 && stack.getCount() <= 65535) {
            root.putByte("Count", (byte) 1);
            root.putInt(SAVED, stack.getCount());
        } else root.remove(SAVED);
    }
    public static void restore(ItemStack stack, CompoundTag root) {
        if (!nativeMaterial(stack) || !root.contains(SAVED, Tag.TAG_INT)) return;
        int count = root.getInt(SAVED);
        if (count > 127 && count <= 65535) stack.setCount(count);
    }
    /** Use an isolated packet copy; live item identity/NBT never receives a wire-only marker. */
    public static ItemStack outbound(ItemStack stack) {
        if (!nativeMaterial(stack) || stack.getCount() <= 127 || stack.getCount() > 65535) return stack;
        var copy = stack.copy();
        copy.getOrCreateTag().putInt(WIRE, stack.getCount());
        copy.setCount(1);
        return copy;
    }
    public static void inbound(ItemStack stack) {
        if (!nativeMaterial(stack) || !stack.hasTag() || !stack.getTag().contains(WIRE)) return;
        var tag = stack.getTag();
        int count = tag.contains(WIRE, Tag.TAG_INT) ? tag.getInt(WIRE) : 0;
        tag.remove(WIRE);
        if (tag.isEmpty()) stack.setTag(null);
        if (count > 127 && count <= 65535) stack.setCount(count);
    }
}
