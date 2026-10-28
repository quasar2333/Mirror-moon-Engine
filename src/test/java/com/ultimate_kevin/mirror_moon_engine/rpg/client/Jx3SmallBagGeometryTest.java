package com.ultimate_kevin.mirror_moon_engine.rpg.client;

import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

class Jx3SmallBagGeometryTest {
    private Jx3Layout source()throws Exception{String root=System.getenv("JX3_MATERIAL_RESOURCES");assumeTrue(root!=null,"Original SmallBag source unavailable");return Jx3Layout.read(Files.readAllBytes(Path.of(root,"UI/Config/Default/SmallBagPanel.ini")));}
    @Test void originalFiveColumnPopupUsesDynamicListHeightAndItsAnchorBelow()throws Exception{
        var at=Jx3SmallBagGeometry.of(source(),8,new Jx3Layout.Rect(150,150,22,22),800,600);
        assertEquals(176,at.width());assertEquals(120,at.height());assertEquals(72,at.listHeight());
        assertEquals(172,at.y());assertTrue(at.downward());assertEquals(143,at.layout().number("Wnd_Title","Top",0));
    }
    @Test void originalThreeLineCapFlipsAboveAndKeepsTheArrowAtTheClampedAnchor()throws Exception{
        var at=Jx3SmallBagGeometry.of(source(),100,new Jx3Layout.Rect(0,500,22,22),800,600);
        assertEquals(169,at.height());assertEquals(121,at.listHeight());assertEquals(331,at.y());assertFalse(at.downward());assertEquals(0,at.x());assertEquals(11,at.arrowX());
    }
    @Test void originalFourChoiceMiniatureKeepsItsInsetBackgroundAndSourceArrow()throws Exception{
        String root=System.getenv("JX3_MATERIAL_RESOURCES");assumeTrue(root!=null);
        var source=Jx3Layout.read(Files.readAllBytes(Path.of(root,"UI/Config/Default/SmallBag_Min.ini")));
        var at=Jx3SmallBagGeometry.of(source,4,new Jx3Layout.Rect(150,150,20,20),800,600);
        assertEquals(100,at.width());assertEquals(35,at.height());assertEquals(24,at.listHeight());assertEquals(110,at.x());assertEquals(159,at.arrowX());
    }
}
