package com.ultimate_kevin.mirror_moon_engine.api;

import com.ultimate_kevin.mirror_moon_engine.mod.Mod;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;
import org.joml.Matrix4f;

/** Shared projection dimensions for rendering, frustum culling, and cursor picking. */
public final class Ortho {
    private Ortho() {
    }

    public static float getHalfHeight() {
        return Mth.clamp(Mod.zoom, 0.5F, 5.0F) * 2.0F;
    }

    public static float getHalfWidth() {
        var window = Minecraft.getInstance().getWindow();
        return getHalfHeight() * Math.max(1, window.getWidth())
                / Math.max(1, window.getHeight());
    }

    public static Matrix4f createProjectionMatrix() {
        float halfWidth = getHalfWidth();
        float halfHeight = getHalfHeight();
        return new Matrix4f().setOrtho(-halfWidth, halfWidth, -halfHeight, halfHeight, 0.05F, 1000.0F);
    }
}
