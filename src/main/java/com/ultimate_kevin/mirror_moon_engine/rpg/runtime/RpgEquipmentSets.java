package com.ultimate_kevin.mirror_moon_engine.rpg.runtime;

import com.ultimate_kevin.mirror_moon_engine.rpg.model.Jx3EquipmentSlot;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import java.util.ArrayList;
import java.util.List;

/** Four actual sets. Version-one's first six addresses retain their original meaning. */
public final class RpgEquipmentSets {
    public static final String KEY = "MirrorMoonEquipmentSets";
    private static final List<Jx3EquipmentSlot> POSITIONS = List.of(Jx3EquipmentSlot.HELM, Jx3EquipmentSlot.CHEST,
            Jx3EquipmentSlot.PANTS, Jx3EquipmentSlot.BOOTS, Jx3EquipmentSlot.MELEE_WEAPON, Jx3EquipmentSlot.RANGE_WEAPON,
            Jx3EquipmentSlot.BANGLE, Jx3EquipmentSlot.WAIST, Jx3EquipmentSlot.AMULET, Jx3EquipmentSlot.PENDANT,
            Jx3EquipmentSlot.LEFT_RING, Jx3EquipmentSlot.RIGHT_RING, Jx3EquipmentSlot.ARROW, Jx3EquipmentSlot.BIG_SWORD);
    private RpgEquipmentSets() {}
    public static List<Jx3EquipmentSlot> positions() { return POSITIONS; }
    public static boolean cangjian(ServerPlayer player) {
        var runtime=RpgServer.get(player.server);var character=runtime.character(player);var heart=runtime.library.get(character.activeKungfu);
        return "藏剑".equals(character.role)||heart!=null&&heart.ui.schoolId==6;
    }
    public static EquipmentSlot minecraftSlot(Jx3EquipmentSlot slot) {
        return switch (slot) {
            case HELM -> EquipmentSlot.HEAD; case CHEST -> EquipmentSlot.CHEST;
            case PANTS -> EquipmentSlot.LEGS; case BOOTS -> EquipmentSlot.FEET;
            case MELEE_WEAPON -> EquipmentSlot.MAINHAND; case RANGE_WEAPON -> EquipmentSlot.OFFHAND;
            default -> null;
        };
    }
    static CompoundTag persisted(Player player) {
        var data = player.getPersistentData();
        if (!data.contains(Player.PERSISTED_NBT_TAG, Tag.TAG_COMPOUND)) data.put(Player.PERSISTED_NBT_TAG, new CompoundTag());
        return data.getCompound(Player.PERSISTED_NBT_TAG);
    }
    static CompoundTag raw(Player player) {
        var data = persisted(player);
        if (data.contains(KEY) && !data.contains(KEY, Tag.TAG_COMPOUND)) throw new IllegalArgumentException("Invalid equipment compound retained");
        return data.getCompound(KEY);
    }
    private record Stored(int active, long revision, List<List<ItemStack>> sets, List<ItemStack> extras) {}
    private static List<ItemStack> empty(int count) { return new ArrayList<>(java.util.Collections.nCopies(count, ItemStack.EMPTY)); }
    private static ListTag list(CompoundTag tag, String key, int limit) {
        if (tag.contains(key) && !tag.contains(key, Tag.TAG_LIST)) throw new IllegalArgumentException("Invalid equipment item list");
        var value = tag.get(key);
        if (value instanceof ListTag entries && (!entries.isEmpty() && entries.getElementType() != Tag.TAG_COMPOUND || entries.size() > limit))
            throw new IllegalArgumentException("Invalid equipment item records");
        return tag.getList(key, Tag.TAG_COMPOUND);
    }
    private static Stored read(Player player) {
        var tag = raw(player); int version = tag.isEmpty() ? 1 : tag.getInt("Version");
        if (!tag.isEmpty() && (version != 1 && version != 2 || !tag.contains("Active", Tag.TAG_INT)
                || tag.getInt("Active") < 1 || tag.getInt("Active") > 4
                || !tag.contains("Revision", Tag.TAG_LONG) || tag.getLong("Revision") < 0))
            throw new IllegalArgumentException("Unsupported equipment data; original NBT retained");
        int active = tag.isEmpty() ? 1 : tag.getInt("Active");
        var sets = new ArrayList<List<ItemStack>>(); for (int i = 0; i < 4; i++) sets.add(empty(14));
        var entries = list(tag, "Items", version == 1 ? 18 : 42);
        for (int i = 0; i < entries.size(); i++) {
            var entry = entries.getCompound(i); int set = entry.getInt("Set"), slot = entry.getInt("Slot"); var stack = ItemStack.of(entry);
            if (!entry.contains("Set", Tag.TAG_INT) || !entry.contains("Slot", Tag.TAG_INT) || set < 1 || set > 4 || set == active
                    || slot < 0 || slot >= (version == 1 ? 6 : 14) || stack.isEmpty() || !sets.get(set - 1).get(slot).isEmpty())
                throw new IllegalArgumentException("Unknown equipment backup; original NBT retained");
            sets.get(set - 1).set(slot, stack);
        }
        if (version == 1 && tag.contains("ActiveExtras")) throw new IllegalArgumentException("Unknown version-one equipment extension retained");
        var extras = empty(8); var extraEntries = list(tag, "ActiveExtras", 8);
        for (int i = 0; i < extraEntries.size(); i++) {
            var entry = extraEntries.getCompound(i); int slot = entry.getInt("Slot"); var stack = ItemStack.of(entry);
            if (!entry.contains("Slot", Tag.TAG_INT) || slot < 0 || slot >= 8 || stack.isEmpty() || !extras.get(slot).isEmpty())
                throw new IllegalArgumentException("Unknown active equipment retained");
            extras.set(slot, stack);
        }
        return new Stored(active, tag.getLong("Revision"), sets, extras);
    }
    static List<ItemStack> readExtras(ServerPlayer player) { return read(player).extras; }
    public static ItemStack get(ServerPlayer player, Jx3EquipmentSlot position) {
        var nativeSlot = minecraftSlot(position);
        return nativeSlot != null ? player.getItemBySlot(nativeSlot)
                : RpgServer.get(player.server).equipmentExtras.get(player).getItem(POSITIONS.indexOf(position) - 6);
    }
    public static void set(ServerPlayer player, Jx3EquipmentSlot position, ItemStack stack) {
        var nativeSlot = minecraftSlot(position);
        if (nativeSlot != null) player.setItemSlot(nativeSlot, stack);
        else RpgServer.get(player.server).equipmentExtras.get(player).setItem(POSITIONS.indexOf(position) - 6, stack);
    }
    public static boolean accepts(ServerPlayer player, Jx3EquipmentSlot position, ItemStack stack) {
        if (stack.isEmpty()) return true;
        if (stack.getItem() instanceof RpgNativeEquipmentItem) {
            if (stack.getCount() != 1) return false;
            var item = RpgNativeEquipment.definition(stack);
            return item != null && item.positions().contains(position) && RpgNativeEquipment.qualification(player, item).isEmpty();
        }
        var slot = minecraftSlot(position);
        return slot != null && (slot.getType() != EquipmentSlot.Type.ARMOR || stack.canEquip(slot, player));
    }
    private static CompoundTag encode(Player player, int active, long revision, List<List<ItemStack>> sets, List<ItemStack> extras) {
        var tag = raw(player).copy(); tag.putInt("Version", 2); tag.putInt("Active", active); tag.putLong("Revision", revision);
        var items = new ListTag();
        for (int set = 1; set <= 4; set++) for (int slot = 0; slot < 14; slot++) {
            var stack = sets.get(set - 1).get(slot);
            if (!stack.isEmpty()) {var entry = stack.save(new CompoundTag()); entry.putInt("Set", set); entry.putInt("Slot", slot); items.add(entry);}
        }
        var current = new ListTag();
        for (int slot = 0; slot < 8; slot++) if (!extras.get(slot).isEmpty()) {
            var entry = extras.get(slot).save(new CompoundTag()); entry.putInt("Slot", slot); current.add(entry);
        }
        tag.put("Items", items); tag.put("ActiveExtras", current); return tag;
    }
    static void saveExtras(ServerPlayer player, net.minecraft.world.SimpleContainer extras) {
        var stored = read(player); var actual = new ArrayList<ItemStack>(); for (int i = 0; i < 8; i++) actual.add(extras.getItem(i));
        var tag = encode(player, stored.active, stored.revision, stored.sets, actual);
        persisted(player).put(KEY, tag); RpgServer.get(player.server).equipmentExtras.remember(player, tag);
    }
    public static int active(Player player) { return read(player).active; }
    public static long revision(Player player) { return read(player).revision; }
    public static List<Integer> occupied(ServerPlayer player) {
        var stored = read(player); var result = new ArrayList<Integer>();
        for (int set = 1; set <= 4; set++) {
            int count = 0;
            for (int slot = 0; slot < 14; slot++) if (!(set == stored.active ? get(player, POSITIONS.get(slot)) : stored.sets.get(set - 1).get(slot)).isEmpty()) count++;
            result.add(count);
        }
        return List.copyOf(result);
    }
    public static java.util.Map<String, Object> snapshot(ServerPlayer player) {
        try {return java.util.Map.of("available", true, "active", active(player), "revision", revision(player), "occupied", occupied(player));}
        catch (IllegalArgumentException failure) {return java.util.Map.of("available", false, "error", "备用装备数据无法读取，原数据已保留");}
    }
    public record Change(String failure, Runnable commit, ItemStack mainHand) { public boolean valid() { return failure.isEmpty(); } }
    public static Change prepare(ServerPlayer player, int target, int expected, long revision) {
        var stored = read(player);
        if (target < 1 || target > 4) return rejected("装备方案无效");
        if (stored.active != expected || stored.revision != revision) return rejected("装备方案已改变，请重新选择");
        if (stored.revision == Long.MAX_VALUE) return rejected("装备方案版本已达上限");
        if (!player.isAlive() || player.isSpectator()) return rejected("当前无法更换装备");
        if (!RpgInventoryAccess.menuAllowed(player) || !player.containerMenu.getCarried().isEmpty() || !player.inventoryMenu.getCarried().isEmpty())
            return rejected("请先放回鼠标携带的物品并关闭交易窗口");
        if (target == stored.active) return new Change("", () -> {}, player.getMainHandItem().copy());
        var next = stored.sets.get(target - 1); var current = new ArrayList<ItemStack>();
        for (int i = 0; i < 14; i++) {
            if (i < 4 && !player.inventoryMenu.slots.get(5 + i).mayPickup(player)) return rejected("绑定诅咒装备无法卸下");
            if (!accepts(player, POSITIONS.get(i), next.get(i))) return rejected("备用装备已不适用于此部位或角色");
            current.add(get(player, POSITIONS.get(i)).copy());
        }
        var finalSets = new ArrayList<List<ItemStack>>(stored.sets); finalSets.set(stored.active - 1, current); finalSets.set(target - 1, empty(14));
        var tag = encode(player, target, stored.revision + 1, finalSets, next.subList(6, 14)); var expectedTag = raw(player).copy();
        return new Change("", () -> {
            if (!raw(player).equals(expectedTag)) throw new IllegalStateException("Equipment changed before commit");
            for (int i = 0; i < 14; i++) if (!ItemStack.matches(current.get(i), get(player, POSITIONS.get(i))))
                throw new IllegalStateException("Worn equipment changed before commit");
            for (int i = 0; i < 6; i++) player.setItemSlot(minecraftSlot(POSITIONS.get(i)), next.get(i));
            RpgServer.get(player.server).equipmentExtras.replace(player, next.subList(6, 14));
            persisted(player).put(KEY, tag); RpgServer.get(player.server).equipmentExtras.remember(player, tag); RpgInventoryAccess.equipmentChanged(player);
        }, next.get(4).copy());
    }
    private static Change rejected(String reason) { return new Change(reason, () -> {}, ItemStack.EMPTY); }
    public static void clone(Player original, Player replacement) {
        var source = persisted(original);
        if (source.contains(KEY)) persisted(replacement).put(KEY, source.get(KEY).copy());
    }
}
