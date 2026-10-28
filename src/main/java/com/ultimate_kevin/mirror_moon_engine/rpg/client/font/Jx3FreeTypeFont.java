package com.ultimate_kevin.mirror_moon_engine.rpg.client.font;

import com.sun.jna.*;
import com.sun.jna.ptr.IntByReference;
import com.sun.jna.ptr.PointerByReference;
import it.unimi.dsi.fastutil.ints.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;

/** FreeType C ABI; NativeLong follows the platform's C long width, independently of pointer width. */
public final class Jx3FreeTypeFont implements AutoCloseable {
    private static final class Api { static final NativeLibrary LIBRARY = Jx3FreeTypeResources.load(); }
    private static final ConcurrentHashMap<String, Int2IntMap> CHARMAPS = new ConcurrentHashMap<>();
    private static final AtomicInteger LIVE = new AtomicInteger();
    private static final SlotHeader SLOT_LAYOUT = new SlotHeader();
    private static final int ADVANCE_OFFSET = SLOT_LAYOUT.offset("advance");
    private static final int BITMAP_OFFSET = SLOT_LAYOUT.offset("bitmap");
    private static final int LEFT_OFFSET = SLOT_LAYOUT.offset("bitmapLeft");
    private static final int TOP_OFFSET = SLOT_LAYOUT.offset("bitmapTop");
    private final Memory bytes;
    private Pointer library, metricsFace, rasterFace, metricsSlot, rasterSlot;
    private final Int2IntMap charmap;
    private final float oversample;
    private boolean closed;

    public Jx3FreeTypeFont(byte[] font, String hash, float nativeSize, float oversample) {
        if (font.length == 0 || font.length > 16 * 1024 * 1024 || !Float.isFinite(nativeSize) || nativeSize < 1 || nativeSize > 128
                || !Float.isFinite(oversample) || oversample < 1 || oversample > 8) throw new IllegalArgumentException("Invalid original font dimensions");
        bytes = new Memory(font.length);
        bytes.write(0, font, 0, font.length);
        Int2IntMap characters;
        try {
            var output = new PointerByReference();
            check(call("FT_Init_FreeType", output), "initialize"); library = output.getValue();
            metricsFace = face(font.length, nativeSize);
            var header = new FaceHeader(metricsFace);
            long span = Math.max(header.bbox.xMax.longValue()-header.bbox.xMin.longValue(),
                    header.bbox.yMax.longValue()-header.bbox.yMin.longValue());
            this.oversample = Jx3GlyphResolution.bounded(oversample,nativeSize,span/(double)Short.toUnsignedInt(header.unitsPerEm));
            rasterFace = face(font.length, nativeSize * this.oversample / 2);
            metricsSlot = new FaceHeader(metricsFace).glyph;
            rasterSlot = new FaceHeader(rasterFace).glyph;
            characters = CHARMAPS.computeIfAbsent(hash, ignored -> readCharmap());
        } catch (RuntimeException | Error error) {
            release();
            throw error;
        }
        charmap = characters;
        LIVE.incrementAndGet();
    }

    private Pointer face(int length, float size) {
        var output = new PointerByReference();
        check(call("FT_New_Memory_Face", library, bytes, new NativeLong(length), new NativeLong(0), output), "open face");
        Pointer face = output.getValue();
        try {
            long fixed = Math.round(size * 64);
            check(call("FT_Set_Char_Size", face, new NativeLong(fixed), new NativeLong(fixed), 0, 0), "set size");
            return face;
        } catch (RuntimeException | Error error) {
            call("FT_Done_Face", face); throw error;
        }
    }

    private Int2IntMap readCharmap() {
        var result = new Int2IntOpenHashMap();
        var index = new IntByReference();
        long character = ((NativeLong) Api.LIBRARY.getFunction("FT_Get_First_Char").invoke(NativeLong.class, new Object[]{metricsFace, index})).longValue();
        while (index.getValue() != 0) {
            if (character >= 0 && character <= Character.MAX_CODE_POINT) result.put((int) character, index.getValue());
            long next = ((NativeLong) Api.LIBRARY.getFunction("FT_Get_Next_Char").invoke(NativeLong.class, new Object[]{metricsFace, new NativeLong(character), index})).longValue();
            if (index.getValue() != 0 && next <= character) throw new IllegalArgumentException("Invalid original font character map");
            character = next;
        }
        return Int2IntMaps.unmodifiable(result);
    }

