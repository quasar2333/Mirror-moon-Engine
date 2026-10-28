package com.ultimate_kevin.mirror_moon_engine.client;

import com.ultimate_kevin.mirror_moon_engine.mod.Mod;
import com.ultimate_kevin.mirror_moon_engine.config.Config;
import java.util.ArrayDeque;
import java.util.Queue;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;

/** Collects world gestures; clicks are dispatched by the game input loop after release. */
public final class WorldMouseInput {
    public enum Action { SELECT, CONTEXT, INTERACT }
    public record Click(Action action, HitResult hit) {}

    private static final MouseGestures GESTURES = new MouseGestures();
    private static final Queue<Click> CLICKS = new ArrayDeque<>();
    private static Float steeringTarget;

    private WorldMouseInput() {}

    public static void button(Minecraft client, int button, boolean pressed) {
        if (com.ultimate_kevin.mirror_moon_engine.rpg.client.Jx3Tooltip.worldButton(client, button, pressed)) return;
        if(pressed?com.ultimate_kevin.mirror_moon_engine.rpg.client.Jx3ActionBarDragging.press(client,button):com.ultimate_kevin.mirror_moon_engine.rpg.client.Jx3ActionBarDragging.release(client,button))return;
        if(pressed?com.ultimate_kevin.mirror_moon_engine.rpg.client.HudDragging.press(client,button):com.ultimate_kevin.mirror_moon_engine.rpg.client.HudDragging.release(client,button))return;
        long now = Util.getMillis();
        if (pressed) {
            GESTURES.press(button, client.mouseHandler.xpos(), client.mouseHandler.ypos(), now);
            if (Mod.isMiddleCameraHeld()) {
                GESTURES.cancelClicks();
            }
        } else if (GESTURES.release(button, client.mouseHandler.xpos(), client.mouseHandler.ypos(), now)
                && !Mod.isMiddleCameraHeld()) {
            CursorTargeting.update(client, 1.0F);
            if(TargetContextOverlay.click(client,button)||com.ultimate_kevin.mirror_moon_engine.rpg.client.RpgHud.click(client,button)
                    ||com.ultimate_kevin.mirror_moon_engine.rpg.client.Jx3WorldMarkUi.worldClick(button)
                    ||com.ultimate_kevin.mirror_moon_engine.rpg.client.RpgClient.worldClick(button,Mod.crosshairTarget)) {
                cameraMoved();return;
            }
            CLICKS.add(new Click(button == MouseGestures.LEFT ? Action.SELECT : Action.CONTEXT,
                    Mod.hoveredTarget != null ? Mod.hoveredTarget : Mod.crosshairTarget));
        }
        cameraMoved();
    }

    public static void move(double x, double y) {
        if(com.ultimate_kevin.mirror_moon_engine.rpg.client.Jx3ActionBarDragging.move(x,y))return;
        if(com.ultimate_kevin.mirror_moon_engine.rpg.client.HudDragging.move(x,y))return;
        GESTURES.move(x, y, Util.getMillis());
        cameraMoved();
    }

    public static void advanceTime() {
        com.ultimate_kevin.mirror_moon_engine.rpg.client.Jx3ActionBarDragging.checkContext();
        com.ultimate_kevin.mirror_moon_engine.rpg.client.HudDragging.checkContext();
        GESTURES.advanceTime(Util.getMillis());
        if (Mod.isMiddleCameraHeld()) {
            GESTURES.cancelClicks();
        }
        cameraMoved();
    }

    public static void cameraMoved() {
        if (isSteering()) {
            steeringTarget = Mod.yaw;
        }
    }

    public static Float steeringTarget(float playerYaw) {
        if (!isSteering() && steeringTarget != null
                && Math.abs(Mth.wrapDegrees(steeringTarget - playerYaw)) < 0.05F) {
            steeringTarget = null;
        }
        return steeringTarget;
    }

    public static boolean isDragging() {
        return GESTURES.isDragging();
    }

    public static boolean isSteering() {
        return Config.GSON.instance().controls().steersWithCamera(GESTURES.isDragging(MouseGestures.RIGHT));
    }

    public static Click pollClick() {
        return CLICKS.poll();
    }

    public static void requestInteraction(Entity target) {
        CLICKS.add(new Click(Action.INTERACT, new EntityHitResult(target, target.getBoundingBox().getCenter())));
    }

    public static void requestContext(Entity target) {
        CLICKS.add(new Click(Action.CONTEXT, new EntityHitResult(target, target.getBoundingBox().getCenter())));
    }

    public static Entity selectableTarget(Minecraft client, HitResult result) {
        return result instanceof EntityHitResult hit && isSelectable(client, hit.getEntity()) ? hit.getEntity() : null;
    }

    public static boolean isSelectable(Minecraft client, Entity entity) {
        return entity instanceof LivingEntity && client.player != null && entity != client.player
                && entity.isAlive() && !entity.isRemoved() && entity.isPickable()
                && entity.level() == client.level && !entity.isSpectator() && !entity.isInvisibleTo(client.player)
                && TargetingMath.withinReach(client.player.distanceToSqr(entity), CursorTargeting.LOCK_RANGE);
    }

    public static void reset() {
        com.ultimate_kevin.mirror_moon_engine.rpg.client.Jx3ActionBarDragging.cancel();
        var mc = Minecraft.getInstance();
        // This also runs every frame behind a Screen. A movable JX3 window owns its
        // popup independently of world gestures, so clearing gestures must not dismiss it.
        if (mc.screen == null || !mc.isWindowActive() || mc.isPaused() || !Mod.isCameraActive(mc)
                || !com.ultimate_kevin.mirror_moon_engine.rpg.client.Jx3ScreenMovement.allows(mc)) {
            TargetContextOverlay.close();
        }
        com.ultimate_kevin.mirror_moon_engine.rpg.client.HudDragging.cancel();
        GESTURES.reset();
        CLICKS.clear();
        steeringTarget = null;
    }
}
