package com.ultimate_kevin.mirror_moon_engine.button;

import com.mojang.blaze3d.systems.RenderSystem;
import com.ultimate_kevin.mirror_moon_engine.skill.client.ClientCastGateway;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.util.Window;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;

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

        if (button.isSkillButton()) {
            if (!button.isSkillUnlocked() || !button.isSkillGcdReady() || button.isOnCooldown()) {
                return;
            }
            ClientCastGateway.requestCast(button.skillId);
            return;
        }
        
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
     * Handle keyboard key press for button keybinds
     * @return true if a button was triggered
     */
    public static boolean onKeyPress(int keyCode) {
        // Don't handle keys in edit mode or when in a screen
        MinecraftClient client = MinecraftClient.getInstance();
        if (editMode || client.currentScreen != null) {
            return false;
        }
        
        // Check all buttons for matching keybind
        for (CustomButton button : CustomButtonConfig.getInstance().buttons) {
            if (button.hasKeybind() && button.keyCode == keyCode) {
                if (!button.isOnCooldown()) {
                    executeButtonCommand(button);
                    return true;
                }
            }
        }
        
        return false;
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
        
        // First pass: render all buttons
        for (CustomButton button : CustomButtonConfig.getInstance().buttons) {
            renderButton(context, button);
        }
        
        // Second pass: render tooltip for hovered button (so it appears on top)
        if (hoveredButton != null) {
            renderButtonTooltip(context, hoveredButton);
        }
        
        // Render edit mode UI hints
        if (editMode) {
            renderEditModeHints(context);
        }
    }
    
    /**
     * Render a single button with image support and MOBA-style cooldown
     */
    private static void renderButton(DrawContext context, CustomButton button) {
        MinecraftClient client = MinecraftClient.getInstance();
        int x = button.x;
        int y = button.y;
        int size = button.size;
        
        // Determine base color
        int baseColor;
        if (button == hoveredButton || button == selectedButton) {
            baseColor = button.hoverColor;
        } else {
            baseColor = button.color;
        }
        
        // Draw button background
        context.fill(x, y, x + size, y + size, baseColor);
        
        // Draw image if available
        if (button.hasImage()) {
            Identifier textureId = ButtonTextureManager.getTexture(button.imagePath);
            if (textureId != null) {
                RenderSystem.setShaderTexture(0, textureId);
                RenderSystem.enableBlend();
                context.drawTexture(textureId, x, y, 0, 0, size, size, size, size);
                RenderSystem.disableBlend();
            }
        }
        
        // Draw border
        int borderColor;
        if (button == selectedButton && editMode) {
            borderColor = 0xFFFFFF00; // Yellow for selected in edit mode
        } else if (button == hoveredButton) {
            borderColor = 0xFFFFFFFF; // White for hovered
        } else {
            borderColor = 0xFF000000; // Black default
        }
        context.drawBorder(x, y, size, size, borderColor);
        
        // Draw MOBA-style cooldown overlay with number
        if (button.isOnCooldown()) {
            float progress = button.getCooldownProgress();
            float remainingSeconds = button.getRemainingCooldownSeconds();
            
            // Draw semi-transparent black overlay from top (progress goes down as cooldown progresses)
            int overlayHeight = (int)(size * progress);
            context.fill(x, y, x + size, y + overlayHeight, 0xC0000000);
            
            // Draw cooldown number in center
            String cooldownText;
            if (remainingSeconds >= 1.0f) {
                cooldownText = String.valueOf((int)Math.ceil(remainingSeconds));
            } else {
                cooldownText = String.format("%.1f", remainingSeconds);
            }
            
            int textWidth = client.textRenderer.getWidth(cooldownText);
            int textX = x + (size - textWidth) / 2;
            int textY = y + (size - 8) / 2;
            
            // Draw text with shadow for visibility
            context.drawText(client.textRenderer, cooldownText, textX, textY, 0xFFFFFFFF, true);
        }
        
        // Draw keybind name in bottom-right corner (smaller text)
        if (button.hasKeybind()) {
            String keyName = button.getKeyName();
            int keyTextWidth = client.textRenderer.getWidth(keyName);
            
            // Position in bottom-right corner with small padding
            int keyX = x + size - keyTextWidth - 2;
            int keyY = y + size - 9;
            
            // Draw small background for visibility
            context.fill(keyX - 1, keyY - 1, keyX + keyTextWidth + 1, keyY + 9, 0x80000000);
            
            // Draw key name text (slightly smaller appearance using scale would be ideal, but simple text works)
            context.drawText(client.textRenderer, keyName, keyX, keyY, 0xFFFFFF00, true);
        }
    }
    
    /**
     * Render tooltip for a button (like item tooltips)
     */
    private static void renderButtonTooltip(DrawContext context, CustomButton button) {
        MinecraftClient client = MinecraftClient.getInstance();
        Window window = client.getWindow();
        
        String name = button.displayName;
        if (name == null || name.isEmpty()) {
            name = "Button";
        }
        
        int textWidth = client.textRenderer.getWidth(name);
        int padding = 4;
        int tooltipWidth = textWidth + padding * 2;
        int tooltipHeight = 12 + padding;
        
        // Position tooltip above the button, centered
        int tooltipX = button.x + (button.size - tooltipWidth) / 2;
        int tooltipY = button.y - tooltipHeight - 2;
        
        // Clamp to screen bounds
        if (tooltipX < 2) tooltipX = 2;
        if (tooltipX + tooltipWidth > window.getScaledWidth() - 2) {
            tooltipX = window.getScaledWidth() - tooltipWidth - 2;
        }
        if (tooltipY < 2) {
            // If not enough space above, show below
            tooltipY = button.y + button.size + 2;
        }
        
        // Draw tooltip background
        context.fill(tooltipX - 1, tooltipY - 1, tooltipX + tooltipWidth + 1, tooltipY + tooltipHeight + 1, 0xFF000000);
        context.fill(tooltipX, tooltipY, tooltipX + tooltipWidth, tooltipY + tooltipHeight, 0xF0100010);
        
        // Draw tooltip border (purple gradient like vanilla)
        int borderColor1 = 0xFF5000FF;
        int borderColor2 = 0xFF28007F;
        context.fill(tooltipX, tooltipY, tooltipX + 1, tooltipY + tooltipHeight, borderColor1);
        context.fill(tooltipX + tooltipWidth - 1, tooltipY, tooltipX + tooltipWidth, tooltipY + tooltipHeight, borderColor1);
        context.fill(tooltipX, tooltipY, tooltipX + tooltipWidth, tooltipY + 1, borderColor1);
        context.fill(tooltipX, tooltipY + tooltipHeight - 1, tooltipX + tooltipWidth, tooltipY + tooltipHeight, borderColor2);
        
        // Draw tooltip text
        context.drawText(client.textRenderer, name, tooltipX + padding, tooltipY + padding - 1, 0xFFFFFFFF, false);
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
