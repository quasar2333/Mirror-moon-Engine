package com.ultimate_kevin.mirror_moon_engine.rpg.runtime;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.item.ItemStack;

/** One authoritative item address space for bag operations and skill shortcuts. */
public final class RpgInventoryAccess {
    public static final int HAND = RpgBagStorage.TOTAL;
    public record Ref(Container container, int slot) {
        public ItemStack get() { return container.getItem(slot); }
        public void set(ItemStack stack) { container.setItem(slot, stack); container.setChanged(); }
        public void changed() { container.setChanged(); }
    }
    private RpgInventoryAccess() {}
    public static boolean rpg(ServerPlayer player) { return RpgServer.get(player.server).bags.active(player); }
    public static int size(ServerPlayer player) { return rpg(player) ? HAND + 1 : 36; }
    public static Ref ref(ServerPlayer player, int index) {
        if (!rpg(player)) return index >= 0 && index < 36 ? new Ref(player.getInventory(), index) : null;
        if (index == HAND) return new Ref(player.getInventory(), player.getInventory().selected);
        var storage = RpgServer.get(player.server).bags.get(player);
        return storage.enabled(index) ? new Ref(storage, index) : null;
    }
    public static ItemStack get(ServerPlayer player, int index) { var ref = ref(player, index); return ref == null ? ItemStack.EMPTY : ref.get(); }
    public static boolean menuAllowed(ServerPlayer player) {
        return player.containerMenu == player.inventoryMenu || player.containerMenu instanceof RpgBagMenu bag && bag.stillValid(player);
    }
    public static void changed(ServerPlayer player) { player.getInventory().setChanged(); player.inventoryMenu.broadcastChanges(); player.containerMenu.broadcastChanges(); }
    /** Container-zero armor deltas are ignored while another menu is open; its full snapshot is not. */
    public static void equipmentChanged(ServerPlayer player) {
        changed(player);
        if(player.containerMenu!=player.inventoryMenu)player.inventoryMenu.broadcastFullState();
    }
}
