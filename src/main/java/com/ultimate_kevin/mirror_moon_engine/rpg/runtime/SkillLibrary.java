package com.ultimate_kevin.mirror_moon_engine.rpg.runtime;

import com.google.gson.JsonElement;
import com.mojang.logging.LogUtils;
import com.ultimate_kevin.mirror_moon_engine.rpg.model.*;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimpleJsonResourceReloadListener;
import net.minecraft.util.profiling.ProfilerFiller;
import java.io.IOException;
import java.nio.file.*;
import java.util.*;

/** Datapack definitions plus atomic world-local editor overrides. */
public final class SkillLibrary extends SimpleJsonResourceReloadListener {
    private static Map<String,SkillDefinition> dataPack = Map.of();
    private final Path directory;
    private final Map<String,SkillDefinition> skills = new LinkedHashMap<>();
    private final Map<String,Integer> revisions = new HashMap<>();
    private final Map<String,Integer> deleted = new TreeMap<>();
    public SkillLibrary(Path directory) { super(SkillCodec.GSON,"rpg/skills"); this.directory=directory==null?null:directory.toAbsolutePath().normalize(); }
    public static SkillLibrary reloadListener() { return new SkillLibrary(null); }
    @Override protected void apply(Map<ResourceLocation,JsonElement> objects,ResourceManager manager,ProfilerFiller profiler) {
        Map<String,SkillDefinition> next=new TreeMap<>();
        try {
            if(objects.size()>256) throw new IllegalArgumentException("技能库最多 256 项");
            for(var entry:objects.entrySet()) {
                SkillDefinition skill=SkillCodec.decode(entry.getValue().toString());
                if(!entry.getKey().toString().equals(skill.id)) throw new IllegalArgumentException("文件路径和技能标识不一致："+entry.getKey());
                next.put(skill.id,skill);
            }
            validateKungfus(next.values());
            dataPack=Collections.unmodifiableMap(next);
            RpgServer.reloadIfRunning();
        } catch(Exception ex) { LogUtils.getLogger().error("Skill reload rejected; retaining previous library",ex); }
    }
    public void load() throws IOException {
        var next=new TreeMap<String,SkillDefinition>();
        dataPack.forEach((id,s)->next.put(id,SkillCodec.copy(s)));
        Files.createDirectories(directory);
        var removed=new TreeMap<String,Integer>();
        Path manifest=directory.resolveSibling("deleted_skills.json");
        if(Files.exists(manifest)) {
            if(Files.size(manifest)>1024*1024)throw new IOException("删除记录过大");
            var json=com.google.gson.JsonParser.parseString(Files.readString(manifest)).getAsJsonObject();
            for(var entry:json.entrySet()) {
                String id=entry.getKey();int revision=entry.getValue().getAsInt();
                if(!validId(id)||revision<1)throw new IOException("删除记录无效");
                removed.put(id,revision);
            }
        }
        var removedPaths=new HashSet<Path>();removed.keySet().forEach(id->removedPaths.add(path(id)));
        next.keySet().removeAll(removed.keySet());
        try(var paths=Files.walk(directory,64)) {
            for(Path file:paths.filter(p->p.toString().endsWith(".json")&&!removedPaths.contains(p)).sorted().limit(257).toList()) {
                if(Files.size(file)>SkillCodec.MAX_JSON_BYTES) throw new IOException("技能文件过大："+file.getFileName());
                var s=SkillCodec.decode(Files.readString(file));
                if(!path(s.id).equals(file)) throw new IOException("技能路径与标识不一致："+file.getFileName());
                next.put(s.id,s);
            }
        }
        if(next.size()>256) throw new IOException("技能库最多 256 项");
        validateKungfus(next.values());
        skills.clear(); skills.putAll(next);
        deleted.clear();deleted.putAll(removed);revisions.putAll(removed);
        skills.keySet().forEach(id->revisions.merge(id,1,Integer::sum));
    }
    public Collection<SkillDefinition> all() { return Collections.unmodifiableCollection(skills.values()); }
    public SkillDefinition get(String id) { return skills.get(id); }
    public int revision(String id) { return revisions.getOrDefault(id,0); }
    public Map<String,Integer> deletedRevisions() { return Collections.unmodifiableMap(deleted); }
    public int publish(SkillDefinition skill,int expectedRevision) throws IOException {
        SkillDefinition checked=SkillCodec.copy(skill);
        if(revision(checked.id)!=expectedRevision) throw new IllegalArgumentException("服务器已有较新版本，请重新载入后发布");
        if(!skills.containsKey(checked.id)&&skills.size()>=256) throw new IllegalArgumentException("技能库已满");
        var nextKungfus=new ArrayList<>(skills.values());nextKungfus.removeIf(s->s.id.equals(checked.id));nextKungfus.add(checked);validateKungfus(nextKungfus);
        Path destination=path(checked.id); Files.createDirectories(destination.getParent());
        Path temp=Files.createTempFile(destination.getParent(),".skill-",".tmp");
        try {
            Files.writeString(temp,SkillCodec.encode(checked));
            try { Files.move(temp,destination,StandardCopyOption.REPLACE_EXISTING,StandardCopyOption.ATOMIC_MOVE); }
            catch(AtomicMoveNotSupportedException ex) { Files.move(temp,destination,StandardCopyOption.REPLACE_EXISTING); }
        } finally { Files.deleteIfExists(temp); }
        if(deleted.containsKey(checked.id)) {
            var next=new TreeMap<>(deleted);next.remove(checked.id);
            writeAtomic(directory.resolveSibling("deleted_skills.json"),SkillCodec.GSON.toJson(next));
            deleted.clear();deleted.putAll(next);
        }
        skills.put(checked.id,checked); revisions.merge(checked.id,1,Integer::sum);
        return revision(checked.id);
    }
    public int delete(String id,int expectedRevision) throws IOException {
        var current=skills.get(id);
        if(current==null)throw new IllegalArgumentException("招式已不存在，请刷新列表");
        if(revision(id)!=expectedRevision)throw new IllegalArgumentException("招式已有新版本，请重新选中后再删除");
        int revision=expectedRevision+1;
        Path backup=directory.resolveSibling("skill_backups").resolve(id.replace(':','/')).resolve(System.currentTimeMillis()+"-"+UUID.randomUUID()+".json");
        writeAtomic(backup,SkillCodec.encode(current));
        var next=new TreeMap<>(deleted);next.put(id,revision);
        writeAtomic(directory.resolveSibling("deleted_skills.json"),SkillCodec.GSON.toJson(next));
        deleted.clear();deleted.putAll(next);skills.remove(id);revisions.put(id,revision);
        try {Files.deleteIfExists(path(id));}
        catch(IOException ex) {LogUtils.getLogger().warn("Deleted skill override retained on disk; deletion manifest keeps it inactive: {}",id,ex);}
        return revision;
    }
    private static boolean validId(String id) {return id.matches("[a-z0-9_]{1,32}:[a-z0-9_/]{1,64}")&&!id.endsWith("/")&&!id.contains(":/")&&!id.contains("//");}
    private static void validateKungfus(Collection<SkillDefinition> values){
        var identities=new HashSet<String>();
        for(var skill:values)if(skill.kungfu.heart()&&!identities.add(skill.ui.schoolId+":"+skill.kungfu.mountId))throw new IllegalArgumentException("同一门派心法只能有一份启用定义");
    }
    private static void writeAtomic(Path destination,String json) throws IOException {
        Files.createDirectories(destination.getParent());Path temp=Files.createTempFile(destination.getParent(),".skill-",".tmp");
        try {
            Files.writeString(temp,json);
            try {Files.move(temp,destination,StandardCopyOption.REPLACE_EXISTING,StandardCopyOption.ATOMIC_MOVE);}
            catch(AtomicMoveNotSupportedException ex) {Files.move(temp,destination,StandardCopyOption.REPLACE_EXISTING);}
        } finally {Files.deleteIfExists(temp);}
    }
    private Path path(String id) {
        if(!validId(id))throw new IllegalArgumentException("技能路径无效");
        String[] parts=id.split(":",2);
        Path result=directory.resolve(parts[0]).resolve(parts[1]+".json").normalize();
        if(!result.startsWith(directory.normalize())) throw new IllegalArgumentException("技能路径无效");
        return result;
    }
}
