package com.ultimate_kevin.mirror_moon_engine.rpg.client;

import com.ultimate_kevin.mirror_moon_engine.rpg.model.Jx3EquipmentSlot;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

class Jx3SocketGeometryTest {
    @Test void sourceSummaryNumbersFollowTheirLabelsInsteadOfOverlappingTheirStoredCoordinates()throws Exception {
        String root=System.getenv("JX3_MATERIAL_RESOURCES");assumeTrue(root!=null,"Original client layout unavailable");
        var source=Jx3Layout.read(Files.readAllBytes(Path.of(root,"UI/Config/Default/RefinePanel.ini")));
        var layout=Jx3SocketGeometry.row(source,3,0);
        assertEquals(186,source.number("Text_DiamondSumNum","Left",0));
        assertEquals(208,layout.number("Text_DiamondSumNum","Left",0));
        assertEquals(291,layout.number("Text_DiamondSumLevel","Left",0));
        for(var pair:new String[][]{{"Text_NumTitle","Text_DiamondSumNum"},{"Text_LevelTitle","Text_DiamondSumLevel"}}){
            var label=layout.rectangle(pair[0],0,0);var value=layout.rectangle(pair[1],0,0);
            assertEquals(label.x()+label.width(),value.x());assertEquals(label.y(),value.y());
        }
    }
    @Test void sourceHeavySwordUsesTheSharedCangjianBoxTitleButOtherPositionsKeepTheirOwnTitles(){
        assertEquals("REFINE_SLOT_NAME_CANG_MELEE_WEAPON",Jx3SocketGeometry.titleKey(Jx3EquipmentSlot.BIG_SWORD,true));
        assertEquals(Jx3SocketGeometry.titleKey(Jx3EquipmentSlot.MELEE_WEAPON,true),Jx3SocketGeometry.titleKey(Jx3EquipmentSlot.BIG_SWORD,true));
        assertEquals("REFINE_SLOT_NAME_BANGLE",Jx3SocketGeometry.titleKey(Jx3EquipmentSlot.BANGLE,true));
    }
}
