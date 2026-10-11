package com.ultimate_kevin.mirror_moon_engine.rpg.network;

import com.ultimate_kevin.mirror_moon_engine.MirrorMoonEngine;
import com.ultimate_kevin.mirror_moon_engine.rpg.model.SkillCodec;
import com.ultimate_kevin.mirror_moon_engine.rpg.runtime.RpgServer;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.*;
import net.minecraftforge.network.simple.SimpleChannel;

/** All gameplay requests run on the server thread and carry intent, never damage results. */
public final class RpgNetwork {
    private static final String PROTOCOL="14";
    private static final int SYNC_JSON_LIMIT=256*1024;
    public static final SimpleChannel CHANNEL=NetworkRegistry.newSimpleChannel(
            new ResourceLocation(MirrorMoonEngine.MOD_ID,"rpg"),()->PROTOCOL,
            s->PROTOCOL.equals(s)||NetworkRegistry.ABSENT.equals(s)||NetworkRegistry.ACCEPTVANILLA.equals(s),
            s->PROTOCOL.equals(s)||NetworkRegistry.ABSENT.equals(s)||NetworkRegistry.ACCEPTVANILLA.equals(s));
    public enum GroundIntent { SKILL_DEFAULT, MOUSE_POINT, TARGET_FEET }
    public record Cast(int slot,int target,double x,double y,double z,GroundIntent groundIntent) {
        public Cast(int slot,int target,double x,double y,double z){this(slot,target,x,y,z,GroundIntent.SKILL_DEFAULT);}
    }
    public record Equip(int slot,String skill) {}
    public record Publish(int expectedRevision,String json) {}
    public record DeleteSkill(String id,int expectedRevision) {}
    public record RequestLibrary() {}
    public record CancelCast() {}
    public record Sync(String kind,String json) {}
    public record AssetChunk(String id,int part,int total,byte[] bytes) {}
    public record AssetRequest(String id) {}
    public record AssetData(String id,int part,int total,byte[] bytes) {}
    public record RulesChange(int revision,String json) {}
    public record Watch(int target,int focus) {}
    public record NpcEquip(int entity,String skill,boolean clear) {}
    public record Swap(int from,int to) {}
    public record Learn(String skill,boolean select) {}
    public record TalentPlan(int number,boolean save) {}
    public record InventoryAction(String action,int slot) {}
    public record Lightfoot(int action,float yaw,float pitch) {}
    private RpgNetwork() {}
    public static void register() {
        CHANNEL.messageBuilder(Cast.class,0,NetworkDirection.PLAY_TO_SERVER)
                .encoder((p,b)->{b.writeVarInt(p.slot);b.writeInt(p.target);b.writeDouble(p.x);b.writeDouble(p.y);b.writeDouble(p.z);b.writeEnum(p.groundIntent);})
                .decoder(b->new Cast(b.readVarInt(),b.readInt(),b.readDouble(),b.readDouble(),b.readDouble(),b.readEnum(GroundIntent.class)))
                .consumerMainThread((p,c)->{var s=c.get().getSender();if(s!=null) RpgServer.get(s.server).cast(s,p);}).add();
        CHANNEL.messageBuilder(Equip.class,1,NetworkDirection.PLAY_TO_SERVER)
                .encoder((p,b)->{b.writeVarInt(p.slot);b.writeUtf(p.skill,100);})
                .decoder(b->new Equip(b.readVarInt(),b.readUtf(100)))
                .consumerMainThread((p,c)->{var s=c.get().getSender();if(s!=null) RpgServer.get(s.server).equip(s,p);}).add();
        CHANNEL.messageBuilder(Publish.class,2,NetworkDirection.PLAY_TO_SERVER)
                .encoder((p,b)->{b.writeInt(p.expectedRevision);b.writeByteArray(PacketJson.pack(p.json));})
                .decoder(b->new Publish(b.readInt(),PacketJson.unpack(b.readByteArray(PacketJson.MAX_WIRE))))
                .consumerMainThread((p,c)->{var s=c.get().getSender();if(s!=null) RpgServer.get(s.server).publish(s,p);}).add();
        CHANNEL.messageBuilder(RequestLibrary.class,3,NetworkDirection.PLAY_TO_SERVER)
                .encoder((p,b)->{}).decoder(b->new RequestLibrary())
                .consumerMainThread((p,c)->{var s=c.get().getSender();if(s!=null) RpgServer.get(s.server).sendLibrary(s);}).add();
        CHANNEL.messageBuilder(CancelCast.class,4,NetworkDirection.PLAY_TO_SERVER)
                .encoder((p,b)->{}).decoder(b->new CancelCast())
                .consumerMainThread((p,c)->{var s=c.get().getSender();if(s!=null) RpgServer.get(s.server).cancel(s,"已取消施法");}).add();
        CHANNEL.messageBuilder(Sync.class,5,NetworkDirection.PLAY_TO_CLIENT)
                .encoder((p,b)->{b.writeUtf(p.kind,32);b.writeUtf(p.json,SYNC_JSON_LIMIT);})
                .decoder(b->new Sync(b.readUtf(32),b.readUtf(SYNC_JSON_LIMIT)))
                .consumerMainThread((p,c)->DistExecutor.unsafeRunWhenOn(Dist.CLIENT,
                        ()->()->com.ultimate_kevin.mirror_moon_engine.rpg.client.RpgClient.receive(p))).add();
        CHANNEL.messageBuilder(AssetChunk.class,6,NetworkDirection.PLAY_TO_SERVER)
                .encoder((p,b)->{b.writeUtf(p.id,64);b.writeVarInt(p.part);b.writeVarInt(p.total);b.writeByteArray(p.bytes);})
                .decoder(b->new AssetChunk(b.readUtf(64),b.readVarInt(),b.readVarInt(),b.readByteArray(com.ultimate_kevin.mirror_moon_engine.rpg.asset.AssetBundle.CHUNK_BYTES)))
                .consumerMainThread((p,c)->{var s=c.get().getSender();if(s!=null)RpgServer.get(s.server).assets.upload(s,p);}).add();
        CHANNEL.messageBuilder(AssetRequest.class,7,NetworkDirection.PLAY_TO_SERVER)
                .encoder((p,b)->b.writeUtf(p.id,64)).decoder(b->new AssetRequest(b.readUtf(64)))
                .consumerMainThread((p,c)->{var s=c.get().getSender();if(s!=null)RpgServer.get(s.server).assets.request(s,p.id);}).add();
        CHANNEL.messageBuilder(AssetData.class,8,NetworkDirection.PLAY_TO_CLIENT)
                .encoder((p,b)->{b.writeUtf(p.id,64);b.writeVarInt(p.part);b.writeVarInt(p.total);b.writeByteArray(p.bytes);})
                .decoder(b->new AssetData(b.readUtf(64),b.readVarInt(),b.readVarInt(),b.readByteArray(com.ultimate_kevin.mirror_moon_engine.rpg.asset.AssetBundle.CHUNK_BYTES)))
                .consumerMainThread((p,c)->DistExecutor.unsafeRunWhenOn(Dist.CLIENT,()->()->com.ultimate_kevin.mirror_moon_engine.rpg.client.ClientAssets.receive(p))).add();
        CHANNEL.messageBuilder(RulesChange.class,9,NetworkDirection.PLAY_TO_SERVER)
                .encoder((p,b)->{b.writeInt(p.revision);b.writeByteArray(PacketJson.pack(p.json));})
                .decoder(b->new RulesChange(b.readInt(),PacketJson.unpack(b.readByteArray(PacketJson.MAX_WIRE))))
                .consumerMainThread((p,c)->{var s=c.get().getSender();if(s!=null)RpgServer.get(s.server).publishRules(s,p);}).add();
        CHANNEL.messageBuilder(Watch.class,10,NetworkDirection.PLAY_TO_SERVER).encoder((p,b)->{b.writeInt(p.target);b.writeInt(p.focus);}).decoder(b->new Watch(b.readInt(),b.readInt())).consumerMainThread((p,c)->{var s=c.get().getSender();if(s!=null)RpgServer.get(s.server).watch(s,p.target,p.focus);}).add();
        CHANNEL.messageBuilder(NpcEquip.class,11,NetworkDirection.PLAY_TO_SERVER).encoder((p,b)->{b.writeInt(p.entity);b.writeUtf(p.skill,100);b.writeBoolean(p.clear);}).decoder(b->new NpcEquip(b.readInt(),b.readUtf(100),b.readBoolean())).consumerMainThread((p,c)->{var sender=c.get().getSender();if(sender!=null)RpgServer.get(sender.server).npcs.request(sender,p.entity,p.skill,p.clear);}).add();
        CHANNEL.messageBuilder(Swap.class,12,NetworkDirection.PLAY_TO_SERVER).encoder((p,b)->{b.writeVarInt(p.from);b.writeVarInt(p.to);}).decoder(b->new Swap(b.readVarInt(),b.readVarInt())).consumerMainThread((p,c)->{var sender=c.get().getSender();if(sender!=null)RpgServer.get(sender.server).swap(sender,p.from,p.to);}).add();
        CHANNEL.messageBuilder(Learn.class,13,NetworkDirection.PLAY_TO_SERVER).encoder((p,b)->{b.writeUtf(p.skill,100);b.writeBoolean(p.select);}).decoder(b->new Learn(b.readUtf(100),b.readBoolean())).consumerMainThread((p,c)->{var sender=c.get().getSender();if(sender!=null)RpgServer.get(sender.server).learn(sender,p.skill,p.select);}).add();
        CHANNEL.messageBuilder(TalentPlan.class,15,NetworkDirection.PLAY_TO_SERVER).encoder((p,b)->{b.writeVarInt(p.number);b.writeBoolean(p.save);}).decoder(b->new TalentPlan(b.readVarInt(),b.readBoolean())).consumerMainThread((p,c)->{var sender=c.get().getSender();if(sender!=null)RpgServer.get(sender.server).talentPlan(sender,p.number,p.save);}).add();
        CHANNEL.messageBuilder(InventoryAction.class,14,NetworkDirection.PLAY_TO_SERVER).encoder((p,b)->{b.writeUtf(p.action,12);b.writeVarInt(p.slot);}).decoder(b->new InventoryAction(b.readUtf(12),b.readVarInt())).consumerMainThread((p,c)->{var sender=c.get().getSender();if(sender!=null)RpgServer.get(sender.server).inventory(sender,p.action,p.slot);}).add();
        CHANNEL.messageBuilder(Lightfoot.class,16,NetworkDirection.PLAY_TO_SERVER).encoder((p,b)->{b.writeVarInt(p.action);b.writeFloat(p.yaw);b.writeFloat(p.pitch);}).decoder(b->new Lightfoot(b.readVarInt(),b.readFloat(),b.readFloat())).consumerMainThread((p,c)->{var sender=c.get().getSender();if(sender!=null)RpgServer.get(sender.server).lightfoot(sender,p);}).add();
        CHANNEL.messageBuilder(DeleteSkill.class,17,NetworkDirection.PLAY_TO_SERVER)
                .encoder((p,b)->{b.writeUtf(p.id,96);b.writeInt(p.expectedRevision);})
                .decoder(b->new DeleteSkill(b.readUtf(96),b.readInt()))
                .consumerMainThread((p,c)->{var sender=c.get().getSender();if(sender!=null)RpgServer.get(sender.server).deleteSkill(sender,p);}).add();
    }
    public static boolean available(ServerPlayer player) {
        return player.connection!=null&&player.connection.connection!=null&&player.connection.connection.channel()!=null
                &&CHANNEL.isRemotePresent(player.connection.connection);
    }
    public static void send(ServerPlayer player,String kind,Object object) {
        if(available(player)) CHANNEL.send(PacketDistributor.PLAYER.with(()->player),new Sync(kind,SkillCodec.GSON.toJson(object)));
    }
}
