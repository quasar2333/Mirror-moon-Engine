package com.ultimate_kevin.mirror_moon_engine.rpg;

import com.ultimate_kevin.mirror_moon_engine.rpg.asset.*;
import com.ultimate_kevin.mirror_moon_engine.rpg.model.*;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import java.io.*;
import java.nio.file.*;
import java.util.*;
import java.util.zip.*;
import static org.junit.jupiter.api.Assertions.*;

class AssetAndEconomyTest {
    @TempDir Path directory;
    private static final String GEO="""
        {"format_version":"1.12.0","minecraft:geometry":[{"description":{"texture_width":4,"texture_height":4},
         "bones":[{"name":"root","pivot":[0,0,0],"cubes":[{"origin":[0,0,0],"size":[1,1,1],"uv":[0,0]}]}]}]}
        """;
    private static final String ANIM="""
        {"animations":{"animation.test":{"animation_length":2,"loop":true,"bones":{"root":{"position":{"0":[0,0,0],"1":{"pre":[10,0,0],"post":[20,0,0]},"2":[30,0,0]}}}}}}
        """;
    private static byte[] png()throws Exception {
        var image=new java.awt.image.BufferedImage(4,4,java.awt.image.BufferedImage.TYPE_INT_ARGB);
        var out=new ByteArrayOutputStream();javax.imageio.ImageIO.write(image,"png",out);return out.toByteArray();
    }
    @Test void interpolatesDiscontinuousKeysAndLoops() {
        var a=BedrockModel.parse(GEO,ANIM).animations.get("animation.test");var c=a.bones().get("root").position();
        assertEquals(5,c.sample(.5f).x());assertEquals(20,c.sample(1).x());assertEquals(25,c.sample(1.5f).x());assertEquals(.5f,a.time(2.5f));
    }
    @Test void rejectsMolangAndParentCycles() {
        assertThrows(IllegalArgumentException.class,()->BedrockModel.parse(GEO,ANIM.replace("[0,0,0]","[\"query.anim_time\",0,0]")));
        assertThrows(IllegalArgumentException.class,()->BedrockModel.parse(GEO.replace("\"name\":\"root\"","\"name\":\"root\",\"parent\":\"root\""),""));
    }
    @Test void bundleIsStableAndRoundTripsDisk()throws Exception {
        var b=AssetBundle.create("试剑",GEO,ANIM,png());var decoded=AssetBundle.decode(b.encode());
        assertEquals(b.id(),decoded.id());b.save(directory);assertEquals(b.id(),AssetBundle.read(directory.resolve(b.id()+".mma")).id());
    }
    @Test void validatesTextureDimensionsBeforeDecodingPixels()throws Exception {
        byte[] bytes=png();java.nio.ByteBuffer.wrap(bytes).putInt(16,1000000);
        assertThrows(IllegalArgumentException.class,()->AssetBundle.create("bomb",GEO,ANIM,bytes));
        assertThrows(IllegalArgumentException.class,()->AssetBundle.create("bad",GEO.replace("texture_width\":4","texture_width\":0"),ANIM,png()));
    }
    @Test void chunkTransferRejectsTamperingReorderingAndOverruns()throws Exception {
        byte[] bytes=AssetBundle.create("ok",GEO,ANIM,png()).encode();String id=AssetBundle.hash(bytes);
        var assembly=new AssetAssembly();int middle=bytes.length/2;
        assertNull(assembly.add(id,0,2,Arrays.copyOfRange(bytes,0,middle),0));
        assertArrayEquals(bytes,assembly.add(id,1,2,Arrays.copyOfRange(bytes,middle,bytes.length),1));
        assertThrows(IllegalArgumentException.class,()->assembly.add(id,1,2,bytes,2));
        bytes[bytes.length-1]^=1;assertThrows(IllegalArgumentException.class,()->assembly.add(id,0,1,bytes,3));
        assertThrows(IllegalArgumentException.class,()->assembly.add(id,0,1000000,new byte[]{1},4));
    }
    @Test void zipTraversalIsRejectedWithoutExtraction()throws Exception {
        var zip=directory.resolve("bad.zip");
        try(var out=new ZipOutputStream(Files.newOutputStream(zip))){out.putNextEntry(new ZipEntry("../outside.geo.json"));out.write(GEO.getBytes());out.closeEntry();}
        assertThrows(IOException.class,()->AssetImporter.read(List.of(zip)));assertFalse(Files.exists(directory.getParent().resolve("outside.geo.json")));
    }
    @Test void includedModelAndAnimationImportTogether()throws Exception {
        var bundle=AssetImporter.read(List.of(Path.of("examples/workshop/jade-blade.zip")));
        assertEquals(3,bundle.model().bones.size());assertEquals(1,bundle.model().animations.size());
        assertTrue(bundle.model().animations.containsKey("animation.jade_blade.flow"));
    }
    @Test void workbookTotalsAndRefinementMatchSourceFormulas() {
        var e=new EconomyRules();e.validate();
        assertEquals(List.of(20L,100L,125L,150L,25L),e.activities.stream().filter(a->a.goldCap()>0).map(e::perRun).toList());
        assertEquals(1000,e.activityGold());assertEquals(50,e.recycleGold());assertEquals(156,e.maximumActivity());assertEquals(1050,e.weeklyEnergy());assertEquals(189000,e.seasonGold());
        var r=e.refine("武器",0,1,16);assertEquals(64,r.required());assertEquals(.25,r.success());assertEquals(.48,r.gold(),1e-9);assertEquals(20,r.energy());assertEquals(0,r.downgrade());
        assertEquals(64*2187,e.refine("武器",7,8,16).required());
    }
    @Test void synthesisSeparatesKnownCostsFromUnspecifiedAndDeclaredJumpAssumption() {
        var e=new EconomyRules();var s=e.synthesis(1,3);
        assertEquals(.18,s.gold(),1e-9);assertEquals(1,s.success());assertEquals(.05,s.jump(),1e-9);assertEquals(5,s.energy());assertTrue(s.energySpecified());
        assertFalse(e.synthesis(2,2).energySpecified());assertEquals(0,e.activityFactor(29,14));assertEquals(1,e.activityFactor(55,14));assertEquals(2,e.activityFactor(80,14));
    }
    @Test void corruptRuleDocumentsCannotReachRuntime() {
        var doc=new RuleDocument();doc.combat.hasteThresholds=new int[]{100,100,400,700};
        assertThrows(IllegalArgumentException.class,doc::validate);
        doc=new RuleDocument();doc.economy.activities.set(0,new EconomyRules.Activity("daily","日常",10,.9,3,10));
        assertThrows(IllegalArgumentException.class,doc::validate);
        assertThrows(IllegalArgumentException.class,()->RuleDocument.decode("{\"combat\":null}"));
        var emptyEquipment=new RuleDocument();emptyEquipment.economy.equipmentCapacity.clear();
        assertThrows(IllegalArgumentException.class,emptyEquipment::validate);
    }
    @Test void compressedJsonFitsVanillaPayloadAndLimitsInflation()throws Exception {
        String json="{\"description\":\""+"模型动画".repeat(3000)+"\"}";
        var bytes=com.ultimate_kevin.mirror_moon_engine.rpg.network.PacketJson.pack(json);
        assertTrue(bytes.length<30000);assertEquals(json,com.ultimate_kevin.mirror_moon_engine.rpg.network.PacketJson.unpack(bytes));
        var out=new ByteArrayOutputStream();try(var zip=new DeflaterOutputStream(out)){zip.write(new byte[SkillCodec.MAX_JSON_BYTES+1]);}
        assertThrows(IllegalArgumentException.class,()->com.ultimate_kevin.mirror_moon_engine.rpg.network.PacketJson.unpack(out.toByteArray()));
    }
}
