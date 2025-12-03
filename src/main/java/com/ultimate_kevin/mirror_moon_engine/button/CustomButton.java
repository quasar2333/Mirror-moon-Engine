package com.ultimate_kevin.mirror_moon_engine.button;

import dev.isxander.yacl3.config.v2.api.SerialEntry;

/**
 * Represents a custom button that can be placed on the HUD.
 * Stores position, size, command to execute, and cooldown settings.
 */
public class CustomButton {
    
    @SerialEntry
    public String id;
    
    @SerialEntry
    public String displayName = "Button";
    
    @SerialEntry
    public int x = 100;  // X position on screen (scaled coordinates)
    
    @SerialEntry
    public int y = 100;  // Y position on screen (scaled coordinates)
    
    @SerialEntry
    public int size = 32;  // Size of the square button
    
    @SerialEntry
    public String command = "/say Hello";  // Command to execute (without leading /)
    
    @SerialEntry
    public int cooldownTicks = 20;  // Cooldown in game ticks (20 = 1 second)
    
    @SerialEntry
    public int color = 0x80FFFFFF;  // Button color (ARGB)
    
    @SerialEntry
    public int hoverColor = 0xA0FFFFFF;  // Button color when hovered
    
    @SerialEntry
    public int cooldownColor = 0x80FF0000;  // Button color when on cooldown
    
    @SerialEntry
    public String imagePath = "";  // Path to button image (relative to .minecraft or absolute)
    
    // Runtime state (not serialized)
    private transient long lastUsedTime = 0;
    private transient boolean isDragging = false;
    
    public CustomButton() {
        this.id = generateId();
    }
    
    public CustomButton(int x, int y) {
        this.id = generateId();
        this.x = x;
        this.y = y;
    }
    
    private static String generateId() {
        return "btn_" + System.currentTimeMillis() + "_" + (int)(Math.random() * 1000);
    }
    
    /**
     * Check if mouse is within this button's bounds
     */
    public boolean contains(int mouseX, int mouseY) {
        return mouseX >= x && mouseX < x + size && mouseY >= y && mouseY < y + size;
    }
    
    /**
     * Check if the button is on cooldown
     */
    public boolean isOnCooldown() {
        if (cooldownTicks <= 0) return false;
        long currentTime = System.currentTimeMillis();
        long cooldownMs = cooldownTicks * 50L; // 50ms per tick
        return (currentTime - lastUsedTime) < cooldownMs;
    }
    
    /**
     * Get remaining cooldown progress (0.0 to 1.0)
     */
    public float getCooldownProgress() {
        if (cooldownTicks <= 0) return 0;
        long currentTime = System.currentTimeMillis();
        long cooldownMs = cooldownTicks * 50L;
        long elapsed = currentTime - lastUsedTime;
        if (elapsed >= cooldownMs) return 0;
        return 1.0f - (float)elapsed / cooldownMs;
    }
    
    /**
     * Get remaining cooldown time in seconds (for display)
     */
    public float getRemainingCooldownSeconds() {
        if (cooldownTicks <= 0) return 0;
        long currentTime = System.currentTimeMillis();
        long cooldownMs = cooldownTicks * 50L;
        long elapsed = currentTime - lastUsedTime;
        if (elapsed >= cooldownMs) return 0;
        return (cooldownMs - elapsed) / 1000.0f;
    }
    
    /**
     * Mark the button as used (start cooldown)
     */
    public void markUsed() {
        lastUsedTime = System.currentTimeMillis();
    }
    
    /**
     * Get the command to execute (removes leading / if present)
     */
    public String getExecutableCommand() {
        if (command == null || command.isEmpty()) return null;
        return command.startsWith("/") ? command.substring(1) : command;
    }
    
    public boolean isDragging() {
        return isDragging;
    }
    
    public void setDragging(boolean dragging) {
        isDragging = dragging;
    }
    
    /**
     * Copy this button's data (for creating duplicates)
     */
    public CustomButton copy() {
        CustomButton copy = new CustomButton();
        copy.displayName = this.displayName + " (Copy)";
        copy.x = this.x + 20;
        copy.y = this.y + 20;
        copy.size = this.size;
        copy.command = this.command;
        copy.cooldownTicks = this.cooldownTicks;
        copy.color = this.color;
        copy.hoverColor = this.hoverColor;
        copy.cooldownColor = this.cooldownColor;
        copy.imagePath = this.imagePath;
        return copy;
    }
    
    /**
     * Check if this button has a valid image path set
     */
    public boolean hasImage() {
        return imagePath != null && !imagePath.isEmpty();
    }
}
