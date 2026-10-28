package com.ultimate_kevin.mirror_moon_engine.rpg.model;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.FilterInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.HashSet;
import java.util.HexFormat;
import java.util.Set;

/** Reads the bundled data through the mod class loader, independently of client resource packs. */
public final class Jx3EquipmentAssets {
    private static final Set<String> PATHS = Set.of("settings/item/Custom_Weapon.tab", "settings/item/Custom_Armor.tab",
            "settings/item/Custom_Trinket.tab", "UI/Scheme/Case/Item.txt");
    private static Jx3EquipmentAssets installed;
    private final Jx3EquipmentCatalog catalog;
    private final Jx3EquipmentCatalog.Source attributeSource;
    private Jx3EquipmentAttributes attributes;
    public record TextStyle(String font,int color) {}
    private final java.util.Map<Integer,TextStyle> attributeStyles=new java.util.HashMap<>();
    private final Set<Integer> unavailable = new HashSet<>();
    private final int defaultIcon;
    private final boolean ratingsVerified;

    public Jx3EquipmentAssets(InputStream manifest, Jx3EquipmentCatalog.Source resources) throws IOException {
        byte[] json = manifest.readNBytes(65537);
        if (json.length > 65536) throw new IOException("Equipment source manifest exceeds the read limit");
        var data = JsonParser.parseString(new String(json, StandardCharsets.UTF_8)).getAsJsonObject();
        if (data.get("format").getAsInt() != 1) throw new IOException("Unknown original equipment source format");
        var sources = data.getAsJsonObject("sources");
        if (!sources.keySet().equals(PATHS)) throw new IOException("Unexpected original equipment source tables");
        for (var value : sources.entrySet()) {
            var row = value.getValue().getAsJsonObject(); String resource = row.get("resource").getAsString();
            String hash = row.get("sha256").getAsString(); long size = row.get("bytes").getAsLong();
            if (!resource.matches("ui/item_data/[a-f0-9]{64}\\.(tab|txt)") || !hash.matches("[a-f0-9]{64}")
                    || !resource.contains(hash) || size < 1 || size > 64 * 1024 * 1024)
                throw new IOException("Invalid original equipment source reference");
        }
        for (var value : data.getAsJsonArray("unresolvedIcons")) {
            int id = value.getAsJsonObject().get("iconId").getAsInt();
            if (id < 1 || id > 1_000_000 || unavailable.size() >= 1024) throw new IOException("Invalid unresolved original icon");
            unavailable.add(id);
        }
        defaultIcon = data.get("defaultIconId").getAsInt();
        if (defaultIcon != 572) throw new IOException("Original default item icon changed");
        ratingsVerified=data.has("ratingSource");
        if(ratingsVerified){
            var spec=data.getAsJsonObject("ratingSource");String resource=spec.get("resource").getAsString(),hash=spec.get("sha256").getAsString();long size=spec.get("bytes").getAsLong();
            if(!Jx3RatingRules.SHA256.equals(hash)||!resource.equals("ui/item_data/"+hash+".lua")||size<1||size>262144)throw new IOException("Unsupported original rating rules");
            var raw=resources.open(resource);if(raw==null)throw new IOException("Original rating source is missing");
            try(var input=verified(raw,size,hash)){if(input.readNBytes(262145).length!=size)throw new IOException("Invalid original rating source size");}
        }
        if(data.has("attributeSources")){
            var extra=data.getAsJsonObject("attributeSources");
            if(!extra.keySet().equals(Set.of(Jx3EquipmentAttributes.ATTRIBUTES,Jx3EquipmentAttributes.TEXT)))throw new IOException("Unexpected original attribute sources");
            for(var value:extra.entrySet()){
                var row=value.getValue().getAsJsonObject();String resource=row.get("resource").getAsString(),hash=row.get("sha256").getAsString();long size=row.get("bytes").getAsLong();
                if(!resource.matches("ui/item_data/[a-f0-9]{64}\\.(tab|txt)")||!hash.matches("[a-f0-9]{64}")||!resource.contains(hash)||size<1||size>8*1024*1024)throw new IOException("Invalid original attribute source reference");
            }
            var styles=data.getAsJsonObject("attributeFontSchemes");
            if(styles==null||!styles.keySet().containsAll(Set.of("105","106"))||!Set.of("100","105","106","192").containsAll(styles.keySet()))throw new IOException("Missing original attribute font styles");
            for(var value:styles.entrySet()){
                var row=value.getValue().getAsJsonObject();String face=row.get("face").getAsString();
                if(!face.matches("mirror_moon_engine:[a-z0-9_/-]{1,128}"))throw new IOException("Invalid original attribute font face");
                attributeStyles.put(Integer.parseInt(value.getKey()),new TextStyle(face,row.get("color").getAsInt()));
            }
            attributeSource=path->{var spec=extra.getAsJsonObject(path);if(spec==null)throw new IOException("Unknown original attribute table");var input=resources.open(spec.get("resource").getAsString());if(input==null)throw new IOException("Missing bundled original attribute table");return verified(input,spec.get("bytes").getAsLong(),spec.get("sha256").getAsString());};
        }else attributeSource=null;
        catalog = new Jx3EquipmentCatalog(path -> {
            var spec = sources.getAsJsonObject(path);
            if (spec == null) throw new IOException("Unknown original equipment table");
            var input = resources.open(spec.get("resource").getAsString());
            if (input == null) throw new IOException("Bundled original equipment table is missing");
            return verified(input, spec.get("bytes").getAsLong(), spec.get("sha256").getAsString());
        });
    }

