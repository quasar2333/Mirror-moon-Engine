package com.ultimate_kevin.mirror_moon_engine.button;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.util.Window;
import net.minecraft.text.Text;

/**
 * Manages custom button state and interactions.
 * Handles edit mode, button placement, dragging, and command execution.
 */
public class CustomButtonManager {
    
    private static boolean editMode = false;
    private static CustomButton selectedButton = null;
    private static CustomButton hoveredButton = null;
    private static CustomButton draggingButton = null;
    
    private static int dragOffsetX = 0;
    private static int dragOffsetY = 0;
    
    
    /**
     * Check if edit mode is active
     */
    public static boolean isEditMode() {
        return editMode;
    }
    
    /**
     * Toggle edit mode on/off
     */
    public static void toggleEditMode() {
        editMode = !editMode;
        if (!editMode) {
            // Exiting edit mode - save and clear selection
            selectedButton = null;
            draggingButton = null;
            CustomButtonConfig.save();
        }
        
        // Show feedback to player
        MinecraftClient client = MinecraftClient.getInstance();
        if (client.player != null) {
            String key = editMode ? "mirror_moon_engine.button.editMode.enabled" : "mirror_moon_engine.button.editMode.disabled";
            client.player.sendMessage(Text.translatable(key), true);
        }
    }
    
    /**
     * Get the currently selected button (for editing)
     */
    public static CustomButton getSelectedButton() {
        return selectedButton;
    }
    
    /**
     * Set the selected button
     */
    public static void setSelectedButton(CustomButton button) {
        selectedButton = button;
    }
    
    /**
     * Get hovered button
     */
    public static CustomButton getHoveredButton() {
        return hoveredButton;
    }
    
    /**
     * Add a new button at the center of the screen
     */
    public static CustomButton addNewButton() {
        MinecraftClient client = MinecraftClient.getInstance();
        Window window = client.getWindow();
        int centerX = window.getScaledWidth() / 2 - 16;
        int centerY = window.getScaledHeight() / 2 - 16;
        
        CustomButton button = new CustomButton(centerX, centerY);
        button.displayName = "Button " + (CustomButtonConfig.getInstance().buttons.size() + 1);
        CustomButtonConfig.getInstance().addButton(button);
        selectedButton = button;
        
        return button;
    }
    
    /**
     * Delete the selected button
     */
    public static void deleteSelectedButton() {
        if (selectedButton != null) {
            CustomButtonConfig.getInstance().removeButton(selectedButton);
            selectedButton = null;
        }
    }
    
    /**
     * Handle mouse movement (update hover state)
     */
    public static void onMouseMove(double mouseX, double mouseY) {
        MinecraftClient client = MinecraftClient.getInstance();
        Window window = client.getWindow();
        
        double scale = window.getScaleFactor();
        int guiX = (int)(mouseX / scale);
        int guiY = (int)(mouseY / scale);
        
        // Update dragging position
        if (draggingButton != null) {
            draggingButton.x = guiX - dragOffsetX;
            draggingButton.y = guiY - dragOffsetY;
            
            // Clamp to screen bounds
            int maxX = window.getScaledWidth() - draggingButton.size;
            int maxY = window.getScaledHeight() - draggingButton.size;
            draggingButton.x = Math.max(0, Math.min(draggingButton.x, maxX));
            draggingButton.y = Math.max(0, Math.min(draggingButton.y, maxY));
        }
        
        // Update hovered button
        hoveredButton = CustomButtonConfig.getInstance().getButtonAt(guiX, guiY);
    }
    
    /**
     * Handle mouse button press
     * @return true if event was consumed
     */
    public static boolean onMousePress(int button, double mouseX, double mouseY) {
        MinecraftClient client = MinecraftClient.getInstance();
        Window window = client.getWindow();
        
        double scale = window.getScaleFactor();
        int guiX = (int)(mouseX / scale);
        int guiY = (int)(mouseY / scale);
        
        CustomButton btn = CustomButtonConfig.getInstance().getButtonAt(guiX, guiY);
        
        if (editMode) {
            // Edit mode interactions
            if (button == 0) { // Left click
                if (btn != null) {
                    // Start dragging
                    draggingButton = btn;
                    selectedButton = btn;
                    dragOffsetX = guiX - btn.x;
                    dragOffsetY = guiY - btn.y;
                    return true;
                } else {
                    // Deselect
                    selectedButton = null;
                }
            } else if (button == 1) { // Right click
                if (btn != null) {
                    // Open button config screen
                    selectedButton = btn;
                    openButtonConfigScreen(btn);
                    return true;
                }
            }
        } else {
            // Normal mode - execute button command
            if (button == 0 && btn != null) { // Left click
                if (!btn.isOnCooldown()) {
                    executeButtonCommand(btn);
                    return true;
                }
            }
        }
        
        return false;
    }
    
    /**
     * Handle mouse button release
     */
    public static boolean onMouseRelease(int button, double mouseX, double mouseY) {
        if (button == 0 && draggingButton != null) {
            draggingButton.setDragging(false);
            draggingButton = null;
            CustomButtonConfig.save(); // Save new position
            return true;
        }
        return false;
    }
    
