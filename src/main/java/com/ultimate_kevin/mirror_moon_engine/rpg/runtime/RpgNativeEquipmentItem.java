package com.ultimate_kevin.mirror_moon_engine.rpg.runtime;

import com.ultimate_kevin.mirror_moon_engine.rpg.model.Jx3EquipmentSlot;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;

/** One item type retains original table/row identity and the actual stack's durability/NBT. */
public final class RpgNativeEquipmentItem extends Item {
    public RpgNativeEquipmentItem() { super(new Item.Properties().durability(1)); }
    @Override public Component getName(ItemStack stack) {
        var item = RpgNativeEquipment.definition(stack);
        return item != null && !item.name().isBlank() ? Component.literal(item.name()) : Component.literal("未知装备");
    }
    @Override public int getMaxDamage(ItemStack stack) {
        var item = RpgNativeEquipment.definition(stack); return item == null ? 0 : Math.max(0, item.integer("MaxDurability"));
    }
    @Override public boolean isDamageable(ItemStack stack) { return getMaxDamage(stack)>0; }
    @Override public int getBarWidth(ItemStack stack) {
        int maximum=getMaxDamage(stack);
        return maximum<=0?0:net.minecraft.util.Mth.clamp(Math.round(13f*(1-(float)stack.getDamageValue()/maximum)),0,13);
    }
    @Override public int getBarColor(ItemStack stack) {
        int maximum=getMaxDamage(stack);
        float fraction=maximum<=0?0:net.minecraft.util.Mth.clamp(1-(float)stack.getDamageValue()/maximum,0,1);
        return net.minecraft.util.Mth.hsvToRgb(fraction/3,1,1);
    }
    @Override public Rarity getRarity(ItemStack stack) {
        var item = RpgNativeEquipment.definition(stack);
        return item == null ? Rarity.COMMON : switch (item.integer("Quality")) {
            case 2 -> Rarity.UNCOMMON; case 3 -> Rarity.RARE; case 4, 5 -> Rarity.EPIC; default -> Rarity.COMMON;
        };
    }
    @Override public EquipmentSlot getEquipmentSlot(ItemStack stack) {
        var item = RpgNativeEquipment.definition(stack); if (item == null) return null;
        for (var position : item.positions()) {
            var slot = RpgEquipmentSets.minecraftSlot(position); if (slot != null) return slot;
        }
        return null;
    }
    @Override public boolean canEquip(ItemStack stack, EquipmentSlot slot, Entity entity) {
        if (getEquipmentSlot(stack) != slot) return false;
        return !(entity instanceof net.minecraft.server.level.ServerPlayer player)
                || RpgNativeEquipment.qualification(player, RpgNativeEquipment.definition(stack)).isEmpty();
    }
    @Override public void appendHoverText(ItemStack stack,@org.jetbrains.annotations.Nullable net.minecraft.world.level.Level level,
            java.util.List<Component> lines,net.minecraft.world.item.TooltipFlag flag){
        var definition=RpgNativeEquipment.definition(stack);if(definition==null)return;
        try{
            var assets=com.ultimate_kevin.mirror_moon_engine.rpg.model.Jx3EquipmentAssets.installed();var attributes=assets.attributes();
            for(var attribute:attributes.resolve(definition).attributes())for(var fragment:attributes.describe(attribute)){
                lines.add(attributeLine(fragment));
            }
        }catch(java.io.IOException|IllegalArgumentException invalid){
            // Preserve the actual stack when source data is incomplete; do not
            // fabricate a neighboring attribute, item ID or tooltip.
        }
    }
    public static net.minecraft.network.chat.MutableComponent attributeLine(com.ultimate_kevin.mirror_moon_engine.rpg.model.Jx3AttributeText.Fragment fragment)throws java.io.IOException{
        var style=com.ultimate_kevin.mirror_moon_engine.rpg.model.Jx3EquipmentAssets.installed().attributeStyle(fragment.fontScheme());
        var line=Component.literal(fragment.text());
        if(style!=null)line.withStyle(s->s.withFont(new net.minecraft.resources.ResourceLocation(style.font())).withColor(net.minecraft.network.chat.TextColor.fromRgb(style.color()&0xFFFFFF)));
        return line;
    }
}
