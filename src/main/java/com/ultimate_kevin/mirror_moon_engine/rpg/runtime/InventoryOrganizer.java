package com.ultimate_kevin.mirror_moon_engine.rpg.runtime;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import java.util.*;

/** Server-only transfers; rearrangement preserves hotbar, equipment, locks and carried stacks. */
public final class InventoryOrganizer {
    private InventoryOrganizer(){}
    /** Deferred original popup action must still refer to the source stack in its open bag. */
    public static boolean contextUse(RpgServer runtime,ServerPlayer player,com.ultimate_kevin.mirror_moon_engine.rpg.network.RpgNetwork.InventoryContextUse request){
        if(!RpgInventoryAccess.menuAllowed(player)||!player.isAlive()||player.isSpectator()
                ||player.containerMenu.containerId!=request.menu()||!player.containerMenu.getCarried().isEmpty())return false;
        if(RpgInventoryAccess.rpg(player)&&!RpgBagStorage.isItemAddress(request.slot()))return false;
        var source=RpgInventoryAccess.ref(player,request.slot());
        if(source==null||source.get().isEmpty()||source.get().save(new net.minecraft.nbt.CompoundTag()).hashCode()!=request.fingerprint()){
            runtime.result(player,false,"物品已变化，请重新打开物品菜单");return false;
        }
        request(runtime,player,"use",request.slot());return true;
    }
    /** Original sort-lock draft commits as one server transaction. */
    public static boolean applyLocks(RpgServer runtime,ServerPlayer player,java.util.List<Integer> expected,java.util.List<Integer> replacement) {
        if(!RpgInventoryAccess.menuAllowed(player)||!player.isAlive()||player.isSpectator()||!player.containerMenu.getCarried().isEmpty())return false;
        int limit=RpgInventoryAccess.rpg(player)?RpgBagStorage.ITEM_SLOTS:36;
        var before=new HashSet<>(expected);var after=new HashSet<>(replacement);
        if(expected.size()>limit||replacement.size()>limit||before.size()!=expected.size()||after.size()!=replacement.size()
                ||before.stream().anyMatch(i->!lockAddress(player,i))||after.stream().anyMatch(i->!lockAddress(player,i)))return false;
        var current=runtime.character(player).lockedInventory;
        if(!current.equals(before)){runtime.result(player,false,"锁定格子已变化，请重新编辑");return false;}
        current.clear();current.addAll(after);return true;
    }
    private static boolean lockAddress(ServerPlayer player,int index) {
        return RpgInventoryAccess.rpg(player)?RpgBagStorage.isItemAddress(index):index>=0&&index<36;
    }
    /** The number dialog refers to the stack and menu the player actually opened. */
    public static boolean split(RpgServer runtime,ServerPlayer player,com.ultimate_kevin.mirror_moon_engine.rpg.network.RpgNetwork.InventorySplit request) {
        if(!RpgInventoryAccess.menuAllowed(player)||!player.isAlive()||player.isSpectator()
                ||player.containerMenu.containerId!=request.menu()||!player.containerMenu.getCarried().isEmpty())return false;
        if(player.containerMenu instanceof RpgBankMenu bank&&request.slot()>=RpgBankMenu.BANK)
            return bank.split(player,request.slot(),request.amount(),request.fingerprint());
        if(player.containerMenu instanceof RpgContainerMenu storage&&request.slot()>=RpgContainerMenu.EXTERNAL)
            return storage.split(player,request.slot(),request.amount(),request.fingerprint());
        var ref=RpgInventoryAccess.ref(player,request.slot());if(ref==null)return false;var item=ref.get();
        if(request.amount()<1||request.amount()>=item.getCount()||item.save(new net.minecraft.nbt.CompoundTag()).hashCode()!=request.fingerprint()) {
            runtime.result(player,false,"物品已变化，请重新选择拆分数量");return false;
        }
        player.containerMenu.setCarried(item.split(request.amount()));RpgInventoryAccess.changed(player);
        runtime.result(player,true,"已拆分 "+request.amount()+" 件物品");return true;
    }
    public static void request(RpgServer runtime,ServerPlayer p,String action,int slot){
        var c=runtime.character(p);
        if(!RpgInventoryAccess.menuAllowed(p)||!p.isAlive()||p.isSpectator())return;
        if(action.equals("catalog_one")||action.equals("catalog_all")){
            if(!p.isCreative()||!p.containerMenu.getCarried().isEmpty())return;
            var registry=net.minecraft.core.registries.BuiltInRegistries.ITEM;
            var item=registry.byId(slot);
            if(item==null||slot<0||registry.getId(item)!=slot||!registry.getKey(item).getNamespace().equals("minecraft")
                    ||!item.isEnabled(p.level().enabledFeatures()))return;
            var stack=new ItemStack(item);if(stack.isEmpty())return;
            stack.setCount(action.equals("catalog_all")?stack.getMaxStackSize():1);
            int requested=stack.getCount();String name=stack.getHoverName().getString();
            if(RpgInventoryAccess.rpg(p))runtime.bags.get(p).insert(stack);else p.getInventory().add(stack);
            int accepted=requested-stack.getCount();RpgInventoryAccess.changed(p);
            runtime.result(p,accepted>0,accepted>0?"已放入背包："+name+" × "+accepted:"背包已满");return;
        }
        if(action.equals("destroy")){
            var carried=p.containerMenu.getCarried();
            if(carried.isEmpty()||carried.save(new net.minecraft.nbt.CompoundTag()).hashCode()!=slot){runtime.result(p,false,"物品已变化，请重新确认销毁");return;}
            String name=carried.getHoverName().getString();p.containerMenu.setCarried(ItemStack.EMPTY);p.containerMenu.broadcastChanges();runtime.result(p,true,"已销毁 "+name);return;
        }
        // Keep the established packet's 12-character action bound. The source
        // address remains the packet's slot field; d is followed by its NBT hash.
        if(action.startsWith("d")&&!action.equals("destroy")) {
            if(!action.matches("d-?[0-9]{1,10}")||!p.containerMenu.getCarried().isEmpty())return;
            var ref=RpgInventoryAccess.ref(p,slot);if(ref==null)return;var item=ref.get();
            int fingerprint;try{fingerprint=Integer.parseInt(action.substring(1));}catch(NumberFormatException ignored){return;}
            if(item.isEmpty()||item.save(new net.minecraft.nbt.CompoundTag()).hashCode()!=fingerprint){runtime.result(p,false,"物品已变化，请重新确认销毁");return;}
            String name=item.getHoverName().getString();ref.set(ItemStack.EMPTY);RpgInventoryAccess.changed(p);p.containerMenu.broadcastChanges();runtime.result(p,true,"已销毁 "+name);return;
        }
        if(action.startsWith("bind:")) {
            if(!action.matches("bind:[0-9]{1,3}")||RpgInventoryAccess.ref(p,slot)==null)return;
            int target=Integer.parseInt(action.substring(5));
            if(target>=com.ultimate_kevin.mirror_moon_engine.rpg.model.Jx3ActionBarSlots.TOTAL)return;
            var source=RpgInventoryAccess.get(p,slot);var carried=p.containerMenu.getCarried();
            if(!carried.isEmpty()&&!source.isEmpty()&&(!ItemStack.isSameItemSameTags(source,carried)||(long)source.getCount()+carried.getCount()>source.getMaxStackSize()))return;
            var item=carried.isEmpty()?source:carried;
            if(item.isEmpty())return;
            c.itemShortcuts.put(target,com.ultimate_kevin.mirror_moon_engine.rpg.model.Jx3ItemShortcut.of(item));
            c.loadout.set(target,"");
            c.lifeCraftShortcuts.remove(target);
            if(!carried.isEmpty()){if(source.isEmpty())RpgInventoryAccess.ref(p,slot).set(carried);else source.grow(carried.getCount());p.containerMenu.setCarried(ItemStack.EMPTY);}
            RpgInventoryAccess.changed(p);p.containerMenu.broadcastChanges();
            runtime.result(p,true,"已绑定 "+item.getHoverName().getString());return;
        }
        if(!p.containerMenu.getCarried().isEmpty())return;
        if(action.equals("use")){
            var ref=RpgInventoryAccess.ref(p,slot);
            if(ref!=null&&ref.get().getItem() instanceof net.minecraft.world.item.WrittenBookItem) {
                var book=ref.get();
                net.minecraft.world.item.WrittenBookItem.resolveBookComponents(book,p.createCommandSourceStack(),p);
                ref.changed();RpgInventoryAccess.changed(p);
                com.ultimate_kevin.mirror_moon_engine.rpg.network.RpgNetwork.send(p,"book",Map.of(
                        "menu",p.containerMenu.containerId,"slot",slot,"fingerprint",book.save(new net.minecraft.nbt.CompoundTag()).hashCode()));
                return;
            }
            if(RpgInventoryAccess.ref(p,slot)!=null&&InventoryConsumables.supported(RpgInventoryAccess.get(p,slot)))runtime.consumables.begin(p,slot);
            else equipFromBag(runtime,p,slot);
            return;
        }
        if(action.startsWith("split:")){
            if(RpgInventoryAccess.ref(p,slot)==null||!action.matches("split:[1-9][0-9]{0,5}"))return;
            int amount=Integer.parseInt(action.substring(6));var stack=RpgInventoryAccess.get(p,slot);
            if(amount>=stack.getCount()){runtime.result(p,false,"物品数量已变化，请重新选择拆分数量");return;}
            p.containerMenu.setCarried(stack.split(amount));RpgInventoryAccess.changed(p);p.containerMenu.broadcastChanges();
            runtime.result(p,true,"已拆分 "+amount+" 件物品");return;
        }
        if(action.equals("lock")){if(RpgInventoryAccess.ref(p,slot)!=null){if(!c.lockedInventory.remove(slot))c.lockedInventory.add(slot);}return;}
        if(!action.equals("sort")&&!action.equals("stack"))return;
        List<Integer> slots=new ArrayList<>();List<ItemStack> items=new ArrayList<>();
        var addresses = RpgInventoryAccess.rpg(p) ? RpgBagStorage.itemAddresses() : java.util.stream.IntStream.range(9,36).boxed().toList();
        for(int i:addresses)if(!c.lockedInventory.contains(i)&&RpgInventoryAccess.ref(p,i)!=null){slots.add(i);items.add(RpgInventoryAccess.get(p,i).copy());}
        var result=combine(items,action.equals("sort"));
        for(int i=0;i<slots.size();i++)RpgInventoryAccess.ref(p,slots.get(i)).set(result.get(i));
        RpgInventoryAccess.changed(p);p.containerMenu.broadcastChanges();
    }
    /** BigBagPanel.DoItemRButtonClick -> OnUseItem -> OnUseEquip, adapted to real MC equipment. */
    private static void equipFromBag(RpgServer runtime,ServerPlayer player,int index){
        var ref=RpgInventoryAccess.ref(player,index);if(ref==null)return;
        var source=ref.get();var item=source.getItem();
        if(item instanceof RpgNativeEquipmentItem){
            var definition=RpgNativeEquipment.definition(source);String failure=RpgNativeEquipment.qualification(player,definition);
            if(!failure.isEmpty()){runtime.result(player,false,failure);return;}
            if(source.getCount()!=1||runtime.casting(player)||runtime.inCombat(player)){runtime.result(player,false,"当前无法更换装备");return;}
            var positions=definition.positions().stream().filter(p->p!=com.ultimate_kevin.mirror_moon_engine.rpg.model.Jx3EquipmentSlot.BIG_SWORD||RpgEquipmentSets.cangjian(player)).toList();
            if(positions.isEmpty()){runtime.result(player,false,"此物品不属于当前装备部位");return;}
            if(ref.container()==player.getInventory()&&ref.slot()==player.getInventory().selected
                    &&positions.contains(com.ultimate_kevin.mirror_moon_engine.rpg.model.Jx3EquipmentSlot.MELEE_WEAPON)){
                runtime.result(player,true,"已装备该物品");return;
            }
            var destination=positions.stream().filter(p->RpgEquipmentSets.get(player,p).isEmpty()).findFirst().orElse(positions.get(0));
            var nativeSlot=RpgEquipmentSets.minecraftSlot(destination);
            if(nativeSlot!=null&&nativeSlot.getType()==net.minecraft.world.entity.EquipmentSlot.Type.ARMOR
                    &&!player.inventoryMenu.slots.get(8-nativeSlot.getIndex()).mayPickup(player)){
                runtime.result(player,false,"当前装备无法卸下");return;
            }
            var worn=RpgEquipmentSets.get(player,destination);ref.set(worn);RpgEquipmentSets.set(player,destination,source);
            RpgInventoryAccess.equipmentChanged(player);runtime.result(player,true,"已装备 "+source.getHoverName().getString());return;
        }
        if(RpgBagStorage.bagCapacity(source)>0&&RpgInventoryAccess.rpg(player)) {
            var bags=runtime.bags.get(player);
            for(int group=1;group<=RpgBagStorage.EXTRA_BAGS;group++)if(bags.capacity(group)==0&&bags.swapBag(group,source)) {
                ref.set(ItemStack.EMPTY);RpgInventoryAccess.changed(player);player.containerMenu.broadcastChanges();
                runtime.result(player,true,"已装备 "+source.getHoverName().getString());return;
            }
            runtime.result(player,false,"额外包裹槽已满，请拖动包裹到要替换的位置");return;
        }
        boolean equipment=item instanceof net.minecraft.world.item.ArmorItem||item instanceof net.minecraft.world.item.ElytraItem
                ||item instanceof net.minecraft.world.item.ShieldItem||item instanceof net.minecraft.world.item.SwordItem
                ||item instanceof net.minecraft.world.item.DiggerItem||item instanceof net.minecraft.world.item.TridentItem
                ||item instanceof net.minecraft.world.item.BowItem||item instanceof net.minecraft.world.item.CrossbowItem;
        if(source.isEmpty()||!equipment){runtime.result(player,false,"该物品不能从背包直接使用");return;}
        if(source.getCount()!=1){runtime.result(player,false,"请先拆分成一件再装备");return;}
        var destination=net.minecraft.world.entity.Mob.getEquipmentSlotForItem(source);
        if(destination==net.minecraft.world.entity.EquipmentSlot.MAINHAND&&ref.container()==player.getInventory()&&ref.slot()==player.getInventory().selected){runtime.result(player,true,"已装备该物品");return;}
        var worn=player.getItemBySlot(destination);
        if(destination.getType()==net.minecraft.world.entity.EquipmentSlot.Type.ARMOR&&!player.isCreative()
                &&net.minecraft.world.item.enchantment.EnchantmentHelper.hasBindingCurse(worn)){
            runtime.result(player,false,"当前装备无法卸下");return;
        }
        // Move the two actual stack objects; no copy, shrink, discard, or client prediction.
        ref.set(worn);player.setItemSlot(destination,source);
        RpgInventoryAccess.equipmentChanged(player);runtime.result(player,true,"已装备 "+source.getHoverName().getString());
    }
    public static List<ItemStack> combine(List<ItemStack> input,boolean sort){
        var output=new ArrayList<ItemStack>();
        for(var stack:input){if(stack.isEmpty())continue;var remaining=stack.copy();
            for(var existing:output){if(!ItemStack.isSameItemSameTags(existing,remaining))continue;int moved=Math.min(remaining.getCount(),Math.max(0,existing.getMaxStackSize()-existing.getCount()));existing.grow(moved);remaining.shrink(moved);if(remaining.isEmpty())break;}
            if(!remaining.isEmpty())output.add(remaining);
        }
        if(sort)output.sort(Comparator.comparing((ItemStack item)->net.minecraftforge.registries.ForgeRegistries.ITEMS.getKey(item.getItem()).toString()).thenComparing(item->item.hasTag()?item.getTag().toString():""));
        while(output.size()<input.size())output.add(ItemStack.EMPTY);return output;
    }
}
