package com.ultimate_kevin.mirror_moon_engine.rpg.client.font;

import org.junit.jupiter.api.Test;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.util.Arrays;
import java.util.HexFormat;
import static org.junit.jupiter.api.Assertions.*;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

class Jx3FreeTypeFontTest {
    private Jx3FreeTypeFont font(float size, float samples) throws Exception {
        String root = System.getenv("JX3_MATERIAL_RESOURCES");
        assumeTrue(root != null, "Original font fixture required");
        byte[] bytes = Files.readAllBytes(Path.of(root, "UI/Font/fzht_GBK.ttf"));
        return new Jx3FreeTypeFont(bytes, HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(bytes)), size, samples);
    }

    @Test void usesLoadedHintedAdvancesForChineseLettersAndNumbers() throws Exception {
        try (var font = font(15, 4)) {
            assertEquals(22.5f, font.advance('剑') + font.advance('网') + font.advance('三'));
            assertEquals(5, font.advance('A'));
            assertEquals(5, font.advance('B'));
            assertEquals(5.5f, font.advance('C'));
            assertEquals(4, font.advance('0'));
            assertEquals(4, font.advance('1'));
            assertTrue(font.characters().contains('剑'));
            assertEquals(-1, font.advance(0x10FFFF));
        }
    }

    @Test void oversamplingChangesInkResolutionWithoutChangingLayoutAdvances() throws Exception {
        try (var two = font(15, 2); var four = font(15, 4)) {
            for (int character : "剑网三ABC01".codePoints().toArray()) assertEquals(two.advance(character), four.advance(character));
            var a = two.raster('剑', 0); var b = four.raster('剑', 0);
            assertTrue(b.width() >= a.width() * 2 - 2);
            assertTrue(b.height() >= a.height() * 2 - 2);
            assertTrue(Arrays.stream(toInts(b.pixels())).distinct().count() > 2, "Antialiased grayscale coverage was lost");
        }
    }

    private static int[] toInts(byte[] bytes) { int[] values = new int[bytes.length]; for (int i = 0; i < bytes.length; i++) values[i] = Byte.toUnsignedInt(bytes[i]); return values; }

    @Test void realStrokedOutlineExpandsInkWithoutChangingTheBodyOrAdvance() throws Exception {
        try (var font = font(15, 4)) {
            var body = font.raster('剑', 0);
            float advance = font.advance('剑');
            var outlined = font.raster('剑', 1);
            assertTrue(outlined.width() > body.width()); assertTrue(outlined.height() > body.height());
            assertTrue(outlined.left() < body.left()); assertTrue(outlined.top() > body.top());
            var thicker = font.raster('剑', 2);
            assertTrue(thicker.width() > outlined.width()); assertTrue(thicker.height() > outlined.height());
            assertEquals(advance, font.advance('剑'));
            assertArrayEquals(body.pixels(), font.raster('剑', 0).pixels());
            assertThrows(IllegalArgumentException.class, () -> font.raster('剑', 5));
        }
    }

    @Test void closesBothNativeFacesExactlyOnceAndRejectsUseAfterClose() throws Exception {
        int before = Jx3FreeTypeFont.liveFonts();
        var font = font(15, 4);
        assertEquals(before + 1, Jx3FreeTypeFont.liveFonts());
        font.close(); font.close();
        assertEquals(before, Jx3FreeTypeFont.liveFonts());
        assertThrows(IllegalStateException.class, () -> font.advance('剑'));
        assertThrows(IllegalStateException.class, () -> font.raster('剑', 0));
    }

    @Test void captionSizeLimitsSupportAllFourOriginalOutlineRadiiWithoutChangingBodyOrAdvance() throws Exception {
        int before=Jx3FreeTypeFont.liveFonts();
        float previousAdvance=0;
        for(int size:new int[]{20,24,32}){
            try(var font=font(size,4)){
                float advance=font.advance('剑');assertTrue(advance>previousAdvance);previousAdvance=advance;
                var body=font.raster('剑',0);var previous=body;
                for(int radius=1;radius<=4;radius++){
                    var stroke=font.raster('剑',radius);
                    assertTrue(stroke.width()>previous.width());assertTrue(stroke.height()>previous.height());
                    assertEquals(advance,font.advance('剑'));previous=stroke;
                }
                assertArrayEquals(body.pixels(),font.raster('剑',0).pixels());
            }
        }
        assertEquals(before,Jx3FreeTypeFont.liveFonts());
    }

    @Test void invalidFontDataAndDimensionsDoNotLeakNativeFaces() {
        int before = Jx3FreeTypeFont.liveFonts();
        assertThrows(IllegalStateException.class, () -> new Jx3FreeTypeFont(new byte[]{1, 2, 3, 4}, "invalid-fixture", 15, 4));
        assertThrows(IllegalArgumentException.class, () -> new Jx3FreeTypeFont(new byte[]{1}, "invalid-fixture", 15, 0));
        assertEquals(before, Jx3FreeTypeFont.liveFonts());
    }

    @Test void retinaRasterAddsInkResolutionWhileKeepingOriginalLoadedAdvances() throws Exception {
        try(var old=font(15,4);var retina=font(15,8)){
            assertEquals(8,retina.oversample());
            for(int c:"剑网三ABC012".codePoints().toArray())assertEquals(old.advance(c),retina.advance(c));
            var a=old.raster('剑',0);var b=retina.raster('剑',0);
            assertTrue(b.width()>=2*a.width()-2);assertTrue(b.height()>=2*a.height()-2);
        }
    }

    @Test void allOriginalFacesBoundLargeRetinaGlyphsAndOutlinesWithoutLeaking() throws Exception {
        String root=System.getenv("JX3_MATERIAL_RESOURCES");assumeTrue(root!=null,"Original fonts required");
        int before=Jx3FreeTypeFont.liveFonts();
        for(String name:new String[]{"fzht_GBK.ttf","fzxk.ttf","FangZhengKaiTi-GBK.ttf","fzjz.ttf"}){
            byte[] data=Files.readAllBytes(Path.of(root,"UI/Font",name));
            String hash=HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(data));
            for(int size:new int[]{15,32,64,128})try(var face=new Jx3FreeTypeFont(data,hash,size,8)){
                assertTrue(face.oversample()>=1&&face.oversample()<=8);
                for(int c:"剑网三AgyW９".codePoints().toArray())for(int radius=0;radius<=4;radius++){
                    var raster=face.raster(c,radius);assertTrue(raster.width()<=254&&raster.height()<=254,name+" atlas overflow at"+size);
                }
            }
        }
        assertEquals(before,Jx3FreeTypeFont.liveFonts());
    }
}
