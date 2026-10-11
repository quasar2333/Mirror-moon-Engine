package com.ultimate_kevin.mirror_moon_engine.rpg.client;

import com.ultimate_kevin.mirror_moon_engine.rpg.model.*;
import net.minecraftforge.fml.loading.FMLPaths;
import java.io.IOException;
import java.nio.file.*;
import java.util.*;

/** Local authoring stays available even before connecting to an RPG server. */
public final class WorkshopFiles {
    public static final Path ROOT=FMLPaths.CONFIGDIR.get().resolve("mirror_moon_engine/workshop");
    private WorkshopFiles() {}
    public static List<SkillDefinition> examples() {
        List<SkillDefinition> result=new ArrayList<>();
        List<String> ids=new ArrayList<>();
        try(var stream=WorkshopFiles.class.getResourceAsStream("/assets/mirror_moon_engine/workshop/forms.json")){if(stream!=null)ids.addAll(Arrays.asList(SkillCodec.GSON.fromJson(new String(stream.readAllBytes(),java.nio.charset.StandardCharsets.UTF_8),String[].class)));}catch(Exception ex){com.mojang.logging.LogUtils.getLogger().error("Form manifest invalid",ex);}
        ids.addAll(List.of("growth/crescent","growth/thunder","growth/flame","growth/frost","growth/charge","growth/guard"));
        ids.addAll(List.of("lightfoot_run","lightfoot_rise","lightfoot_soar","lightfoot_glide","mounted_rise","mounted_soar","mounted_glide","lightfoot_sustain","mounted_sustain","target_field","rear_fan"));
        ids.addAll(List.of("four_symbols","two_forms","sword_vortex","sleeve_heal","taiji_field","charge","cloud_step","mind_shield","healing_dance","flowing_lotus","bleeding_spear","sword_finish","interrupt","last_stand"));
        for(String id:ids)try(var stream=WorkshopFiles.class.getResourceAsStream("/data/mirror_moon_engine/rpg/skills/"+id+".json")) {
            if(stream!=null)result.add(SkillCodec.decode(new String(stream.readAllBytes(),java.nio.charset.StandardCharsets.UTF_8)));
        } catch(Exception ex) {com.mojang.logging.LogUtils.getLogger().warn("Cannot load example {}",id,ex);}
        result.addAll(recipes());
        return result;
    }
    public static List<SkillDefinition> recipes(){
        List<SkillDefinition> result=new ArrayList<>();
        try(var manifest=WorkshopFiles.class.getResourceAsStream("/assets/mirror_moon_engine/workshop/recipes.json")){
            if(manifest!=null)for(String id:SkillCodec.GSON.fromJson(new String(manifest.readAllBytes(),java.nio.charset.StandardCharsets.UTF_8),String[].class))try(var file=WorkshopFiles.class.getResourceAsStream("/assets/mirror_moon_engine/workshop/recipes/"+id+".json")){if(file!=null)result.add(SkillCodec.decode(new String(file.readAllBytes(),java.nio.charset.StandardCharsets.UTF_8)));}
        }catch(Exception ex){com.mojang.logging.LogUtils.getLogger().error("Recipe manifest invalid",ex);}
        return result;
    }
    public static List<SkillDefinition> drafts() {
        List<SkillDefinition> result=new ArrayList<>();Path directory=ROOT.resolve("drafts");
        if(!Files.isDirectory(directory))return result;
        try(var files=Files.walk(directory,64)) {
            for(var path:files.filter(p->p.toString().endsWith(".json")).sorted().limit(256).toList()) {
                if(Files.size(path)<=SkillCodec.MAX_JSON_BYTES)try { result.add(SkillCodec.decode(Files.readString(path))); }
                catch(IllegalArgumentException ex) {com.mojang.logging.LogUtils.getLogger().warn("Invalid local draft {}",path.getFileName());}
            }
        } catch(IOException ex) {RpgClient.notify("无法读取草稿："+ex.getMessage(),false);}
        return result;
    }
    public static Path save(SkillDefinition skill) throws IOException {
        SkillCodec.copy(skill);Path directory=ROOT.resolve("drafts");Files.createDirectories(directory);
        String[] parts=skill.id.split(":",2);
        Path destination=directory.resolve(parts[0]).resolve(parts[1]+".json");Files.createDirectories(destination.getParent());
        Path temp=Files.createTempFile(destination.getParent(),".draft-",".tmp");
        try {
            Files.writeString(temp,SkillCodec.encode(skill));
            try {Files.move(temp,destination,StandardCopyOption.REPLACE_EXISTING,StandardCopyOption.ATOMIC_MOVE);}
            catch(AtomicMoveNotSupportedException ex) {Files.move(temp,destination,StandardCopyOption.REPLACE_EXISTING);}
        } finally {Files.deleteIfExists(temp);}
        return destination;
    }
    public static Path export(SkillDefinition skill)throws IOException{
        var models=new LinkedHashMap<String,com.ultimate_kevin.mirror_moon_engine.rpg.asset.AssetBundle>();var icons=new LinkedHashMap<String,com.ultimate_kevin.mirror_moon_engine.rpg.asset.SkillIcon>();
        for(String id:skill.modelAssets())if(!id.isEmpty()){var loaded=ClientAssets.get(id);if(loaded==null)throw new IOException("资源仍在加载，请稍后导出");models.put(id,loaded.bundle());}
        if(!skill.icon.isEmpty()){var loaded=ClientAssets.getIcon(skill.icon);if(loaded==null)throw new IOException("图标仍在加载");icons.put(skill.icon,loaded.icon());}
        Path path=ROOT.resolve("exports").resolve(skill.id.replace(':','_').replace('/','_')+".zip");new com.ultimate_kevin.mirror_moon_engine.rpg.asset.SkillPackage(skill,models,icons).write(path);return path;
    }
    public static Path deleteDraft(SkillDefinition skill)throws IOException {
        SkillCodec.copy(skill);String[] parts=skill.id.split(":",2);
        Path source=ROOT.resolve("drafts").resolve(parts[0]).resolve(parts[1]+".json");
        if(!Files.isRegularFile(source))throw new IOException("草稿已不存在，请刷新列表");
        if(!SkillCodec.decode(Files.readString(source)).id.equals(skill.id))throw new IOException("草稿路径与标识不一致");
        Path backup=ROOT.resolve("draft_backups").resolve(parts[0]).resolve(parts[1]).resolve(System.currentTimeMillis()+"-"+UUID.randomUUID()+".json");
        Files.createDirectories(backup.getParent());
        try {Files.move(source,backup,StandardCopyOption.ATOMIC_MOVE);}
        catch(AtomicMoveNotSupportedException ex){Files.move(source,backup);}
        return backup;
    }
}
