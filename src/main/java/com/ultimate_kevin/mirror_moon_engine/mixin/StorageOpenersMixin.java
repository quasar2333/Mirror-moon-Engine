package com.ultimate_kevin.mirror_moon_engine.mixin;

import com.ultimate_kevin.mirror_moon_engine.rpg.runtime.RpgContainerMenu;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/** Let native chest/barrel opener checks see the original menu behind the UI. */
@Mixin(targets={"net.minecraft.world.level.block.entity.ChestBlockEntity$1",
        "net.minecraft.world.level.block.entity.BarrelBlockEntity$1"})
public abstract class StorageOpenersMixin {
    @Redirect(method="isOwnContainer",at=@At(value="FIELD",target="Lnet/minecraft/world/entity/player/Player;containerMenu:Lnet/minecraft/world/inventory/AbstractContainerMenu;"))
    private AbstractContainerMenu mirrorMoon$originalStorage(Player player) {
        return player.containerMenu instanceof RpgContainerMenu storage?storage.originalMenu():player.containerMenu;
    }
}
