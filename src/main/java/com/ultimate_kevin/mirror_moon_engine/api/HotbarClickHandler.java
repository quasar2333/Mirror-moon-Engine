package com.ultimate_kevin.mirror_moon_engine.api;

import com.ultimate_kevin.mirror_moon_engine.config.Config;
import com.ultimate_kevin.mirror_moon_engine.mod.Mod;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.util.Window;

/**
 * Handles hotbar click detection and state management.
 * Separated from Mixin to avoid static method restrictions.
 */
public class HotbarClickHandler {
    
    private static int currentHoveredSlot = -1;
    private static boolean lastClickWasHotbar = false;
    
    /**
     * Get the currently hovered hotbar slot.
     * @return slot index (0-8) or -1 if not hovering over hotbar
     */
    public static int getCurrentHoveredSlot() {
        return currentHoveredSlot;
    }
    
    /**
     * Check if the last click was on the hotbar.
     */
    public static boolean wasLastClickOnHotbar() {
        return lastClickWasHotbar;
    }
    
    /**
     * Reset the hotbar click flag.
     */
    public static void resetHotbarClickFlag() {
        lastClickWasHotbar = false;
    }
    
    /**
     * Set the last click was on hotbar flag.
     */
    public static void setLastClickWasHotbar(boolean value) {
        lastClickWasHotbar = value;
    }
    
    /**
     * Update the hovered slot based on current mouse position.
     * Call this from mouse movement handler.
     */
    public static void updateHoveredSlot(double mouseX, double mouseY) {
        MinecraftClient client = MinecraftClient.getInstance();
        
        if (!Mod.enabled || !Config.GSON.instance().hotbarClick || 
            client.player == null || client.currentScreen != null) {
            currentHoveredSlot = -1;
            return;
        }
        
        currentHoveredSlot = calculateHoveredSlot(mouseX, mouseY);
    }
    
    /**
     * Calculate which hotbar slot the mouse is over.
     * @return slot index (0-8) or -1 if not over hotbar
     */
    public static int calculateHoveredSlot(double mouseX, double mouseY) {
        MinecraftClient client = MinecraftClient.getInstance();
        if (client.player == null) return -1;
        
        Window window = client.getWindow();
        int scaledWidth = window.getScaledWidth();
        int scaledHeight = window.getScaledHeight();
        
        // Convert raw mouse position to scaled GUI coordinates
        double scale = window.getScaleFactor();
        double guiX = mouseX / scale;
        double guiY = mouseY / scale;
        
        // Hotbar dimensions (vanilla values)
        int hotbarWidth = 182;  // Total hotbar texture width
        int slotSize = 20;      // Each slot is 20x20 pixels
        int hotbarHeight = 22;  // Hotbar height
        
        // Hotbar position (centered at bottom)
        int hotbarX = (scaledWidth - hotbarWidth) / 2;
        int hotbarY = scaledHeight - hotbarHeight;
        
        // Check if mouse is within hotbar bounds
        if (guiX >= hotbarX && guiX < hotbarX + hotbarWidth &&
            guiY >= hotbarY && guiY < hotbarY + hotbarHeight) {
            
            // Calculate which slot (0-8)
            // Account for 1 pixel border on left side
            int relativeX = (int)(guiX - hotbarX - 1);
            int slot = relativeX / slotSize;
            
            // Clamp to valid range
            if (slot >= 0 && slot <= 8) {
                return slot;
            }
        }
        
        return -1;
    }
}
