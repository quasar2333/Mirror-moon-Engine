package com.ultimate_kevin.mirror_moon_engine.rpg.runtime;

import static com.ultimate_kevin.mirror_moon_engine.rpg.model.Jx3MenuButtons.*;

import com.ultimate_kevin.mirror_moon_engine.rpg.model.Jx3BankExpansion;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.*;
import net.minecraft.world.item.ItemStack;
import java.util.List;
import java.util.stream.IntStream;

/** One native transaction menu containing the backpack and six player-owned bank groups. */
public final class RpgBankMenu extends RpgCharacterMenu {
    public static final int BANK = RpgBagStorage.TOTAL;
    private final Container bank;
    private final ContainerData bankData;
    private final AbstractContainerMenu delegate;
    private final Player owner;
    private int bankOpen=1;
    private boolean delegateRemoved;
    public boolean bankOpen(){return bankOpen!=0;}
    private boolean accessible(Player player){return bankOpen()&&(delegate==null||delegate.stillValid(player));}
    private void closeBank(Player player){
        bankOpen=0;
        if(delegate!=null&&!delegateRemoved){delegateRemoved=true;delegate.removed(player);}
    }
    public RpgBankMenu(int id, Inventory inventory) {
        this(id, inventory, RpgNativeStackCount.container(RpgBagStorage.TOTAL), clientCapacities(),
                RpgNativeStackCount.container(RpgBagStorage.TOTAL), clientBankData(), null);
    }
    protected static ContainerData clientCapacities() { var data = new SimpleContainerData(6); data.set(0, RpgBagStorage.BASE); return data; }
    private static ContainerData clientBankData() { var data = new SimpleContainerData(7); data.set(0, RpgBagStorage.BASE); return data; }
    public RpgBankMenu(int id, Inventory inventory, RpgBagStorage bag, RpgBagStorage bank, AbstractContainerMenu delegate) {
        this(id, inventory, bag, capacityData(bag), bank, new ContainerData() {
            public int get(int index) {
                int purchased = RpgServer.get(((ServerPlayer) inventory.player).server).character((ServerPlayer) inventory.player).bankPackages;
                return index == 6 ? purchased : index <= purchased ? bank.capacity(index) : 0;
            }
            public void set(int index, int value) {}
            public int getCount() { return 7; }
        }, delegate);
    }
    private RpgBankMenu(int id, Inventory inventory, Container bag, ContainerData bagData,
                        Container bank, ContainerData bankData, AbstractContainerMenu delegate) {
        super(RpgBagRegistry.BANK.get(), id, inventory, bag, bagData,false);
        owner=inventory.player;
        this.bank = bank; this.bankData = bankData; this.delegate = delegate;
        for (int index = 0; index < RpgBagStorage.TOTAL; index++) {
            final int address = index;
            if (RpgBagStorage.isBagAddress(index)) {
                final int group = index - RpgBagStorage.BAG_SLOTS + 1;
                addSlot(new Slot(bank, index, -10000, -10000) {
                    @Override public boolean isActive() { return accessible(owner) && group <= purchased(); }
                    @Override public int getMaxStackSize() { return 1; }
                    @Override public boolean mayPlace(ItemStack item) {
                        int size = RpgBagStorage.bagCapacity(item);
                        return isActive() && size > 0 && (!(bank instanceof RpgBagStorage actual) || actual.canResize(group, size));
                    }
                    @Override public boolean mayPickup(Player player) { return isActive() && (!(bank instanceof RpgBagStorage actual) || actual.canTakeBag(group)); }
                });
            } else addSlot(new Slot(bank, index, -10000, -10000) {
                @Override public boolean isActive() { return accessible(owner) && RpgBagStorage.enabled(address, RpgBankMenu.this::bankCapacity); }
                @Override public boolean mayPlace(ItemStack item) { return isActive(); }
                @Override public boolean mayPickup(Player player) { return isActive(); }
            });
        }
        addDataSlots(bankData);
        addDataSlot(new DataSlot(){public int get(){return bankOpen;}public void set(int value){bankOpen=value;}});
        addEquipmentSlots();
    }
    public int purchased() { return Math.max(0, Math.min(5, bankData.get(6))); }
    public int bankCapacity(int group) { return Math.max(0, bankData.get(group)); }
    public List<Integer> bankCapacities() { return IntStream.range(0, 6).map(this::bankCapacity).boxed().toList(); }
    public Container bank() { return bank; }
    @Override public void broadcastChanges(){
        if(!owner.level().isClientSide&&bankOpen()&&!accessible(owner))closeBank(owner);
        super.broadcastChanges();
    }
    private List<Integer> bankAddresses() { return RpgBagStorage.itemAddresses().stream().map(index -> BANK + index).toList(); }
    @Override public ItemStack quickMoveStack(Player player, int index) {
        if (!stillValid(player) || index < 0 || index >= slots.size() || !slots.get(index).mayPickup(player)) return ItemStack.EMPTY;
        var source = slots.get(index); var stack = source.getItem(); var before = stack.copy();
        if (stack.isEmpty()) return ItemStack.EMPTY;
        if(index>=equipmentStart())return super.quickMoveStack(player,index);
        if(!accessible(player))return index<BANK?super.quickMoveStack(player,index):ItemStack.EMPTY;
        if (index >= BANK) { if (!moveIntoBag(stack)) return ItemStack.EMPTY; }
        else if (RpgBagStorage.isItemAddress(index)) { if (!moveIntoSlots(stack, bankAddresses())) return ItemStack.EMPTY; }
        else if(!moveIntoBag(stack))return ItemStack.EMPTY;
        source.set(stack.isEmpty() ? ItemStack.EMPTY : stack); source.setChanged(); source.onTake(player, stack); return before;
    }
    @Override public boolean clickMenuButton(Player player, int button) {
        if (button == REFINING_CLOSE || button >= BAG_GROUP && button < BAG_GROUP+6) return super.clickMenuButton(player, button);
        if(!stillValid(player))return false;
        if(button==BANK_CLOSE){closeBank(player);broadcastChanges();return true;}
        if(!accessible(player))return false;
        if(button>=BANK_GROUP&&button<BANK_GROUP+6) {
            if(!stillValid(player)||getCarried().isEmpty())return false;
            int group=button-BANK_GROUP,size=bankCapacity(group);if(size<=0)return false;
            boolean moved=moveIntoSlots(getCarried(),IntStream.range(0,size).map(cell->BANK+RpgBagStorage.address(group,cell)).boxed().toList());
            if(getCarried().isEmpty())setCarried(ItemStack.EMPTY);broadcastChanges();return moved;
        }
        if (!stillValid(player) || !getCarried().isEmpty() || !(player instanceof ServerPlayer serverPlayer)) return false;
        if (button >= BANK_BUY && button < BANK_BUY+5) {
            var runtime = RpgServer.get(serverPlayer.server); var character = runtime.character(serverPlayer);
            if (button - BANK_BUY != character.bankPackages || character.bankPackages >= Jx3BankExpansion.MAX_PACKAGES) return false;
            long price = Jx3BankExpansion.nextPrice(character.bankPackages);
            if (character.copper < price) { runtime.result(serverPlayer, false, "金钱不足，无法开启银行包位"); return false; }
            // Money and purchased count are serialized in the same Character record.
            character.bankPackages++; runtime.grantCurrency(serverPlayer, -price); broadcastChanges(); return true;
        }
        if (button != 100 && button != 101) return false;
        var indices = bankAddresses().stream().filter(index -> slots.get(index).isActive()).toList();
        var output = InventoryOrganizer.combine(indices.stream().map(index -> slots.get(index).getItem().copy()).toList(), button == 100);
        for (int index = 0; index < indices.size(); index++) slots.get(indices.get(index)).set(output.get(index));
        bank.setChanged(); broadcastChanges(); return true;
    }
    public boolean split(ServerPlayer player, int sourceIndex, int amount, int fingerprint) {
        if (!stillValid(player) || !accessible(player) || !getCarried().isEmpty() || sourceIndex < BANK || sourceIndex >= BANK+RpgBagStorage.TOTAL) return false;
        var source = slots.get(sourceIndex); var item = source.getItem();
        if (!source.mayPickup(player) || amount < 1 || amount >= item.getCount()
                || item.save(new net.minecraft.nbt.CompoundTag()).hashCode() != fingerprint) return false;
        setCarried(item.split(amount)); source.setChanged(); broadcastChanges(); return true;
    }
    @Override public void clicked(int index,int button,ClickType type,Player player) {
        if(!stillValid(player))return;
        if(bankOpen()&&!accessible(player))closeBank(player);
        if(index>=BANK&&index<BANK+RpgBagStorage.TOTAL&&!accessible(player))return;
        int address=index-BANK;
        if(bank instanceof RpgBagStorage actual&&RpgBagStorage.isBagAddress(address)
                &&type==ClickType.PICKUP&&!getCarried().isEmpty()) {
            int group=address-RpgBagStorage.BAG_SLOTS+1;if(group>purchased())return;
            var old=actual.getItem(address);
            if(actual.swapBag(group,getCarried()))setCarried(old);
            broadcastChanges();return;
        }
        super.clicked(index,button,type,player);
    }
    @Override public void removed(Player player) { super.removed(player);closeBank(player); }
}
