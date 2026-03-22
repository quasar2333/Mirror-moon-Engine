package com.ultimate_kevin.mirror_moon_engine.button;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.text.Text;
import org.lwjgl.PointerBuffer;
import org.lwjgl.glfw.GLFW;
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
    
    private ButtonWidget keybindButton;
    private boolean listeningForKey = false;
    private int pendingKeyCode;
    
    public ButtonConfigScreen(CustomButton button) {
        super(Text.translatable("mirror_moon_engine.button.config.title"));
        this.button = button;
        this.pendingKeyCode = button.keyCode;
    }
    
    @Override
    protected void init() {
        super.init();
        
        int centerX = this.width / 2;
        int startY = 40;  // Start near top of screen
        int fieldWidth = 200;
        int rowHeight = 32;  // Good spacing between rows
        
        // Name field
        this.nameField = new TextFieldWidget(
            this.textRenderer, 
            centerX - fieldWidth / 2, startY, 
            fieldWidth, 18, 
            Text.translatable("mirror_moon_engine.button.config.name")
        );
        this.nameField.setMaxLength(32);
        this.nameField.setText(button.displayName);
        this.addDrawableChild(this.nameField);
        
        // Command field
        this.commandField = new TextFieldWidget(
            this.textRenderer, 
            centerX - fieldWidth / 2, startY + rowHeight, 
            fieldWidth, 18, 
            Text.translatable("mirror_moon_engine.button.config.command")
        );
        this.commandField.setMaxLength(256);
        this.commandField.setText(button.command);
        this.commandField.setEditable(!button.isSkillButton());
        this.addDrawableChild(this.commandField);
        
        // Cooldown field
        this.cooldownField = new TextFieldWidget(
            this.textRenderer, 
            centerX - fieldWidth / 2, startY + rowHeight * 2, 
            fieldWidth, 18, 
            Text.translatable("mirror_moon_engine.button.config.cooldown")
        );
        this.cooldownField.setMaxLength(5);
        this.cooldownField.setText(String.valueOf(button.cooldownTicks));
        this.addDrawableChild(this.cooldownField);
        
        // Image path field (narrower to make room for browse button)
        this.imagePathField = new TextFieldWidget(
            this.textRenderer, 
            centerX - fieldWidth / 2, startY + rowHeight * 3, 
            fieldWidth - 55, 18, 
            Text.translatable("mirror_moon_engine.button.config.image")
        );
        this.imagePathField.setMaxLength(512);
        this.imagePathField.setText(button.imagePath != null ? button.imagePath : "");
        this.addDrawableChild(this.imagePathField);
        
        // Browse button for image
        this.addDrawableChild(ButtonWidget.builder(
            Text.translatable("mirror_moon_engine.button.config.browse"),
            btn -> openImageFileChooser()
        ).dimensions(centerX + fieldWidth / 2 - 50, startY + rowHeight * 3, 50, 18).build());
        
        // Keybind button - shows current keybind and allows changing
        this.keybindButton = ButtonWidget.builder(
            getKeybindButtonText(),
            btn -> {
                listeningForKey = true;
                updateKeybindButtonText();
            }
        ).dimensions(centerX - fieldWidth / 2, startY + rowHeight * 4, 150, 18).build();
        this.addDrawableChild(this.keybindButton);
        
        // Clear keybind button
        this.addDrawableChild(ButtonWidget.builder(
            Text.translatable("mirror_moon_engine.button.config.clearKeybind"),
            btn -> {
                pendingKeyCode = GLFW.GLFW_KEY_UNKNOWN;
                listeningForKey = false;
                updateKeybindButtonText();
            }
        ).dimensions(centerX - fieldWidth / 2 + 155, startY + rowHeight * 4, 45, 18).build());
        
        // Save button
        this.addDrawableChild(ButtonWidget.builder(
            Text.translatable("mirror_moon_engine.button.config.save"),
            btn -> saveAndClose()
        ).dimensions(centerX - 105, startY + rowHeight * 5 + 5, 100, 20).build());
        
        // Cancel button
        this.addDrawableChild(ButtonWidget.builder(
            Text.translatable("mirror_moon_engine.button.config.cancel"),
            btn -> close()
        ).dimensions(centerX + 5, startY + rowHeight * 5 + 5, 100, 20).build());
        
        // Delete button
        this.addDrawableChild(ButtonWidget.builder(
            Text.translatable("mirror_moon_engine.button.config.delete"),
            btn -> deleteAndClose()
        ).dimensions(centerX - 50, startY + rowHeight * 6, 100, 20).build());
    }
    
    private Text getKeybindButtonText() {
        if (listeningForKey) {
            return Text.translatable("mirror_moon_engine.button.config.pressKey");
        }
        if (pendingKeyCode == GLFW.GLFW_KEY_UNKNOWN || pendingKeyCode == -1) {
            return Text.translatable("mirror_moon_engine.button.config.noKeybind");
        }
        // Create a temporary button to get the key name
        CustomButton temp = new CustomButton();
        temp.keyCode = pendingKeyCode;
        return Text.literal(temp.getKeyName());
    }
    
    private void updateKeybindButtonText() {
        if (keybindButton != null) {
            keybindButton.setMessage(getKeybindButtonText());
        }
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
        int startY = 40;
        int rowHeight = 32;
        
        // Title
        context.drawCenteredTextWithShadow(this.textRenderer, this.title, centerX, 15, 0xFFFFFF);
        Text modeText = button.isSkillButton()
                ? Text.literal("Mode: Skill (" + button.skillId + ")")
                : Text.literal("Mode: Command");
        context.drawCenteredTextWithShadow(this.textRenderer, modeText, centerX, 27, button.isSkillButton() ? 0xFF80FFD0 : 0xFFAAAAAA);
        
        // Field labels (drawn above fields)
        context.drawTextWithShadow(this.textRenderer, 
            Text.translatable("mirror_moon_engine.button.config.name"), 
            centerX - 100, startY - 11, 0xAAAAAA);
        
        context.drawTextWithShadow(this.textRenderer, 
            button.isSkillButton() ? Text.literal("Command (ignored for skill button)") : Text.translatable("mirror_moon_engine.button.config.command"),
            centerX - 100, startY + rowHeight - 11, 0xAAAAAA);
        
        context.drawTextWithShadow(this.textRenderer, 
            Text.translatable("mirror_moon_engine.button.config.cooldown.label"), 
            centerX - 100, startY + rowHeight * 2 - 11, 0xAAAAAA);
        
        context.drawTextWithShadow(this.textRenderer, 
            Text.translatable("mirror_moon_engine.button.config.image"), 
            centerX - 100, startY + rowHeight * 3 - 11, 0xAAAAAA);
        
        context.drawTextWithShadow(this.textRenderer, 
            Text.translatable("mirror_moon_engine.button.config.keybind"), 
            centerX - 100, startY + rowHeight * 4 - 11, 0xAAAAAA);
        
        super.render(context, mouseX, mouseY, delta);
    }
    
    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (listeningForKey) {
            if (keyCode == GLFW.GLFW_KEY_ESCAPE) {
                // Cancel listening
                listeningForKey = false;
                updateKeybindButtonText();
            } else {
                // Set the key
                pendingKeyCode = keyCode;
                listeningForKey = false;
                updateKeybindButtonText();
            }
            return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }
    
    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (listeningForKey) {
            // Allow binding mouse buttons (except left click which is used for UI)
            if (button != 0) {
                pendingKeyCode = button; // Store mouse button (0-7)
                listeningForKey = false;
                updateKeybindButtonText();
                return true;
            }
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }
    
    private void saveAndClose() {
        // Update button properties
        button.displayName = nameField.getText();
        button.command = commandField.getText();
        button.imagePath = imagePathField.getText();
        button.keyCode = pendingKeyCode;
        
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