    private static InputStream verified(InputStream raw, long size, String sha) throws IOException {
        final MessageDigest digest;
        try { digest = MessageDigest.getInstance("SHA-256"); }
        catch (java.security.NoSuchAlgorithmException impossible) {throw new IOException(impossible);}
        return new FilterInputStream(raw) {
            long count;
            @Override public int read() throws IOException {
                int value = in.read(); if (value >= 0) {digest.update((byte) value); count++;} return value;
            }
            @Override public int read(byte[] buffer, int offset, int length) throws IOException {
                int actual = in.read(buffer, offset, length);
                if (actual > 0) {digest.update(buffer, offset, actual); count += actual;} return actual;
            }
            @Override public void close() throws IOException {
                super.close();
                if (count != size || !HexFormat.of().formatHex(digest.digest()).equals(sha))
                    throw new IOException("Bundled original equipment table hash mismatch");
            }
        };
    }
    public static synchronized Jx3EquipmentAssets installed() throws IOException {
        if (installed == null) {
            try (var input = Jx3EquipmentAssets.class.getResourceAsStream("/assets/mirror_moon_engine/ui/jx3_equipment_sources.json")) {
                if (input == null) throw new IOException("Original equipment data is not bundled");
                installed = new Jx3EquipmentAssets(input, path -> Jx3EquipmentAssets.class.getResourceAsStream("/assets/mirror_moon_engine/" + path));
            }
        }
        return installed;
    }
    public Jx3EquipmentCatalog catalog() { return catalog; }
    public synchronized Jx3EquipmentAttributes attributes()throws IOException{
        if(attributeSource==null)throw new IOException("Original attributes were not included in this build");
        if(attributes==null)attributes=new Jx3EquipmentAttributes(attributeSource);return attributes;
    }
    public TextStyle attributeStyle(int scheme){return attributeStyles.get(scheme);}
    public boolean ratingsVerified(){return ratingsVerified;}
    public int defaultIcon() { return defaultIcon; }
    public boolean displayAvailable(Jx3EquipmentCatalog.Entry item) {
        return item != null && item.displayAvailable() && !unavailable.contains(item.iconId());
    }
}
