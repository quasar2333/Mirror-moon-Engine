package com.ultimate_kevin.mirror_moon_engine.rpg;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.ultimate_kevin.mirror_moon_engine.rpg.model.Jx3EquipmentAssets;
import com.ultimate_kevin.mirror_moon_engine.rpg.model.Jx3RatingRules;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.*;
import java.util.concurrent.atomic.AtomicBoolean;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class Jx3EquipmentAssetsTest {
    private record Fixture(JsonObject manifest, Map<String, byte[]> resources) {}
    private static Fixture fixture() throws Exception {
        var sources=new JsonObject();var resources=new HashMap<String,byte[]>();
        for(String path:List.of("settings/item/Custom_Weapon.tab","settings/item/Custom_Armor.tab","settings/item/Custom_Trinket.tab","UI/Scheme/Case/Item.txt")){
            String text=path.endsWith("Item.txt")?"ItemID\tName\tIconID\n1\t原帽子\t321\n":"ID\tName\tUiID\tSubType\n0\t无效\t0\t0\n1\t内部名\t1\t3\n";
            byte[] bytes=text.getBytes(Charset.forName("GB18030"));String hash=HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(bytes));String resource="ui/item_data/"+hash+(path.endsWith(".txt")?".txt":".tab");resources.put(resource,bytes);
            var row=new JsonObject();row.addProperty("resource",resource);row.addProperty("sha256",hash);row.addProperty("bytes",bytes.length);sources.add(path,row);
        }
        var data=new JsonObject();data.addProperty("format",1);data.addProperty("defaultIconId",572);data.add("sources",sources);data.add("unresolvedIcons",new JsonArray());return new Fixture(data,resources);
    }
    private static ByteArrayInputStream json(JsonObject data){return new ByteArrayInputStream(data.toString().getBytes(StandardCharsets.UTF_8));}
    @Test void bundledFourOriginalTablesAreVerifiedBeforeTheirRowsAreUsed() throws Exception {
        var assets=Jx3EquipmentAssets.installed();var catalog=assets.catalog();
        assertEquals(45390,catalog.size(6));assertEquals(80370,catalog.size(7));assertEquals(47346,catalog.size(8));
        assertEquals("侠少上衣",catalog.find(7,1).name());assertTrue(assets.displayAvailable(catalog.find(7,1)));
        assertFalse(assets.displayAvailable(catalog.find(6,13662)));assertEquals(572,assets.defaultIcon());
    }
    @Test void aBadSourceHashDoesNotInstallAnUnverifiedOrPermanentlyPoisonedTable() throws Exception {
        var f=fixture();var tampered=new AtomicBoolean(true);
        var assets=new Jx3EquipmentAssets(json(f.manifest),path->{var raw=f.resources.get(path).clone();if(tampered.get())raw[raw.length-2]^=1;return new ByteArrayInputStream(raw);});
        assertThrows(IOException.class,()->assets.catalog().find(7,1));
        tampered.set(false);assertEquals("原帽子",assets.catalog().find(7,1).name());
    }
    @Test void traversalReferencesAndMissingTablesAreRejectedBeforeAnySourceIsOpened() throws Exception {
        var f=fixture();f.manifest.getAsJsonObject("sources").getAsJsonObject("settings/item/Custom_Armor.tab").addProperty("resource","ui/item_data/../outside.tab");
        assertThrows(IOException.class,()->new Jx3EquipmentAssets(json(f.manifest),path->{fail("Unsafe original source reference was opened");return null;}));
        var missing=fixture();missing.manifest.getAsJsonObject("sources").remove("UI/Scheme/Case/Item.txt");
        assertThrows(IOException.class,()->new Jx3EquipmentAssets(json(missing.manifest),path->{fail("Incomplete source graph was opened");return null;}));
    }
    @Test void attributeTablesAreOptionalForLegacySourcesAndHashCheckedBeforeUse()throws Exception{
        var f=fixture();var legacy=new Jx3EquipmentAssets(json(f.manifest),path->new ByteArrayInputStream(f.resources.get(path)));
        assertThrows(IOException.class,legacy::attributes);
        var extra=new JsonObject();
        for(String path:List.of("settings/item/Attrib.tab","UI/Scheme/Case/attribute.txt")){
            byte[] bytes=(path.endsWith("Attrib.tab")?"ID\tModifyType\tParam1Min\tParam1Max\tParam2Min\tParam2Max\n1\tatVitalityBase\t3\t3\t0\t0\n":"ID\tGeneratedMagic\n").getBytes(Charset.forName("GB18030"));
            String hash=HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(bytes)),resource="ui/item_data/"+hash+(path.endsWith(".txt")?".txt":".tab");f.resources.put(resource,bytes);
            var row=new JsonObject();row.addProperty("resource",resource);row.addProperty("sha256",hash);row.addProperty("bytes",bytes.length);extra.add(path,row);
        }
        f.manifest.add("attributeSources",extra);var styles=new JsonObject();
        for(String id:List.of("105","106")){var style=new JsonObject();style.addProperty("face","mirror_moon_engine:original_fixture");style.addProperty("color",0xFF00C848);styles.add(id,style);}f.manifest.add("attributeFontSchemes",styles);
        var tampered=new AtomicBoolean(true);String target=extra.getAsJsonObject("settings/item/Attrib.tab").get("resource").getAsString();
        var assets=new Jx3EquipmentAssets(json(f.manifest),path->{var raw=f.resources.get(path).clone();if(tampered.get()&&path.equals(target))raw[raw.length-2]^=1;return new ByteArrayInputStream(raw);});
        assertThrows(IOException.class,()->assets.attributes().size());tampered.set(false);assertEquals(1,assets.attributes().size());assertEquals(0xFF00C848,assets.attributeStyle(105).color());
        styles.remove("106");assertThrows(IOException.class,()->new Jx3EquipmentAssets(json(f.manifest),path->{fail("Incomplete attribute metadata was opened");return null;}));
    }
    @Test void ratingEffectsRequireTheExactBundledOriginalSourceWithoutExecutingIt()throws Exception{
        assertTrue(Jx3EquipmentAssets.installed().ratingsVerified());
        var f=fixture();assertFalse(new Jx3EquipmentAssets(json(f.manifest),path->new ByteArrayInputStream(f.resources.get(path))).ratingsVerified());
        var spec=new JsonObject();spec.addProperty("resource","ui/item_data/"+Jx3RatingRules.SHA256+".lua");spec.addProperty("sha256",Jx3RatingRules.SHA256);spec.addProperty("bytes",33574);f.manifest.add("ratingSource",spec);
        assertThrows(IOException.class,()->new Jx3EquipmentAssets(json(f.manifest),path->new ByteArrayInputStream(new byte[33574])));
        spec.addProperty("resource","ui/item_data/../outside.lua");assertThrows(IOException.class,()->new Jx3EquipmentAssets(json(f.manifest),path->{fail("Unsafe rating source was opened");return null;}));
    }
}
