package com.ultimate_kevin.mirror_moon_engine.rpg.runtime;

import com.ultimate_kevin.mirror_moon_engine.rpg.model.*;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import java.io.IOException;

/** Stack identity refers to server-owned original definitions, never client-supplied stats. */
public final class RpgNativeEquipment {
    private RpgNativeEquipment() {}
    public static Jx3EquipmentCatalog.Entry definition(ItemStack stack) {
        if (stack.isEmpty() || !(stack.getItem() instanceof RpgNativeEquipmentItem) || !stack.hasTag()) return null;
        var tag = stack.getTag();
        if (!tag.contains("Jx3Table", Tag.TAG_INT) || !tag.contains("Jx3ItemID", Tag.TAG_INT)) return null;
        try { return Jx3EquipmentAssets.installed().catalog().find(tag.getInt("Jx3Table"), tag.getInt("Jx3ItemID")); }
        catch (IOException | IllegalArgumentException failure) { return null; }
    }
    public static ItemStack create(int table, int id) throws IOException {
        var assets = Jx3EquipmentAssets.installed(); var item = assets.catalog().find(table, id);
        if (!assets.displayAvailable(item) || item.positions().isEmpty()) throw new IllegalArgumentException("此原装备的资料或图标暂不可用");
        var result = new ItemStack(RpgBagRegistry.NATIVE_EQUIPMENT.get());
        result.getOrCreateTag().putInt("Jx3Table", table); result.getOrCreateTag().putInt("Jx3ItemID", id);
        return result;
    }
    public static int icon(ItemStack stack) {
        var item = definition(stack);
        try {return Jx3EquipmentAssets.installed().displayAvailable(item) ? item.iconId() : 572;}
        catch (IOException failure) {return 572;}
    }
    public static String qualification(ServerPlayer player, Jx3EquipmentCatalog.Entry item) {
        return qualification(RpgServer.get(player.server),player,item);
    }
    static String qualification(RpgServer runtime,ServerPlayer player,Jx3EquipmentCatalog.Entry item){
        if (item == null || !item.displayAvailable()) return "此装备资料无法读取";
        try {if (!Jx3EquipmentAssets.installed().displayAvailable(item)) return "此装备的原图资料暂不可用";}
        catch (IOException failure) {return "装备资料无法读取";}
        for (int index = 1; index <= 6; index++) {
            int type = item.integer("Require" + index + "Type"), value = item.integer("Require" + index + "Value");
            if (type == 0) continue;
            if (type == 5) {
                if (runtime.character(player).stats.level < value) return "角色等级不足";
            } else return "尚未满足此装备的使用条件";
        }
        // Camp/profession/map restrictions are preserved; do not silently discard them.
        if (item.integer("RequireCamp") != 0 && item.integer("RequireCamp") != 7
                || item.integer("RequireProfessionID") != 0 || item.integer("MapBanEquipItemMask") != 0)
            return "尚未满足此装备的使用条件";
        return "";
    }
}
