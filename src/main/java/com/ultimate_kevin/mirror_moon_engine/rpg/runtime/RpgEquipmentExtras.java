package com.ultimate_kevin.mirror_moon_engine.rpg.runtime;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.item.ItemStack;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** Stable active stack objects with immediate persistence and per-player cache ownership. */
public final class RpgEquipmentExtras {
    private static final class Storage extends SimpleContainer {
        private boolean replacing;
        Storage() { super(8); }
        @Override public void setChanged() {if (!replacing) super.setChanged();}
        void replace(List<ItemStack> items) {
            replacing = true;
            try {for (int i = 0; i < 8; i++) setItem(i, items.get(i));}
            finally {replacing = false;}
        }
    }
    private static final class Entry {
        final ServerPlayer owner; final Storage storage; CompoundTag tag;
        Entry(ServerPlayer owner, Storage storage, CompoundTag tag) {this.owner = owner; this.storage = storage; this.tag = tag;}
    }
    private final Map<UUID, Entry> entries = new HashMap<>();
    public SimpleContainer get(ServerPlayer player) {
        var tag = RpgEquipmentSets.raw(player); var entry = entries.get(player.getUUID());
        if (entry != null && entry.owner == player && entry.tag.equals(tag)) return entry.storage;
        var actual = RpgEquipmentSets.readExtras(player); var storage = new Storage(); storage.replace(actual);
        entries.put(player.getUUID(), new Entry(player, storage, tag.copy()));
        storage.addListener(changed -> RpgEquipmentSets.saveExtras(player, storage)); return storage;
    }
    void remember(ServerPlayer player, CompoundTag tag) {
        var entry = entries.get(player.getUUID()); if (entry != null && entry.owner == player) entry.tag = tag.copy();
    }
    void replace(ServerPlayer player, List<ItemStack> items) {((Storage) get(player)).replace(items);}
    public void persist(ServerPlayer player) {
        var entry = entries.get(player.getUUID());
        if (entry == null || entry.owner != player) return;
        try {if (entry.tag.equals(RpgEquipmentSets.raw(player))) RpgEquipmentSets.saveExtras(player, entry.storage);}
        catch (IllegalArgumentException invalid) { /* Retain externally replaced or future data. */ }
    }
    public void forget(ServerPlayer player) {
        persist(player); var entry = entries.get(player.getUUID());
        if (entry != null && entry.owner == player) entries.remove(player.getUUID());
    }
}
