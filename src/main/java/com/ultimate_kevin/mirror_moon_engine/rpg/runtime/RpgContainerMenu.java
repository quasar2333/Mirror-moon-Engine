package com.ultimate_kevin.mirror_moon_engine.rpg.runtime;

import static com.ultimate_kevin.mirror_moon_engine.rpg.model.Jx3MenuButtons.*;

import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.*;
import net.minecraft.world.item.ItemStack;
import java.util.ArrayList;

/** Original storage access rules and block lifecycle, with the real RPG bag. */
public final class RpgContainerMenu extends RpgCharacterMenu {
    public static final int EXTERNAL = RpgBagStorage.TOTAL, MAX_EXTERNAL = 54;
    private final AbstractContainerMenu delegate;
    private final Container external;
    private final ContainerData externalSize;
    private final Player owner;
    private int storageOpen=1;
    private boolean delegateRemoved;
    public boolean storageOpen(){return storageOpen!=0;}
    private boolean accessible(Player player){return storageOpen()&&(delegate==null||delegate.stillValid(player));}
    private void closeStorage(Player player){
        storageOpen=0;
        if(delegate!=null&&!delegateRemoved){delegateRemoved=true;delegate.removed(player);}
    }
    public RpgContainerMenu(int id, Inventory inventory) {
        this(id, inventory, RpgNativeStackCount.container(RpgBagStorage.TOTAL), clientCapacities(),
                null, new SimpleContainer(MAX_EXTERNAL), clientExternalSize());
    }
    protected static ContainerData clientCapacities() { var data=new SimpleContainerData(6);data.set(0,RpgBagStorage.BASE);return data; }
    private static ContainerData clientExternalSize() { var data=new SimpleContainerData(1);data.set(0,MAX_EXTERNAL);return data; }
    public RpgContainerMenu(int id, Inventory inventory, AbstractContainerMenu delegate, Container external, RpgBagStorage bag) {
        this(id, inventory, bag, capacityData(bag), delegate, external, new ContainerData() {
            public int get(int index) { return external.getContainerSize(); }
            public void set(int index, int value) {}
            public int getCount() { return 1; }
        });
    }
    private RpgContainerMenu(int id, Inventory inventory, Container bag, ContainerData capacities,
                             AbstractContainerMenu delegate, Container external, ContainerData externalSize) {
        super(RpgBagRegistry.STORAGE.get(), id, inventory, bag, capacities,false);
        owner=inventory.player;
        this.delegate = delegate; this.external = external; this.externalSize = externalSize;
        for (int index = 0; index < MAX_EXTERNAL; index++) {
            final int cell = index;
            var original = delegate == null || index >= external.getContainerSize() ? null : delegate.slots.get(index);
            addSlot(new Slot(external, index, -10000, -10000) {
                @Override public boolean isActive() { return accessible(owner) && cell < externalSlots(); }
                @Override public ItemStack getItem() { return isActive() ? super.getItem() : ItemStack.EMPTY; }
                @Override public void set(ItemStack stack) { if (isActive()) { if (original == null) super.set(stack); else original.set(stack); } }
                @Override public boolean mayPlace(ItemStack stack) { return isActive() && (original == null || original.mayPlace(stack)); }
                @Override public boolean mayPickup(Player player) { return isActive() && (original == null || original.mayPickup(player)); }
                @Override public int getMaxStackSize(ItemStack stack) { return original == null ? super.getMaxStackSize(stack) : original.getMaxStackSize(stack); }
                @Override public void onTake(Player player, ItemStack stack) { if (original == null) super.onTake(player, stack); else original.onTake(player, stack); }
            });
        }
        addDataSlots(externalSize);
        addDataSlot(new DataSlot(){public int get(){return storageOpen;}public void set(int value){storageOpen=value;}});
        addEquipmentSlots();
    }
    public int externalSlots() { return Math.max(0, Math.min(MAX_EXTERNAL, externalSize.get(0))); }
    public Container external() { return external; }
    public AbstractContainerMenu originalMenu() { return storageOpen()?delegate:null; }
    public boolean split(Player player,int index,int amount,int fingerprint){
        if(!stillValid(player)||!accessible(player)||!getCarried().isEmpty()||index<EXTERNAL||index>=EXTERNAL+externalSlots())return false;
        var source=slots.get(index);var item=source.getItem();
        if(!source.mayPickup(player)||amount<1||amount>=item.getCount()
                ||item.save(new net.minecraft.nbt.CompoundTag()).hashCode()!=fingerprint)return false;
        var taken=source.remove(amount);setCarried(taken);source.onTake(player,taken);
        external.setChanged();broadcastChanges();return true;
    }
    @Override public void broadcastChanges(){
        if(!owner.level().isClientSide&&storageOpen()&&!accessible(owner))closeStorage(owner);
        super.broadcastChanges();
    }
    @Override public void clicked(int index,int button,ClickType type,Player player){
        if(!stillValid(player))return;
        if(storageOpen()&&!accessible(player))closeStorage(player);
        if(index>=EXTERNAL&&index<EXTERNAL+MAX_EXTERNAL&&!accessible(player))return;
        super.clicked(index,button,type,player);
    }
    @Override public ItemStack quickMoveStack(Player player, int index) {
        if (!stillValid(player) || index < 0 || index >= slots.size() || !slots.get(index).mayPickup(player)) return ItemStack.EMPTY;
        var source = slots.get(index); var stack = source.getItem(); var before = stack.copy();
        if (stack.isEmpty()) return ItemStack.EMPTY;
        if(index>=equipmentStart())return super.quickMoveStack(player,index);
        if(!accessible(player))return index<EXTERNAL?super.quickMoveStack(player,index):ItemStack.EMPTY;
        if (index >= EXTERNAL) {
            if (!moveIntoBag(stack)) return ItemStack.EMPTY;
        } else if (RpgBagStorage.isItemAddress(index)) {
            if (!moveItemStackTo(stack, EXTERNAL, EXTERNAL + MAX_EXTERNAL, false)) return ItemStack.EMPTY;
        } else return super.quickMoveStack(player, index);
        source.set(stack.isEmpty() ? ItemStack.EMPTY : stack); source.setChanged(); source.onTake(player, stack);
        return before;
    }
    @Override public boolean clickMenuButton(Player player, int button) {
        if(button==REFINING_CLOSE||button>=BAG_GROUP&&button<BAG_GROUP+6)return super.clickMenuButton(player,button);
        if(!stillValid(player))return false;
        if(button==STORAGE_CLOSE){closeStorage(player);broadcastChanges();return true;}
        if (!accessible(player) || !getCarried().isEmpty() || (button != 100 && button != 101)) return false;
        var input = new ArrayList<ItemStack>();
        for (int index = 0; index < externalSlots(); index++) input.add(external.getItem(index).copy());
        var output = InventoryOrganizer.combine(input, button == 100);
        // Keep the native slot restrictions, including shulker nesting rules.
        for (int index = 0; index < output.size(); index++) if (!output.get(index).isEmpty() && !slots.get(EXTERNAL + index).mayPlace(output.get(index))) return false;
        for (int index = 0; index < output.size(); index++) slots.get(EXTERNAL + index).set(output.get(index));
        external.setChanged(); broadcastChanges(); return true;
    }
    @Override public void removed(Player player) { super.removed(player); closeStorage(player); }
}
