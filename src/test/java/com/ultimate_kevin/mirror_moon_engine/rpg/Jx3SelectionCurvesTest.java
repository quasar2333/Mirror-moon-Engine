package com.ultimate_kevin.mirror_moon_engine.rpg;

import com.ultimate_kevin.mirror_moon_engine.rpg.model.Jx3SelectionCurves;
import org.junit.jupiter.api.Test;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.file.Files;
import java.nio.file.Path;
import static org.junit.jupiter.api.Assertions.*;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

class Jx3SelectionCurvesTest {
    private byte[] original() throws Exception {
        var path=Path.of("examples/acceptance/jx3-original-target-brackets.pss");
        assumeTrue(Files.isRegularFile(path),"Restore the private original selection PSS before source checks");
        var bytes=Files.readAllBytes(path);
        assertEquals("195d1c788ce2b6bc429c56684270758846f0ec04598951a729df403b9a33d772",java.util.HexFormat.of().formatHex(java.security.MessageDigest.getInstance("SHA-256").digest(bytes)));
        return bytes;
    }
    @Test void readsBothActualCompiledSizeTablesAndConstantColors() throws Exception {
        var layers=Jx3SelectionCurves.read(original());assertEquals(2,layers.size());
        for(var layer:layers){
            assertEquals(1.6f,layer.lifetimeSeconds(),.000001f);assertEquals(61,layer.sizeSamples().size());
            assertEquals(new Jx3SelectionCurves.Size(100,100,100),layer.baseSize());
            assertEquals(90,layer.sizeSamples().get(0).x());assertEquals(100,layer.sizeSamples().get(30).x());assertEquals(90,layer.sizeSamples().get(60).x());
            assertEquals(254/255f,layer.color().red(),.000001f);assertEquals(1,layer.color().alpha());
        }
    }
    @Test void interpolatesTheOriginalCurveAndKeepsHeightConstant() throws Exception {
        var layer=Jx3SelectionCurves.read(original()).get(0);double life=layer.lifetimeSeconds();
        assertEquals(.9,layer.sizeAt(0).x(),.000001);assertEquals(.95,layer.sizeAt(life/4).x(),.000001);
        assertEquals(1,layer.sizeAt(life/2).x(),.000001);assertEquals(.95,layer.sizeAt(life*3/4).x(),.000001);
        assertEquals(.9,layer.sizeAt(life).x(),.000001);assertEquals(1,layer.sizeAt(life/4).y(),.000001);
    }
    @Test void rejectsNewLayoutsAnimatedColorsAndInvalidLifetimeBeforeRendering() throws Exception {
        var original=original();
        for(int[] mutation:new int[][]{{4,123},{24,0},{4565+296,6},{4565+880,61},{4565+520,Float.floatToRawIntBits(Float.NaN)},{4565+560+16,Float.floatToRawIntBits(.5f)}}){
            var bytes=original.clone();ByteBuffer.wrap(bytes).order(ByteOrder.LITTLE_ENDIAN).putInt(mutation[0],mutation[1]);
            assertThrows(IllegalArgumentException.class,()->Jx3SelectionCurves.read(bytes));
        }
        assertThrows(IllegalArgumentException.class,()->Jx3SelectionCurves.read(java.util.Arrays.copyOf(original,7796)));
    }
}
