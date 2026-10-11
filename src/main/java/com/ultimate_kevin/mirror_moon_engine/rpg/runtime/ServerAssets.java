package com.ultimate_kevin.mirror_moon_engine.rpg.runtime;

import com.ultimate_kevin.mirror_moon_engine.rpg.asset.*;
import com.ultimate_kevin.mirror_moon_engine.rpg.network.RpgNetwork;
import net.minecraft.server.level.ServerPlayer;
import java.io.*;
import java.nio.file.*;
import java.util.*;

public final class ServerAssets {
    private final Path directory;private final RpgServer runtime;
    private final Map<UUID,AssetAssembly> uploads=new HashMap<>();
    private final Map<UUID,ArrayDeque<RpgNetwork.AssetData>> downloads=new HashMap<>();
    private final Map<UUID,Map<String,Long>> lastRequest=new HashMap<>();
    private final Map<String,AssetBundle> cache=new LinkedHashMap<>(16,.75f,true);
    public ServerAssets(Path directory,RpgServer runtime){this.directory=directory;this.runtime=runtime;}
    public AssetBundle get(String id)throws IOException {
        if(!AssetBundle.validId(id))throw new IOException("无效的模型资源编号");
        if(cache.containsKey(id))return cache.get(id);
        Path path=directory.resolve(id+".mma");
        if(!Files.exists(path))try(var in=ServerAssets.class.getResourceAsStream("/assets/mirror_moon_engine/workshop/"+id+".mma")){if(in!=null)AssetBundle.decode(in.readNBytes(AssetBundle.MAX_BYTES+1)).save(directory);}
        if(!Files.isRegularFile(path))throw new IOException("服务器尚未收到模型资源");
        var bundle=AssetBundle.read(path);if(!bundle.id().equals(id))throw new IOException("模型资源校验失败");
        if(cache.size()>=16)cache.remove(cache.keySet().iterator().next());cache.put(id,bundle);return bundle;
    }
    public void upload(ServerPlayer player,RpgNetwork.AssetChunk chunk) {
        if(!player.hasPermissions(2)){RpgNetwork.send(player,"asset_error",Map.of());runtime.result(player,false,"上传资源需要管理员权限");return;}
        try {
            byte[] complete=uploads.computeIfAbsent(player.getUUID(),key->new AssetAssembly()).add(chunk.id(),chunk.part(),chunk.total(),chunk.bytes(),System.currentTimeMillis());
            if(complete==null)return;
            Files.createDirectories(directory);boolean icon=java.nio.ByteBuffer.wrap(complete).getLong()==0x89504e470d0a1a0aL;
            String id=icon?SkillIcon.decode(complete).id():AssetBundle.decode(complete).id();
            if(!id.equals(chunk.id()))throw new IOException("上传的资源编号与内容不一致");
            if(!Files.exists(directory.resolve(id+(icon?".png":".mma"))))try(var files=Files.list(directory)){if(files.filter(p->p.toString().endsWith(".mma")||p.toString().endsWith(".png")).count()>=512)throw new IOException("每个世界最多 512 个资源包");}
            if(icon)SkillIcon.decode(complete).save(directory);else AssetBundle.decode(complete).save(directory);
            RpgNetwork.send(player,"asset_ready",Map.of("id",id));
        }catch(Exception ex){uploads.remove(player.getUUID());RpgNetwork.send(player,"asset_error",Map.of());runtime.result(player,false,"模型上传失败："+ex.getMessage());}
    }
    public void request(ServerPlayer player,String id) {
        if(!AssetBundle.validId(id))return;long now=runtime.now();var requests=lastRequest.computeIfAbsent(player.getUUID(),k->new HashMap<>());requests.entrySet().removeIf(e->now-e.getValue()>100);
        if(now-requests.getOrDefault(id,-100L)<20||requests.size()>=16)return;requests.put(id,now);
        try {
            var queue=downloads.computeIfAbsent(player.getUUID(),key->new ArrayDeque<>());
            if(queue.stream().anyMatch(part->part.id().equals(id)))return;
            if(queue.size()>400)return;
            // A connected client may request only assets referenced by published skills.
            if(runtime.library.all().stream().noneMatch(s->s.visual.asset.equals(id)||s.motion.asset.equals(id)||s.icon.equals(id)))return;
            byte[] bytes=Files.isRegularFile(directory.resolve(id+".png"))?icon(id).png():get(id).encode();int count=(bytes.length+AssetBundle.CHUNK_BYTES-1)/AssetBundle.CHUNK_BYTES;
            for(int i=0;i<count;i++)queue.add(new RpgNetwork.AssetData(id,i,count,Arrays.copyOfRange(bytes,i*AssetBundle.CHUNK_BYTES,Math.min(bytes.length,(i+1)*AssetBundle.CHUNK_BYTES))));
        }catch(Exception ex){runtime.result(player,false,"模型资源不可用："+ex.getMessage());}
    }
    public void tick() {
        for(var entry:downloads.entrySet()) {
            var player=runtime.server.getPlayerList().getPlayer(entry.getKey());
            if(player==null){entry.getValue().clear();continue;}
            for(int i=0;i<2&&!entry.getValue().isEmpty();i++)if(RpgNetwork.available(player))RpgNetwork.CHANNEL.send(net.minecraftforge.network.PacketDistributor.PLAYER.with(()->player),entry.getValue().remove());else entry.getValue().clear();
        }
        downloads.entrySet().removeIf(e->e.getValue().isEmpty());
    }
    public void logout(UUID player){uploads.remove(player);downloads.remove(player);lastRequest.remove(player);}
    public SkillIcon icon(String id)throws IOException{if(!AssetBundle.validId(id))throw new IOException("图标编号无效");var icon=SkillIcon.read(directory.resolve(id+".png"));if(!icon.id().equals(id))throw new IOException("图标校验失败");return icon;}
}
