package com.ultimate_kevin.mirror_moon_engine.button;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import dev.isxander.yacl3.platform.YACLPlatform;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/**
 * Handles loading and saving of custom button configurations.
 * Stored in a separate JSON file for easy editing.
 */
public class CustomButtonConfig {
    
    private static final Path CONFIG_PATH = YACLPlatform.getConfigDir().resolve("mirror_moon_engine_buttons.json");
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    
    private static CustomButtonConfig instance;
    
    public List<CustomButton> buttons = new ArrayList<>();
    
    public static CustomButtonConfig getInstance() {
        if (instance == null) {
            load();
        }
        return instance;
    }
    
    /**
     * Load button configuration from file
     */
    public static void load() {
        try {
            if (Files.exists(CONFIG_PATH)) {
                String json = Files.readString(CONFIG_PATH);
                instance = GSON.fromJson(json, CustomButtonConfig.class);
                if (instance == null) {
                    instance = new CustomButtonConfig();
                }
                if (instance.buttons == null) {
                    instance.buttons = new ArrayList<>();
                }
            } else {
                instance = new CustomButtonConfig();
                save(); // Create default file
            }
        } catch (IOException e) {
            System.err.println("[Mirror Moon Engine] Failed to load button config: " + e.getMessage());
            instance = new CustomButtonConfig();
        }
    }
    
    /**
     * Save button configuration to file
     */
    public static void save() {
        if (instance == null) {
            instance = new CustomButtonConfig();
        }
        try {
            Files.createDirectories(CONFIG_PATH.getParent());
            String json = GSON.toJson(instance);
            Files.writeString(CONFIG_PATH, json);
        } catch (IOException e) {
            System.err.println("[Mirror Moon Engine] Failed to save button config: " + e.getMessage());
        }
    }
    
    /**
     * Add a new button and save
     */
    public void addButton(CustomButton button) {
        buttons.add(button);
        save();
    }
    
    /**
     * Remove a button and save
     */
    public void removeButton(CustomButton button) {
        buttons.remove(button);
        save();
    }
    
    /**
     * Get button at position
     */
    public CustomButton getButtonAt(int x, int y) {
        // Iterate in reverse so topmost buttons are checked first
        for (int i = buttons.size() - 1; i >= 0; i--) {
            CustomButton btn = buttons.get(i);
            if (btn.contains(x, y)) {
                return btn;
            }
        }
        return null;
    }
    
    /**
     * Mark config as dirty and save
     */
    public void markDirty() {
        save();
    }
}