    public IntSet characters() { return charmap.keySet(); }
    public float oversample() { return oversample; }
    public static int liveFonts() { return LIVE.get(); }

    public synchronized float advance(int character) {
        open();
        int index = charmap.get(character);
        if (index == 0) return -1;
        check(call("FT_Load_Glyph", metricsFace, index, 0x10200), "load metrics");
        // The source cache uses glyphslot.advance.x >> 6, not FT_Get_Advance's fast path.
        return (metricsSlot.getNativeLong(ADVANCE_OFFSET).longValue() >> 6) * .5f;
    }

    public record Raster(int width, int height, int left, int top, byte[] pixels) {}

    public synchronized Raster raster(int character, int border) {
        open();
        if (border < 0 || border > 4) throw new IllegalArgumentException("Invalid original glyph border");
        int index = charmap.get(character);
        if (index == 0) return new Raster(0, 0, 0, 0, new byte[0]);
        check(call("FT_Load_Glyph", rasterFace, index, border == 0 ? 0x10204 : 0x10200), "load raster");
        if (border == 0) return copy(new Bitmap(rasterSlot.share(BITMAP_OFFSET)), rasterSlot.getInt(LEFT_OFFSET), rasterSlot.getInt(TOP_OFFSET));
        var glyph = new PointerByReference();
        var stroker = new PointerByReference();
        check(call("FT_Get_Glyph", rasterSlot, glyph), "copy outline");
        try {
            check(call("FT_Stroker_New", library, stroker), "create stroker");
            try {
                // Native source passes round cap=1 and bevel join=1.
                Api.LIBRARY.getFunction("FT_Stroker_Set").invokeVoid(new Object[]{stroker.getValue(), new NativeLong(Math.round(border * oversample * 32)), 1, 1, new NativeLong(0)});
                check(call("FT_Glyph_StrokeBorder", glyph, stroker.getValue(), (byte) 0, (byte) 1), "stroke outline");
                check(call("FT_Glyph_To_Bitmap", glyph, 0, null, (byte) 1), "rasterize outline");
                var image = new BitmapGlyph(glyph.getValue());
                return copy(image.bitmap, image.left, image.top);
            } finally { if (stroker.getValue() != null) Api.LIBRARY.getFunction("FT_Stroker_Done").invokeVoid(new Object[]{stroker.getValue()}); }
        } finally { if (glyph.getValue() != null) Api.LIBRARY.getFunction("FT_Done_Glyph").invokeVoid(new Object[]{glyph.getValue()}); }
    }

    private Raster copy(Bitmap bitmap, int left, int top) {
        if (bitmap.width < 0 || bitmap.rows < 0 || bitmap.width > 2048 || bitmap.rows > 2048) throw new IllegalArgumentException("Invalid glyph bitmap bounds");
        byte[] pixels = new byte[bitmap.width * bitmap.rows];
        int mode = Byte.toUnsignedInt(bitmap.pixelMode);
        if (pixels.length != 0 && bitmap.buffer == null) throw new IllegalArgumentException("Missing glyph bitmap");
        if (pixels.length != 0 && mode != 1 && mode != 2) throw new IllegalArgumentException("Unsupported original glyph pixel mode: " + mode);
        for (int y = 0; y < bitmap.rows; y++) {
            if (mode == 2) bitmap.buffer.read((long) y * bitmap.pitch, pixels, y * bitmap.width, bitmap.width);
            else for (int x = 0; x < bitmap.width; x++) pixels[y * bitmap.width + x] = (byte) ((bitmap.buffer.getByte((long) y * bitmap.pitch + x / 8) & 0x80 >> x % 8) != 0 ? 255 : 0);
        }
        return new Raster(bitmap.width, bitmap.rows, left, top, pixels);
    }

