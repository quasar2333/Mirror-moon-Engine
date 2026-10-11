package com.ultimate_kevin.mirror_moon_engine.rpg.asset;

import com.ultimate_kevin.mirror_moon_engine.rpg.model.*;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;
import java.util.zip.*;

/** A portable skill includes its immutable model, actor animation and icon resources. */
public record SkillPackage(SkillDefinition skill,Map<String,AssetBundle> models,Map<String,SkillIcon> icons) {
    public static final int MAX_BYTES=7*1024*1024;
    public static SkillPackage read(Path path)throws IOException{
        if(Files.size(path)>MAX_BYTES)throw new IOException("技能包最多 7 MiB");var files=new LinkedHashMap<String,byte[]>();int total=0,count=0;
        try(var in=new ZipInputStream(Files.newInputStream(path))){for(ZipEntry entry;(entry=in.getNextEntry())!=null;){if(++count>32)throw new IOException("技能包最多 32 项");String name=entry.getName().replace('\\','/');if(name.startsWith("/")||Arrays.asList(name.split("/")).contains(".."))throw new IOException("技能包路径无效");if(entry.isDirectory())continue;byte[] b=in.readNBytes(AssetBundle.MAX_BYTES+1);total+=b.length;if(b.length>AssetBundle.MAX_BYTES||total>MAX_BYTES)throw new IOException("技能包内容超过限制");if(files.putIfAbsent(name,b)!=null)throw new IOException("技能包中存在重复文件");}}
        if(!files.containsKey("skill.json"))return null;
        try{
            var skill=SkillCodec.decode(new String(files.get("skill.json"),StandardCharsets.UTF_8));var models=new LinkedHashMap<String,AssetBundle>();var icons=new LinkedHashMap<String,SkillIcon>();
            for(String id:skill.modelAssets())if(!id.isEmpty()){var b=files.get("assets/"+id+".mma");if(b==null)throw new IOException("技能包缺少模型或人物动画");var asset=AssetBundle.decode(b);if(!asset.id().equals(id))throw new IOException("技能包模型校验失败");models.put(id,asset);}
            if(!skill.icon.isEmpty()){var b=files.get("assets/"+skill.icon+".png");if(b==null)throw new IOException("技能包缺少图标");var icon=SkillIcon.decode(b);if(!icon.id().equals(skill.icon))throw new IOException("技能包图标校验失败");icons.put(icon.id(),icon);}
            return new SkillPackage(skill,models,icons);
        }catch(IllegalArgumentException ex){throw new IOException(ex.getMessage(),ex);}
    }
    public void write(Path path)throws IOException{
        SkillCodec.copy(skill);var entries=new LinkedHashMap<String,byte[]>();entries.put("skill.json",SkillCodec.encode(skill).getBytes(StandardCharsets.UTF_8));for(var m:models.entrySet())entries.put("assets/"+m.getKey()+".mma",m.getValue().encode());for(var i:icons.entrySet())entries.put("assets/"+i.getKey()+".png",i.getValue().png());
        if(entries.values().stream().mapToLong(a->a.length).sum()>MAX_BYTES)throw new IOException("技能包超过 7 MiB");Files.createDirectories(path.getParent());Path tmp=Files.createTempFile(path.getParent(),".skill-",".zip");try{try(var out=new ZipOutputStream(Files.newOutputStream(tmp))){for(var e:entries.entrySet()){out.putNextEntry(new ZipEntry(e.getKey()));out.write(e.getValue());out.closeEntry();}}try{Files.move(tmp,path,StandardCopyOption.REPLACE_EXISTING,StandardCopyOption.ATOMIC_MOVE);}catch(AtomicMoveNotSupportedException ex){Files.move(tmp,path,StandardCopyOption.REPLACE_EXISTING);}}finally{Files.deleteIfExists(tmp);}
    }
}
