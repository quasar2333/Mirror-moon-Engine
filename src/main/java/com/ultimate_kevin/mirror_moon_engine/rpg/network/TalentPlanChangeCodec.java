package com.ultimate_kevin.mirror_moon_engine.rpg.network;

import com.ultimate_kevin.mirror_moon_engine.rpg.model.TalentPlanChange;
import net.minecraft.network.FriendlyByteBuf;
import java.util.*;

/** Packet40 carries the complete quoted intent; packet0..39 retain their layouts. */
public final class TalentPlanChangeCodec {
    private TalentPlanChangeCodec() {}
    public static void write(FriendlyByteBuf b,TalentPlanChange value){
        b.writeUUID(value.requestId());b.writeUtf(value.heart(),96);b.writeVarInt(value.from());b.writeVarInt(value.to());
        b.writeUtf(value.current(),64);b.writeUtf(value.target(),64);b.writeVarLong(value.cost());b.writeBoolean(value.replaceShortcuts());
        b.writeVarInt(value.revisions().size());
        new TreeMap<>(value.revisions()).forEach((id,revision)->{b.writeUtf(id,96);b.writeVarInt(revision);});
    }
    public static TalentPlanChange read(FriendlyByteBuf b){
        var request=b.readUUID();String heart=b.readUtf(96);int from=b.readVarInt(),to=b.readVarInt();
        String current=b.readUtf(64),target=b.readUtf(64);long cost=b.readVarLong();boolean replace=b.readBoolean();
        int size=b.readVarInt();if(size<0||size>257)throw new IllegalArgumentException("武学版本数量无效");
        var revisions=new LinkedHashMap<String,Integer>();
        for(int i=0;i<size;i++)if(revisions.putIfAbsent(b.readUtf(96),b.readVarInt())!=null)throw new IllegalArgumentException("武学版本重复");
        return new TalentPlanChange(request,heart,from,to,current,target,cost,revisions,replace);
    }
}
