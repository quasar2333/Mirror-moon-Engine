package com.ultimate_kevin.mirror_moon_engine.rpg;

import com.ultimate_kevin.mirror_moon_engine.rpg.asset.*;
import com.ultimate_kevin.mirror_moon_engine.rpg.model.*;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.joml.Matrix4f;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;
import java.util.zip.*;
import static org.junit.jupiter.api.Assertions.*;

class AnimationWorkshopTest {
    @TempDir Path dir;
    private static AssetBundle actor()throws Exception{return AssetImporter.read(List.of(Path.of("examples/workshop/martial-actor.zip")));}
    private static byte[] png(int size)throws Exception{var out=new ByteArrayOutputStream();javax.imageio.ImageIO.write(new java.awt.image.BufferedImage(size,size,2),"png",out);return out.toByteArray();}
    private static String project()throws Exception{return """
        {"resolution":{"width":16,"height":16},"textures":[{"source":"data:image/png;base64,%s"}],
         "elements":[{"uuid":"cube0001","type":"cube","from":[0,0,0],"to":[2,4,2],"origin":[4,4,0],"rotation":[10,20,30],"box_uv":true,"uv_offset":[0,0]}],
         "outliner":[{"uuid":"bone0001","name":"right_arm","origin":[4,4,0],"children":["cube0001"]}],
         "animations":[{"name":"animation.test","length":1,"loop":"loop","animators":{"bone0001":{"keyframes":[
         {"channel":"rotation","time":0.5,"interpolation":"catmullrom","data_points":[{"x":"45","y":"20","z":"30"}]},
         {"channel":"position","time":0.5,"data_points":[{"x":"16","y":"8","z":"4"}]}]}}}]}
        """.formatted(Base64.getEncoder().encodeToString(png(16)));}
    @Test void nativeBlockbenchPreservesMirroredGeometryAndMotion()throws Exception{
        var m=BlockbenchImporter.read("native",project().getBytes(StandardCharsets.UTF_8)).model();var b=m.bones.get("right_arm");var c=b.cubes().get(0);
        assertEquals(-2,c.origin().x());assertEquals(-4,b.pivot().x());assertEquals(new BedrockModel.Vec(-10,-20,30),c.rotation());
        var a=m.animations.get("animation.test");assertTrue(a.loop());assertEquals(new BedrockModel.Vec(-45,-20,30),a.bones().get("right_arm").rotation().sample(.5f));
        assertEquals(new BedrockModel.Vec(-16,8,4),a.bones().get("right_arm").position().sample(.5f));
    }
    @Test void blockbenchV5GroupReferencesAndZeroLengthStaticPoseImport()throws Exception{
        var p=com.google.gson.JsonParser.parseString(project()).getAsJsonObject();var groups=p.getAsJsonArray("outliner").deepCopy();p.add("groups",groups);var refs=new com.google.gson.JsonArray();refs.add("bone0001");p.add("outliner",refs);p.getAsJsonArray("animations").get(0).getAsJsonObject().addProperty("length",0);
        assertEquals(1,BlockbenchImporter.read("v5",p.toString().getBytes(StandardCharsets.UTF_8)).model().bones.size());
    }
    @Test void highDensityTextureKeepsOriginalUvGeometryAnimationAndPortablePackage()throws Exception{
        var p=com.google.gson.JsonParser.parseString(project()).getAsJsonObject();
        byte[] texture=png(32);
        p.getAsJsonArray("textures").get(0).getAsJsonObject().addProperty("source","data:image/png;base64,"+Base64.getEncoder().encodeToString(texture));
        var file=dir.resolve("高分辨率.bbmodel");Files.writeString(file,p.toString());
        var imported=AssetImporter.read(List.of(file));var roundtrip=AssetBundle.decode(imported.encode());
        assertArrayEquals(texture,roundtrip.texture());assertEquals(16,roundtrip.model().textureWidth);assertEquals(16,roundtrip.model().textureHeight);
        var original=BlockbenchImporter.read("original",project().getBytes(StandardCharsets.UTF_8)).model();
        assertEquals(original.bones,roundtrip.model().bones);assertEquals(original.animations,roundtrip.model().animations);
        assertEquals(1/8f,Math.abs(roundtrip.model().bones.get("right_arm").cubes().get(0).faces().get("north").width())/roundtrip.model().textureWidth);
        var skill=new SkillDefinition();skill.motion.asset=imported.id();skill.motion.animation="animation.test";
        var zip=dir.resolve("技能.zip");new SkillPackage(skill,Map.of(imported.id(),imported),Map.of()).write(zip);
        assertArrayEquals(texture,SkillPackage.read(zip).models().get(imported.id()).texture());
    }

