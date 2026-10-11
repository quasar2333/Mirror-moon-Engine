package com.ultimate_kevin.mirror_moon_engine.rpg.asset;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;
import java.util.zip.*;

/** Import files as data without extracting a ZIP onto the filesystem. */
public final class AssetImporter {
    private AssetImporter() {}
    public static AssetBundle read(List<Path> paths)throws IOException {
        if(paths.isEmpty()||paths.size()>16)throw new IOException("选择一个 ZIP，或模型、动画和 PNG 文件");
        if(paths.size()==1&&paths.get(0).toString().endsWith(".mma"))return AssetBundle.read(paths.get(0));
        if(paths.size()==1&&paths.get(0).toString().toLowerCase(Locale.ROOT).endsWith(".bbmodel")){if(Files.size(paths.get(0))>AssetBundle.MAX_BYTES)throw new IOException("Blockbench 文件最多 3 MiB");return BlockbenchImporter.read(paths.get(0).getFileName().toString().replaceFirst("\\..*$",""),Files.readAllBytes(paths.get(0)));}
        Map<String,byte[]> files=new LinkedHashMap<>();
        String display=paths.get(0).getFileName().toString().replaceFirst("\\..*$","");
        if(paths.size()==1&&paths.get(0).toString().toLowerCase(Locale.ROOT).endsWith(".zip")) {
            Path zip=paths.get(0);if(Files.size(zip)>AssetBundle.MAX_BYTES)throw new IOException("ZIP 最多 3 MiB");
            try(var in=new ZipInputStream(Files.newInputStream(zip))) {
                int total=0,count=0;
                for(ZipEntry entry;(entry=in.getNextEntry())!=null;) {
                    if(++count>32)throw new IOException("ZIP 最多 32 项");
                    String name=entry.getName().replace('\\','/');
                    if(name.startsWith("/")||Arrays.asList(name.split("/")).contains(".."))throw new IOException("ZIP 路径无效");
                    if(entry.isDirectory())continue;
                    byte[] content=in.readNBytes(1024*1024+1);total+=content.length;
                    if(content.length>1024*1024||total>AssetBundle.MAX_BYTES)throw new IOException("ZIP 解压后超出限制");
                    if(files.putIfAbsent(name,content)!=null)throw new IOException("ZIP 存在重复文件");
                }
            }
        }else {
            for(Path path:paths) {
                if(!Files.isRegularFile(path)||Files.size(path)>1024*1024)throw new IOException("单个文件最多 1 MiB");
                if(files.putIfAbsent(path.getFileName().toString(),Files.readAllBytes(path))!=null)throw new IOException("选择的文件重名");
            }
        }
        String geo=null,anim="";byte[] texture=null;boolean gotAnimation=false;
        for(var e:files.entrySet()) {
            String name=e.getKey().toLowerCase(Locale.ROOT);
            if(name.endsWith(".geo.json")||name.endsWith("geometry.json")){if(geo!=null)throw new IOException("每包只支持一个 geometry 文件");geo=new String(e.getValue(),StandardCharsets.UTF_8);}
            else if(name.endsWith(".animation.json")||name.endsWith(".animations.json")||name.endsWith("animations.json")){
                if(gotAnimation)throw new IOException("每包只支持一个动画文件");gotAnimation=true;anim=new String(e.getValue(),StandardCharsets.UTF_8);
            }else if(name.endsWith(".png")){if(texture!=null)throw new IOException("每包只支持一张 PNG 贴图");texture=e.getValue();}
            else if(name.endsWith(".bbmodel"))return BlockbenchImporter.read(display,e.getValue());
        }
        if(geo==null||texture==null)throw new IOException("需要 .geo.json 和 PNG；动画可选。可一起拖入，或打包成 ZIP");
        try{return AssetBundle.create(display,geo,anim,texture);}catch(IllegalArgumentException ex){throw new IOException(ex.getMessage(),ex);}
    }
}
