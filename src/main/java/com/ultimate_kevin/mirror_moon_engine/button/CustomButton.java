package com.ultimate_kevin.mirror_moon_engine.button;

import dev.isxander.yacl3.config.v2.api.SerialEntry;
import org.lwjgl.glfw.GLFW;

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
    public String skillId = "";  // Skill binding for skill-mode buttons
    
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
    
    @SerialEntry
    public int keyCode = GLFW.GLFW_KEY_UNKNOWN;  // Bound key code (-1 = none)
    
    // Runtime state (not serialized)
    private transient long lastUsedTime = 0;
    private transient boolean isDragging = false;
    private transient boolean skillUnlocked = true;
    private transient boolean skillGcdReady = true;
    private transient boolean skillOnCooldown = false;
    private transient float skillCooldownProgress = 0.0f;
    private transient float skillCooldownSeconds = 0.0f;
    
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
        if (isSkillButton()) {
            return skillOnCooldown;
        }
        if (cooldownTicks <= 0) return false;
        long currentTime = System.currentTimeMillis();
        long cooldownMs = cooldownTicks * 50L; // 50ms per tick
        return (currentTime - lastUsedTime) < cooldownMs;
    }
    
    /**
     * Get remaining cooldown progress (0.0 to 1.0)
     */
    public float getCooldownProgress() {
        if (isSkillButton()) {
            return skillOnCooldown ? skillCooldownProgress : 0.0f;
        }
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
        if (isSkillButton()) {
            return skillOnCooldown ? skillCooldownSeconds : 0.0f;
        }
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
        if (isSkillButton()) {
            return;
        }
        lastUsedTime = System.currentTimeMillis();
    }
    
    /**
     * Get the command to execute (removes leading / if present)
     */
    public String getExecutableCommand() {
        if (isSkillButton()) {
            return null;
        }
        if (command == null || command.isEmpty()) return null;
        return command.startsWith("/") ? command.substring(1) : command;
    }

    public boolean isSkillButton() {
        return skillId != null && !skillId.isBlank();
    }

    public boolean isSkillUnlocked() {
        return skillUnlocked;
    }

    public void setSkillUnlocked(boolean skillUnlocked) {
        this.skillUnlocked = skillUnlocked;
    }

    public boolean isSkillGcdReady() {
        return skillGcdReady;
    }

    public void setSkillGcdReady(boolean skillGcdReady) {
        this.skillGcdReady = skillGcdReady;
    }

    public void setSkillOnCooldown(boolean skillOnCooldown) {
        this.skillOnCooldown = skillOnCooldown;
    }

    public void setSkillCooldownProgress(float skillCooldownProgress) {
        this.skillCooldownProgress = Math.max(0.0f, Math.min(skillCooldownProgress, 1.0f));
    }

    public void setSkillCooldownSeconds(float skillCooldownSeconds) {
        this.skillCooldownSeconds = Math.max(0.0f, skillCooldownSeconds);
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
        copy.skillId = this.skillId;
        copy.cooldownTicks = this.cooldownTicks;
        copy.color = this.color;
        copy.hoverColor = this.hoverColor;
        copy.cooldownColor = this.cooldownColor;
        copy.imagePath = this.imagePath;
        copy.keyCode = GLFW.GLFW_KEY_UNKNOWN; // Don't copy keybind to avoid conflicts
        return copy;
    }
    
    /**
     * Check if this button has a valid image path set
     */
    public boolean hasImage() {
        return imagePath != null && !imagePath.isEmpty();
    }
    
    /**
     * Check if this button has a keybind set
     */
    public boolean hasKeybind() {
        return keyCode != GLFW.GLFW_KEY_UNKNOWN && keyCode != -1;
    }
    
    /**
     * Get the display name of the bound key
     */
    public String getKeyName() {
        if (!hasKeybind()) {
            return "";
        }
        
        // Handle mouse buttons
        if (keyCode >= 0 && keyCode <= 7) {
            switch (keyCode) {
                case GLFW.GLFW_MOUSE_BUTTON_LEFT: return "LMB";
                case GLFW.GLFW_MOUSE_BUTTON_RIGHT: return "RMB";
                case GLFW.GLFW_MOUSE_BUTTON_MIDDLE: return "MMB";
                default: return "M" + (keyCode + 1);
            }
        }
        
        // Get key name from GLFW
        String keyName = GLFW.glfwGetKeyName(keyCode, 0);
        if (keyName != null) {
            return keyName.toUpperCase();
        }
        
        // Handle special keys
        return getSpecialKeyName(keyCode);
    }
    
    /**
     * Get display name for special keys
     */
    private String getSpecialKeyName(int code) {
        switch (code) {
            case GLFW.GLFW_KEY_SPACE: return "SPACE";
            case GLFW.GLFW_KEY_ESCAPE: return "ESC";
            case GLFW.GLFW_KEY_ENTER: return "ENTER";
            case GLFW.GLFW_KEY_TAB: return "TAB";
            case GLFW.GLFW_KEY_BACKSPACE: return "BACK";
            case GLFW.GLFW_KEY_INSERT: return "INS";
            case GLFW.GLFW_KEY_DELETE: return "DEL";
            case GLFW.GLFW_KEY_RIGHT: return "RIGHT";
            case GLFW.GLFW_KEY_LEFT: return "LEFT";
            case GLFW.GLFW_KEY_DOWN: return "DOWN";
            case GLFW.GLFW_KEY_UP: return "UP";
            case GLFW.GLFW_KEY_PAGE_UP: return "PGUP";
            case GLFW.GLFW_KEY_PAGE_DOWN: return "PGDN";
            case GLFW.GLFW_KEY_HOME: return "HOME";
            case GLFW.GLFW_KEY_END: return "END";
            case GLFW.GLFW_KEY_CAPS_LOCK: return "CAPS";
            case GLFW.GLFW_KEY_SCROLL_LOCK: return "SCRL";
            case GLFW.GLFW_KEY_NUM_LOCK: return "NUM";
            case GLFW.GLFW_KEY_PRINT_SCREEN: return "PRNT";
            case GLFW.GLFW_KEY_PAUSE: return "PAUSE";
            case GLFW.GLFW_KEY_F1: return "F1";
            case GLFW.GLFW_KEY_F2: return "F2";
            case GLFW.GLFW_KEY_F3: return "F3";
            case GLFW.GLFW_KEY_F4: return "F4";
            case GLFW.GLFW_KEY_F5: return "F5";
            case GLFW.GLFW_KEY_F6: return "F6";
            case GLFW.GLFW_KEY_F7: return "F7";
            case GLFW.GLFW_KEY_F8: return "F8";
            case GLFW.GLFW_KEY_F9: return "F9";
            case GLFW.GLFW_KEY_F10: return "F10";
            case GLFW.GLFW_KEY_F11: return "F11";
            case GLFW.GLFW_KEY_F12: return "F12";
            case GLFW.GLFW_KEY_KP_0: return "NP0";
            case GLFW.GLFW_KEY_KP_1: return "NP1";
            case GLFW.GLFW_KEY_KP_2: return "NP2";
            case GLFW.GLFW_KEY_KP_3: return "NP3";
            case GLFW.GLFW_KEY_KP_4: return "NP4";
            case GLFW.GLFW_KEY_KP_5: return "NP5";
            case GLFW.GLFW_KEY_KP_6: return "NP6";
            case GLFW.GLFW_KEY_KP_7: return "NP7";
            case GLFW.GLFW_KEY_KP_8: return "NP8";
            case GLFW.GLFW_KEY_KP_9: return "NP9";
            case GLFW.GLFW_KEY_KP_DECIMAL: return "NP.";
            case GLFW.GLFW_KEY_KP_DIVIDE: return "NP/";
            case GLFW.GLFW_KEY_KP_MULTIPLY: return "NP*";
            case GLFW.GLFW_KEY_KP_SUBTRACT: return "NP-";
            case GLFW.GLFW_KEY_KP_ADD: return "NP+";
            case GLFW.GLFW_KEY_KP_ENTER: return "NPENT";
            case GLFW.GLFW_KEY_LEFT_SHIFT: return "LSHIFT";
            case GLFW.GLFW_KEY_LEFT_CONTROL: return "LCTRL";
            case GLFW.GLFW_KEY_LEFT_ALT: return "LALT";
            case GLFW.GLFW_KEY_RIGHT_SHIFT: return "RSHIFT";
            case GLFW.GLFW_KEY_RIGHT_CONTROL: return "RCTRL";
            case GLFW.GLFW_KEY_RIGHT_ALT: return "RALT";
            default: return "KEY" + code;
        }
    }
}
