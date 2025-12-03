package com.ultimate_kevin.mirror_moon_engine.button;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.text.Text;
import org.lwjgl.PointerBuffer;
import org.lwjgl.system.MemoryStack;
import org.lwjgl.util.tinyfd.TinyFileDialogs;

/**
 * Screen for configuring a custom button's properties.
 */
public class ButtonConfigScreen extends Screen {
    
    private final CustomButton button;
    private TextFieldWidget nameField;
    private TextFieldWidget commandField;
    private TextFieldWidget cooldownField;
    private TextFieldWidget imagePathField;
    
    public ButtonConfigScreen(CustomButton button) {
        super(Text.translatable("mirror_moon_engine.button.config.title"));
        this.button = button;
    }
    
    @Override
    protected void init() {
        super.init();
        
        int centerX = this.width / 2;
        int startY = this.height / 4 - 20;
        int fieldWidth = 200;
        int rowHeight = 40;
        
        // Name field
        this.nameField = new TextFieldWidget(
            this.textRenderer, 
            centerX - fieldWidth / 2, startY, 
            fieldWidth, 20, 
            Text.translatable("mirror_moon_engine.button.config.name")
        );
        this.nameField.setMaxLength(32);
        this.nameField.setText(button.displayName);
        this.addDrawableChild(this.nameField);
        
        // Command field
        this.commandField = new TextFieldWidget(
            this.textRenderer, 
            centerX - fieldWidth / 2, startY + rowHeight, 
            fieldWidth, 20, 
            Text.translatable("mirror_moon_engine.button.config.command")
        );
        this.commandField.setMaxLength(256);
        this.commandField.setText(button.command);
        this.addDrawableChild(this.commandField);
        
        // Cooldown field
        this.cooldownField = new TextFieldWidget(
            this.textRenderer, 
            centerX - fieldWidth / 2, startY + rowHeight * 2, 
            fieldWidth, 20, 
            Text.translatable("mirror_moon_engine.button.config.cooldown")
        );
        this.cooldownField.setMaxLength(5);
        this.cooldownField.setText(String.valueOf(button.cooldownTicks));
        this.addDrawableChild(this.cooldownField);
        
        // Image path field (narrower to make room for browse button)
        this.imagePathField = new TextFieldWidget(
            this.textRenderer, 
            centerX - fieldWidth / 2, startY + rowHeight * 3, 
            fieldWidth - 55, 20, 
            Text.translatable("mirror_moon_engine.button.config.image")
        );
        this.imagePathField.setMaxLength(512);
        this.imagePathField.setText(button.imagePath != null ? button.imagePath : "");
        this.addDrawableChild(this.imagePathField);
        
        // Browse button for image
        this.addDrawableChild(ButtonWidget.builder(
            Text.translatable("mirror_moon_engine.button.config.browse"),
            btn -> openImageFileChooser()
        ).dimensions(centerX + fieldWidth / 2 - 50, startY + rowHeight * 3, 50, 20).build());
        
        // Clear image button
        this.addDrawableChild(ButtonWidget.builder(
            Text.translatable("mirror_moon_engine.button.config.clearImage"),
            btn -> {
                imagePathField.setText("");
            }
        ).dimensions(centerX - fieldWidth / 2, startY + rowHeight * 4, 100, 20).build());
        
        // Save button
        this.addDrawableChild(ButtonWidget.builder(
            Text.translatable("mirror_moon_engine.button.config.save"),
            btn -> saveAndClose()
        ).dimensions(centerX - 105, startY + rowHeight * 5, 100, 20).build());
        
        // Cancel button
        this.addDrawableChild(ButtonWidget.builder(
            Text.translatable("mirror_moon_engine.button.config.cancel"),
            btn -> close()
        ).dimensions(centerX + 5, startY + rowHeight * 5, 100, 20).build());
        
        // Delete button
        this.addDrawableChild(ButtonWidget.builder(
            Text.translatable("mirror_moon_engine.button.config.delete"),
            btn -> deleteAndClose()
        ).dimensions(centerX - 50, startY + rowHeight * 6, 100, 20).build());
    }
    
