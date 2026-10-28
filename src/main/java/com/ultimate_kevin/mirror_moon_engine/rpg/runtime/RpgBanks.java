package com.ultimate_kevin.mirror_moon_engine.rpg.runtime;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/** Private bank items share the player's save transaction with the cleared legacy ender inventory. */
public final class RpgBanks {
    public static final String KEY = "MirrorMoonBank";
    private static final class Entry {
        final ServerPlayer owner;
        final RpgBagStorage storage;
        boolean initialized;
        Entry(ServerPlayer owner, RpgBagStorage storage, boolean initialized) {
            this.owner = owner; this.storage = storage; this.initialized = initialized;
        }
        CompoundTag save() {
            var root = new CompoundTag(); root.putInt("Version", 1); root.putBoolean("Initialized", initialized);
            root.put("Data", storage.save()); return root;
        }
    }
    private final Map<UUID, Entry> entries = new HashMap<>();
    private static CompoundTag persisted(Player player) {
        var data = player.getPersistentData();
        if (!data.contains(Player.PERSISTED_NBT_TAG, Tag.TAG_COMPOUND)) data.put(Player.PERSISTED_NBT_TAG, new CompoundTag());
        return data.getCompound(Player.PERSISTED_NBT_TAG);
    }
    public RpgBagStorage get(ServerPlayer player) {
        var entry = entries.get(player.getUUID());
        if (entry != null && entry.owner == player) return entry.storage;
        var saved = persisted(player).getCompound(KEY);
        if (saved.getInt("Version") > 1) throw new IllegalStateException("Unsupported personal bank save");
        var fresh = new Entry(player, RpgBagStorage.load(saved.getCompound("Data")), saved.getBoolean("Initialized"));
        fresh.storage.addListener(ignored -> persisted(player).put(KEY, fresh.save()));
        entries.put(player.getUUID(), fresh); return fresh.storage;
    }
    public RpgBagStorage initialize(ServerPlayer player) {
        var storage = get(player); var entry = entries.get(player.getUUID());
        if (entry.initialized) return storage;
        if (!storage.isEmpty()) throw new IllegalStateException("Refusing to overwrite an uninitialized bank");
        var legacy = player.getEnderChestInventory();
        if (legacy.getContainerSize() > RpgBagStorage.BASE) throw new IllegalStateException("Legacy bank exceeds base capacity");
        for (int index = 0; index < legacy.getContainerSize(); index++) {
            storage.setItem(RpgBagStorage.address(0, index), legacy.getItem(index)); legacy.setItem(index, ItemStack.EMPTY);
        }
        entry.initialized = true; legacy.setChanged(); storage.setChanged(); return storage;
    }
    public void persist(ServerPlayer player) {
        var entry = entries.get(player.getUUID());
        if (entry != null && entry.owner == player) persisted(player).put(KEY, entry.save());
    }
    public void forget(ServerPlayer player) {
        persist(player); var entry = entries.get(player.getUUID());
        if (entry != null && entry.owner == player) entries.remove(player.getUUID());
    }
    public static void clone(Player original, Player replacement) {
        var source = persisted(original);
        if (source.contains(KEY, Tag.TAG_COMPOUND)) persisted(replacement).put(KEY, source.getCompound(KEY).copy());
    }
}
