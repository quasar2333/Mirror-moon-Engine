package com.ultimate_kevin.mirror_moon_engine.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import com.ultimate_kevin.mirror_moon_engine.api.Ortho;
import com.ultimate_kevin.mirror_moon_engine.client.CursorTargeting;
import com.ultimate_kevin.mirror_moon_engine.config.Config;
import com.ultimate_kevin.mirror_moon_engine.mod.Mod;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.util.Mth;
import org.joml.Matrix4f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(GameRenderer.class)
public abstract class GameRendererMixin {
    @Redirect(method = "renderLevel", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/util/Mth;lerp(FFF)F"))
    private float mirrorMoon$stableNauseaProjection(float delta, float previous, float current) {
        // Screen warping would move geometry away from the world position under the cursor.
        return Mod.isCameraActive(Minecraft.getInstance()) ? 0.0F : Mth.lerp(delta, previous, current);
    }

    @Inject(method = {"bobView", "bobHurt"}, at = @At("HEAD"), cancellable = true)
    private void mirrorMoon$stableCursorProjection(PoseStack matrices, float tickDelta, CallbackInfo ci) {
        if (Mod.isCameraActive(Minecraft.getInstance())) {
            ci.cancel();
        }
    }

    // Camera.setup updates selection against the final rendered view. The input loop
    // separately revalidates real actions; picking against last frame's camera duplicated work.

    @Inject(method = "getFov", at = @At("RETURN"), cancellable = true)
    private void mirrorMoon$cameraFov(Camera camera, float tickDelta, boolean changingFov,
                                     CallbackInfoReturnable<Double> cir) {
        if (Mod.isCameraActive(Minecraft.getInstance())) {
            // Adjust this camera only; querying a setting must never schedule terrain rebuilds.
            cir.setReturnValue(90.0 - 9.0 * Mth.clamp(Mod.zoom, 0.5F, 5.0F));
        }
    }

    @Inject(method = "getProjectionMatrix", at = @At("HEAD"), cancellable = true)
    private void mirrorMoon$orthographicProjection(double fov, CallbackInfoReturnable<Matrix4f> cir) {
        if (Mod.isCameraActive(Minecraft.getInstance()) && Config.GSON.instance().ortho) {
            cir.setReturnValue(Ortho.createProjectionMatrix());
        }
    }
}
