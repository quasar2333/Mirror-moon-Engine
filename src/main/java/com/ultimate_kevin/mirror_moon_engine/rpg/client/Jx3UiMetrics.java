package com.ultimate_kevin.mirror_moon_engine.rpg.client;

import com.ultimate_kevin.mirror_moon_engine.rpg.model.Jx3Viewport;
import net.minecraft.client.Minecraft;
import org.lwjgl.glfw.GLFW;
import org.lwjgl.system.MemoryStack;

/** Rendering and native pointer conversion share GUI and high-density display factors. */
public final class Jx3UiMetrics {
    private Jx3UiMetrics() {}
    public static Jx3Viewport viewport(int width, int height, double uiScale) {
        var window = Minecraft.getInstance().getWindow();
        return Jx3Viewport.of(width, height, uiScale, window.getGuiScale(), displayPixelScale());
    }
    public static double displayPixelScale() {
        var window = Minecraft.getInstance().getWindow();
        try (var stack = MemoryStack.stackPush()) {
            var x = stack.mallocFloat(1);
            var y = stack.mallocFloat(1);
            GLFW.glfwGetWindowContentScale(window.getWindow(), x, y);
            double scale = Math.max(x.get(0), y.get(0));
            if (Double.isFinite(scale) && scale > 0) return scale;
        }
        // GLFW cursor coordinates use window units; getWidth/getHeight are framebuffer pixels.
        // Ignore a minimized zero-sized surface until GLFW supplies usable dimensions again.
        if (window.getScreenWidth() <= 0 || window.getScreenHeight() <= 0
                || window.getWidth() <= 0 || window.getHeight() <= 0) return 1;
        return window.getWidth() / (double) window.getScreenWidth();
    }
}
