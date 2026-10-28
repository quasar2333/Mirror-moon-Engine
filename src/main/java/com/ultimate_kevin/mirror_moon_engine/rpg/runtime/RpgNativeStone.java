package com.ultimate_kevin.mirror_moon_engine.rpg.runtime;

import com.ultimate_kevin.mirror_moon_engine.rpg.model.Jx3StoneCatalog;
import com.ultimate_kevin.mirror_moon_engine.rpg.model.Jx3ColoredStoneCatalog;
import java.io.IOException;
import net.minecraft.nbt.Tag;
import net.minecraft.world.item.ItemStack;

/** Material identity and level are resolved on the server from the bundled original tables. */
public final class RpgNativeStone {
    private RpgNativeStone() {}
    public static Jx3StoneCatalog.Entry definition(ItemStack stack) {
        var item = materialDefinition(stack);
        return item != null && item.refinable() ? item : null;
    }
    public static Jx3StoneCatalog.Entry materialDefinition(ItemStack stack) {
        if (stack.isEmpty() || !(stack.getItem() instanceof RpgNativeStoneItem) || !stack.hasTag()) return null;
        var tag = stack.getTag();
        if (!tag.contains("Jx3Table", Tag.TAG_INT) || tag.getInt("Jx3Table") != 5 || !tag.contains("Jx3ItemID", Tag.TAG_INT)) return null;
        try { return find(tag.getInt("Jx3ItemID")); }
        catch (IOException | IllegalArgumentException invalid) { return null; }
    }
    public static ItemStack create(int id, int amount) throws IOException {
        var item = find(id);
        if (item == null || !item.displayAvailable() || amount < 1 || amount > item.maximumStack())
            throw new IllegalArgumentException("Invalid original stone identity or amount");
        var stack = new ItemStack(RpgBagRegistry.NATIVE_STONE.get(), amount);
        stack.getOrCreateTag().putInt("Jx3Table", 5);
        stack.getOrCreateTag().putInt("Jx3ItemID", id);
        return stack;
    }
    public static int icon(ItemStack stack) { var item = materialDefinition(stack); return item == null ? 572 : item.icon(); }
    private static Jx3StoneCatalog.Entry find(int id) throws IOException {
        var ordinary = Jx3StoneCatalog.bundled().find(id);
        return ordinary != null ? ordinary : Jx3ColoredStoneCatalog.bundled().find(id);
    }
}
