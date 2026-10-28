package com.ultimate_kevin.mirror_moon_engine.rpg.runtime;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.item.ItemStack;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.List;
import java.util.function.IntUnaryOperator;
import java.util.stream.IntStream;

/** Six original bag groups. Fixed addresses survive capacity changes and sorting.
 * Save this NBT with player data so migration and the cleared old inventory are
 * part of the same player save, rather than independently saved world files.
 */
public final class RpgBagStorage extends SimpleContainer {
    public static final int BASE = 60, EXTRA_BAGS = 5, MAX_CAPACITY = 288;
    private static final int LEGACY_BASE = 24;
    public static final int ITEM_SLOTS = BASE + EXTRA_BAGS * MAX_CAPACITY;
    // Version 1 addresses are permanent: 0..23 base, 24..1463 extra
    // contents, 1464..1468 equipped bags. Append the other 36 base cells.
    public static final int BAG_SLOTS = LEGACY_BASE + EXTRA_BAGS * MAX_CAPACITY;
    public static final int EXTENDED_BASE = BAG_SLOTS + EXTRA_BAGS;
    public static final int TOTAL = EXTENDED_BASE + BASE - LEGACY_BASE;
    private static final List<Integer> ITEM_ADDRESSES = IntStream.concat(
            IntStream.range(0, BASE).map(cell -> address(0, cell)),
            IntStream.range(LEGACY_BASE, BAG_SLOTS)).boxed().toList();
    private boolean migrated;
    private final ListTag preserved = new ListTag();
    public RpgBagStorage() { super(TOTAL); }
    @Override public int getMaxStackSize() { return 65535; }
    public boolean migrated() { return migrated; }
    public int capacity(int group) {
        if (group == 0) return BASE;
        if (group < 1 || group > EXTRA_BAGS) return 0;
        return bagCapacity(getItem(BAG_SLOTS + group - 1));
    }
    public static int bagCapacity(ItemStack stack) {
        return stack.getCount() == 1 && stack.getItem() instanceof RpgBagItem bag ? bag.capacity() : 0;
    }
    public static int address(int group, int cell) {
        if (group < 0 || group > EXTRA_BAGS || cell < 0 || cell >= (group == 0 ? BASE : MAX_CAPACITY))
            throw new IllegalArgumentException("Bag address");
        return group == 0 ? cell < LEGACY_BASE ? cell : EXTENDED_BASE + cell - LEGACY_BASE
                : LEGACY_BASE + (group - 1) * MAX_CAPACITY + cell;
    }
    /** Display order, shared by pickup, transfer and sort; equipment is excluded. */
    public static List<Integer> itemAddresses() { return ITEM_ADDRESSES; }
    public static boolean isItemAddress(int address) {
        return address >= 0 && (address < BAG_SLOTS || address >= EXTENDED_BASE && address < TOTAL);
    }
    public static boolean isBagAddress(int address) { return address >= BAG_SLOTS && address < EXTENDED_BASE; }
    public static boolean enabled(int address, IntUnaryOperator capacity) {
        if (!isItemAddress(address)) return false;
        int group = address < LEGACY_BASE || address >= EXTENDED_BASE ? 0 : 1 + (address - LEGACY_BASE) / MAX_CAPACITY;
        int cell = address < LEGACY_BASE ? address : address >= EXTENDED_BASE ? address - EXTENDED_BASE + LEGACY_BASE
                : (address - LEGACY_BASE) % MAX_CAPACITY;
        return cell < capacity.applyAsInt(group);
    }
    public boolean enabled(int address) { return enabled(address, this::capacity); }
    public boolean canResize(int group, int capacity) {
        if (group < 1 || group > EXTRA_BAGS || capacity < 0 || capacity > MAX_CAPACITY) return false;
        for (int cell = capacity; cell < MAX_CAPACITY; cell++) if (!getItem(address(group, cell)).isEmpty()) return false;
        return true;
    }
    public boolean canTakeBag(int group) { return canResize(group, 0); }
    public boolean swapBag(int group, ItemStack replacement) {
        int capacity = replacement.isEmpty() ? 0 : bagCapacity(replacement);
        if ((!replacement.isEmpty() && capacity == 0) || !canResize(group, capacity)) return false;
        setItem(BAG_SLOTS + group - 1, replacement);
        return true;
    }
    /** Mutates the actual incoming stack, returning the number accepted. */
    public int insert(ItemStack incoming) {
        if (incoming.isEmpty()) return 0;
        int before = incoming.getCount();
        for (int index : ITEM_ADDRESSES) {
            if (incoming.isEmpty()) break;
            if (!enabled(index)) continue;
            var existing = getItem(index);
            if (existing.isEmpty() || !ItemStack.isSameItemSameTags(existing, incoming)) continue;
            int moved = Math.min(incoming.getCount(), Math.max(0, existing.getMaxStackSize() - existing.getCount()));
            existing.grow(moved); incoming.shrink(moved);
        }
        for (int index : ITEM_ADDRESSES) {
            if (incoming.isEmpty()) break;
            if (!enabled(index) || !getItem(index).isEmpty()) continue;
            setItem(index, incoming.split(Math.min(incoming.getCount(), incoming.getMaxStackSize())));
        }
        if (incoming.getCount() != before) setChanged();
        return before - incoming.getCount();
    }
    /** Migration retains the selected main-hand stack as worn equipment. */
    public Map<Integer, Integer> migrate(net.minecraft.world.entity.player.Inventory old, ItemStack overflowBag) {
        var mapping = new LinkedHashMap<Integer, Integer>();
        if (migrated) return mapping;
        for (int index = 0; index < TOTAL; index++) if (!getItem(index).isEmpty()) throw new IllegalStateException("Refusing to overwrite unmigrated bag data");
        int occupied = 0;
        for (int index = 0; index < 36; index++) if (index != old.selected && !old.getItem(index).isEmpty()) occupied++;
        if (occupied > BASE) {
            if (bagCapacity(overflowBag) < occupied - BASE) throw new IllegalArgumentException("Migration overflow capacity");
            setItem(BAG_SLOTS, overflowBag);
        }
        int next = 0;
        for (int pass = 0; pass < 36; pass++) {
            int index = pass < 27 ? pass + 9 : pass - 27;
            if (index == old.selected || old.getItem(index).isEmpty()) continue;
            int address = next < BASE ? address(0, next) : address(1, next - BASE);
            setItem(address, old.getItem(index)); old.setItem(index, ItemStack.EMPTY); mapping.put(index, address); next++;
        }
        migrated = true; old.setChanged(); setChanged();
        return mapping;
    }
    public CompoundTag save() {
        var root = new CompoundTag(); root.putInt("Version", 2); root.putBoolean("Migrated", migrated);
        var items = new ListTag();
        for (int index = 0; index < TOTAL; index++) if (!getItem(index).isEmpty()) {
            var value = getItem(index).save(new CompoundTag()); value.putInt("Slot", index); items.add(value);
        }
        // Do not reinterpret a version-1 unknown address as a newly added cell.
        if (!preserved.isEmpty()) root.put("PreservedItems", preserved.copy());
        root.put("Items", items); return root;
    }
    public static RpgBagStorage load(CompoundTag root) {
        int version = root.getInt("Version");
        if (!root.isEmpty() && version != 1 && version != 2) throw new IllegalArgumentException("Unsupported bag save version");
        var result = new RpgBagStorage(); result.migrated = root.getBoolean("Migrated");
        var entries = root.getList("Items", Tag.TAG_COMPOUND);
        var unknown = root.getList("PreservedItems", Tag.TAG_COMPOUND);
        if (entries.size() + unknown.size() > TOTAL + 1024) throw new IllegalArgumentException("Oversized bag save");
        for (var value : unknown) result.preserved.add(value.copy());
        int addressLimit = version == 1 ? EXTENDED_BASE : TOTAL;
        for (int i = 0; i < entries.size(); i++) {
            var value = entries.getCompound(i); int slot = value.getInt("Slot"); var stack = ItemStack.of(value);
            // Unknown mod items or future addresses remain recoverable in NBT.
            if (!value.contains("Slot", Tag.TAG_INT) || slot < 0 || slot >= addressLimit || stack.isEmpty() || !result.getItem(slot).isEmpty())
                result.preserved.add(value.copy());
            else result.setItem(slot, stack);
        }
        return result;
    }
}