    private static int call(String name, Object... args) { return Api.LIBRARY.getFunction(name).invokeInt(args); }
    private static void check(int result, String operation) { if (result != 0) throw new IllegalStateException("FreeType " + operation + ": " + result); }
    private void open() { if (closed) throw new IllegalStateException("Original font is closed"); }
    @Override public synchronized void close() { if (!closed) { closed = true; release(); LIVE.decrementAndGet(); } }
    private void release() {
        if (rasterFace != null) { call("FT_Done_Face", rasterFace); rasterFace = null; }
        if (metricsFace != null) { call("FT_Done_Face", metricsFace); metricsFace = null; }
        if (library != null) { call("FT_Done_FreeType", library); library = null; }
        bytes.close();
    }

    @Structure.FieldOrder({"data", "finalizer"}) public static class Generic extends Structure { public Pointer data, finalizer; }
    @Structure.FieldOrder({"x", "y"}) public static class Vector extends Structure { public NativeLong x, y; }
    @Structure.FieldOrder({"xMin", "yMin", "xMax", "yMax"}) public static class BBox extends Structure { public NativeLong xMin, yMin, xMax, yMax; }
    @Structure.FieldOrder({"numFaces", "faceIndex", "faceFlags", "styleFlags", "numGlyphs", "familyName", "styleName", "numFixedSizes", "availableSizes", "numCharmaps", "charmaps", "generic", "bbox", "unitsPerEm", "ascender", "descender", "height", "maxAdvanceWidth", "maxAdvanceHeight", "underlinePosition", "underlineThickness", "glyph"})
    public static class FaceHeader extends Structure {
        public NativeLong numFaces, faceIndex, faceFlags, styleFlags, numGlyphs;
        public Pointer familyName, styleName; public int numFixedSizes; public Pointer availableSizes;
        public int numCharmaps; public Pointer charmaps; public Generic generic = new Generic(); public BBox bbox = new BBox();
        public short unitsPerEm, ascender, descender, height, maxAdvanceWidth, maxAdvanceHeight, underlinePosition, underlineThickness;
        public Pointer glyph;
        FaceHeader(Pointer pointer) { super(pointer); read(); }
    }
    @Structure.FieldOrder({"width", "height", "horiBearingX", "horiBearingY", "horiAdvance", "vertBearingX", "vertBearingY", "vertAdvance"})
    public static class Metrics extends Structure { public NativeLong width, height, horiBearingX, horiBearingY, horiAdvance, vertBearingX, vertBearingY, vertAdvance; }
    @Structure.FieldOrder({"rows", "width", "pitch", "buffer", "numGrays", "pixelMode", "paletteMode", "palette"})
    public static class Bitmap extends Structure {
        public int rows, width, pitch; public Pointer buffer; public short numGrays; public byte pixelMode, paletteMode; public Pointer palette;
        public Bitmap() {}
        Bitmap(Pointer pointer) { super(pointer); read(); }
    }
    @Structure.FieldOrder({"library", "face", "next", "glyphIndex", "generic", "metrics", "linearHoriAdvance", "linearVertAdvance", "advance", "format", "bitmap", "bitmapLeft", "bitmapTop"})
    public static class SlotHeader extends Structure {
        public Pointer library, face, next; public int glyphIndex; public Generic generic = new Generic(); public Metrics metrics = new Metrics();
        public NativeLong linearHoriAdvance, linearVertAdvance; public Vector advance = new Vector(); public int format;
        public Bitmap bitmap = new Bitmap(); public int bitmapLeft, bitmapTop;
        int offset(String field) { return fieldOffset(field); }
    }
    @Structure.FieldOrder({"library", "clazz", "format", "advance"})
    public static class GlyphHeader extends Structure { public Pointer library, clazz; public int format; public Vector advance = new Vector(); }
    @Structure.FieldOrder({"root", "left", "top", "bitmap"})
    public static class BitmapGlyph extends Structure {
        public GlyphHeader root = new GlyphHeader(); public int left, top; public Bitmap bitmap = new Bitmap();
        BitmapGlyph(Pointer pointer) { super(pointer); read(); }
    }
}
