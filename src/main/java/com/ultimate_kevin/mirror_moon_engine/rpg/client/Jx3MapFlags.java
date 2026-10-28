package com.ultimate_kevin.mirror_moon_engine.rpg.client;

import com.google.gson.JsonObject;
import com.ultimate_kevin.mirror_moon_engine.rpg.network.RpgNetwork;
import com.ultimate_kevin.mirror_moon_engine.rpg.runtime.RpgMapFlags;
import net.minecraft.client.Minecraft;
import java.util.*;

/** Authoritative personal map snapshot. The current dimension selects the visible annotations. */
final class Jx3MapFlags {
    record Preview(UUID replacing,boolean replacesGather,int type,double x,double z) {}
    private static List<RpgMapFlags.Flag> flags=List.of();
    private static long revision;
    private Jx3MapFlags() {}
    static void receive(JsonObject data){
        revision=data.get("revision").getAsLong();var next=new ArrayList<RpgMapFlags.Flag>();
        for(var value:data.getAsJsonArray("flags")){var f=value.getAsJsonObject();next.add(new RpgMapFlags.Flag(
                UUID.fromString(f.get("id").getAsString()),f.get("dimension").getAsString(),f.get("type").getAsInt(),
                f.get("name").getAsString(),f.get("x").getAsDouble(),f.get("z").getAsDouble()));}
        flags=List.copyOf(next);
    }
    static String dimension(){var level=Minecraft.getInstance().level;return level==null?"":level.dimension().location().toString();}
    static List<RpgMapFlags.Flag> current(){String dimension=dimension();return flags.stream().filter(flag->flag.dimension().equals(dimension)).toList();}
    static long revision(){return revision;}
    static void clear(){flags=List.of();revision=0;}
    static boolean available(int type,UUID editing){return type<11||current().stream().noneMatch(flag->flag.type()==type&&!flag.id().equals(editing));}
    static String sprite(int type){return type==-1?"map_flags/gather":"map_flag_editor/image_flag"+(type>10?(type-10)+"_l":type);}
    static String team(){return RpgClient.partyState.has("team")?RpgClient.partyState.get("team").getAsString():"";}
    static long teamRevision(){return RpgClient.partyState.has("revision")?RpgClient.partyState.get("revision").getAsLong():0;}
    static boolean leader(){var p=Minecraft.getInstance().player;return p!=null&&RpgClient.partyState.has("leader")&&p.getUUID().toString().equals(RpgClient.partyState.get("leader").getAsString());}
    static void request(RpgMapFlags.Action action,UUID id,int type,String name,String dimension,double x,double z,long flagsRevision,String party,long partyRevision){
        if(RpgClient.connected())RpgNetwork.CHANNEL.sendToServer(new RpgNetwork.MapFlagAction(action,id,type,name,dimension,x,z,flagsRevision,party,partyRevision));
    }
}
