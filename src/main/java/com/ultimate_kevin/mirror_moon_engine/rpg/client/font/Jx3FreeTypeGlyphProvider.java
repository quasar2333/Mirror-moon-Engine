package com.ultimate_kevin.mirror_moon_engine.rpg.client.font;

import com.google.gson.JsonParser;
import com.mojang.blaze3d.font.*;
import com.mojang.blaze3d.platform.NativeImage;
import it.unimi.dsi.fastutil.ints.IntSet;
import net.minecraft.client.gui.font.glyphs.BakedGlyph;
import net.minecraft.client.gui.font.glyphs.EmptyGlyph;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.HexFormat;
import java.util.function.Function;

/** Actual loaded advances and lazy grayscale/outlined glyphs from unchanged original TTFs. */
public final class Jx3FreeTypeGlyphProvider implements GlyphProvider {
    /** Identifies verified original glyphs when they enter a shared font atlas. */
    public interface OriginalSheet extends SheetGlyphInfo {
        int atlasX();
        int atlasY();
    }
    private final Jx3FreeTypeFont nativeFont;
    private final float ascent, oversample;
    private final int border;

    private Jx3FreeTypeGlyphProvider(byte[] bytes, String hash, float nativeSize, float ascent, float oversample, int border) {
        nativeFont = new Jx3FreeTypeFont(bytes, hash, nativeSize, oversample);
        this.ascent = ascent;
        this.oversample = nativeFont.oversample();
        this.border = border;
    }

    public static GlyphProvider load(ResourceManager resources, ResourceLocation file, float providerSize, float oversample) throws IOException {
        return load(resources,file,providerSize,oversample,-1);
    }

    public static GlyphProvider loadOriginal(ResourceManager resources, ResourceLocation file, float providerSize, float oversample, int border) throws IOException {
        if(border<0||border>4)throw new IllegalArgumentException("Invalid original outline radius");
        return load(resources,file,providerSize,oversample,border);
    }

    private static GlyphProvider load(ResourceManager resources, ResourceLocation file, float providerSize, float oversample, int selectedBorder) throws IOException {
        if (!file.getNamespace().equals("mirror_moon_engine")) return null;
        var resource = resources.getResource(new ResourceLocation("mirror_moon_engine", "ui/jx3_native_fonts.json"));
        if (resource.isEmpty()) return null;
        try (var input = resource.get().open()) {
            byte[] json = input.readNBytes(65537);
            if (json.length > 65536) throw new IOException("Original native font manifest is too large");
            var face = JsonParser.parseString(new String(json, StandardCharsets.UTF_8)).getAsJsonObject()
                    .getAsJsonObject("faces").getAsJsonObject(file.toString());
            if (face == null) return null;
            // An outline font is a separate atlas of the same verified original TTF.
            var source = face.has("source") ? new ResourceLocation(face.get("source").getAsString()) : file;
            int border = face.has("border") ? face.get("border").getAsInt() : 0;
            if(selectedBorder>=0)border=selectedBorder;
            if (!source.getNamespace().equals("mirror_moon_engine") || border < 0 || border > 4)
                throw new IOException("Invalid original outline font descriptor");
            byte[] bytes;
            try (var font = resources.getResourceOrThrow(source.withPrefix("font/")).open()) { bytes = font.readNBytes(16 * 1024 * 1024 + 1); }
            String hash = HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(bytes));
            if (!hash.equals(face.get("sha256").getAsString())) throw new IOException("Original font bytes differ from the native font manifest");
            float units = face.get("units").getAsFloat(), asc = face.get("ascent").getAsFloat(), desc = face.get("descent").getAsFloat();
            if (!Float.isFinite(units) || units <= 0 || !Float.isFinite(asc) || !Float.isFinite(desc) || asc <= desc)
                throw new IOException("Invalid original font em metrics");
            float size = providerSize * units / (asc - desc) * 2;
            return new Jx3FreeTypeGlyphProvider(bytes, hash, size, size * asc / units / 2,
                    Math.max(oversample,displayResolution()), border);
        } catch (java.security.GeneralSecurityException | IllegalArgumentException error) { throw new IOException("Invalid original native font", error); }
    }

    private static float displayResolution() {
        // Font providers load on resource workers. Use cached window dimensions, never GLFW calls here.
        var window=net.minecraft.client.Minecraft.getInstance().getWindow();
        double x=window.getScreenWidth()>0?window.getWidth()/(double)window.getScreenWidth():1;
        double y=window.getScreenHeight()>0?window.getHeight()/(double)window.getScreenHeight():1;
        return Jx3GlyphResolution.preferred(Math.max(1,Math.max(x,y)));
    }

    @Override public IntSet getSupportedGlyphs() { return nativeFont.characters(); }
    @Override public GlyphInfo getGlyph(int character) { return glyph(character, border); }
    public GlyphInfo glyph(int character, int border) {
        float advance = nativeFont.advance(character);
        if (advance < 0) return null;
        return new GlyphInfo() {
            @Override public float getAdvance() { return advance; }
            @Override public BakedGlyph bake(Function<SheetGlyphInfo, BakedGlyph> stitch) {
                var raster = nativeFont.raster(character, border);
                if (raster.width() == 0 || raster.height() == 0) return EmptyGlyph.INSTANCE;
                return stitch.apply(new OriginalSheet() {
                    private int atlasX,atlasY;
                    @Override public int atlasX(){return atlasX;}
                    @Override public int atlasY(){return atlasY;}
                    @Override public int getPixelWidth() { return raster.width(); }
                    @Override public int getPixelHeight() { return raster.height(); }
                    @Override public float getOversample() { return oversample; }
                    @Override public float getBearingX() { return raster.left() / oversample; }
                    @Override public float getBearingY() { return 3 + ascent - raster.top() / oversample; }
                    @Override public boolean isColored() { return false; }
                    @Override public void upload(int x, int y) {
                        atlasX=x;atlasY=y;
                        try (var image = new NativeImage(NativeImage.Format.LUMINANCE, raster.width(), raster.height(), false)) {
                            for (int row = 0; row < raster.height(); row++) for (int column = 0; column < raster.width(); column++)
                                image.setPixelLuminance(column, row, raster.pixels()[row * raster.width() + column]);
                            image.upload(0, x, y, false);
                        }
                    }
                });
            }
        };
    }
    @Override public void close() { nativeFont.close(); }
}
