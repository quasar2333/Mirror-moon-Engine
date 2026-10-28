package com.ultimate_kevin.mirror_moon_engine.mixin;

import com.ultimate_kevin.mirror_moon_engine.ClientInit;
import com.ultimate_kevin.mirror_moon_engine.client.CharacterFacing;
import com.ultimate_kevin.mirror_moon_engine.client.ControlMode;
import com.ultimate_kevin.mirror_moon_engine.client.CursorTargeting;
import com.ultimate_kevin.mirror_moon_engine.client.TargetContextScreen;
import com.ultimate_kevin.mirror_moon_engine.client.TargetInteractions;
import com.ultimate_kevin.mirror_moon_engine.client.WorldMouseInput;
import com.ultimate_kevin.mirror_moon_engine.config.Config;
import com.ultimate_kevin.mirror_moon_engine.mod.Mod;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Options;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.HitResult;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Minecraft.class)
public abstract class MinecraftClientMixin {
    @Unique private ClientLevel mirrorMoonWorld;
    @Unique private HitResult mirrorMoon$clickTarget;
    @Unique private ControlMode mirrorMoon$controlMode;
    @Shadow private int rightClickDelay;
    @Shadow protected abstract void startUseItem();

    @Redirect(method = "runTick", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/screens/Screen;isPauseScreen()Z"))
    private boolean mirrorMoon$keepWorldRunningBehindWindows(net.minecraft.client.gui.screens.Screen screen) {
        return !com.ultimate_kevin.mirror_moon_engine.rpg.client.Jx3ScreenMovement.allows((Minecraft)(Object)this)
                && screen.isPauseScreen();
    }

    @Inject(method = "setWindowActive", at = @At("HEAD"))
    private void mirrorMoon$tipFocus(boolean active, CallbackInfo ci) {
        if (!active) {
            com.ultimate_kevin.mirror_moon_engine.rpg.client.Jx3ScreenCamera.cancel();
            com.ultimate_kevin.mirror_moon_engine.rpg.client.Jx3Tooltip.focusLost();
            com.ultimate_kevin.mirror_moon_engine.rpg.client.Jx3ScreenMovement.focusLost();
        }
    }

    @Inject(method = "setScreen", at = @At("HEAD"))
    private void mirrorMoon$clearWindowCamera(net.minecraft.client.gui.screens.Screen screen, CallbackInfo ci) {
        com.ultimate_kevin.mirror_moon_engine.rpg.client.Jx3ScreenCamera.cancel();
    }

    @Redirect(method="handleKeybinds",at=@At(value="FIELD",target="Lnet/minecraft/world/entity/player/Inventory;selected:I",opcode=org.objectweb.asm.Opcodes.PUTFIELD))
    private void mirrorMoon$keepRpgEquipment(net.minecraft.world.entity.player.Inventory inventory,int index) {
        if (!com.ultimate_kevin.mirror_moon_engine.rpg.client.RpgClient.originalBackpackActive()) inventory.selected=index;
    }

    @Inject(method = "tick", at = @At("HEAD"))
    private void updateCameraMode(CallbackInfo ci) {
        Minecraft client = (Minecraft) (Object) this;
        com.ultimate_kevin.mirror_moon_engine.rpg.client.Jx3Tooltip.checkContext();
        if (mirrorMoonWorld != client.level) {
            Mod.reset(client);
            mirrorMoonWorld = client.level;
            if (client.level != null && Config.GSON.instance().onStartup) {
                Mod.setEnabled(client, true);
            }
        }
        if (client.player == null || client.level == null) {
            return;
        }
        if (client.screen == null && client.isWindowActive()) {
            while (ClientInit.toggleBinding.consumeClick()) {
                if (!Config.GSON.instance().force) {
                    Mod.setEnabled(client, !Mod.enabled);
                }
            }
            if (Config.GSON.instance().force) {
                Mod.setEnabled(client, true);
            }
        }
        while (ClientInit.controlModeBinding.consumeClick()) {
            if (Mod.canInteract(client)) {
                Config config = Config.GSON.instance();
                config.controlMode = config.controls().next();
                Config.GSON.save();
            }
        }
        ControlMode mode = Config.GSON.instance().controls();
        if (mirrorMoon$controlMode != mode) {
            if (mirrorMoon$controlMode != null && Mod.isCameraActive(client)) {
                Mod.onControlModeChanged(client);
            }
            mirrorMoon$controlMode = mode;
        }
        if (!Mod.canInteract(client)) {
            Mod.crosshairTarget = null;
            Mod.hoveredTarget = null;
            ClientInit.moveCameraBinding.setDown(false);
            while (ClientInit.lockOn.consumeClick()) { }
            while (ClientInit.cancelLock.consumeClick()) { }
            ClientInit.primaryActionBinding.setDown(false);
            while (ClientInit.primaryActionBinding.consumeClick()) { }
            Mod.primaryAction.end();
            WorldMouseInput.reset();
            ClientInit.useActionBinding.setDown(false);
            while (ClientInit.useActionBinding.consumeClick()) { }
        } else if (!ClientInit.primaryActionBinding.isDown()) {
            Mod.primaryAction.end();
        }
        if (!Mod.isCameraActive(client)) {
            Mod.lockOnTarget = null;
        }
        Entity locked = Mod.lockOnTarget;
        if (locked != null && (!locked.isAlive() || locked.isRemoved() || locked.level() != client.level
                || locked.isSpectator() || locked.isInvisibleTo(client.player)
                || client.player.distanceToSqr(locked) > CursorTargeting.LOCK_RANGE * CursorTargeting.LOCK_RANGE)) {
            Mod.lockOnTarget = null;
        }
    }

    @Inject(method = "handleKeybinds", at = @At("HEAD"), cancellable = true)
    private void prepareSingleTarget(CallbackInfo ci) {
        Minecraft client = (Minecraft) (Object) this;
        if(com.ultimate_kevin.mirror_moon_engine.rpg.client.RpgHud.shown()
                &&com.ultimate_kevin.mirror_moon_engine.rpg.client.Jx3UiSkin.hudReady()) {
            for(var binding:client.options.keyHotbarSlots)while(binding.consumeClick()){}
        }
        if (!Mod.enabled || client.player == null) {
            return;
        }
        CursorTargeting.update(client, 1.0F);
        if (!Mod.canInteract(client)) {
            return;
        }
        WorldMouseInput.Click click;
        while ((click = WorldMouseInput.pollClick()) != null) {
            if (Mod.isCameraControlHeld()) {
                continue;
            }
            Entity target = WorldMouseInput.selectableTarget(client, click.hit());
            switch (click.action()) {
                case SELECT -> Mod.lockOnTarget = target;
                case CONTEXT -> {
                    if (target != null) {
                        com.ultimate_kevin.mirror_moon_engine.client.TargetContextOverlay.show(target);
                        ci.cancel();
                        return;
                    }
                    // Empty space never consumes a held item. Short block clicks retain native use.
                    if (click.hit() != null && click.hit().getType() == HitResult.Type.BLOCK
                            && rightClickDelay == 0 && !client.player.isUsingItem()) {
                        mirrorMoon$clickTarget = click.hit();
                        try {
                            startUseItem();
                        } finally {
                            mirrorMoon$clickTarget = null;
                        }
                        if (client.screen != null) {
                            ci.cancel();
                            return;
                        }
                    }
                }
                case INTERACT -> {
                    if (rightClickDelay == 0) {
                        rightClickDelay = 4;
                        TargetInteractions.interact(client, click.hit());
                        if (client.screen != null) {
                            ci.cancel();
                            return;
                        }
                    }
                }
            }
        }
        // Keyboard alternatives still select; physical mouse clicks arrive only after release.
        while (client.options.keyAttack.consumeClick()) {
            if (!Mod.isCameraControlHeld()) {
                Mod.lockOnTarget = selectableTarget(client);
            }
        }
        while (ClientInit.lockOn.consumeClick()) {
            Entity hovered = selectableTarget(client);
            if (hovered != null && !Mod.isCameraControlHeld()) {
                Mod.lockOnTarget = hovered == Mod.lockOnTarget ? null : hovered;
            }
        }
        while (ClientInit.cancelLock.consumeClick()) {
            Mod.lockOnTarget = null;
        }
        while (client.options.keyUse.consumeClick()) { }

    }

    @Unique
    private static Entity selectableTarget(Minecraft client) {
        return WorldMouseInput.selectableTarget(client, Mod.hoveredTarget);
    }

    @Redirect(method = "handleKeybinds", at = @At(value = "FIELD",
            target = "Lnet/minecraft/client/Options;keyAttack:Lnet/minecraft/client/KeyMapping;"))
    private KeyMapping routePrimaryAction(Options options) {
        return Mod.isCameraActive((Minecraft) (Object) this) ? ClientInit.primaryActionBinding : options.keyAttack;
    }

    @Redirect(method = "handleKeybinds", at = @At(value = "FIELD",
            target = "Lnet/minecraft/client/Options;keyUse:Lnet/minecraft/client/KeyMapping;"))
    private KeyMapping routeUseAction(Options options) {
        return Mod.isCameraActive((Minecraft) (Object) this) ? ClientInit.useActionBinding : options.keyUse;
    }

    @Redirect(method = "handleKeybinds", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/KeyMapping;consumeClick()Z", ordinal = 0))
    private boolean exitOnPerspectivePress(KeyMapping binding) {
        boolean pressed = binding.consumeClick();
        Minecraft client = (Minecraft) (Object) this;
        if (pressed && Mod.enabled) {
            if (Config.GSON.instance().force) {
                return false;
            }
            Mod.setEnabled(client, false);
            client.gameRenderer.pick(1.0F);
        }
        return pressed;
    }

    // Vanilla owns press/repeat/hold/cooldown logic. Only supply its one validated target.
    @Inject(method = "startAttack", at = @At("HEAD"), cancellable = true)
    private void targetAttack(CallbackInfoReturnable<Boolean> cir) {
        Minecraft client = (Minecraft) (Object) this;
        if (Mod.isCameraActive(client)) {
            CursorTargeting.update(client, 1.0F);
            Mod.primaryAction.begin(Mod.lockOnTarget);
            CursorTargeting.preparePrimaryAction(client);
            if (!Mod.canInteract(client) || Mod.isCameraControlHeld()) {
                Mod.primaryAction.end();
                cir.setReturnValue(false);
            } else if (Mod.primaryAction.target() != null && !CursorTargeting.isFacing(client,
                    Mod.primaryAction.target().getBoundingBox().getCenter())) {
                client.player.displayClientMessage(Component.translatable("mirror_moon_engine.action.faceTarget"), true);
                cir.setReturnValue(false);
            } else if (Mod.primaryAction.target() != null) {
                CharacterFacing.faceAction(client.player, Mod.primaryAction.target().getBoundingBox().getCenter());
            } else if (client.hitResult != null) {
                CharacterFacing.faceAction(client.player, client.hitResult.getLocation());
            }
        }
    }

    @Inject(method = "startUseItem", at = @At("HEAD"), cancellable = true)
    private void targetUse(CallbackInfo ci) {
        Minecraft client = (Minecraft) (Object) this;
        if (Mod.isCameraActive(client)) {
            CursorTargeting.update(client, 1.0F);
            if (!Mod.canInteract(client) || Mod.isCameraControlHeld()) {
                ci.cancel();
            } else if (mirrorMoon$clickTarget != null) {
                client.hitResult = CursorTargeting.actionHit(client, mirrorMoon$clickTarget);
                client.crosshairPickEntity = null;
                if (client.hitResult.getType() == HitResult.Type.MISS) {
                    ci.cancel();
                } else {
                    CharacterFacing.faceAction(client.player, client.hitResult.getLocation());
                }
            } else if (Mod.crosshairTarget != null) {
                CharacterFacing.faceAction(client.player, Mod.crosshairTarget.getLocation());
            }
        }
    }

    @Inject(method = "continueAttack", at = @At("HEAD"))
    private void targetMining(boolean breaking, CallbackInfo ci) {
        Minecraft client = (Minecraft) (Object) this;
        if (Mod.isCameraActive(client)) {
            CursorTargeting.update(client, 1.0F);
            CursorTargeting.preparePrimaryAction(client);
            if (!ClientInit.primaryActionBinding.isDown()) {
                Mod.primaryAction.end();
            } else if (breaking && Mod.primaryAction.canMine() && client.hitResult != null
                    && !Mod.isCameraControlHeld()) {
                CharacterFacing.faceAction(client.player, client.hitResult.getLocation());
            }
        }
    }

    @Inject(method = "shouldEntityAppearGlowing", at = @At("HEAD"), cancellable = true)
    private void outlineTarget(Entity entity, CallbackInfoReturnable<Boolean> cir) {
        Minecraft client = (Minecraft) (Object) this;
        // The original selection bitmap replaces our former forced white outline.
        // Vanilla glow effects still use Minecraft's normal result below.
        if (com.ultimate_kevin.mirror_moon_engine.rpg.client.Jx3TargetMarkers.ready()) return;
        if (Mod.canInteract(client) && WorldMouseInput.isSelectable(client, entity)
                && (entity == Mod.lockOnTarget || (Mod.hoveredTarget != null
                && entity == Mod.hoveredTarget.getEntity()))) {
            cir.setReturnValue(true);
        }
    }
}
