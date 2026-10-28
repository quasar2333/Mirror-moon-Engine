package com.ultimate_kevin.mirror_moon_engine.rpg.runtime;

import com.ultimate_kevin.mirror_moon_engine.rpg.network.RpgNetwork;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.*;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.saveddata.SavedData;
import java.util.*;

/** Personal map annotations, scoped to this save and player. Temporary flags never enter NBT. */
public final class RpgMapFlags extends SavedData {
    public static final String KEY="mirror_moon_map_flags";
    public static final UUID NEW=new UUID(0,0);
    public enum Action { SYNC, SAVE, DELETE, CLEAR_NORMAL, CLEAR_TEMP, SHARE, GATHER_SAVE, GATHER_DELETE }
    public record Flag(UUID id,String dimension,int type,String name,double x,double z) {}
    public enum GuideAction { TRACK, TRACK_GATHER, CANCEL }
    public record Guide(UUID token,Flag flag,double y,boolean grounded,String party) {}
    private static final class State {
        final Map<UUID,Flag> flags=new LinkedHashMap<>();
        long revision;
    }
    private final Map<UUID,State> players=new LinkedHashMap<>();
    private final Map<UUID,Long> lastRequest=new HashMap<>();
    private final Map<UUID,Long> lastGuideRequest=new HashMap<>();
    private final Map<UUID,Guide> guides=new HashMap<>();
    private State state(UUID player){return players.computeIfAbsent(player,ignored->new State());}
    public static boolean validType(int type){return type>=1&&type<=6||type>=11&&type<=15;}
    public static boolean validName(String name){return name!=null&&name.length()<=6&&name.codePoints().noneMatch(c->Character.isISOControl(c)||c==167);}
    public static boolean validPoint(ServerPlayer player,double x,double z){
        return Double.isFinite(x)&&Double.isFinite(z)&&Math.abs(x)<=29999984&&Math.abs(z)<=29999984
                &&player.level().getWorldBorder().isWithinBounds(BlockPos.containing(x,player.getY(),z));
    }
    public Map<String,Object> snapshot(ServerPlayer player){var state=state(player.getUUID());return Map.of("revision",state.revision,"flags",List.copyOf(state.flags.values()));}
    public void sync(ServerPlayer player){RpgNetwork.send(player,"map_flags",snapshot(player));}
    private void changed(ServerPlayer player){state(player.getUUID()).revision++;setDirty();sync(player);}
    public void receiveShared(ServerPlayer player,Flag flag){
        var state=state(player.getUUID());if(!state.flags.containsKey(flag.id)&&state.flags.size()>=256)return;
        state.flags.put(flag.id,flag);changed(player);
    }
    private void fail(RpgServer r,ServerPlayer player,String text){r.result(player,false,text);sync(player);}
    public void request(RpgServer r,ServerPlayer player,RpgNetwork.MapFlagAction request){
        long tick=r.now();if(tick-lastRequest.getOrDefault(player.getUUID(),-100L)<3)return;lastRequest.put(player.getUUID(),tick);
        if(request.action()==Action.SYNC){sync(player);return;}
        if(!player.isAlive()||player.isSpectator())return;
        String dimension=player.level().dimension().location().toString();
        if(!dimension.equals(request.dimension())){fail(r,player,"所在地图已变化，请重新打开标记");return;}
        var state=state(player.getUUID());
        if(request.action()==Action.GATHER_SAVE||request.action()==Action.GATHER_DELETE){
            boolean convert=request.action()==Action.GATHER_SAVE&&!request.id().equals(NEW);
            var previous=state.flags.get(request.id());
            if(convert&&(state.revision!=request.flagsRevision()||previous==null||!previous.dimension.equals(dimension))){fail(r,player,"地图标记已变化，请重新操作");return;}
            if(r.parties.mapGather(r,player,request)&&convert){state.flags.remove(request.id());changed(player);}return;
        }
        if(state.revision!=request.flagsRevision()){fail(r,player,"地图标记已变化，请重新操作");return;}
        var previous=state.flags.get(request.id());
        if(request.action()==Action.SAVE||request.action()==Action.SHARE){
            if(request.action()==Action.SHARE&&(request.type()>6||!r.parties.mapShareAllowed(r,player,request)))return;
            if(!validType(request.type())||!validName(request.name())||!validPoint(player,request.x(),request.z())){fail(r,player,"地图标记无效");return;}
            if(!request.id().equals(NEW)&&(previous==null||!previous.dimension.equals(dimension))){fail(r,player,"标记已删除");return;}
            if(previous==null&&state.flags.size()>=256){fail(r,player,"个人标记已达上限，请先删除不用的标记");return;}
            if(request.type()>=11&&state.flags.values().stream().anyMatch(flag->flag.type==request.type()&&flag.dimension.equals(dimension)&&!flag.id.equals(request.id()))){fail(r,player,"这个临时标记已经使用");return;}
            UUID id=previous==null?UUID.randomUUID():previous.id;
            var flag=new Flag(id,dimension,request.type(),request.name(),request.x(),request.z());
            state.flags.put(id,flag);changed(player);
            if(request.action()==Action.SHARE)r.parties.shareMapFlag(r,player,request,flag);
        }else if(request.action()==Action.DELETE){
            if(previous!=null&&previous.dimension.equals(dimension)){state.flags.remove(previous.id);changed(player);}
        }else if(request.action()==Action.CLEAR_NORMAL||request.action()==Action.CLEAR_TEMP){
            boolean temporary=request.action()==Action.CLEAR_TEMP;
            if(state.flags.values().removeIf(flag->flag.dimension.equals(dimension)&&(flag.type>=11)==temporary))changed(player);
        }
    }
    public Guide guide(ServerPlayer player){return guides.get(player.getUUID());}
    private void sendGuide(ServerPlayer player,Guide guide){RpgNetwork.send(player,"map_guide",Map.of("active",true,"guide",guide));}
    private void stopGuide(ServerPlayer player,boolean complete){
        var previous=guides.remove(player.getUUID());
        if(previous!=null)RpgNetwork.send(player,"map_guide",Map.of("active",false,"token",previous.token,"complete",complete));
    }
    private Guide ground(ServerPlayer player,Guide guide){
        if(!guide.party.isEmpty())return guide;
        var pos=BlockPos.containing(guide.flag.x,player.getY(),guide.flag.z);
        // Never load a chunk on behalf of a map click. Resolve its height when it becomes visible.
        if(!player.serverLevel().hasChunkAt(pos))return guide;
        int y=player.serverLevel().getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.WORLD_SURFACE,pos.getX(),pos.getZ());
        boolean grounded=y>player.level().getMinBuildHeight()&&y<player.level().getMaxBuildHeight();
        return new Guide(guide.token,guide.flag,grounded?y:guide.y,grounded,guide.party);
    }
    public void guideRequest(RpgServer r,ServerPlayer player,RpgNetwork.MapGuideAction request){
        var active=guide(player);
        // A delayed close must not cancel a newer destination; cancellation is never rate limited.
        if(request.action()==GuideAction.CANCEL){if(active!=null&&active.token.equals(request.id()))stopGuide(player,false);return;}
        long tick=r.now();if(tick-lastGuideRequest.getOrDefault(player.getUUID(),-100L)<3)return;lastGuideRequest.put(player.getUUID(),tick);
        if(!player.isAlive()||player.isSpectator()||!player.level().dimension().location().toString().equals(request.dimension()))return;
        Flag flag;double y=player.getY();boolean grounded=false;String party="";
        if(request.action()==GuideAction.TRACK_GATHER){
            var target=r.parties.mapGatherTarget(player);
            if(target==null||!target.party().equals(request.party())||target.revision()!=request.partyRevision()){fail(r,player,"团队集结点已变化，请重新选择");return;}
            flag=target.flag();y=target.y();grounded=true;party=target.party();
        }else{
            var state=state(player.getUUID());flag=state.flags.get(request.id());
            if(flag==null||state.revision!=request.flagsRevision()||!flag.dimension.equals(request.dimension())){fail(r,player,"地图标记已变化，请重新选择");return;}
        }
        var guide=ground(player,new Guide(UUID.randomUUID(),flag,y,grounded,party));
        guides.put(player.getUUID(),guide);sendGuide(player,guide);
    }
    public void tickGuides(RpgServer r){
        for(var owner:List.copyOf(guides.keySet())){
            var player=r.server.getPlayerList().getPlayer(owner);
            if(player==null){guides.remove(owner);continue;}
            var previous=guides.get(owner);Flag flag;double y=previous.y;boolean grounded=previous.grounded;
            if(previous.party.isEmpty())flag=state(owner).flags.get(previous.flag.id);
            else{
                var target=r.parties.mapGatherTarget(player);
                flag=target!=null&&target.party().equals(previous.party)?target.flag():null;
                if(target!=null){y=target.y();grounded=true;}
            }
            if(!player.isAlive()||player.isSpectator()||flag==null||!flag.dimension.equals(player.level().dimension().location().toString())){stopGuide(player,false);continue;}
            if(!flag.equals(previous.flag)&&previous.party.isEmpty())grounded=false;
            var current=ground(player,new Guide(previous.token,flag,y,grounded,previous.party));
            guides.put(owner,current);if(!current.equals(previous))sendGuide(player,current);
            if(current.grounded&&player.distanceToSqr(flag.x,current.y,flag.z)<4){
                stopGuide(player,true);
                if(flag.type>=11&&previous.party.isEmpty()){state(owner).flags.remove(flag.id);changed(player);}
            }
        }
    }
    public void logout(ServerPlayer player){stopGuide(player,false);var state=players.get(player.getUUID());if(state!=null&&state.flags.values().removeIf(flag->flag.type>=11))state.revision++;lastRequest.remove(player.getUUID());lastGuideRequest.remove(player.getUUID());}
    @Override public CompoundTag save(CompoundTag root){
        var list=new ListTag();
        players.forEach((owner,state)->{for(var flag:state.flags.values())if(flag.type<=6){
            var tag=new CompoundTag();tag.putUUID("owner",owner);tag.putUUID("id",flag.id);tag.putString("dimension",flag.dimension);
            tag.putInt("type",flag.type);tag.putString("name",flag.name);tag.putDouble("x",flag.x);tag.putDouble("z",flag.z);list.add(tag);
        }});root.put("flags",list);return root;
    }
    public static RpgMapFlags load(CompoundTag root){
        var result=new RpgMapFlags();for(var value:root.getList("flags",Tag.TAG_COMPOUND)){
            var tag=(CompoundTag)value;if(!tag.hasUUID("owner")||!tag.hasUUID("id"))continue;
            int type=tag.getInt("type");double x=tag.getDouble("x"),z=tag.getDouble("z");String name=tag.getString("name"),dimension=tag.getString("dimension");
            if(type<1||type>6||!validName(name)||!Double.isFinite(x)||!Double.isFinite(z)||Math.abs(x)>29999984||Math.abs(z)>29999984
                    ||net.minecraft.resources.ResourceLocation.tryParse(dimension)==null)continue;
            var state=result.state(tag.getUUID("owner"));if(state.flags.size()<256)state.flags.put(tag.getUUID("id"),new Flag(tag.getUUID("id"),dimension,type,name,x,z));
        }return result;
    }
}
