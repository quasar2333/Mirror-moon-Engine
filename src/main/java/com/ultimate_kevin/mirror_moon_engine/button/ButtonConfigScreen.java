package com.ultimate_kevin.mirror_moon_engine.button;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.text.Text;

/**
 * Screen for configuring a custom button's properties.
 */
public class ButtonConfigScreen extends Screen {
    
    private final CustomButton button;
    private TextFieldWidget nameField;
    private TextFieldWidget commandField;
    private TextFieldWidget cooldownField;
    
    public ButtonConfigScreen(CustomButton button) {
        super(Text.translatable("mirror_moon_engine.button.config.title"));
        this.button = button;
    }
    
    @Override
    protected void init() {
        super.init();
        
        int centerX = this.width / 2;
        int startY = this.height / 4;
        int fieldWidth = 200;
        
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
            centerX - fieldWidth / 2, startY + 45, 
            fieldWidth, 20, 
            Text.translatable("mirror_moon_engine.button.config.command")
        );
        this.commandField.setMaxLength(256);
        this.commandField.setText(button.command);
        this.addDrawableChild(this.commandField);
        
        // Cooldown field
        this.cooldownField = new TextFieldWidget(
            this.textRenderer, 
            centerX - fieldWidth / 2, startY + 90, 
            fieldWidth, 20, 
            Text.translatable("mirror_moon_engine.button.config.cooldown")
        );
        this.cooldownField.setMaxLength(5);
        this.cooldownField.setText(String.valueOf(button.cooldownTicks));
        this.addDrawableChild(this.cooldownField);
        
        // Save button
        this.addDrawableChild(ButtonWidget.builder(
            Text.translatable("mirror_moon_engine.button.config.save"),
            btn -> saveAndClose()
        ).dimensions(centerX - 105, startY + 135, 100, 20).build());
        
        // Cancel button
        this.addDrawableChild(ButtonWidget.builder(
            Text.translatable("mirror_moon_engine.button.config.cancel"),
            btn -> close()
        ).dimensions(centerX + 5, startY + 135, 100, 20).build());
        
        // Delete button
        this.addDrawableChild(ButtonWidget.builder(
            Text.translatable("mirror_moon_engine.button.config.delete"),
            btn -> deleteAndClose()
        ).dimensions(centerX - 50, startY + 165, 100, 20).build());
    }
    
    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        this.renderBackground(context);
        
        int centerX = this.width / 2;
        int startY = this.height / 4;
        
        // Title
        context.drawCenteredTextWithShadow(this.textRenderer, this.title, centerX, startY - 30, 0xFFFFFF);
        
        // Field labels
        context.drawTextWithShadow(this.textRenderer, 
            Text.translatable("mirror_moon_engine.button.config.name"), 
            centerX - 100, startY - 12, 0xAAAAAA);
        
        context.drawTextWithShadow(this.textRenderer, 
            Text.translatable("mirror_moon_engine.button.config.command"), 
            centerX - 100, startY + 33, 0xAAAAAA);
        
        context.drawTextWithShadow(this.textRenderer, 
            Text.translatable("mirror_moon_engine.button.config.cooldown.label"), 
            centerX - 100, startY + 78, 0xAAAAAA);
        
        super.render(context, mouseX, mouseY, delta);
    }
    
    private void saveAndClose() {
        // Update button properties
        button.displayName = nameField.getText();
        button.command = commandField.getText();
        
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
