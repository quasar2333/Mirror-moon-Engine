package com.ultimate_kevin.mirror_moon_engine.rpg.runtime;

import static com.ultimate_kevin.mirror_moon_engine.rpg.model.Jx3MenuButtons.*;

import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.*;
import net.minecraft.world.item.ItemStack;
import java.util.List;
import java.util.stream.IntStream;

/** Fixed server slot IDs with synchronized capacities and guarded bag replacement. */
public class RpgBagMenu extends AbstractContainerMenu {
    private final Container storage;
    private final ContainerData capacities;
    private final Player owner;
    public RpgBagMenu(int id, Inventory inventory) {
        this(id, inventory, RpgNativeStackCount.container(RpgBagStorage.TOTAL), new SimpleContainerData(6));
        capacities.set(0, RpgBagStorage.BASE);
    }
    public RpgBagMenu(int id, Inventory inventory, RpgBagStorage storage) {
        this(id, inventory, storage, capacityData(storage));
    }
    protected static ContainerData capacityData(RpgBagStorage storage) {
        return new ContainerData() {
            public int get(int group) { return storage.capacity(group); }
            public void set(int group, int value) {}
            public int getCount() { return 6; }
        };
    }
    private RpgBagMenu(int id, Inventory inventory, Container storage, ContainerData capacities) {
        this(RpgBagRegistry.BACKPACK.get(), id, inventory, storage, capacities);
    }
    protected RpgBagMenu(MenuType<?> type, int id, Inventory inventory, Container storage, ContainerData capacities) {
        super(type, id); this.storage = storage; this.capacities = capacities; owner = inventory.player;
        for (int index = 0; index < RpgBagStorage.TOTAL; index++) {
            final int address = index;
            if (RpgBagStorage.isBagAddress(index)) {
                final int bag = index - RpgBagStorage.BAG_SLOTS + 1;
                addSlot(new Slot(storage, index, -10000, -10000) {
                    @Override public int getMaxStackSize() { return 1; }
                    @Override public boolean mayPlace(ItemStack stack) {
                        int size = RpgBagStorage.bagCapacity(stack);
                        return size > 0 && (!(storage instanceof RpgBagStorage actual) || actual.canResize(bag, size));
                    }
                    @Override public boolean mayPickup(Player player) { return !(storage instanceof RpgBagStorage actual) || actual.canTakeBag(bag); }
                });
            } else {
                addSlot(new Slot(storage, index, -10000, -10000) {
                    @Override public boolean isActive() { return enabled(address); }
                    @Override public boolean mayPlace(ItemStack stack) { return enabled(address); }
                    @Override public boolean mayPickup(Player player) { return enabled(address); }
                });
            }
        }
        addDataSlots(capacities);
    }
    private boolean enabled(int index) {
        return RpgBagStorage.enabled(index, capacities::get);
    }
    /** Merge before filling empty cells, in the same group order as the UI. */
    protected boolean moveIntoBag(ItemStack stack) { return moveIntoSlots(stack, RpgBagStorage.itemAddresses()); }
    protected boolean moveIntoSlots(ItemStack stack, List<Integer> addresses) {
        int before = stack.getCount();
        for (int pass = 0; pass < 2 && !stack.isEmpty(); pass++) {
            for (int address : addresses) {
                if (stack.isEmpty()) break;
                var slot = slots.get(address); var existing = slot.getItem();
                if (!slot.mayPlace(stack)) continue;
                int limit = Math.min(stack.getMaxStackSize(), slot.getMaxStackSize(stack));
                if (pass == 0 && !existing.isEmpty() && ItemStack.isSameItemSameTags(existing, stack)) {
                    int moved = Math.min(stack.getCount(), Math.max(0, limit - existing.getCount()));
                    if (moved > 0) { existing.grow(moved); stack.shrink(moved); slot.setChanged(); }
                } else if (pass == 1 && existing.isEmpty() && limit > 0) slot.set(stack.split(Math.min(stack.getCount(), limit)));
            }
        }
        return before != stack.getCount();
    }
    public List<Integer> capacities() { return IntStream.range(0, 6).map(capacities::get).boxed().toList(); }
    public Container storage() { return storage; }
    @Override public boolean stillValid(Player player) { return player == owner && player.isAlive() && !player.isSpectator(); }
    @Override public ItemStack quickMoveStack(Player player, int index) {
        if (!stillValid(player)) return ItemStack.EMPTY;
        if (index < 0 || index >= slots.size() || !slots.get(index).mayPickup(player)) return ItemStack.EMPTY;
        var source = slots.get(index); var stack = source.getItem(); var before = stack.copy();
        if (stack.isEmpty()) return ItemStack.EMPTY;
        if (RpgBagStorage.isBagAddress(index)) {
            if (!moveIntoBag(stack)) return ItemStack.EMPTY;
        } else if (RpgBagStorage.bagCapacity(stack) > 0) {
            if (!moveItemStackTo(stack, RpgBagStorage.BAG_SLOTS, RpgBagStorage.EXTENDED_BASE, false)) return ItemStack.EMPTY;
        } else return ItemStack.EMPTY;
        source.set(stack.isEmpty() ? ItemStack.EMPTY : stack); source.setChanged(); return before;
    }
    @Override public boolean clickMenuButton(Player player,int button) {
        if(!stillValid(player)||button<BAG_GROUP||button>=BAG_GROUP+6||getCarried().isEmpty())return false;
        int group=button-BAG_GROUP,size=capacities.get(group);if(size<=0)return false;
        var addresses=IntStream.range(0,size).map(cell->RpgBagStorage.address(group,cell)).boxed().toList();var carried=getCarried();
        boolean moved=moveIntoSlots(carried,addresses);
        if(carried.isEmpty())setCarried(ItemStack.EMPTY);broadcastChanges();return moved;
    }
    @Override public void clicked(int index, int button, ClickType type, Player player) {
        if (!stillValid(player)) return;
        if (type == ClickType.SWAP) return; // No independent native hotbar behind the RPG bag.
        if (storage instanceof RpgBagStorage actual && RpgBagStorage.isBagAddress(index)
                && type == ClickType.PICKUP && !getCarried().isEmpty()) {
            var replacement = getCarried(); var old = actual.getItem(index);
            if (actual.swapBag(index - RpgBagStorage.BAG_SLOTS + 1, replacement)) setCarried(old);
            broadcastChanges(); return;
        }
        super.clicked(index, button, type, player);
    }
    @Override public void removed(Player player) {
        // Return the real cursor stack to the same RPG storage, avoiding the
        // native inventory's independent 36-slot capacity on close.
        if (!player.level().isClientSide && storage instanceof RpgBagStorage actual && !getCarried().isEmpty()) {
            var carried = getCarried(); actual.insert(carried);
            if (!carried.isEmpty()) player.drop(carried, false); setCarried(ItemStack.EMPTY);
        }
        super.removed(player);
    }
}
