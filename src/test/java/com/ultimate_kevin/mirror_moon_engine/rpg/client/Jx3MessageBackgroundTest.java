package com.ultimate_kevin.mirror_moon_engine.rpg.client;

import java.nio.file.*;
import java.util.*;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class Jx3MessageBackgroundTest {
    private static Jx3Layout original()throws Exception{
        String root=System.getenv("JX3_MATERIAL_RESOURCES");org.junit.jupiter.api.Assumptions.assumeTrue(root!=null,"Original MessageBox unavailable");
        return Jx3Layout.read(Files.readAllBytes(Path.of(root,"UI/Config/Default/MessageBox/MessageBox.ini")));
    }
    private static Map<String,Jx3MessageBackground.Frame> frames(){
        return Map.of("Image_Bg",new Jx3MessageBackground.Frame(256,75),
                "Image_Bg_OrnamentCenterUp",new Jx3MessageBackground.Frame(104,16),
                "Image_Bg_OrnamentCenterDown",new Jx3MessageBackground.Frame(340,28));
    }
    @Test void originalBackgroundKeepsFractionalEdgesWhenTheMessageWidens()throws Exception{
        var source=original();var normal=Jx3MessageBackground.plan(source,frames(),100,60,237,61).get(0);
        var wide=Jx3MessageBackground.plan(source,frames(),100,60,400,61).get(0);
        assertEquals(10,normal.imageType());assertEquals(9,normal.quads().size());
        assertEquals(86,normal.x());assertEquals(60,normal.y());assertEquals(265,normal.width());assertEquals(61,normal.height());
        assertEquals(256/6f,normal.quads().get(0).width());assertEquals(75/6f,normal.quads().get(0).height());
        assertEquals(normal.quads().get(0).width(),wide.quads().get(0).width());
        assertEquals(256/3f,normal.quads().get(4).sourceWidth());
        assertEquals(normal.width()*normal.height(),normal.quads().stream().mapToDouble(q->q.width()*q.height()).sum(),.01);
    }
    @Test void originalAutoSizedOrnamentsUseTheActualFramesBeforeSiblingAnchoring()throws Exception{
        var images=Jx3MessageBackground.plan(original(),frames(),100,60,300,70);
        assertEquals(3,images.size());var up=images.get(1);var down=images.get(2);
        assertEquals(52,up.width());assertEquals(8,up.height());assertEquals(170,down.width());assertEquals(14,down.height());
        assertEquals(60,up.y());assertEquals(116,down.y());
        var bg=images.get(0);
        assertEquals(bg.x()+(bg.width()-down.width())/2,down.x());
        assertEquals(bg.x()+(bg.width()-up.width())/2+40,up.x());
    }
    @Test void shortNoticesHideOrnamentsThatCannotFitInsteadOfSquashingThem()throws Exception{
        var images=Jx3MessageBackground.plan(original(),frames(),100,60,60,50);
        assertEquals(List.of("Image_Bg"),images.stream().map(Jx3MessageBackground.Image::section).toList());
        assertEquals(88,images.get(0).width());assertEquals(9,images.get(0).quads().size());
    }
    @Test void resizingTheDialogLeavesTheOriginalLayoutAndFrameMetadataUntouched()throws Exception{
        var layout=original();int originalWidth=layout.number("Image_Bg","Width",0);
        var metadata=frames();Jx3MessageBackground.plan(layout,metadata,100,60,300,70);Jx3MessageBackground.plan(layout,metadata,100,60,60,50);
        assertEquals(originalWidth,layout.number("Image_Bg","Width",0));
        assertEquals(90,layout.number("Image_Bg_OrnamentCenterDown","Width",0));assertEquals(340,metadata.get("Image_Bg_OrnamentCenterDown").width());
    }
}
