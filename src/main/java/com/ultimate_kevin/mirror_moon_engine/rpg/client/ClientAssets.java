package com.ultimate_kevin.mirror_moon_engine.rpg.client;

import com.mojang.blaze3d.platform.NativeImage;
import com.ultimate_kevin.mirror_moon_engine.rpg.asset.*;
import com.ultimate_kevin.mirror_moon_engine.rpg.network.RpgNetwork;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.ResourceLocation;
import java.io.*;
import java.nio.file.*;
import java.util.*;

public final class ClientAssets {
    public static final Path DIRECTORY=WorkshopFiles.ROOT.resolve("assets");
    public record Loaded(AssetBundle bundle,ResourceLocation texture) {}
    public record IconLoaded(SkillIcon icon,ResourceLocation texture) {}
    private static final Map<String,Loaded> CACHE=new LinkedHashMap<>(32,.75f,true);
    private static final Map<String,IconLoaded> ICONS=new LinkedHashMap<>(32,.75f,true);
    private static final Map<String,Long> REQUESTED=new HashMap<>();
    private static final Map<String,Long> FAILED=new HashMap<>();
    private static final Set<String> PUBLISHED=new HashSet<>();
    private static final AssetAssembly DOWNLOADS=new AssetAssembly();
    private static final ArrayDeque<RpgNetwork.AssetChunk> UPLOAD=new ArrayDeque<>();
    private static String pendingSkill;private static int pendingRevision;
    private static long publishStarted;
    private static final Set<String> WAITING=new HashSet<>();
    private ClientAssets() {}
    public static Loaded get(String id) {
        if(!AssetBundle.validId(id))return null;
        if(CACHE.containsKey(id))return CACHE.get(id);
        if(System.currentTimeMillis()<FAILED.getOrDefault(id,0L))return null;
        Path file=DIRECTORY.resolve(id+".mma");
        if(!Files.exists(file))try(var in=ClientAssets.class.getResourceAsStream("/assets/mirror_moon_engine/workshop/"+id+".mma")) {if(in!=null)AssetBundle.decode(in.readNBytes(AssetBundle.MAX_BYTES+1)).save(DIRECTORY);}catch(Exception ex){RpgClient.notify("内置模型加载失败："+ex.getMessage(),false);}
        if(Files.isRegularFile(file))try {
            var bundle=AssetBundle.read(file);if(!bundle.id().equals(id))throw new IOException("资源校验失败");
            var texture=new DynamicTexture(NativeImage.read(new ByteArrayInputStream(bundle.texture())));
            var location=Minecraft.getInstance().getTextureManager().register("mirror_moon/"+id,texture);
            if(CACHE.size()>=24){String oldest=CACHE.keySet().iterator().next();Minecraft.getInstance().getTextureManager().release(CACHE.remove(oldest).texture);}
            var loaded=new Loaded(bundle,location);CACHE.put(id,loaded);return loaded;
        }catch(Exception ex){RpgClient.notify("模型资源读取失败："+ex.getMessage(),false);FAILED.put(id,System.currentTimeMillis()+15000);}
        if(RpgClient.connected()&&System.currentTimeMillis()-REQUESTED.getOrDefault(id,0L)>15000) {
            REQUESTED.put(id,System.currentTimeMillis());RpgNetwork.CHANNEL.sendToServer(new RpgNetwork.AssetRequest(id));
        }
        return null;
    }
    public static AssetBundle importFiles(List<Path> paths)throws IOException {
        var asset=AssetImporter.read(paths);asset.save(DIRECTORY);FAILED.remove(asset.id());get(asset.id());return asset;
    }
    public static Loaded install(AssetBundle bundle)throws IOException{bundle.save(DIRECTORY);FAILED.remove(bundle.id());return get(bundle.id());}
    public static AssetBundle importAnimation(Path path,AssetBundle base)throws IOException{if(Files.size(path)>1024*1024)throw new IOException("动画文件最多 1 MiB");var bundle=AssetBundle.create(base.name(),base.geometry(),Files.readString(path),base.texture());install(bundle);return bundle;}
    public static SkillIcon importIcon(Path path)throws IOException {var icon=SkillIcon.read(path);icon.save(DIRECTORY);FAILED.remove(icon.id());getIcon(icon.id());return icon;}
    public static IconLoaded getIcon(String id) {
        if(!AssetBundle.validId(id))return null;if(ICONS.containsKey(id))return ICONS.get(id);
        if(System.currentTimeMillis()<FAILED.getOrDefault(id,0L))return null;
        Path path=DIRECTORY.resolve(id+".png");
        if(Files.isRegularFile(path))try{
            var icon=SkillIcon.read(path);if(!icon.id().equals(id))throw new IOException("图标校验失败");
            var texture=new DynamicTexture(NativeImage.read(new ByteArrayInputStream(icon.png())));
            var location=Minecraft.getInstance().getTextureManager().register("mirror_moon/icon/"+id,texture);
            if(ICONS.size()>=64){String oldest=ICONS.keySet().iterator().next();Minecraft.getInstance().getTextureManager().release(ICONS.remove(oldest).texture);}
            var loaded=new IconLoaded(icon,location);ICONS.put(id,loaded);return loaded;
        }catch(Exception ex){FAILED.put(id,System.currentTimeMillis()+15000);RpgClient.notify("图标读取失败："+ex.getMessage(),false);}
        if(RpgClient.connected()&&System.currentTimeMillis()-REQUESTED.getOrDefault(id,0L)>1000){REQUESTED.put(id,System.currentTimeMillis());RpgNetwork.CHANNEL.sendToServer(new RpgNetwork.AssetRequest(id));}
        return null;
    }
    public static void publish(String skill,int revision,String asset) {
        try{com.ultimate_kevin.mirror_moon_engine.rpg.network.PacketJson.pack(skill);}catch(Exception ex){RpgClient.notify(ex.getMessage(),false);return;}
        if(pendingSkill!=null){RpgClient.notify("上一份模型仍在上传，请稍候",false);return;}
        try {
            var definition=com.ultimate_kevin.mirror_moon_engine.rpg.model.SkillCodec.decode(skill);
            Map<String,byte[]> resources=new LinkedHashMap<>();
            for(String id:definition.modelAssets())if(!id.isEmpty()&&!PUBLISHED.contains(id)){
                var loaded=get(id);if(loaded==null)throw new IOException("请先导入模型与人物动作资源");resources.put(id,loaded.bundle.encode());
            }
            if(!definition.icon.isEmpty()&&!PUBLISHED.contains(definition.icon)){
                var icon=getIcon(definition.icon);if(icon==null)throw new IOException("请先导入图标");resources.put(definition.icon,icon.icon.png());
            }
            if(resources.isEmpty()){RpgNetwork.CHANNEL.sendToServer(new RpgNetwork.Publish(revision,skill));return;}
            pendingSkill=skill;pendingRevision=revision;publishStarted=System.currentTimeMillis();WAITING.clear();WAITING.addAll(resources.keySet());
            resources.forEach((id,bytes)->{int count=(bytes.length+AssetBundle.CHUNK_BYTES-1)/AssetBundle.CHUNK_BYTES;for(int i=0;i<count;i++)UPLOAD.add(new RpgNetwork.AssetChunk(id,i,count,Arrays.copyOfRange(bytes,i*AssetBundle.CHUNK_BYTES,Math.min(bytes.length,(i+1)*AssetBundle.CHUNK_BYTES))));});
            RpgClient.notify("正在上传图标、模型和人物动画…",true);
        }catch(Exception ex){rejected();RpgClient.notify(ex.getMessage(),false);}
    }
    public static void tick() {
        if(pendingSkill!=null&&System.currentTimeMillis()-publishStarted>30000){UPLOAD.clear();pendingSkill=null;RpgClient.notify("资源上传超时，请检查连接后重试",false);}
        if(RpgClient.connected())for(int i=0;i<2&&!UPLOAD.isEmpty();i++)RpgNetwork.CHANNEL.sendToServer(UPLOAD.remove());
    }
    public static void accepted(String id) {
        PUBLISHED.add(id);
        WAITING.remove(id);
        if(pendingSkill!=null&&WAITING.isEmpty()){
            RpgNetwork.CHANNEL.sendToServer(new RpgNetwork.Publish(pendingRevision,pendingSkill));pendingSkill=null;UPLOAD.clear();
        }
    }
    public static void rejected(){pendingSkill=null;UPLOAD.clear();WAITING.clear();}
    public static void receive(RpgNetwork.AssetData p) {
        try {
            byte[] complete=DOWNLOADS.add(p.id(),p.part(),p.total(),p.bytes(),System.currentTimeMillis());
            if(complete!=null){
                if(isIcon(complete)){var icon=SkillIcon.decode(complete);if(!icon.id().equals(p.id()))throw new IOException("图标内容校验失败");icon.save(DIRECTORY);FAILED.remove(p.id());getIcon(p.id());}
                else {var model=AssetBundle.decode(complete);if(!model.id().equals(p.id()))throw new IOException("模型内容校验失败");model.save(DIRECTORY);FAILED.remove(p.id());get(p.id());}
            }
        }catch(Exception ex){RpgClient.notify("模型下载失败："+ex.getMessage(),false);}
    }
    public static void evict(String id){var manager=Minecraft.getInstance().getTextureManager();var model=CACHE.remove(id);if(model!=null)manager.release(model.texture());var icon=ICONS.remove(id);if(icon!=null)manager.release(icon.texture());REQUESTED.remove(id);FAILED.remove(id);}
    public static void clear() {
        for(var a:CACHE.values())Minecraft.getInstance().getTextureManager().release(a.texture);
        for(var a:ICONS.values())Minecraft.getInstance().getTextureManager().release(a.texture);ICONS.clear();WAITING.clear();
        CACHE.clear();REQUESTED.clear();FAILED.clear();PUBLISHED.clear();UPLOAD.clear();DOWNLOADS.clear();pendingSkill=null;
    }
    private static boolean isIcon(byte[] bytes){return bytes.length>=8&&java.nio.ByteBuffer.wrap(bytes).getLong()==0x89504e470d0a1a0aL;}
}
