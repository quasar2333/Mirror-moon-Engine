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
    private static volatile java.util.List<com.ultimate_kevin.mirror_moon_engine.rpg.model.Jx3BagFilters.Filter> bagFilters=java.util.List.of();
    private static volatile ResourceLocation backpackFont;
    private static volatile Map<String, Jx3Layout> layouts = Map.of();
    private static volatile Map<String, com.ultimate_kevin.mirror_moon_engine.rpg.model.Jx3Tween> tweens = Map.of();
    private static volatile com.ultimate_kevin.mirror_moon_engine.rpg.model.Jx3CastBar castStyles;
    private static volatile com.ultimate_kevin.mirror_moon_engine.rpg.model.Jx3SkillGuideCatalog skillGuide;
    private static volatile Map<String, com.ultimate_kevin.mirror_moon_engine.rpg.model.Jx3StaticMesh> meshes = Map.of();
    private static net.minecraft.client.gui.Font originalFont;
    private static final Map<String, net.minecraft.client.gui.Font> originalFonts = new HashMap<>();
    private static final Map<String, net.minecraft.client.gui.Font> borderFonts = new HashMap<>();
    private static final Map<net.minecraft.client.gui.Font, UiSkinDefinition.OriginalFont> originalFontMetrics = new java.util.IdentityHashMap<>();
    private static volatile UiSkinDefinition loadedDefinition;
    private static volatile Map<String,UiSkinDefinition.RuntimeDefault> runtimeDefaults=Map.of();
    private static volatile Map<String, java.util.List<com.ultimate_kevin.mirror_moon_engine.rpg.model.Jx3ParticleMaterials.Material>> particleMaterials = Map.of();
    private static volatile java.util.List<com.ultimate_kevin.mirror_moon_engine.rpg.model.Jx3SelectionCurves.Layer> selectionCurves = java.util.List.of();
    private static volatile com.ultimate_kevin.mirror_moon_engine.rpg.model.Jx3FacingProfile facingProfile;
    private static volatile java.util.List<com.ultimate_kevin.mirror_moon_engine.rpg.model.Jx3FacingProfile> facingLayers = java.util.List.of();
    private static volatile Map<String, java.util.List<com.ultimate_kevin.mirror_moon_engine.rpg.model.Jx3FacingProfile>> facingVariants = Map.of();

    private Jx3UiSkin() {}

    @SubscribeEvent
    public static void register(RegisterClientReloadListenersEvent event) {
        event.registerReloadListener((net.minecraft.server.packs.resources.ResourceManagerReloadListener) Jx3UiSkin::reload);
    }

    private static void reload(ResourceManager resources) {
        Jx3HeadTopSupport.reload(resources);
        sprites = Map.of();
        backpack = null;
        bagFilters=java.util.List.of();
        backpackFont = null;
        layouts = Map.of();
        tweens = Map.of();
        castStyles = null;
        skillGuide = null;
        meshes = Map.of();
        originalFont = null;
        originalFonts.clear();
        borderFonts.clear();
        originalFontMetrics.clear();
        loadedDefinition = null;
        runtimeDefaults=Map.of();
        particleMaterials = Map.of();
        selectionCurves = java.util.List.of();
        facingProfile = null;
        facingLayers = java.util.List.of();
        facingVariants = Map.of();
        var manifest = resources.getResource(MANIFEST);
        if (manifest.isEmpty()) return;
        try (var reader = new InputStreamReader(manifest.get().open(), StandardCharsets.UTF_8)) {
            var definition = SkillCodec.GSON.fromJson(reader, UiSkinDefinition.class);
            if (definition == null) throw new IllegalArgumentException("界面资源清单为空");
            definition.validate();
            if(definition.skillGuideCatalog!=null){
                var resource=resources.getResource(new ResourceLocation(definition.skillGuideCatalog)).orElseThrow();
                try(var guideReader=new InputStreamReader(resource.open(),StandardCharsets.UTF_8)){
                    var guide=SkillCodec.GSON.fromJson(guideReader,com.ultimate_kevin.mirror_moon_engine.rpg.model.Jx3SkillGuideCatalog.class);
                    guide.validate();skillGuide=guide;
                }
            }
            if(definition.castStylesTable!=null)castStyles=com.ultimate_kevin.mirror_moon_engine.rpg.model.Jx3CastBar.read(verifiedOriginalSource(resources,definition.castStylesTable,65536));
            if(definition.backpackFilters!=null)bagFilters=com.ultimate_kevin.mirror_moon_engine.rpg.model.Jx3BagFilters.read(verifiedOriginalSource(resources,definition.backpackFilters,65536));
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
            Jx3Layout backpackLayout = null;
            if (definition.backpackLayout != null) {
                var layout = resources.getResource(new ResourceLocation(definition.backpackLayout))
                        .orElseThrow(() -> new IllegalArgumentException("缺少背包原配置"));
                try (var in = layout.open()) {
                    var raw=in.readNBytes(4 * 1024 * 1024 + 1);
                    originalBackpack = Jx3BackpackLayout.read(raw);backpackLayout=Jx3Layout.read(raw);
                }
            }
            var originalLayouts = new HashMap<String, Jx3Layout>();
            if(backpackLayout!=null)originalLayouts.put("backpack",backpackLayout);
            for (var entry : definition.layouts.entrySet()) {
                var resource = resources.getResource(new ResourceLocation(entry.getValue()))
                        .orElseThrow(() -> new IllegalArgumentException("缺少原布局：" + entry.getKey()));
                try (var in = resource.open()) {
                    originalLayouts.put(entry.getKey(), Jx3Layout.read(in.readNBytes(4 * 1024 * 1024 + 1)));
                }
            }
            var originalMeshes = new HashMap<String, com.ultimate_kevin.mirror_moon_engine.rpg.model.Jx3StaticMesh>();
            var originalTweens = new HashMap<String, com.ultimate_kevin.mirror_moon_engine.rpg.model.Jx3Tween>();
            for(var entry:definition.tweens.entrySet())originalTweens.put(entry.getKey(),
                    com.ultimate_kevin.mirror_moon_engine.rpg.model.Jx3Tween.read(verifiedOriginalSource(resources,entry.getValue(),65536)));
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
            var originalFacingVariants = new HashMap<String, java.util.List<com.ultimate_kevin.mirror_moon_engine.rpg.model.Jx3FacingProfile>>();
            for (var entry : definition.particles.entrySet()) {
                try {
                    byte[] bytes = verifiedOriginalSource(resources, entry.getValue(), 4 * 1024 * 1024);
                    originalParticles.put(entry.getKey(), com.ultimate_kevin.mirror_moon_engine.rpg.model.Jx3ParticleMaterials.read(bytes,
                            name -> originalMaterialDefinitions.get(name.toLowerCase(java.util.Locale.ROOT))));
                    if(entry.getKey().equals("target/brackets")){
                        try{selectionCurves=com.ultimate_kevin.mirror_moon_engine.rpg.model.Jx3SelectionCurves.read(bytes);}
                        catch(IllegalArgumentException failure){com.mojang.logging.LogUtils.getLogger().warn("Original selection curve profile unavailable",failure);}
                    }
                    if (entry.getKey().equals("source/a2e9304d7574bfb9")) {
                        try {
                            facingLayers = com.ultimate_kevin.mirror_moon_engine.rpg.model.Jx3FacingProfile.readLayers(bytes);
                            facingProfile = facingLayers.get(0);
                        }
                        catch (Exception failure) { com.mojang.logging.LogUtils.getLogger().warn("Original facing base profile unavailable", failure); }
                    }
                    if (entry.getKey().startsWith("target/facing/")) {
                        String variant = entry.getKey().substring("target/facing/".length());
                        if (!variant.matches("(?:hollow/)?(?:30|60|90|135|180)")) throw new IllegalArgumentException("Unknown original facing variant");
                        originalFacingVariants.put(variant, com.ultimate_kevin.mirror_moon_engine.rpg.model.Jx3FacingProfile.readLayers(bytes));
                    }
                } catch (Exception failure) {
                    com.mojang.logging.LogUtils.getLogger().warn("Original particle materials unavailable: {}", entry.getKey(), failure);
                }
            }
            sprites = Map.copyOf(definition.sprites);
            facingVariants = Map.copyOf(originalFacingVariants);
            layouts = Map.copyOf(originalLayouts);
            tweens = Map.copyOf(originalTweens);
            meshes = Map.copyOf(originalMeshes);
            particleMaterials = Map.copyOf(originalParticles);
            backpack = originalBackpack;
            backpackFont = definition.backpackFont == null ? null : new ResourceLocation(definition.backpackFont);
            loadedDefinition = definition;
            runtimeDefaults=Map.copyOf(originalDefaults);
            Jx3CraftProfessions.reload(resources);
            Jx3LifeCraftCatalog.reload(resources);
            com.mojang.logging.LogUtils.getLogger().info("Loaded {} original UI slices from client {}",
                    sprites.size(), definition.clientVersion);
            if (!particleMaterials.isEmpty()) com.mojang.logging.LogUtils.getLogger().info(
                    "Loaded original material parameters for {} PSS files ({} material sections); only verified selection profiles are rendered",
                    particleMaterials.size(), particleMaterials.values().stream().mapToInt(java.util.List::size).sum());
        } catch (Exception failure) {
            com.mojang.logging.LogUtils.getLogger().warn("Original UI pack could not be loaded; retaining the existing UI", failure);
        }
    }

    public static Jx3BackpackLayout backpack() { return backpack; }
    public static java.util.List<com.ultimate_kevin.mirror_moon_engine.rpg.model.Jx3BagFilters.Filter> bagFilters(){return bagFilters;}
    public static Jx3Layout layout(String name) { return layouts.get(name); }
    public static com.ultimate_kevin.mirror_moon_engine.rpg.model.Jx3Tween tween(String name) {
        return tweens.getOrDefault(name,com.ultimate_kevin.mirror_moon_engine.rpg.model.Jx3Tween.EMPTY);
    }
    public static String presetLabel(String key,int index){
        return loadedDefinition==null?"":loadedDefinition.presetLabels.getOrDefault(key,Map.of()).getOrDefault(index,"");
    }
    public static String presetText(String key){return loadedDefinition==null?"":loadedDefinition.presetTexts.getOrDefault(key,"");}
    public static UiSkinDefinition.RuntimeDefault runtimeDefault(String name) { return runtimeDefaults.get(name); }
    public static com.ultimate_kevin.mirror_moon_engine.rpg.model.Jx3StaticMesh mesh(String name) { return meshes.get(name); }
    public static java.util.List<com.ultimate_kevin.mirror_moon_engine.rpg.model.Jx3ParticleMaterials.Material> particleMaterials(String name) {
        return particleMaterials.getOrDefault(name, java.util.List.of());
    }
    public static int particleMaterialFileCount() { return particleMaterials.size(); }
    public static java.util.List<com.ultimate_kevin.mirror_moon_engine.rpg.model.Jx3SelectionCurves.Layer> selectionCurves(){return selectionCurves;}
    public static com.ultimate_kevin.mirror_moon_engine.rpg.model.Jx3FacingProfile facingProfile() { return facingProfile; }
    public static java.util.List<com.ultimate_kevin.mirror_moon_engine.rpg.model.Jx3FacingProfile> facingLayers() { return facingLayers; }
    public static java.util.List<com.ultimate_kevin.mirror_moon_engine.rpg.model.Jx3FacingProfile> facingLayers(int angle) {
        return facingLayers(angle, false);
    }
    public static java.util.List<com.ultimate_kevin.mirror_moon_engine.rpg.model.Jx3FacingProfile> facingLayers(int angle, boolean hollow) {
        return facingVariants.getOrDefault((hollow ? "hollow/" : "") + angle,
                !hollow && angle == 60 ? facingLayers : java.util.List.of());
    }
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
    public static com.ultimate_kevin.mirror_moon_engine.rpg.model.Jx3CastBar castStyles() { return castStyles; }
    public static com.ultimate_kevin.mirror_moon_engine.rpg.model.Jx3SkillGuideCatalog skillGuide() { return skillGuide; }
    public static boolean hudReady() {
        return layouts.containsKey("player") && layouts.containsKey("target") && layouts.containsKey("actionbar")
                && has("player/image_health") && has("actionbar/slot_background");
    }

    public static net.minecraft.client.gui.Font backpackFont(net.minecraft.client.gui.Font fallback) {
        var face = backpackFont;
        if (face == null) return fallback;
        if (originalFont == null) originalFont = new net.minecraft.client.gui.Font(
                ignored -> ((com.ultimate_kevin.mirror_moon_engine.mixin.FontAccessor) fallback).mirrorMoon$getFontSet(face), false);
        if(loadedDefinition!=null&&loadedDefinition.fontSchemes.containsKey("0"))
            originalFontMetrics.putIfAbsent(originalFont,loadedDefinition.fontSchemes.get("0"));
        return originalFont;
    }

    public static net.minecraft.client.gui.Font font(int scheme) {
        var fallback = net.minecraft.client.Minecraft.getInstance().font;
        var definition = loadedDefinition;
        var spec = definition == null ? null : definition.fontSchemes.get(Integer.toString(scheme));
        if (spec == null) return backpackFont(fallback);
        var font = originalFonts.computeIfAbsent(Integer.toString(scheme), ignoredScheme -> new net.minecraft.client.gui.Font(
                ignored -> ((com.ultimate_kevin.mirror_moon_engine.mixin.FontAccessor) fallback)
                        .mirrorMoon$getFontSet(new ResourceLocation(spec.face)), false));
        originalFontMetrics.putIfAbsent(font,spec);
        return font;
    }

    public static float fontHeight(int scheme) {
        var definition = loadedDefinition;
        var spec = definition == null ? null : definition.fontSchemes.get(Integer.toString(scheme));
        return spec == null ? 8 : spec.lineHeight > 0 ? spec.lineHeight : spec.height;
    }

    static UiSkinDefinition.OriginalFont fontMetrics(net.minecraft.client.gui.Font font) {
        return originalFontMetrics.get(font);
    }

    static void registerFontMetrics(net.minecraft.client.gui.Font font,UiSkinDefinition.OriginalFont metrics){
        originalFontMetrics.put(font,metrics);
    }

    static net.minecraft.client.gui.Font borderFont(net.minecraft.client.gui.Font font) {
        var spec = fontMetrics(font);
        if (spec == null || spec.borderSize == 0 || spec.borderFace == null) return null;
        var fallback = net.minecraft.client.Minecraft.getInstance().font;
        return borderFonts.computeIfAbsent(spec.borderFace, face -> new net.minecraft.client.gui.Font(
                ignored -> ((com.ultimate_kevin.mirror_moon_engine.mixin.FontAccessor) fallback)
                        .mirrorMoon$getFontSet(new ResourceLocation(face)), false));
    }

    static int borderColor(net.minecraft.client.gui.Font font, int bodyColor) {
        var spec = fontMetrics(font);
        int alpha = (bodyColor & 0xFC000000) == 0 ? 255 : bodyColor >>> 24;
        return (spec.borderColor & 0xFFFFFF) | ((spec.borderColor >>> 24) * alpha / 255) << 24;
    }

    public static boolean fontVertical(int scheme) {
        var spec = loadedDefinition == null ? null : loadedDefinition.fontSchemes.get(Integer.toString(scheme));
        return spec != null && spec.vertical;
    }

    public static float verticalAdvance(int scheme) {
        var spec = loadedDefinition == null ? null : loadedDefinition.fontSchemes.get(Integer.toString(scheme));
        return spec == null || spec.verticalAdvance <= 0 ? fontHeight(scheme) : spec.verticalAdvance;
    }

    public static float columnWidth(int scheme) {
        var spec = loadedDefinition == null ? null : loadedDefinition.fontSchemes.get(Integer.toString(scheme));
        return spec == null || spec.columnWidth <= 0 ? fontHeight(scheme) : spec.columnWidth;
    }

    public static net.minecraft.network.chat.MutableComponent styledText(int scheme, String text) {
        var result = net.minecraft.network.chat.Component.literal(text);
        var definition = loadedDefinition;
        var spec = definition == null ? null : definition.fontSchemes.get(Integer.toString(scheme));
        if (spec != null) result.withStyle(style -> style.withFont(new ResourceLocation(spec.face))
                .withColor(net.minecraft.network.chat.TextColor.fromRgb(spec.color & 0xFFFFFF)));
        return result;
    }

    public static boolean originalFont(net.minecraft.client.gui.Font font) {
        return font == originalFont || originalFonts.containsValue(font);
    }

    public static int textColor(int scheme, String color, int fallback) {
        var definition = loadedDefinition;
        if (definition == null) return fallback;
        String key=color.toLowerCase(java.util.Locale.ROOT);
        if (definition.fontColors.containsKey(key)) return definition.fontColors.get(key);
        var spec = definition.fontSchemes.get(Integer.toString(scheme));
        return spec == null ? fallback : spec.color;
    }

    public static boolean has(String name) { return sprites.containsKey(name); }
    public static String originalText(String key,String fallback){var definition=loadedDefinition;return definition==null?fallback:definition.originalTexts.getOrDefault(key,fallback);}
    public static com.ultimate_kevin.mirror_moon_engine.rpg.model.Jx3MartialCatalog martialCatalog() {
        return loadedDefinition == null ? new com.ultimate_kevin.mirror_moon_engine.rpg.model.Jx3MartialCatalog() : loadedDefinition.martialCatalog;
    }
    public static String itemSprite(net.minecraft.world.item.ItemStack item) {
        var definition = loadedDefinition;
        if(item.getItem() instanceof com.ultimate_kevin.mirror_moon_engine.rpg.runtime.RpgRecipeBookItem)return sprites.containsKey("recipe_icon/245")?"recipe_icon/245":null;
        if (item.getItem() instanceof com.ultimate_kevin.mirror_moon_engine.rpg.runtime.RpgNativeStoneItem) {
            String key="stone/"+com.ultimate_kevin.mirror_moon_engine.rpg.runtime.RpgNativeStone.icon(item);
            return sprites.containsKey(key)?key:null;
        }
        if (item.getItem() instanceof com.ultimate_kevin.mirror_moon_engine.rpg.runtime.RpgNativeEquipmentItem) {
            String key="equipment/"+com.ultimate_kevin.mirror_moon_engine.rpg.runtime.RpgNativeEquipment.icon(item);
            return sprites.containsKey(key)?key:null;
        }
        return definition == null || item.isEmpty() ? null : definition.itemSprites.get(
                net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(item.getItem()).toString());
    }
    public static boolean drawItemIcon(GuiGraphics graphics,net.minecraft.world.item.ItemStack item,int x,int y,int size) {
        String sprite=itemSprite(item);
        if(sprite==null)return false;
        graphics.flush();
        return draw(graphics,sprite,x,y,size,size);
    }
    public static String itemQuality(net.minecraft.world.item.ItemStack item) {
        if(item.getItem() instanceof com.ultimate_kevin.mirror_moon_engine.rpg.runtime.RpgNativeStoneItem){
            var original=com.ultimate_kevin.mirror_moon_engine.rpg.runtime.RpgNativeStone.materialDefinition(item);
            if(original!=null)return "backpack/quality_"+switch(original.quality()){case 2->"green";case 3->"blue";case 4->"purple";case 5->"orange";default->"common";};
        }
        if(item.getItem() instanceof com.ultimate_kevin.mirror_moon_engine.rpg.runtime.RpgNativeEquipmentItem){
            var original=com.ultimate_kevin.mirror_moon_engine.rpg.runtime.RpgNativeEquipment.definition(item);
            if(original!=null)return "backpack/quality_"+switch(original.integer("Quality")){case 2->"green";case 3->"blue";case 4->"purple";case 5->"orange";default->"common";};
        }
        return "backpack/quality_"+switch(item.getRarity()){case COMMON->"common";case UNCOMMON->"green";case RARE->"blue";case EPIC->"purple";};
    }
    public static String animationFrame(String name,long elapsedMillis){var d=loadedDefinition;var a=d==null?null:d.animations.get(name);return a==null?null:a.frameAt(elapsedMillis);}
    public static String animationFrame(String name,long elapsedMillis,int loopCount){var d=loadedDefinition;var a=d==null?null:d.animations.get(name);return a==null?null:a.frameAt(elapsedMillis,loopCount);}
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
