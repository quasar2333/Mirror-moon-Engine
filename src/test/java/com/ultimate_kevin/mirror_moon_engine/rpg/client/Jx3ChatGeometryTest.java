package com.ultimate_kevin.mirror_moon_engine.rpg.client;

import java.nio.file.*;
import org.junit.jupiter.api.*;
import static org.junit.jupiter.api.Assertions.*;

class Jx3ChatGeometryTest {
    private Path root;
    @BeforeEach void requireLocalSource() {
        String path=System.getenv("JX3_MATERIAL_RESOURCES");
        Assumptions.assumeTrue(path!=null,"原资源保持本地；缺样本不算通过");root=Path.of(path);
        Assumptions.assumeTrue(Files.isRegularFile(root.resolve("ui/config/default/ChatPanel/ChatPanel_Normal.ini")));
    }
    private Jx3Layout read(String name)throws Exception{return Jx3Layout.read(Files.readAllBytes(root.resolve("ui/config/default/"+name)));}
    @Test void usesOriginalResizeEquationsInsteadOfScalingEveryChildUniformly() throws Exception {
        var source=read("ChatPanel/ChatPanel_Normal.ini");
        var actual=Jx3ChatGeometry.resize(source,376,140,false);
        assertEquals(376,actual.width());assertEquals(166,actual.height());
        assertEquals(new Jx3Layout.Rect(25,26,351,140),actual.rectangle("Handle_Message",0,0));
        assertEquals(new Jx3Layout.Rect(4,27,372,140),actual.rectangle("Shadow_Back",0,0));
        assertEquals(new Jx3Layout.Rect(5,148,18,18),actual.rectangle("Btn_End",0,0));
        assertEquals(new Jx3Layout.Rect(5,130,18,18),actual.rectangle("Btn_PageDown",0,0));
        assertEquals(68,actual.rectangle("Image_ScrollBg",0,0).height());
        assertEquals(400,source.width());assertEquals(300,source.height());
    }
    @Test void searchSpaceAndInputControlsKeepOriginalMarginsAndNames() throws Exception {
        var actual=Jx3ChatGeometry.resize(read("ChatPanel/ChatPanel_Normal.ini"),376,140,true);
        assertEquals(new Jx3Layout.Rect(25,53,351,113),actual.rectangle("Handle_Message",0,0));
        assertEquals(305,actual.rectangle("Edit_Search",0,0).width());
        assertEquals(336,actual.rectangle("CheckBox_Search",0,0).x());
        var input=Jx3ChatGeometry.input(read("EditBox.ini"),376);
        assertEquals(376,input.width());assertEquals(168,input.rectangle("Edit_Input",0,0).width());
        assertEquals(278,input.rectangle("Btn_Enter",0,0).x());
        assertThrows(IllegalArgumentException.class,()->Jx3ChatGeometry.input(input,100));
    }
}
