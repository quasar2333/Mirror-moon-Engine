package com.ultimate_kevin.mirror_moon_engine.client;

import com.ultimate_kevin.mirror_moon_engine.mod.Mod;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;

/** A menu interaction uses vanilla entity hooks without falling through to shooting/using an item. */
public final class TargetInteractions {
    private TargetInteractions() {}

    public static void interact(Minecraft client, HitResult requested) {
        if (!Mod.canInteract(client) || Mod.isCameraControlHeld() || client.gameMode == null
                || client.player.isUsingItem() || client.gameMode.isDestroying()) {
            return;
        }
        HitResult checked = CursorTargeting.interactionHit(client, requested);
        if (!(checked instanceof EntityHitResult hit)
                || !client.level.getWorldBorder().isWithinBounds(hit.getEntity().blockPosition())) {
            client.player.displayClientMessage(Component.translatable("mirror_moon_engine.context.unreachable"), true);
            return;
        }
        CharacterFacing.faceAction(client.player, hit.getLocation());
        for (InteractionHand hand : InteractionHand.values()) {
            if (!client.player.getItemInHand(hand).isItemEnabled(client.level.enabledFeatures())) {
                return;
            }
            InteractionResult result = client.gameMode.interactAt(client.player, hit.getEntity(), hit, hand);
            if (!result.consumesAction()) {
                result = client.gameMode.interact(client.player, hit.getEntity(), hand);
            }
            if (result.consumesAction()) {
                if (result.shouldSwing()) {
                    client.player.swing(hand);
                }
                return;
            }
            if (result == InteractionResult.FAIL) {
                return;
            }
        }
        client.player.displayClientMessage(Component.translatable("mirror_moon_engine.context.noInteraction"), true);
    }
}
