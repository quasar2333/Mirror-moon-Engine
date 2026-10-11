package com.ultimate_kevin.mirror_moon_engine.mixin;

import com.ultimate_kevin.mirror_moon_engine.client.CursorTargeting;
import com.ultimate_kevin.mirror_moon_engine.config.Config;
import com.ultimate_kevin.mirror_moon_engine.mod.Mod;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Camera.class)
public abstract class CameraMixin {
    @Shadow private Vec3 position;
    @Shadow protected abstract void setPosition(Vec3 position);

    @Unique private Vec3 mirrorMoon$smoothedFocus;
    @Unique private Entity mirrorMoon$focusedEntity;
    @Unique private BlockGetter mirrorMoon$area;
    @Unique private long mirrorMoon$lastFrameNanos;

    @ModifyArg(method = "setup", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/Camera;setRotation(FF)V", ordinal = 0), index = 0)
    private float mirrorMoon$rotateYaw(float yaw) {
        return Mod.isCameraActive(Minecraft.getInstance()) ? Mod.yaw : yaw;
    }

    @ModifyArg(method = "setup", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/Camera;setRotation(FF)V", ordinal = 0), index = 1)
    private float mirrorMoon$rotatePitch(float pitch) {
        return Mod.isCameraActive(Minecraft.getInstance()) ? Mod.pitch : pitch;
    }

    @ModifyArg(method = "setup", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/Camera;getMaxZoom(D)D"), index = 0)
    private double mirrorMoon$zoomDistance(double distance) {
        // Keep vanilla's collision checks, including its corner rays.
        return Mod.isCameraActive(Minecraft.getInstance())
                ? distance * Config.GSON.instance().cameraDistanceScale() * Mth.clamp(Mod.zoom, 0.5F, 5.0F)
                : distance;
    }

    @Inject(method = "setup", at = @At("HEAD"))
    private void mirrorMoon$resetFollow(BlockGetter area, Entity focusedEntity, boolean thirdPerson,
                                       boolean inverseView, float tickDelta, CallbackInfo ci) {
        if (!Mod.isCameraActive(Minecraft.getInstance()) || !thirdPerson || !Config.GSON.instance().dynamicCamera
                || area != mirrorMoon$area || focusedEntity != mirrorMoon$focusedEntity) {
            mirrorMoon$smoothedFocus = null;
            mirrorMoon$lastFrameNanos = 0L;
        }
        mirrorMoon$area = area;
        mirrorMoon$focusedEntity = focusedEntity;
    }

    @Inject(method = "setup", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/Camera;getMaxZoom(D)D"))
    private void mirrorMoon$smoothFollow(BlockGetter area, Entity focusedEntity, boolean thirdPerson,
                                        boolean inverseView, float tickDelta, CallbackInfo ci) {
        if (!Mod.isCameraActive(Minecraft.getInstance()) || !Config.GSON.instance().dynamicCamera) {
            return;
        }

        long now = System.nanoTime();
        if (mirrorMoon$smoothedFocus == null || mirrorMoon$smoothedFocus.distanceToSqr(position) > 16.0) {
            mirrorMoon$smoothedFocus = position;
        } else if (!Minecraft.getInstance().isPaused()) {
            double seconds = Mth.clamp((now - mirrorMoon$lastFrameNanos) / 1_000_000_000.0, 0.0, 0.1);
            double alpha = -Math.expm1(-6.0 * Config.GSON.instance().cameraFollowSpeed() * seconds);
            mirrorMoon$smoothedFocus = mirrorMoon$smoothedFocus.lerp(position, alpha);

            // A lagging focus must not drift through a wall before the vanilla camera raycast.
            if (area.clip(new ClipContext(position, mirrorMoon$smoothedFocus,
                    ClipContext.Block.VISUAL, ClipContext.Fluid.NONE, focusedEntity))
                    .getType() != HitResult.Type.MISS) {
                mirrorMoon$smoothedFocus = position;
            }
        }
        mirrorMoon$lastFrameNanos = now;
        setPosition(mirrorMoon$smoothedFocus);
    }

    @Inject(method = "setup", at = @At("TAIL"))
    private void mirrorMoon$refreshCursor(BlockGetter area, Entity focusedEntity, boolean thirdPerson,
                                         boolean inverseView, float tickDelta, CallbackInfo ci) {
        // Vanilla updates its target before moving the camera; refresh against the rendered view.
        if (Mod.isCameraActive(Minecraft.getInstance())) {
            CursorTargeting.update(Minecraft.getInstance(), tickDelta);
        }
    }
}
