package com.ultimate_kevin.mirror_moon_engine.rpg.runtime;

import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;

/** Original diamond materials, including their own source stack limit. */
public final class RpgNativeStoneItem extends Item {
    public RpgNativeStoneItem() { super(new Item.Properties().stacksTo(2000)); }
    @Override public Component getName(ItemStack stack) {
        var item = RpgNativeStone.materialDefinition(stack);
        return Component.literal(item == null || item.name().isBlank() ? "未知五行石" : item.name());
    }
    @Override public int getMaxStackSize(ItemStack stack) {
        var item = RpgNativeStone.materialDefinition(stack); return item == null ? 1 : item.maximumStack();
    }
    @Override public Rarity getRarity(ItemStack stack) {
        var item = RpgNativeStone.materialDefinition(stack);
        return item == null ? Rarity.COMMON : switch (item.quality()) {
            case 2 -> Rarity.UNCOMMON; case 3 -> Rarity.RARE; case 4, 5 -> Rarity.EPIC; default -> Rarity.COMMON;
        };
    }
    @Override public void appendHoverText(ItemStack stack, @org.jetbrains.annotations.Nullable net.minecraft.world.level.Level level,
            java.util.List<Component> lines, net.minecraft.world.item.TooltipFlag flag) {
        var item = RpgNativeStone.materialDefinition(stack);
        if (item == null) return;
        try {
            var assets = com.ultimate_kevin.mirror_moon_engine.rpg.model.Jx3EquipmentAssets.installed();
            for (var fragment : com.ultimate_kevin.mirror_moon_engine.rpg.model.Jx3MaterialDescription.lines(item)) {
                var line = Component.literal(fragment.text());
                var style = assets.attributeStyle(fragment.fontScheme());
                if (style != null) line.withStyle(value -> value.withFont(new net.minecraft.resources.ResourceLocation(style.font()))
                        .withColor(net.minecraft.network.chat.TextColor.fromRgb(style.color() & 0xFFFFFF)));
                lines.add(line);
            }
        } catch (java.io.IOException | IllegalArgumentException unsupported) {
            // Keep unsupported original markup as source data; never invent replacement item text.
        }
    }
}
