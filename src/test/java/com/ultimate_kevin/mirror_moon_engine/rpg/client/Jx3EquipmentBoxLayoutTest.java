package com.ultimate_kevin.mirror_moon_engine.rpg.client;

import java.nio.charset.StandardCharsets;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class Jx3EquipmentBoxLayoutTest {
    private static Jx3Layout source() {
        return Jx3Layout.read(("[CharacterPanel]\n._WndType=WndFrame\nWidth=420\nHeight=500\n"
                + "[Handle_Equit]\n._WndType=Handle\n._Parent=CharacterPanel\nLeft=0\nTop=5\n"
                + "[Box_Helm]\n._WndType=Box\n._Parent=Handle_Equit\nLeft=31\nTop=62\nWidth=44\nHeight=44\n")
                .getBytes(StandardCharsets.US_ASCII));
    }
    @Test void originalFortyFourPixelControlKeepsHalfPixelParentAndChildOrigin() {
        assertEquals(new Jx3ControlLayout.Box(15.5,33.5,22,22),Jx3EquipmentBoxLayout.bounds(source(),"Box_Helm"));
    }
    @Test void nativeSixteenPixelAnchorAndFractionalShiftRecoverFullOriginalIcon() {
        var box=Jx3EquipmentBoxLayout.bounds(source(),"Box_Helm");
        int x=Jx3EquipmentBoxLayout.nativeOrigin(box.x(),box.width());
        assertEquals(18,x);
        assertEquals(.5f,Jx3EquipmentBoxLayout.shift(box.x(),box.width(),x));
        assertEquals(box.x(),x-3+Jx3EquipmentBoxLayout.shift(box.x(),box.width(),x));
        assertEquals(box.x()+box.width(),x+19+Jx3EquipmentBoxLayout.shift(box.x(),box.width(),x));
    }
    @Test void fullEquipmentControlAcceptsEdgesOutsideMinecraftSixteenPixelCenter() {
        var box=Jx3EquipmentBoxLayout.bounds(source(),"Box_Helm");
        assertTrue(box.contains(15.5,33.5));assertTrue(box.contains(37.499,55.499));
        assertFalse(box.contains(37.5,45));assertFalse(box.contains(20,55.5));
    }
    @Test void integerAlignedControlsNeedNoResidualTranslation() {
        assertEquals(23,Jx3EquipmentBoxLayout.nativeOrigin(20,22));
        assertEquals(0,Jx3EquipmentBoxLayout.shift(20,22,23));
    }
    @Test void originalThirtyFourPixelAmmoPouchDoesNotInheritNormalEquipmentSize() {
        int anchor=Jx3EquipmentBoxLayout.nativeOrigin(15.5,17);
        assertEquals(16,anchor);
        assertEquals(0,Jx3EquipmentBoxLayout.shift(15.5,17,anchor));
        assertEquals(15.5,anchor+8-17*.5);
    }
}
