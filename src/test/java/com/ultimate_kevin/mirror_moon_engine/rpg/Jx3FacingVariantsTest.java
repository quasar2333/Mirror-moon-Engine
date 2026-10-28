package com.ultimate_kevin.mirror_moon_engine.rpg;

import com.google.gson.JsonParser;
import com.ultimate_kevin.mirror_moon_engine.rpg.model.Jx3FacingProfile;
import com.ultimate_kevin.mirror_moon_engine.rpg.model.Jx3ParticleMaterials;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Locale;
import java.util.zip.ZipFile;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

class Jx3FacingVariantsTest {
    @Test void originalHollowAndWideSourcesRetainActiveOrderColorsAndNativeDimensions() throws Exception {
        var reference=JsonParser.parseString(Files.readString(Path.of("handoff/jx3/embedded-ui-reference.json"))).getAsJsonObject();
        var path=Path.of(reference.get("archive").getAsString());assumeTrue(Files.isRegularFile(path),"Restore embedded private art archive");
        try(var zip=new ZipFile(path.toFile())) {
            var skin=JsonParser.parseString(new String(zip.getInputStream(zip.getEntry("assets/mirror_moon_engine/ui/jx3_skin.json")).readAllBytes(),java.nio.charset.StandardCharsets.UTF_8)).getAsJsonObject();
            var definitions=new HashMap<String,byte[]>();
            for(var entry:skin.getAsJsonObject("materialDefinitions").entrySet())definitions.put(entry.getKey().toLowerCase(Locale.ROOT),source(zip,entry.getValue().getAsString()));
            for(int angle:new int[]{30,60,90,135,180}) for(boolean hollow:new boolean[]{false,true}) {
                String key="target/facing/"+(hollow?"hollow/":"")+angle;
                if(!hollow&&angle==60&&!skin.getAsJsonObject("particles").has(key))key="source/a2e9304d7574bfb9";
                assertTrue(skin.getAsJsonObject("particles").has(key),key);
                byte[] original=source(zip,skin.getAsJsonObject("particles").get(key).getAsString());
                var layers=Jx3FacingProfile.readLayers(original);
                var materials=Jx3ParticleMaterials.read(original,name->definitions.get(name.toLowerCase(Locale.ROOT)));
                assertEquals(4,layers.size(),key);assertEquals(4,materials.size(),key);
                assertEquals(angle<135?210:angle==135?273:295,layers.get(0).sizeX(),key);
                assertEquals(hollow?1:.784314f,layers.get(0).color().alpha(),key);
                assertEquals(hollow,layers.get(3).resetUv(),key);
                assertEquals(hollow?0:angle==30?-420:angle==60?-373:angle==90?-320:angle==135?-170:-10,layers.get(3).translationZ(),key);
                String expected="j_角色箭头"+(hollow?"空":"")+(angle==60?"01":"02")+"_"+angle+".tga";
                assertTrue(materials.get(0).parameters.stream().anyMatch(p->p.name().equals("颜色贴图")&&p.texture().toLowerCase(Locale.ROOT).endsWith(expected)),key);
                if(hollow) {assertEquals(.808804f,layers.get(1).color().green(),key);assertEquals(.800977f,layers.get(1).color().alpha(),key);}
            }
        }
    }
    private static byte[] source(ZipFile zip,String location) throws Exception {
        String name="assets/"+location.replace(':','/');var entry=zip.getEntry(name);assertNotNull(entry,name);
        byte[] bytes=zip.getInputStream(entry).readAllBytes();
        String digest=java.util.HexFormat.of().formatHex(java.security.MessageDigest.getInstance("SHA-256").digest(bytes));
        assertTrue(name.substring(name.lastIndexOf('/')+1).startsWith(digest+"."),name);return bytes;
    }
}
