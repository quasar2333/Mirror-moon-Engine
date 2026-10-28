package com.ultimate_kevin.mirror_moon_engine.rpg.runtime;

import net.minecraft.world.entity.player.Inventory;

/** One authoritative bag/equipment address space shared by the independent normal windows. */
public final class RpgDesktopMenu extends RpgCharacterMenu {
    public static final int BAG=1, CHARACTER=2, SKILLS=4, MAP=8, BANK=16, SHOP=32, REFINING=64, STORAGE=128, CRAFTING=256, LIFE_CRAFT=512, CRAFT_INTRO=1024;
    public static final int PERSONAL_WINDOWS=BAG|CHARACTER|SKILLS|MAP|LIFE_CRAFT|CRAFT_INTRO;
    public final int initialWindows;
    @Override public net.minecraft.world.item.ItemStack quickMoveStack(net.minecraft.world.entity.player.Player player,int index){
        if(index>=0&&index<RpgBagStorage.TOTAL&&RpgBagStorage.bagCapacity(slots.get(index).getItem())>0){
            if(!stillValid(player)||!slots.get(index).mayPickup(player))return net.minecraft.world.item.ItemStack.EMPTY;
            var slot=slots.get(index);var actual=slot.getItem();var before=actual.copy();
            boolean moved=RpgBagStorage.isBagAddress(index)?moveIntoBag(actual):moveItemStackTo(actual,RpgBagStorage.BAG_SLOTS,RpgBagStorage.EXTENDED_BASE,false);
            if(!moved)return net.minecraft.world.item.ItemStack.EMPTY;
            slot.set(actual.isEmpty()?net.minecraft.world.item.ItemStack.EMPTY:actual);slot.setChanged();return before;
        }
        return super.quickMoveStack(player,index);
    }

    public RpgDesktopMenu(int id, Inventory inventory, int windows) {
        super(RpgBagRegistry.DESKTOP.get(),id,inventory,RpgNativeStackCount.container(RpgBagStorage.TOTAL),clientCapacities());
        initialWindows=windows;
    }
    public RpgDesktopMenu(int id, Inventory inventory, RpgBagStorage bags, int windows) {
        super(RpgBagRegistry.DESKTOP.get(),id,inventory,bags,capacityData(bags));
        initialWindows=windows;
    }
}
