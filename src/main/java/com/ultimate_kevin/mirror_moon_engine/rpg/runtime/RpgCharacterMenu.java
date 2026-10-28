package com.ultimate_kevin.mirror_moon_engine.rpg.runtime;

import com.ultimate_kevin.mirror_moon_engine.rpg.model.Jx3EquipmentSlot;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.*;
import net.minecraft.world.item.ItemStack;

/** Actual native equipment slots plus the same real bag address space. */
public class RpgCharacterMenu extends RpgBagMenu {
    public static final int EQUIPMENT = RpgBagStorage.TOTAL;
    private final Player owner;
    private int equipmentStart,refiningPosition;
    public final boolean refiningOpen(){return refiningPosition>0&&refiningPosition<=Jx3EquipmentSlot.values().length;}
    public final Jx3EquipmentSlot refiningPosition(){return refiningOpen()?Jx3EquipmentSlot.values()[refiningPosition-1]:Jx3EquipmentSlot.MELEE_WEAPON;}
    public final void openRefining(Jx3EquipmentSlot position){refiningPosition=position.ordinal()+1;}
    @Override public boolean clickMenuButton(Player player,int button){
        if(button!=com.ultimate_kevin.mirror_moon_engine.rpg.model.Jx3MenuButtons.REFINING_CLOSE)return super.clickMenuButton(player,button);
        if(!stillValid(player))return false;refiningPosition=0;broadcastChanges();return true;
    }
    public final int equipmentStart(){return equipmentStart;}
    public RpgCharacterMenu(int id, Inventory inventory) {
        this(id, inventory, RpgNativeStackCount.container(RpgBagStorage.TOTAL), clientCapacities());
    }
    public RpgCharacterMenu(int id, Inventory inventory, RpgBagStorage bags) {
        this(id, inventory, bags, capacityData(bags));
    }
    protected static ContainerData clientCapacities() {
        var data = new SimpleContainerData(6); data.set(0, RpgBagStorage.BASE); return data;
    }
    private RpgCharacterMenu(int id, Inventory inventory, Container bags, ContainerData capacities) {
        this(RpgBagRegistry.CHARACTER.get(),id,inventory,bags,capacities);
    }
    protected RpgCharacterMenu(MenuType<?> type,int id,Inventory inventory,Container bags,ContainerData capacities){
        this(type,id,inventory,bags,capacities,true);
    }
    protected RpgCharacterMenu(MenuType<?> type,int id,Inventory inventory,Container bags,ContainerData capacities,boolean addEquipment){
        super(type,id,inventory,bags,capacities);owner=inventory.player;
        if(addEquipment)addEquipmentSlots();
        addDataSlot(new DataSlot(){public int get(){return refiningPosition;}public void set(int value){refiningPosition=value;}});
    }
    protected final void addEquipmentSlots(){
        equipmentStart=slots.size();
        Container equipment = owner instanceof net.minecraft.server.level.ServerPlayer player ? equipment(player) : clientEquipment(owner);
        for (var position : Jx3EquipmentSlot.values()) {
            final int index = position.ordinal();
            addSlot(new Slot(equipment, index, -10000, -10000) {
                @Override public boolean mayPlace(ItemStack stack) {
                    if (owner instanceof net.minecraft.server.level.ServerPlayer player)
                        return mutable(player) && (position!=Jx3EquipmentSlot.BIG_SWORD||RpgEquipmentSets.cangjian(player)) && RpgEquipmentSets.accepts(player, position, stack);
                    if (stack.getItem() instanceof RpgNativeEquipmentItem) {
                        var item = RpgNativeEquipment.definition(stack); return item != null && item.positions().contains(position);
                    }
                    var slot = RpgEquipmentSets.minecraftSlot(position);
                    return slot != null && (slot.getType() != net.minecraft.world.entity.EquipmentSlot.Type.ARMOR || stack.canEquip(slot, owner));
                }
                @Override public boolean mayPickup(Player player) {
                    if (!(player instanceof net.minecraft.server.level.ServerPlayer server)) return true;
                    if (!mutable(server)) return false;
                    var slot = RpgEquipmentSets.minecraftSlot(position);
                    return slot == null || slot.getType() != net.minecraft.world.entity.EquipmentSlot.Type.ARMOR
                            || server.inventoryMenu.slots.get(8 - slot.getIndex()).mayPickup(server);
                }
                @Override public int getMaxStackSize() {
                    var slot = RpgEquipmentSets.minecraftSlot(position);
                    return slot != null && slot.getType() != net.minecraft.world.entity.EquipmentSlot.Type.ARMOR ? 64 : 1;
                }
            });
        }
    }
    private static boolean mutable(net.minecraft.server.level.ServerPlayer player) {
        var runtime = RpgServer.get(player.server);
        return player.isAlive() && !player.isSpectator() && !runtime.casting(player) && !runtime.inCombat(player);
    }
    /** Native menu packets also update the actual local equipment used by world/preview rendering. */
    private static Container clientEquipment(Player player) {
        var extra=new SimpleContainer(14);
        return new Container() {
            public int getContainerSize(){return 14;}
            public boolean isEmpty(){for(int i=0;i<14;i++)if(!getItem(i).isEmpty())return false;return true;}
            public ItemStack getItem(int index){
                var slot=RpgEquipmentSets.minecraftSlot(Jx3EquipmentSlot.values()[index]);
                return slot==null?extra.getItem(index):player.getItemBySlot(slot);
            }
            public void setItem(int index,ItemStack stack){
                var slot=RpgEquipmentSets.minecraftSlot(Jx3EquipmentSlot.values()[index]);
                if(slot==null)extra.setItem(index,stack);else player.setItemSlot(slot,stack);
                setChanged();
            }
            public ItemStack removeItem(int index,int amount){
                var item=getItem(index);var result=item.split(amount);if(item.isEmpty())setItem(index,ItemStack.EMPTY);else setChanged();return result;
            }
            public ItemStack removeItemNoUpdate(int index){var item=getItem(index);setItem(index,ItemStack.EMPTY);return item;}
            public void setChanged(){extra.setChanged();player.getInventory().setChanged();}
            public boolean stillValid(Player actor){return actor==player&&player.isAlive()&&!player.isSpectator();}
            public void clearContent(){for(int i=0;i<14;i++)setItem(i,ItemStack.EMPTY);}
        };
    }
    private static Container equipment(net.minecraft.server.level.ServerPlayer player) {
        return new Container() {
            public int getContainerSize() {return 14;}
            public boolean isEmpty() {for (var position : Jx3EquipmentSlot.values()) if (!RpgEquipmentSets.get(player, position).isEmpty()) return false; return true;}
            public ItemStack getItem(int index) {return RpgEquipmentSets.get(player, Jx3EquipmentSlot.values()[index]);}
            public void setItem(int index, ItemStack stack) {RpgEquipmentSets.set(player, Jx3EquipmentSlot.values()[index], stack); setChanged();}
            public ItemStack removeItem(int index, int amount) {
                var item = getItem(index); var result = item.split(amount);
                if (item.isEmpty()) setItem(index, ItemStack.EMPTY); else setChanged(); return result;
            }
            public ItemStack removeItemNoUpdate(int index) {var item = getItem(index); setItem(index, ItemStack.EMPTY); return item;}
            public void setChanged() {RpgServer.get(player.server).equipmentExtras.persist(player); RpgInventoryAccess.changed(player);}
            public boolean stillValid(Player actor) {return actor == player && player.isAlive() && !player.isSpectator();}
            public void clearContent() {for (int i = 0; i < 14; i++) setItem(i, ItemStack.EMPTY);}
        };
    }
    @Override public ItemStack quickMoveStack(Player player, int index) {
        if (!stillValid(player) || index < 0 || index >= slots.size() || !slots.get(index).mayPickup(player)) return ItemStack.EMPTY;
        var slot = slots.get(index); var actual = slot.getItem(); if (actual.isEmpty()) return ItemStack.EMPTY; var before = actual.copy();
        if (index >= equipmentStart && index < equipmentStart+14) {
            if (!moveIntoBag(actual)) return ItemStack.EMPTY;
        } else {
            boolean moved = false;
            for (int target = equipmentStart; target < equipmentStart+14; target++) {
                var destination = slots.get(target);
                if (destination.getItem().isEmpty() && destination.mayPlace(actual) && moveItemStackTo(actual, target, target + 1, false)) {moved = true; break;}
            }
            if (!moved) return ItemStack.EMPTY;
        }
        slot.set(actual.isEmpty() ? ItemStack.EMPTY : actual); slot.setChanged(); return before;
    }
    @Override public void clicked(int index, int button, ClickType type, Player player) {
        if (index >= equipmentStart && index < equipmentStart+14 && button == 1 && type == ClickType.PICKUP && getCarried().isEmpty()) {
            quickMoveStack(player, index); broadcastChanges(); return;
        }
        super.clicked(index, button, type, player);
    }
}