    /**
     * Open a file chooser dialog to select an image using TinyFileDialogs
     */
    private void openImageFileChooser() {
        // Run file chooser in a separate thread to avoid blocking the render thread
        new Thread(() -> {
            try {
                String title = Text.translatable("mirror_moon_engine.button.config.selectImage").getString();
                
                // Start from .minecraft folder
                MinecraftClient client = MinecraftClient.getInstance();
                String defaultPath = client.runDirectory.getAbsolutePath();
                
                // Use TinyFileDialogs for native file dialog
                try (MemoryStack stack = MemoryStack.stackPush()) {
                    // Create filter patterns for image files
                    PointerBuffer filterPatterns = stack.mallocPointer(4);
                    filterPatterns.put(stack.UTF8("*.png"));
                    filterPatterns.put(stack.UTF8("*.jpg"));
                    filterPatterns.put(stack.UTF8("*.jpeg"));
                    filterPatterns.put(stack.UTF8("*.gif"));
                    filterPatterns.flip();
                    
                    String result = TinyFileDialogs.tinyfd_openFileDialog(
                        title,
                        defaultPath,
                        filterPatterns,
                        "Image Files (*.png, *.jpg, *.jpeg, *.gif)",
                        false  // Don't allow multiple selection
                    );
                    
                    if (result != null && !result.isEmpty()) {
                        // Convert to relative path if possible
                        String finalPath = ButtonTextureManager.toRelativePath(result);
                        
                        // Update field on main thread
                        MinecraftClient.getInstance().execute(() -> {
                            imagePathField.setText(finalPath);
                        });
                    }
                }
            } catch (Exception e) {
                System.err.println("[Mirror Moon Engine] Failed to open file chooser: " + e.getMessage());
                e.printStackTrace();
            }
        }).start();
    }
    
    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        this.renderBackground(context);
        
        int centerX = this.width / 2;
        int startY = this.height / 4 - 20;
        int rowHeight = 40;
        
        // Title
        context.drawCenteredTextWithShadow(this.textRenderer, this.title, centerX, startY - 30, 0xFFFFFF);
        
        // Field labels
        context.drawTextWithShadow(this.textRenderer, 
            Text.translatable("mirror_moon_engine.button.config.name"), 
            centerX - 100, startY - 12, 0xAAAAAA);
        
        context.drawTextWithShadow(this.textRenderer, 
            Text.translatable("mirror_moon_engine.button.config.command"), 
            centerX - 100, startY + rowHeight - 12, 0xAAAAAA);
        
        context.drawTextWithShadow(this.textRenderer, 
            Text.translatable("mirror_moon_engine.button.config.cooldown.label"), 
            centerX - 100, startY + rowHeight * 2 - 12, 0xAAAAAA);
        
        context.drawTextWithShadow(this.textRenderer, 
            Text.translatable("mirror_moon_engine.button.config.image"), 
            centerX - 100, startY + rowHeight * 3 - 12, 0xAAAAAA);
        
        super.render(context, mouseX, mouseY, delta);
    }
    
    private void saveAndClose() {
        // Update button properties
        button.displayName = nameField.getText();
        button.command = commandField.getText();
        button.imagePath = imagePathField.getText();
        
        try {
            button.cooldownTicks = Integer.parseInt(cooldownField.getText());
        } catch (NumberFormatException e) {
            button.cooldownTicks = 20; // Default to 1 second
        }
        
        // Save configuration
        CustomButtonConfig.save();
        
        close();
    }
    
    private void deleteAndClose() {
        CustomButtonConfig.getInstance().removeButton(button);
        CustomButtonManager.setSelectedButton(null);
        close();
    }
    
    @Override
    public void close() {
        MinecraftClient.getInstance().setScreen(null);
    }
    
    @Override
    public boolean shouldPause() {
        return false;
    }
}
