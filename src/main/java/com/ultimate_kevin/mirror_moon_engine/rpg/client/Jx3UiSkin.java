package com.ultimate_kevin.mirror_moon_engine.rpg.client;

import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.systems.RenderSystem;
import com.ultimate_kevin.mirror_moon_engine.MirrorMoonEngine;
import com.ultimate_kevin.mirror_moon_engine.rpg.model.SkillCodec;
import com.ultimate_kevin.mirror_moon_engine.rpg.model.UiSkinDefinition;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RegisterClientReloadListenersEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;

/** Loads an imported resource pack; no JX3 artwork is synthesized or bundled by this adapter. */
@net.minecraftforge.fml.common.Mod.EventBusSubscriber(modid = MirrorMoonEngine.MOD_ID,
        bus = net.minecraftforge.fml.common.Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class Jx3UiSkin {
    private static final ResourceLocation MANIFEST = new ResourceLocation(MirrorMoonEngine.MOD_ID, "ui/jx3_skin.json");
    private static volatile Map<String, UiSkinDefinition.Sprite> sprites = Map.of();
    private static volatile Jx3BackpackLayout backpack;
    private static volatile ResourceLocation backpackFont;
    private static volatile Map<String, Jx3Layout> layouts = Map.of();
    private static volatile Map<String, com.ultimate_kevin.mirror_moon_engine.rpg.model.Jx3StaticMesh> meshes = Map.of();
    private static net.minecraft.client.gui.Font originalFont;
    private static volatile UiSkinDefinition loadedDefinition;
    private static volatile Map<String,UiSkinDefinition.RuntimeDefault> runtimeDefaults=Map.of();
    private static volatile Map<String, java.util.List<com.ultimate_kevin.mirror_moon_engine.rpg.model.Jx3ParticleMaterials.Material>> particleMaterials = Map.of();

    private Jx3UiSkin() {}

    @SubscribeEvent
    public static void register(RegisterClientReloadListenersEvent event) {
        event.registerReloadListener((net.minecraft.server.packs.resources.ResourceManagerReloadListener) Jx3UiSkin::reload);
    }

    private static void reload(ResourceManager resources) {
        sprites = Map.of();
        backpack = null;
        backpackFont = null;
        layouts = Map.of();
        meshes = Map.of();
        originalFont = null;
        loadedDefinition = null;
        runtimeDefaults=Map.of();
        particleMaterials = Map.of();
        var manifest = resources.getResource(MANIFEST);
        if (manifest.isEmpty()) return;
        try (var reader = new InputStreamReader(manifest.get().open(), StandardCharsets.UTF_8)) {
            var definition = SkillCodec.GSON.fromJson(reader, UiSkinDefinition.class);
            if (definition == null) throw new IllegalArgumentException("界面资源清单为空");
            definition.validate();
            var dimensions = new HashMap<String, int[]>();
            for (var sprite : definition.sprites.values()) {
                int[] size = dimensions.get(sprite.texture);
                if (size == null) {
                    var texture = resources.getResource(new ResourceLocation(sprite.texture))
                            .orElseThrow(() -> new IllegalArgumentException("缺少纹理：" + sprite.texture));
                    try (var in = texture.open(); var pixels = NativeImage.read(in)) {
                        size = new int[]{pixels.getWidth(), pixels.getHeight()};
                    }
                    dimensions.put(sprite.texture, size);
                }
                if (size[0] != sprite.textureWidth || size[1] != sprite.textureHeight) {
                    throw new IllegalArgumentException("纹理尺寸与清单不符：" + sprite.texture);
                }
            }
            Jx3BackpackLayout originalBackpack = null;
            if (definition.backpackLayout != null) {
                var layout = resources.getResource(new ResourceLocation(definition.backpackLayout))
                        .orElseThrow(() -> new IllegalArgumentException("缺少背包原配置"));
                try (var in = layout.open()) {
                    originalBackpack = Jx3BackpackLayout.read(in.readNBytes(4 * 1024 * 1024 + 1));
                }
            }
            var originalLayouts = new HashMap<String, Jx3Layout>();
            for (var entry : definition.layouts.entrySet()) {
                var resource = resources.getResource(new ResourceLocation(entry.getValue()))
                        .orElseThrow(() -> new IllegalArgumentException("缺少原布局：" + entry.getKey()));
                try (var in = resource.open()) {
                    originalLayouts.put(entry.getKey(), Jx3Layout.read(in.readNBytes(4 * 1024 * 1024 + 1)));
                }
            }
            var originalMeshes = new HashMap<String, com.ultimate_kevin.mirror_moon_engine.rpg.model.Jx3StaticMesh>();
            var originalDefaults=new HashMap<String,UiSkinDefinition.RuntimeDefault>();
            for(var entry:definition.runtimeDefaults.entrySet()) {
                try {
                    verifiedOriginalSource(resources,entry.getValue().source,4*1024*1024);
                    if(entry.getKey().equals("chat")) {
                        var geometry=Jx3ChatGeometry.resize(originalLayouts.get("chat"),entry.getValue().width,entry.getValue().height,false);
                        Jx3ChatGeometry.input(originalLayouts.get("chat_input"),geometry.width());
                    }
                    originalDefaults.put(entry.getKey(),entry.getValue());
                } catch(Exception failure) {
                    com.mojang.logging.LogUtils.getLogger().warn("Original runtime defaults unavailable: {}",entry.getKey(),failure);
                }
            }
            for (var entry : definition.meshes.entrySet()) {
                try {
                    var resource = resources.getResource(new ResourceLocation(entry.getValue()))
                            .orElseThrow(() -> new IllegalArgumentException("缺少原模型：" + entry.getKey()));
                    try (var in = resource.open()) {
                        byte[] bytes = in.readNBytes(4 * 1024 * 1024 + 1);
                        String hash = java.util.HexFormat.of().formatHex(java.security.MessageDigest.getInstance("SHA-256").digest(bytes));
                        if (!entry.getValue().endsWith("/" + hash + ".mesh")) throw new IllegalArgumentException("原模型校验不一致");
                        originalMeshes.put(entry.getKey(), com.ultimate_kevin.mirror_moon_engine.rpg.model.Jx3StaticMesh.read(bytes));
                    }
                } catch (Exception failure) {
                    com.mojang.logging.LogUtils.getLogger().warn("Original mesh unavailable: {}", entry.getKey(), failure);
                }
            }
            var originalMaterialDefinitions = new HashMap<String, byte[]>();
            for (var entry : definition.materialDefinitions.entrySet()) {
                try {
                    originalMaterialDefinitions.put(entry.getKey().toLowerCase(java.util.Locale.ROOT),
                            verifiedOriginalSource(resources, entry.getValue(), 2 * 1024 * 1024));
                } catch (Exception failure) {
                    com.mojang.logging.LogUtils.getLogger().warn("Original material definition unavailable: {}", entry.getKey(), failure);
                }
            }
            var originalParticles = new HashMap<String, java.util.List<com.ultimate_kevin.mirror_moon_engine.rpg.model.Jx3ParticleMaterials.Material>>();
            for (var entry : definition.particles.entrySet()) {
                try {
                    byte[] bytes = verifiedOriginalSource(resources, entry.getValue(), 4 * 1024 * 1024);
                    originalParticles.put(entry.getKey(), com.ultimate_kevin.mirror_moon_engine.rpg.model.Jx3ParticleMaterials.read(bytes,
                            name -> originalMaterialDefinitions.get(name.toLowerCase(java.util.Locale.ROOT))));
                } catch (Exception failure) {
                    com.mojang.logging.LogUtils.getLogger().warn("Original particle materials unavailable: {}", entry.getKey(), failure);
                }
            }
            sprites = Map.copyOf(definition.sprites);
            layouts = Map.copyOf(originalLayouts);
            meshes = Map.copyOf(originalMeshes);
            particleMaterials = Map.copyOf(originalParticles);
            backpack = originalBackpack;
            backpackFont = definition.backpackFont == null ? null : new ResourceLocation(definition.backpackFont);
            loadedDefinition = definition;
            runtimeDefaults=Map.copyOf(originalDefaults);
            com.mojang.logging.LogUtils.getLogger().info("Loaded {} original UI slices from client {}",
                    sprites.size(), definition.clientVersion);
            if (!particleMaterials.isEmpty()) com.mojang.logging.LogUtils.getLogger().info(
                    "Loaded original material parameters for {} PSS files ({} material sections); shader/animation not implemented",
                    particleMaterials.size(), particleMaterials.values().stream().mapToInt(java.util.List::size).sum());
        } catch (Exception failure) {
            com.mojang.logging.LogUtils.getLogger().warn("Original UI pack could not be loaded; retaining the existing UI", failure);
        }
    }

    public static Jx3BackpackLayout backpack() { return backpack; }
    public static Jx3Layout layout(String name) { return layouts.get(name); }
    public static UiSkinDefinition.RuntimeDefault runtimeDefault(String name) { return runtimeDefaults.get(name); }
    public static com.ultimate_kevin.mirror_moon_engine.rpg.model.Jx3StaticMesh mesh(String name) { return meshes.get(name); }
    public static java.util.List<com.ultimate_kevin.mirror_moon_engine.rpg.model.Jx3ParticleMaterials.Material> particleMaterials(String name) {
        return particleMaterials.getOrDefault(name, java.util.List.of());
    }
    public static int particleMaterialFileCount() { return particleMaterials.size(); }
    public static int particleMaterialSectionCount() { return particleMaterials.values().stream().mapToInt(java.util.List::size).sum(); }
    private static byte[] verifiedOriginalSource(ResourceManager resources, String path, int maximum) throws Exception {
        var resource = resources.getResource(new ResourceLocation(path)).orElseThrow(() -> new IllegalArgumentException("缺少原资源：" + path));
        byte[] bytes;
        try (var in = resource.open()) { bytes = in.readNBytes(maximum + 1); }
        if (bytes.length < 1 || bytes.length > maximum) throw new IllegalArgumentException("原资源长度越界");
        String hash = java.util.HexFormat.of().formatHex(java.security.MessageDigest.getInstance("SHA-256").digest(bytes));
        String file = path.substring(path.lastIndexOf('/') + 1);
        if (!file.startsWith(hash + ".")) throw new IllegalArgumentException("原资源哈希不一致");
        return bytes;
    }
    public static UiSkinDefinition.Sprite sprite(String name) { return sprites.get(name); }
    public static boolean hudReady() {
        return layouts.containsKey("player") && layouts.containsKey("target") && layouts.containsKey("actionbar")
                && has("player/image_health") && has("actionbar/slot_background");
    }

    public static net.minecraft.client.gui.Font backpackFont(net.minecraft.client.gui.Font fallback) {
        var face = backpackFont;
        if (face == null) return fallback;
        if (originalFont == null) originalFont = new net.minecraft.client.gui.Font(
                ignored -> ((com.ultimate_kevin.mirror_moon_engine.mixin.FontAccessor) fallback).mirrorMoon$getFontSet(face), false);
        return originalFont;
    }

    public static boolean has(String name) { return sprites.containsKey(name); }
    public static String roleSprite(String name, String icon) {
        var definition = loadedDefinition;
        return definition == null ? null : definition.roleSprite(name, icon);
    }

    public static boolean draw(GuiGraphics graphics, String name, int x, int y, int width, int height) {
        var sprite = sprites.get(name);
        if (sprite == null) return false;
        if (width <= 0 || height <= 0) return true;
        int[] sx = {0, sprite.left, sprite.width - sprite.right, sprite.width};
        int[] sy = {0, sprite.top, sprite.height - sprite.bottom, sprite.height};
        int[] dx = sprite.horizontal(width), dy = sprite.vertical(height);
        var texture = new ResourceLocation(sprite.texture);
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        for (int row = 0; row < 3; row++) {
            for (int column = 0; column < 3; column++) {
                int sw = sx[column + 1] - sx[column], sh = sy[row + 1] - sy[row];
                int dw = dx[column + 1] - dx[column], dh = dy[row + 1] - dy[row];
                if (sw > 0 && sh > 0 && dw > 0 && dh > 0) {
                    graphics.blit(texture, x + dx[column], y + dy[row], dw, dh,
                            sprite.u + sx[column], sprite.v + sy[row], sw, sh,
                            sprite.textureWidth, sprite.textureHeight);
                }
            }
        }
        return true;
    }

    public static boolean drawState(GuiGraphics graphics, String name, String state,
                                    int x, int y, int width, int height) {
        return draw(graphics, name + "_" + state, x, y, width, height)
                || draw(graphics, name, x, y, width, height);
    }
}
