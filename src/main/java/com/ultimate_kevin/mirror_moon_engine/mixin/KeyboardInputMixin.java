package com.ultimate_kevin.mirror_moon_engine.mixin;

import com.ultimate_kevin.mirror_moon_engine.config.Config;
import com.ultimate_kevin.mirror_moon_engine.ClientInit;
import com.ultimate_kevin.mirror_moon_engine.client.CharacterFacing;
import com.ultimate_kevin.mirror_moon_engine.client.ControlMode;
import com.ultimate_kevin.mirror_moon_engine.client.MovementReference;
import com.ultimate_kevin.mirror_moon_engine.client.WorldMouseInput;
import com.ultimate_kevin.mirror_moon_engine.mod.Mod;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.Input;
import net.minecraft.client.player.KeyboardInput;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(KeyboardInput.class)
public abstract class KeyboardInputMixin extends Input {
    @Inject(method = "tick", at = @At("HEAD"))
    private void mirrorMoon$windowMovement(boolean slowDown, float slowDownFactor, CallbackInfo ci) {
        com.ultimate_kevin.mirror_moon_engine.rpg.client.Jx3ScreenMovement.update();
    }
    @Inject(method = "tick", at = @At("TAIL"))
    private void mirrorMoon$movementAndFacing(boolean slowDown, float slowDownFactor, CallbackInfo ci) {
        Minecraft client = Minecraft.getInstance();
        if(com.ultimate_kevin.mirror_moon_engine.rpg.client.LightfootClient.pollShift())shiftKeyDown=false;
        if (client.player == null || !Mod.isCameraActive(client)
                || !(Mod.canInteract(client) || com.ultimate_kevin.mirror_moon_engine.rpg.client.Jx3ScreenMovement.allows(client))) {
            return;
        }

        if(com.ultimate_kevin.mirror_moon_engine.rpg.client.ClientTravel.ownsFacing(client.player))return;
        // Update after vanilla snapshots prevYaw and before travel/sendMovementPackets.
        // Mouse callbacks only move the camera; a single tick owns character rotation.
        if (Config.GSON.instance().controls() == ControlMode.TRADITIONAL) {
            Float steeringTarget = WorldMouseInput.steeringTarget(client.player.getYRot());
            if(com.ultimate_kevin.mirror_moon_engine.rpg.client.Jx3ScreenCamera.steering())steeringTarget=Mod.yaw;
            if (steeringTarget != null) {
                CharacterFacing.faceCamera(client.player, steeringTarget);
            }
            return; // Vanilla's local WASD gives strafing and backpedalling, with no movement turn.
        }
        int sidewaysInput = (left ? 1 : 0) - (right ? 1 : 0);
        int forwardInput = (up ? 1 : 0) - (down ? 1 : 0);
        // Camera rotation alone cannot turn an idle joystick character. With movement input,
        // the camera defines travel direction continuously, including while dragging.
        float movementYaw = Mod.yaw;
        boolean using = ClientInit.useActionBinding.isDown() || client.player.isUsingItem();
        if (!Mod.isCameraControlHeld() && using && Mod.crosshairTarget != null) {
            CharacterFacing.faceAction(client.player, Mod.crosshairTarget.getLocation());
        } else if (!Mod.isCameraControlHeld() && ClientInit.primaryActionBinding.isDown()
                && Mod.primaryAction.target() != null && Mod.primaryAction.target().isAlive()) {
            CharacterFacing.faceAction(client.player, Mod.primaryAction.target().getBoundingBox().getCenter());
        } else {
            CharacterFacing.faceMovement(client.player, movementYaw, sidewaysInput, forwardInput);
        }

        // Physics uses the current player yaw, not the interpolated render yaw.
        MovementReference.Input input = MovementReference.toPlayerInput(movementYaw,
                client.player.getYRot(), leftImpulse, forwardImpulse);
        leftImpulse = input.sideways();
        forwardImpulse = input.forward();
    }
}