    /**
     * Handle scroll wheel (resize button in edit mode)
     * @return true if event was consumed
     */
    public static boolean onScroll(double amount, double mouseX, double mouseY) {
        if (!editMode) return false;
        
        MinecraftClient client = MinecraftClient.getInstance();
        Window window = client.getWindow();
        
        double scale = window.getScaleFactor();
        int guiX = (int)(mouseX / scale);
        int guiY = (int)(mouseY / scale);
        
        CustomButton btn = CustomButtonConfig.getInstance().getButtonAt(guiX, guiY);
        if (btn == null) btn = selectedButton;
        
        if (btn != null) {
            // Resize button
            int oldSize = btn.size;
            btn.size += (int)(amount * 4);
            btn.size = Math.max(16, Math.min(btn.size, 128)); // Clamp size
            
            // Keep button centered while resizing
            int sizeDiff = btn.size - oldSize;
            btn.x -= sizeDiff / 2;
            btn.y -= sizeDiff / 2;
            
            // Clamp position
            int maxX = window.getScaledWidth() - btn.size;
            int maxY = window.getScaledHeight() - btn.size;
            btn.x = Math.max(0, Math.min(btn.x, maxX));
            btn.y = Math.max(0, Math.min(btn.y, maxY));
            
            CustomButtonConfig.save();
            return true;
        }
        
        return false;
    }
    
    /**
     * Execute the command associated with a button
     */
    private static void executeButtonCommand(CustomButton button) {
        MinecraftClient client = MinecraftClient.getInstance();
        if (client.player == null) return;
        
        String cmd = button.getExecutableCommand();
        if (cmd == null || cmd.isEmpty()) return;
        
        // Mark button as used (start cooldown)
        button.markUsed();
        
        // Send command
        if (client.player.networkHandler != null) {
            client.player.networkHandler.sendChatCommand(cmd);
        }
    }
    
    /**
     * Open the button configuration screen
     */
    private static void openButtonConfigScreen(CustomButton button) {
        MinecraftClient client = MinecraftClient.getInstance();
        client.setScreen(new ButtonConfigScreen(button));
    }
    
    /**
     * Render all buttons
     */
    public static void render(DrawContext context) {
        MinecraftClient client = MinecraftClient.getInstance();
        if (client.currentScreen != null && !(client.currentScreen instanceof ButtonConfigScreen)) {
            return; // Don't render buttons when in menus (except button config)
        }
        
        for (CustomButton button : CustomButtonConfig.getInstance().buttons) {
            renderButton(context, button);
        }
        
        // Render edit mode UI hints
        if (editMode) {
            renderEditModeHints(context);
        }
    }
    
    /**
     * Render a single button
     */
    private static void renderButton(DrawContext context, CustomButton button) {
        int color;
        
        if (button.isOnCooldown()) {
            color = button.cooldownColor;
        } else if (button == hoveredButton || button == selectedButton) {
            color = button.hoverColor;
        } else {
            color = button.color;
        }
        
        // Draw button background
        context.fill(button.x, button.y, button.x + button.size, button.y + button.size, color);
        
        // Draw border
        int borderColor = (button == selectedButton && editMode) ? 0xFFFFFF00 : 0xFF000000;
        context.drawBorder(button.x, button.y, button.size, button.size, borderColor);
        
        // Draw cooldown overlay
        if (button.isOnCooldown()) {
            float progress = button.getCooldownProgress();
            int cooldownHeight = (int)(button.size * progress);
            context.fill(button.x, button.y + button.size - cooldownHeight, 
                        button.x + button.size, button.y + button.size, 0x80000000);
        }
        
        // Draw button name (centered, scaled to fit)
        MinecraftClient client = MinecraftClient.getInstance();
        String name = button.displayName;
        if (name != null && !name.isEmpty()) {
            int textWidth = client.textRenderer.getWidth(name);
            int maxWidth = button.size - 4;
            
            // Truncate if too long
            if (textWidth > maxWidth && name.length() > 3) {
                while (textWidth > maxWidth && name.length() > 3) {
                    name = name.substring(0, name.length() - 1);
                    textWidth = client.textRenderer.getWidth(name + "...");
                }
                name = name + "...";
                textWidth = client.textRenderer.getWidth(name);
            }
            
            int textX = button.x + (button.size - textWidth) / 2;
            int textY = button.y + (button.size - 8) / 2;
            context.drawText(client.textRenderer, name, textX, textY, 0xFFFFFFFF, true);
        }
    }
    
    /**
     * Render edit mode hints
     */
    private static void renderEditModeHints(DrawContext context) {
        MinecraftClient client = MinecraftClient.getInstance();
        int y = 5;
        
        context.drawText(client.textRenderer, Text.translatable("mirror_moon_engine.button.editMode.title"), 5, y, 0xFFFFFF00, true);
        y += 12;
        context.drawText(client.textRenderer, Text.translatable("mirror_moon_engine.button.editMode.hint.add"), 5, y, 0xFFFFFFFF, true);
        y += 10;
        context.drawText(client.textRenderer, Text.translatable("mirror_moon_engine.button.editMode.hint.drag"), 5, y, 0xFFFFFFFF, true);
        y += 10;
        context.drawText(client.textRenderer, Text.translatable("mirror_moon_engine.button.editMode.hint.resize"), 5, y, 0xFFFFFFFF, true);
        y += 10;
        context.drawText(client.textRenderer, Text.translatable("mirror_moon_engine.button.editMode.hint.config"), 5, y, 0xFFFFFFFF, true);
        y += 10;
        context.drawText(client.textRenderer, Text.translatable("mirror_moon_engine.button.editMode.hint.delete"), 5, y, 0xFFFFFFFF, true);
        y += 10;
        context.drawText(client.textRenderer, Text.translatable("mirror_moon_engine.button.editMode.hint.exit"), 5, y, 0xFFFFFFFF, true);
    }
}