    @Test void nativeTopFaceAndEmptyEventTrackMatchBedrockExport()throws Exception{
        var project=com.google.gson.JsonParser.parseString(project()).getAsJsonObject();var cube=project.getAsJsonArray("elements").get(0).getAsJsonObject();cube.addProperty("box_uv",false);cube.add("faces",com.google.gson.JsonParser.parseString("{\"up\":{\"texture\":0,\"uv\":[1,2,5,6]}}").getAsJsonObject());project.getAsJsonArray("animations").get(0).getAsJsonObject().getAsJsonObject("animators").add("effects",com.google.gson.JsonParser.parseString("{\"keyframes\":[]}"));
        var asset=BlockbenchImporter.read("face",project.toString().getBytes(StandardCharsets.UTF_8));
        var raw=BedrockModel.json(asset.geometry()).getAsJsonArray("minecraft:geometry").get(0).getAsJsonObject().getAsJsonArray("bones").get(0).getAsJsonObject().getAsJsonArray("cubes").get(0).getAsJsonObject().getAsJsonObject("uv").getAsJsonObject("up");
        assertEquals("[5.0,6.0]",raw.get("uv").toString());assertEquals("[-4.0,-4.0]",raw.get("uv_size").toString());
        assertEquals(new BedrockModel.UV(5,2,-4,4),asset.model().bones.get("right_arm").cubes().get(0).faces().get("up"));
    }
    @Test void nativeHierarchyMatchesMirroredBlockbenchRestAndAnimatedPose()throws Exception{
        var project=com.google.gson.JsonParser.parseString(project()).getAsJsonObject();
        var child=project.getAsJsonArray("outliner").get(0);var root=new com.google.gson.JsonObject();
        root.addProperty("uuid","root0001");root.addProperty("name","root");root.add("origin",com.google.gson.JsonParser.parseString("[2,8,-3]"));root.add("rotation",com.google.gson.JsonParser.parseString("[15,-27,36]"));var children=new com.google.gson.JsonArray();children.add(child);root.add("children",children);var outline=new com.google.gson.JsonArray();outline.add(root);project.add("outliner",outline);
        var model=BlockbenchImporter.read("hierarchy",project.toString().getBytes(StandardCharsets.UTF_8)).model();
        // Blockbench displayRotation subtracts animation X/Y from the rest
        // Euler angles; displayPosition subtracts animation X only. The native
        // importer stored a further exporter sign flip, including in old MMA.
        // Compare to those original preview coordinates, then reflect X.
        var reference=new Matrix4f().scaling(-1,1,1).translate(2/16f,8/16f,-3/16f).rotateZ((float)Math.toRadians(36)).rotateY((float)Math.toRadians(-27)).rotateX((float)Math.toRadians(15)).translate(-2/16f,-8/16f,3/16f)
                .translate(-16/16f,8/16f,4/16f).translate(4/16f,4/16f,0).rotateZ((float)Math.toRadians(30)).rotateY((float)Math.toRadians(-20)).rotateX((float)Math.toRadians(-45)).translate(-4/16f,-4/16f,0);
        var actual=BoneTransforms.matrix(model,"right_arm","animation.test",.5f);
        for(var vertex:List.of(new org.joml.Vector3f(0,0,0),new org.joml.Vector3f(2/16f,4/16f,2/16f),new org.joml.Vector3f(4/16f,4/16f,0))){
            var expected=reference.transformPosition(new org.joml.Vector3f(vertex));var observed=actual.transformPosition(new org.joml.Vector3f(-vertex.x,vertex.y,vertex.z));
            assertEquals(expected.x,observed.x,1e-5);assertEquals(expected.y,observed.y,1e-5);assertEquals(expected.z,observed.z,1e-5);
        }
    }
    @Test void previousNativePackagesKeepTheirHashAndReceiveCoordinateRepair()throws Exception{
        var asset=BlockbenchImporter.read("legacy",project().getBytes(StandardCharsets.UTF_8));var geometry=BedrockModel.json(asset.geometry());geometry.getAsJsonArray("minecraft:geometry").get(0).getAsJsonObject().getAsJsonObject("description").remove("mirror_moon:source_format");
        var previous=AssetBundle.create(asset.name(),geometry.toString(),asset.animation(),asset.texture());var id=previous.id();var decoded=AssetBundle.decode(previous.encode());
        assertEquals(id,decoded.id());assertEquals(previous.geometry(),decoded.geometry());assertTrue(decoded.model().blockbenchCoordinates);
        assertEquals(new BedrockModel.Vec(10,-20,-30),BoneTransforms.rotation(decoded.model(),decoded.model().bones.get("right_arm").cubes().get(0).rotation()));
        assertFalse(actor().model().blockbenchCoordinates);
    }
    @Test void playerTemplateStartsEmptyAndPreservesOriginalRigAndClips()throws Exception{
        var original=actor();var id=original.id();var animations=original.animation();var template=AnimationDocument.playerTemplate(original);
        assertEquals(original.geometry(),template.geometry());assertArrayEquals(original.texture(),template.texture());assertEquals(original.model().bones,template.model().bones);
        assertEquals(List.of("animation.custom.player"),new AnimationDocument(template).clips());assertTrue(template.model().animations.get("animation.custom.player").bones().isEmpty());
        assertEquals(id,original.id());assertEquals(animations,original.animation());assertNotEquals(id,template.id());
        assertEquals(Set.of("head","body","right_arm","left_arm","right_leg","left_leg"),new HashSet<>(MotionBindings.infer(template.model()).values()));
    }
    @Test void unsupportedExpressionDoesNotSilentlyChangeAnimation()throws Exception{
        assertThrows(IOException.class,()->BlockbenchImporter.read("expression",project().replace("\"45\"","\"query.life_time\"").getBytes(StandardCharsets.UTF_8)));
        assertThrows(IOException.class,()->BlockbenchImporter.read("bezier",project().replace("catmullrom","bezier").getBytes(StandardCharsets.UTF_8)));
    }
    @Test void editedFrameCommitsNewImmutableAssetAndCanBeUndone()throws Exception{
        var original=actor();var doc=new AnimationDocument(original);String clip=doc.clips().get(0),before=doc.json();
        doc.set(clip,"right_arm","rotation",.25f,new BedrockModel.Vec(70,10,0),"step");var changed=doc.commit();
        assertNotEquals(original.id(),changed.id());assertEquals(70,changed.model().animations.get(clip).bones().get("right_arm").rotation().sample(.25f).x());
        assertEquals(before,new AnimationDocument(original).json());doc.restore(before);assertEquals(original.id(),doc.commit().id());
    }
    @Test void draggingKeyPreservesDiscontinuityAndInterpolation()throws Exception{
        var doc=new AnimationDocument(actor());String clip=doc.clips().get(0);doc.set(clip,"head","rotation",.25f,new BedrockModel.Vec(10,20,30),"step");doc.move(clip,"head","rotation",.25f,.55f);
        var frame=doc.model().animations.get(clip).bones().get("head").rotation().frames().stream().filter(f->Math.abs(f.time()-.55)<.001).findFirst().orElseThrow();
        assertEquals("step",frame.interpolation());assertEquals(10,frame.post().x());assertFalse(doc.times(clip,"head","rotation").contains(.25f));
    }
    @Test void invalidEditDoesNotCorruptWorkingDocument()throws Exception{
        var doc=new AnimationDocument(actor());String before=doc.json();assertThrows(IllegalArgumentException.class,()->doc.set(doc.clips().get(0),"head","rotation",.4f,new BedrockModel.Vec(Float.NaN,0,0),"linear"));assertEquals(before,doc.json());
        assertThrows(IllegalArgumentException.class,()->doc.createClip(doc.clips().get(0),1));assertEquals(before,doc.json());
    }
    @Test void hierarchyIncludesParentRotationAndTranslation(){
        var m=BedrockModel.parse("{\"minecraft:geometry\":[{\"description\":{},\"bones\":[{\"name\":\"root\"},{\"name\":\"tip\",\"parent\":\"root\",\"pivot\":[0,16,16]}]}]}","{\"animations\":{\"a\":{\"animation_length\":1,\"bones\":{\"root\":{\"position\":[16,0,0],\"rotation\":[0,90,0]}}}}}");
        var p=BoneTransforms.pivot(m,"tip","a",.5f);assertEquals(2,p.x,1e-5);assertEquals(1,p.y,1e-5);assertEquals(0,p.z,1e-5);
    }
    @Test void orientedHitboxRejectsBroadPhaseFalsePositive(){
        var box=BoneTransforms.box(new Matrix4f().rotateY((float)Math.PI/4),0,0,0,2,.2f,.2f);
        assertTrue(box.intersects(.5f,-.05f,-.6f,.6f,.05f,-.5f));assertFalse(box.intersects(.5f,-.05f,.5f,.6f,.05f,.6f));
        assertThrows(IllegalArgumentException.class,()->BoneTransforms.box(new Matrix4f().scale(0),0,0,0,1,1,1));
    }
    @Test void portableSkillContainsActorFxAndCustomIcon()throws Exception{
        var motion=actor();var fx=AssetImporter.read(List.of(Path.of("examples/workshop/jade-blade.zip")));var icon=SkillIcon.decode(png(32));var s=new SkillDefinition();s.motion.asset=motion.id();s.motion.animation=motion.model().animations.keySet().iterator().next();s.visual.asset=fx.id();s.icon=icon.id();
        var file=dir.resolve("export.zip");new SkillPackage(s,Map.of(motion.id(),motion,fx.id(),fx),Map.of(icon.id(),icon)).write(file);var loaded=SkillPackage.read(file);
        assertEquals(s.icon,loaded.skill().icon);assertEquals(2,loaded.models().size());assertArrayEquals(icon.png(),loaded.icons().get(icon.id()).png());
    }
    @Test void incompleteSkillPackageCannotBeImported()throws Exception{
        var s=new SkillDefinition();s.icon="a".repeat(64);var file=dir.resolve("missing.zip");try(var out=new ZipOutputStream(Files.newOutputStream(file))){out.putNextEntry(new ZipEntry("skill.json"));out.write(SkillCodec.encode(s).getBytes(StandardCharsets.UTF_8));out.closeEntry();}
        assertThrows(IOException.class,()->SkillPackage.read(file));
    }
    @Test void iconRejectsNonPngAndOversizedTexture()throws Exception{
        assertThrows(IOException.class,()->SkillIcon.decode(png(4)));var bytes=png(32);java.nio.ByteBuffer.wrap(bytes).putInt(16,1000000);assertThrows(IOException.class,()->SkillIcon.decode(bytes));
    }
    @Test void hudPlacementSurvivesResizeAndSerialization(){
        var layout=new HudLayout();layout.move(HudLayout.Part.PRIMARY,99,150,480,270);var small=layout.rect(HudLayout.Part.PRIMARY,480,270);assertEquals(99,small.x(),1);assertEquals(150,small.y(),1);
        var loaded=SkillCodec.GSON.fromJson(SkillCodec.GSON.toJson(layout),HudLayout.class);loaded.validate();var large=loaded.rect(HudLayout.Part.PRIMARY,1280,720);assertTrue(large.x()>=0&&large.x()+large.width()<=1280);assertTrue(large.y()+large.height()<=720);
        loaded.parts.get(HudLayout.Part.PLAYER).scale=Double.NaN;assertThrows(IllegalArgumentException.class,loaded::validate);
    }
}
