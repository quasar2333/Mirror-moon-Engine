package com.ultimate_kevin.mirror_moon_engine.button;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.texture.NativeImage;
import net.minecraft.client.texture.NativeImageBackedTexture;
import net.minecraft.util.Identifier;

import java.io.File;
import java.io.FileInputStream;
import java.io.InputStream;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;

/**
 * Manages loading and caching of button textures from external files.
 * Supports both absolute and relative paths (relative to .minecraft folder).
 */
public class ButtonTextureManager {
    
    private static final Map<String, Identifier> textureCache = new HashMap<>();
    private static final Map<String, Long> textureModTimes = new HashMap<>();
    private static int textureCounter = 0;
    
    /**
     * Get the Identifier for a button's texture.
     * Loads and caches the texture if not already loaded.
     * 
     * @param imagePath Path to the image (absolute or relative to .minecraft)
     * @return Identifier for the texture, or null if loading failed
     */
    public static Identifier getTexture(String imagePath) {
        if (imagePath == null || imagePath.isEmpty()) {
            return null;
        }
        
        File imageFile = resolveImagePath(imagePath);
        if (imageFile == null || !imageFile.exists()) {
            // Remove from cache if file no longer exists
            if (textureCache.containsKey(imagePath)) {
                textureCache.remove(imagePath);
                textureModTimes.remove(imagePath);
            }
            return null;
        }
        
        // Check if file was modified since last load
        long currentModTime = imageFile.lastModified();
        Long cachedModTime = textureModTimes.get(imagePath);
        
        if (textureCache.containsKey(imagePath) && cachedModTime != null && cachedModTime == currentModTime) {
            return textureCache.get(imagePath);
        }
        
        // Load or reload the texture
        Identifier id = loadTexture(imageFile, imagePath);
        if (id != null) {
            textureCache.put(imagePath, id);
            textureModTimes.put(imagePath, currentModTime);
        }
        
        return id;
    }
    
    /**
     * Resolve an image path to a File object.
     * Supports absolute paths and paths relative to .minecraft folder.
     */
    public static File resolveImagePath(String imagePath) {
        if (imagePath == null || imagePath.isEmpty()) {
            return null;
        }
        
        File file = new File(imagePath);
        
        // If absolute path, use directly
        if (file.isAbsolute()) {
            return file;
        }
        
        // Otherwise, resolve relative to .minecraft folder
        MinecraftClient client = MinecraftClient.getInstance();
        Path minecraftDir = client.runDirectory.toPath();
        return minecraftDir.resolve(imagePath).toFile();
    }
    
    /**
     * Load a texture from a file
     */
    private static Identifier loadTexture(File imageFile, String originalPath) {
        try (InputStream stream = new FileInputStream(imageFile)) {
            NativeImage image = NativeImage.read(stream);
            NativeImageBackedTexture texture = new NativeImageBackedTexture(image);
            
            // Create unique identifier for this texture
            String textureId = "button_texture_" + (textureCounter++);
            Identifier id = new Identifier("mirror_moon_engine", textureId);
            
            // Register texture with Minecraft's texture manager
            MinecraftClient.getInstance().getTextureManager().registerTexture(id, texture);
            
            return id;
        } catch (Exception e) {
            System.err.println("[Mirror Moon Engine] Failed to load button texture: " + originalPath);
            e.printStackTrace();
            return null;
        }
    }
    
    /**
     * Clear all cached textures (call when shutting down)
     */
    public static void clearCache() {
        textureCache.clear();
        textureModTimes.clear();
    }
    
    /**
     * Get a relative path from an absolute path if it's inside .minecraft folder
     */
    public static String toRelativePath(String absolutePath) {
        if (absolutePath == null || absolutePath.isEmpty()) {
            return absolutePath;
        }
        
        MinecraftClient client = MinecraftClient.getInstance();
        Path minecraftDir = client.runDirectory.toPath().toAbsolutePath().normalize();
        Path filePath = new File(absolutePath).toPath().toAbsolutePath().normalize();
        
        // Check if file is inside .minecraft folder
        if (filePath.startsWith(minecraftDir)) {
            return minecraftDir.relativize(filePath).toString().replace('\\', '/');
        }
        
        // Return absolute path if outside .minecraft
        return absolutePath;
    }
}
