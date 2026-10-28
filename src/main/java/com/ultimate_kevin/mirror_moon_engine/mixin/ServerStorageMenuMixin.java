package com.ultimate_kevin.mirror_moon_engine.mixin;

import com.ultimate_kevin.mirror_moon_engine.rpg.network.RpgNetwork;
import com.ultimate_kevin.mirror_moon_engine.rpg.runtime.RpgContainerMenu;
import com.ultimate_kevin.mirror_moon_engine.rpg.runtime.RpgServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.inventory.DispenserMenu;
import net.minecraft.world.inventory.HopperMenu;
import net.minecraft.world.inventory.ShulkerBoxMenu;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Replace the constructed storage menu before any opening packet is sent. */
@Mixin(ServerPlayer.class)
public abstract class ServerStorageMenuMixin {
    @Redirect(method="openMenu",at=@At(value="INVOKE",target="Lnet/minecraft/world/MenuProvider;createMenu(ILnet/minecraft/world/entity/player/Inventory;Lnet/minecraft/world/entity/player/Player;)Lnet/minecraft/world/inventory/AbstractContainerMenu;"))
    private AbstractContainerMenu mirrorMoon$storage(MenuProvider provider,int id,Inventory inventory,Player player) {
        var original=provider.createMenu(id,inventory,player);
        if (!(player instanceof ServerPlayer serverPlayer) || !RpgNetwork.available(serverPlayer) || player.isSpectator()) return original;
        if (original instanceof net.minecraft.world.inventory.CraftingMenu) {
            var runtime = RpgServer.get(serverPlayer.server);
            return new com.ultimate_kevin.mirror_moon_engine.rpg.runtime.RpgCraftingMenu(
                    id, inventory, runtime.bags.initialize(serverPlayer), original);
        }
        if(original instanceof net.minecraft.world.inventory.MerchantMenu merchant
                &&((MerchantMenuAccessor)merchant).mirrorMoon$trader() instanceof net.minecraft.world.entity.LivingEntity npc){
            var runtime=RpgServer.get(serverPlayer.server);
            return new com.ultimate_kevin.mirror_moon_engine.rpg.runtime.RpgShopMenu(id,inventory,runtime.bags.initialize(serverPlayer),merchant,npc,runtime);
        }
        Container external=original instanceof ChestMenu chest?chest.getContainer():
                (original instanceof DispenserMenu || original instanceof HopperMenu || original instanceof ShulkerBoxMenu)
                        ?original.slots.get(0).container:null;
        if(external==null||external.getContainerSize()<1||external.getContainerSize()>RpgContainerMenu.MAX_EXTERNAL)return original;
        var runtime=RpgServer.get(serverPlayer.server);
        if(external==player.getEnderChestInventory())return new com.ultimate_kevin.mirror_moon_engine.rpg.runtime.RpgBankMenu(
                id,inventory,runtime.bags.initialize(serverPlayer),runtime.banks.initialize(serverPlayer),original);
        return new RpgContainerMenu(id,inventory,original,external,runtime.bags.initialize(serverPlayer));
    }
    @Inject(method="openMenu",at=@At("RETURN"))
    private void mirrorMoon$shopSnapshot(MenuProvider provider,CallbackInfoReturnable<java.util.OptionalInt> result){
        var player=(ServerPlayer)(Object)this;
        if(result.getReturnValue().isPresent()&&player.containerMenu instanceof com.ultimate_kevin.mirror_moon_engine.rpg.runtime.RpgShopMenu shop)shop.sendSnapshot(player);
    }
}
