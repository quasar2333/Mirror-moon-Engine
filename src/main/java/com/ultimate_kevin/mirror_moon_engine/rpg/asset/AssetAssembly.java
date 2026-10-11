package com.ultimate_kevin.mirror_moon_engine.rpg.asset;

import java.io.ByteArrayOutputStream;
import java.util.*;

/** Strict ordered chunk assembly with bounded concurrent memory and expiry. */
public final class AssetAssembly {
    private record Transfer(int total,ByteArrayOutputStream data,long start,int next) {}
    private final Map<String,Transfer> pending=new HashMap<>();
    public byte[] add(String id,int part,int total,byte[] chunk,long now) {
        pending.entrySet().removeIf(e->now-e.getValue().start>30000);
        if(!AssetBundle.validId(id)||part<0||part>=total||total<1||total>(AssetBundle.MAX_BYTES+AssetBundle.CHUNK_BYTES-1)/AssetBundle.CHUNK_BYTES
                ||chunk.length<1||chunk.length>AssetBundle.CHUNK_BYTES)throw new IllegalArgumentException("资源分片无效");
        if(part==0) {
            if(pending.size()>=4&&!pending.containsKey(id))throw new IllegalArgumentException("同时传输的资源过多");
            pending.put(id,new Transfer(total,new ByteArrayOutputStream(),now,0));
        }
        var t=pending.get(id);
        if(t==null||t.next!=part||t.total!=total){pending.remove(id);throw new IllegalArgumentException("资源分片次序错误");}
        if(t.data.size()+chunk.length>AssetBundle.MAX_BYTES){pending.remove(id);throw new IllegalArgumentException("资源包过大");}
        t.data.writeBytes(chunk);
        if(part==total-1) {
            pending.remove(id);byte[] bytes=t.data.toByteArray();if(!AssetBundle.hash(bytes).equals(id))throw new IllegalArgumentException("资源内容校验失败");return bytes;
        }
        pending.put(id,new Transfer(total,t.data,t.start,part+1));return null;
    }
    public void clear(){pending.clear();}
}
