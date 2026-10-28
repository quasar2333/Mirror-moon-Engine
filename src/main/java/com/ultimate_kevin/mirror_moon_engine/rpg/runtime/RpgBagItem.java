package com.ultimate_kevin.mirror_moon_engine.rpg.runtime;

import net.minecraft.world.item.Item;

/** Capacity belongs to the server-registered item, never to client-supplied NBT. */
public final class RpgBagItem extends Item {
    private final int capacity;
    public RpgBagItem(int capacity) {
        this(capacity,net.minecraft.world.item.Rarity.COMMON);
    }
    public RpgBagItem(int capacity,net.minecraft.world.item.Rarity rarity) {
        super(new Properties().stacksTo(1).rarity(rarity));
        if (capacity < 1 || capacity > RpgBagStorage.MAX_CAPACITY) throw new IllegalArgumentException("Bag capacity");
        this.capacity = capacity;
    }
    public int capacity() { return capacity; }
    @Override public void appendHoverText(net.minecraft.world.item.ItemStack item,net.minecraft.world.level.Level level,
            java.util.List<net.minecraft.network.chat.Component> lines,net.minecraft.world.item.TooltipFlag flag) {
        super.appendHoverText(item,level,lines,flag);
        lines.add(net.minecraft.network.chat.Component.literal("包裹").withStyle(net.minecraft.ChatFormatting.GRAY));
        lines.add(net.minecraft.network.chat.Component.literal("容量："+capacity+" 格").withStyle(net.minecraft.ChatFormatting.WHITE));
    }
}
