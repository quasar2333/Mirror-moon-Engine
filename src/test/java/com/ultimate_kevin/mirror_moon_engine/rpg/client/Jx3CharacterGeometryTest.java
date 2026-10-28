package com.ultimate_kevin.mirror_moon_engine.rpg.client;

import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

class Jx3CharacterGeometryTest {
    @Test void nativeRoleEdgeAndFlowValuesUseTheirActualAncestorAndSiblingBounds() throws Exception {
        String source = System.getenv("JX3_MATERIAL_RESOURCES"); assumeTrue(source != null, "Original client layouts unavailable");
        var root = Path.of(source, "UI/Config/Default");
        var character = Jx3Layout.read(Files.readAllBytes(root.resolve("CharacterPanel.ini")));
        var info = Jx3Layout.read(Files.readAllBytes(root.resolve("CharInfo.ini")));
        var detail = Jx3Layout.read(Files.readAllBytes(root.resolve("CharInfoMore.ini")));
        var geometry = Jx3CharacterGeometry.of(character, info, detail, false);
        assertEquals(376, geometry.informationX()); assertEquals(604, geometry.width()); assertEquals(604, geometry.detailsX());
        assertEquals(new Jx3Layout.Rect(146,170,59,25), geometry.information().rectangle("Text_AttackValue",0,0));
        assertEquals(new Jx3Layout.Rect(144,198,59,25), geometry.information().rectangle("Text_ToughValue",0,0));
        assertEquals(832,Jx3CharacterGeometry.of(character,info,detail,true).width());
        assertEquals(149,geometry.details().within("Text_ClassInfoValue","Handle_Property",0,0).x());
        assertEquals(156,geometry.details().rectangle("Text_ClassInfoValue",0,0).x());
        assertEquals(geometry.details().rectangle("Text_ClassInfoLabel",0,0).y(),geometry.details().rectangle("Text_ClassInfoValue",0,0).y());
        // The source stays immutable; generic rectangles do not guess dynamic flow.
        assertEquals(2, info.rectangle("Text_AttackValue",0,0).x());
    }
}
