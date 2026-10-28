package com.ultimate_kevin.mirror_moon_engine.rpg.runtime;

import com.ultimate_kevin.mirror_moon_engine.rpg.model.Jx3EquipmentSlot;
import net.minecraft.world.entity.player.Inventory;

/** The original refining window shares the real bag and synchronized worn equipment. */
public final class RpgRefiningMenu extends RpgCharacterMenu {
    public final Jx3EquipmentSlot initialPosition;
    public RpgRefiningMenu(int id,Inventory inventory,Jx3EquipmentSlot initial){
        super(RpgBagRegistry.REFINING.get(),id,inventory,RpgNativeStackCount.container(RpgBagStorage.TOTAL),clientCapacities());initialPosition=initial;openRefining(initial);
    }
    public RpgRefiningMenu(int id,Inventory inventory,RpgBagStorage bags,Jx3EquipmentSlot initial){
        super(RpgBagRegistry.REFINING.get(),id,inventory,bags,capacityData(bags));initialPosition=initial;openRefining(initial);
    }
}
