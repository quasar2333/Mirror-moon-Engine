package com.ultimate_kevin.mirror_moon_engine.rpg.runtime;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.network.NetworkHooks;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/** Player-owned inventories saved in Forge's persisted player compound. */
public final class RpgBags {
    public static final String KEY = "MirrorMoonBackpack";
    private final Map<UUID, Entry> entries = new HashMap<>();
    private record Entry(ServerPlayer owner, RpgBagStorage storage) {}
    private final RpgServer runtime;
    public RpgBags(RpgServer runtime) { this.runtime = runtime; }
    private static CompoundTag persisted(Player player) {
        var data = player.getPersistentData();
        if (!data.contains(Player.PERSISTED_NBT_TAG, net.minecraft.nbt.Tag.TAG_COMPOUND)) data.put(Player.PERSISTED_NBT_TAG, new CompoundTag());
        return data.getCompound(Player.PERSISTED_NBT_TAG);
    }
    public RpgBagStorage get(ServerPlayer player) {
        var entry = entries.get(player.getUUID());
        if (entry != null && entry.owner == player) return entry.storage;
        var storage = RpgBagStorage.load(persisted(player).getCompound(KEY));
        storage.addListener(container -> persisted(player).put(KEY, storage.save()));
        entries.put(player.getUUID(), new Entry(player, storage)); return storage;
    }
    public boolean active(ServerPlayer player) { return get(player).migrated(); }
    public void open(ServerPlayer player) {
        if (!player.isAlive() || player.isSpectator() || player.containerMenu != player.inventoryMenu
                || !player.inventoryMenu.getCarried().isEmpty()) return;
        var storage = initialize(player);
        NetworkHooks.openScreen(player, new SimpleMenuProvider((id, inventory, ignored) -> new RpgBagMenu(id, inventory, storage),
                net.minecraft.network.chat.Component.literal("背包")));
    }
    public RpgBagStorage initialize(ServerPlayer player) {
        var storage = get(player);
        if (!storage.migrated()) {
            var mapping = storage.migrate(player.getInventory(), new ItemStack(RpgBagRegistry.SMALL_BAG.get()));
            var locked = runtime.character(player).lockedInventory;
            var moved = new java.util.LinkedHashSet<Integer>();
            for (int index : locked) if (mapping.containsKey(index)) moved.add(mapping.get(index));
            locked.clear(); locked.addAll(moved);
        }
        return storage;
    }
    public void persist(ServerPlayer player) {
        var entry = entries.get(player.getUUID());
        if (entry != null && entry.owner == player) persisted(player).put(KEY, entry.storage.save());
    }
    public void forget(ServerPlayer player) {
        persist(player);
        var entry = entries.get(player.getUUID());
        if (entry != null && entry.owner == player) entries.remove(player.getUUID());
    }
    public static void clone(Player original, Player replacement) {
        var source = persisted(original);
        if (source.contains(KEY, net.minecraft.nbt.Tag.TAG_COMPOUND)) persisted(replacement).put(KEY, source.getCompound(KEY).copy());
    }
}
