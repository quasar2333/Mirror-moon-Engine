package com.ultimate_kevin.mirror_moon_engine.rpg.runtime;

import com.ultimate_kevin.mirror_moon_engine.rpg.network.RpgNetwork;
import net.minecraft.nbt.*;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.saveddata.SavedData;
import java.util.*;

/** Server-owned parties; scoreboard membership keeps existing skill/map/chat alliances coherent. */
public final class RpgParties extends SavedData {
    public static final String KEY="mirror_moon_parties";
    public static final int GROUP_SIZE=5,RAID_GROUPS=5,INVITE_TICKS=1200;
    public enum Action { INVITE, ACCEPT, DECLINE, LEAVE, KICK, PROMOTE, MOVE, RAID, READY_START, READY_RESET, READY_YES, READY_NO, DISTRIBUTE_RIGHT, MARK_RIGHT, MARK_TARGET }
    private static final class Member {
        final UUID id;String name;int slot;
        Member(UUID id,String name,int slot){this.id=id;this.name=name;this.slot=slot;}
    }
    private static final class Party {
        final String id;UUID leader;boolean raid;long revision=1;
        final Map<UUID,Member> members=new LinkedHashMap<>();
        ReadyCheck ready;
        UUID distributor,marker;
        final Map<Integer,TeamMark> marks=new LinkedHashMap<>();
        final Map<Integer,GroundMark> worldMarks=new LinkedHashMap<>();
        UUID distributor(){return distributor==null?leader:distributor;}
        UUID marker(){return marker==null?leader:marker;}
        Party(String id,UUID leader){this.id=id;this.leader=leader;}
        int capacity(){return raid?GROUP_SIZE*RAID_GROUPS:GROUP_SIZE;}
        int free(int group){for(int i=group*GROUP_SIZE;i<(group+1)*GROUP_SIZE;i++){int slot=i;if(members.values().stream().noneMatch(m->m.slot==slot))return i;}return -1;}
    }
    private record GroundMark(String dimension,net.minecraft.world.phys.Vec3 point,String name) {}
    public record MapGather(String party,long revision,RpgMapFlags.Flag flag,double y) {}
    /** A member can follow the gather point; only the leader can edit it. */
    public MapGather mapGatherTarget(ServerPlayer player){
        var party=current(player);if(party==null)return null;
        var mark=party.worldMarks.get(11);
        if(mark==null||!mark.dimension.equals(player.level().dimension().location().toString()))return null;
        return new MapGather(party.id,party.revision,new RpgMapFlags.Flag(RpgMapFlags.NEW,mark.dimension,-1,mark.name,mark.point.x,mark.point.z),mark.point.y);
    }
    public boolean mapShareAllowed(RpgServer r,ServerPlayer actor,RpgNetwork.MapFlagAction request){
        reconcile(r);var party=current(actor);
        if(party==null||!party.id.equals(request.party())||party.revision!=request.partyRevision()){
            fail(r,actor,"队伍已变化，请重新操作");return false;
        }
        return true;
    }
    public void shareMapFlag(RpgServer r,ServerPlayer actor,RpgNetwork.MapFlagAction request,RpgMapFlags.Flag flag){
        if(!mapShareAllowed(r,actor,request))return;
        var party=current(actor);
        for(var id:ids(party)){var recipient=online(r,id);if(recipient!=null&&recipient!=actor)r.mapFlags.receiveShared(recipient,flag);}
        r.result(actor,true,"地图标记已发送给队伍");
    }
    /** Map placement is a team operation, separate from the 64-block ground skill cast. */
    public boolean mapGather(RpgServer r,ServerPlayer actor,RpgNetwork.MapFlagAction request){
        int index=request.action()==RpgMapFlags.Action.GATHER_DELETE?12:11;
        if(!worldMarkAllowed(r,actor,new RpgNetwork.WorldMarkCast(index,request.party(),request.partyRevision(),request.x(),0,request.z())))return false;
        var party=current(actor);String dimension=actor.level().dimension().location().toString();
        if(index==12){
            var existing=party.worldMarks.get(11);
            if(existing!=null&&existing.dimension.equals(dimension)){party.worldMarks.remove(11);send(r,ids(party));}return true;
        }
        if(!RpgMapFlags.validName(request.name())||!RpgMapFlags.validPoint(actor,request.x(),request.z())
                ||Math.hypot(request.x()-actor.getX(),request.z()-actor.getZ())>1024){fail(r,actor,"集结标记不在可设置的地图范围内");return false;}
        var pos=net.minecraft.core.BlockPos.containing(request.x(),actor.getY(),request.z());
        if(!actor.serverLevel().hasChunkAt(pos)){fail(r,actor,"这片地图尚未加载");return false;}
        int y=actor.serverLevel().getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.WORLD_SURFACE,pos.getX(),pos.getZ());
        if(y<=actor.level().getMinBuildHeight()||y>=actor.level().getMaxBuildHeight()){fail(r,actor,"请选择有地面的集结点");return false;}
        party.worldMarks.put(11,new GroundMark(dimension,new net.minecraft.world.phys.Vec3(request.x(),y,request.z()),request.name()));
        send(r,ids(party));return true;
    }
    /** WorldMark is leader-only, independent of the delegated entity marking authority. */
    public boolean worldMarkAllowed(RpgServer r,ServerPlayer actor,RpgNetwork.WorldMarkCast request){
        reconcile(r);var party=current(actor);
        if(party==null||!party.id.equals(request.party())||party.revision!=request.revision()){
            fail(r,actor,"队伍已变化，请重新操作");return false;
        }
        if(!actor.isAlive()||actor.isSpectator()||!party.leader.equals(actor.getUUID())){
            fail(r,actor,"只有队长可以操作世界标记和集结标记");return false;
        }
        if(!com.ultimate_kevin.mirror_moon_engine.rpg.model.WorldMarkSkills.valid(request.index())){
            fail(r,actor,"地面标记无效");return false;
        }
        return true;
    }
    public void worldMark(RpgServer r,ServerPlayer actor,RpgNetwork.WorldMarkCast request,net.minecraft.world.phys.Vec3 point){
        if(!worldMarkAllowed(r,actor,request))return;
        var party=current(actor);int index=request.index();
        if(index==0)party.worldMarks.keySet().removeIf(i->i<=10);
        else if(index==com.ultimate_kevin.mirror_moon_engine.rpg.model.WorldMarkSkills.CLEAR_GATHER)party.worldMarks.remove(11);
        else party.worldMarks.put(index,new GroundMark(actor.level().dimension().location().toString(),point,index==11?"集结点":""));
        send(r,ids(party));
    }
    private record TeamMark(UUID target,net.minecraft.resources.ResourceKey<net.minecraft.world.level.Level> dimension) {}
    /** Transient roll call; native state 0=waiting, 1=ready/normal, 2=not ready. */
    private static final class ReadyCheck {
        final UUID token=UUID.randomUUID(),initiator;
        final String name;
        final Map<UUID,Integer> answers=new LinkedHashMap<>();
        ReadyCheck(Party party,ServerPlayer actor){
            initiator=actor.getUUID();name=actor.getDisplayName().getString();
            party.members.keySet().forEach(id->answers.put(id,0));answers.put(initiator,1);
        }
    }
    private static final class Invitation {
        final UUID token=UUID.randomUUID(),sender,recipient;final long expires;
        String party;
        Invitation(UUID sender,UUID recipient,String party,long expires){this.sender=sender;this.recipient=recipient;this.party=party;this.expires=expires;}
    }
    private final Map<String,Party> parties=new LinkedHashMap<>();
    private final Map<UUID,Party> membership=new HashMap<>();
    private final Map<UUID,Invitation> invitations=new HashMap<>();
    private final Map<UUID,Long> lastRequest=new HashMap<>();
    private static boolean name(String name){return name!=null&&name.matches("[A-Za-z0-9_]{1,16}");}
    private static ServerPlayer online(RpgServer r,UUID id){
        var player=r.server.getPlayerList().getPlayer(id);if(player!=null)return player;
        for(var level:r.server.getAllLevels())for(var p:level.players())if(p.getUUID().equals(id))return p;
        return null;
    }
    private Party current(ServerPlayer player){
        var party=membership.get(player.getUUID());
        return party!=null&&player.getTeam()!=null&&player.getTeam().getName().equals(party.id)?party:null;
    }
    private Set<UUID> ids(Party party){return party==null?new LinkedHashSet<>():new LinkedHashSet<>(party.members.keySet());}
    private void send(RpgServer runtime,Collection<UUID> recipients){for(var id:new LinkedHashSet<>(recipients)){var p=online(runtime,id);if(p!=null)runtime.sendParty(p);}}
    private void fail(RpgServer r,ServerPlayer p,String reason){r.result(p,false,reason);r.sendParty(p);}
    private void changed(Party party){party.ready=null;touch(party);}
    private void touch(Party party){if(party.revision<Long.MAX_VALUE)party.revision++;setDirty();}
    private void cancelInvites(RpgServer r,UUID sender){
        var recipients=new ArrayList<UUID>();invitations.values().removeIf(i->{if(i.sender.equals(sender)){recipients.add(i.recipient);return true;}return false;});send(r,recipients);
    }
    public void request(RpgServer r,ServerPlayer actor,RpgNetwork.PartyAction request){
        long tick=r.now();if(tick-lastRequest.getOrDefault(actor.getUUID(),-100L)<3)return;lastRequest.put(actor.getUUID(),tick);
        if((!actor.isAlive()&&request.action()!=Action.READY_YES&&request.action()!=Action.READY_NO)||actor.isSpectator()){fail(r,actor,"当前无法进行队伍操作");return;}
        reconcile(r);var party=current(actor);
        if(request.action()==Action.ACCEPT||request.action()==Action.DECLINE){reply(r,actor,request);return;}
        if(!(party==null?request.party().isEmpty()&&request.revision()==0:party.id.equals(request.party())&&party.revision==request.revision())){fail(r,actor,"队伍已变化，请重新操作");return;}
        if(request.action()==Action.INVITE){invite(r,actor,request.target(),party);return;}
        if(party==null){fail(r,actor,"你当前不在队伍中");return;}
        if(request.action()==Action.READY_YES||request.action()==Action.READY_NO){
            var check=party.ready;
            if(check==null||!check.token.equals(request.invitation())||!check.answers.containsKey(actor.getUUID())
                    ||check.answers.get(actor.getUUID())!=0){fail(r,actor,"本次就位确认已失效或已回应");return;}
            check.answers.put(actor.getUUID(),request.action()==Action.READY_YES?1:2);send(r,ids(party));return;
        }
        var affected=ids(party);
        if(request.action()==Action.LEAVE){remove(r,party,actor.getUUID());send(r,affected);return;}
        if(request.action()==Action.MARK_TARGET){
            if(!party.marker().equals(actor.getUUID())){fail(r,actor,"你没有标记权限");return;}
            int index=request.group();
            if(index<0||index>10){fail(r,actor,"目标标记无效");return;}
            var target=actor.serverLevel().getEntity(request.target());
            if(!(target instanceof net.minecraft.world.entity.LivingEntity)||target.isRemoved()||target.isSpectator()
                    ||actor.distanceToSqr(target)>64*64){fail(r,actor,"目标不在当前可标记范围");return;}
            party.marks.values().removeIf(mark->mark.target.equals(target.getUUID()));
            if(index!=0)party.marks.put(index,new TeamMark(target.getUUID(),actor.level().dimension()));
            send(r,affected);return;
        }
        if(request.action()==Action.DISTRIBUTE_RIGHT||request.action()==Action.MARK_RIGHT){
            boolean distribute=request.action()==Action.DISTRIBUTE_RIGHT;
            UUID holder=distribute?party.distributor():party.marker();
            if(!party.leader.equals(actor.getUUID())&&!holder.equals(actor.getUUID())){fail(r,actor,"你没有权限进行该操作！");return;}
            var target=online(r,request.target());
            if(target==null||!party.members.containsKey(target.getUUID())||current(target)!=party){fail(r,actor,"请选择在线队友移交权限");return;}
            if(holder.equals(target.getUUID()))return;
            UUID assigned=target.getUUID().equals(party.leader)?null:target.getUUID();
            if(distribute)party.distributor=assigned;else party.marker=assigned;
            touch(party);send(r,affected);return;
        }
        if(!party.leader.equals(actor.getUUID())){fail(r,actor,"你没有权限进行该操作！");return;}
        var member=party.members.get(request.target());
        switch(request.action()){
            case READY_START->{party.ready=new ReadyCheck(party,actor);}
            case READY_RESET->{party.ready=null;}
            case KICK->{if(member==null||member.id.equals(actor.getUUID())){fail(r,actor,"请选择其他队友");return;}remove(r,party,member.id);}
            case PROMOTE->{
                var target=member==null?null:online(r,member.id);
                if(target==null||target==actor||current(target)!=party){fail(r,actor,"该队友当前无法接任队长");return;}
                cancelInvites(r,party.leader);
                // These are independent original authorities; changing leader does not silently reassign them.
                UUID distributor=party.distributor(),marker=party.marker();party.leader=member.id;
                party.distributor=distributor.equals(party.leader)?null:distributor;
                party.marker=marker.equals(party.leader)?null:marker;changed(party);
            }
            case MOVE->{
                int group=request.group();
                if(member==null||group<0||group>=(party.raid?RAID_GROUPS:1)){fail(r,actor,"小队无效");return;}
                if(member.slot/GROUP_SIZE==group)return;
                int slot=party.free(group);if(slot<0){fail(r,actor,"该小队人数已满");return;}
                member.slot=slot;changed(party);
            }
            case RAID->{if(!party.raid){party.raid=true;changed(party);}}
            default->{fail(r,actor,"队伍操作无效");return;}
        }
        send(r,affected);
    }
    private void invite(RpgServer r,ServerPlayer actor,UUID id,Party party){
        var target=online(r,id);
        if(target==null||target==actor||!target.isAlive()||target.isSpectator()){fail(r,actor,"对方当前无法被邀请组队。");return;}
        if(party==null&&actor.getTeam()!=null){fail(r,actor,"你的队伍为系统队伍，无法邀请组队。");return;}
        if(party!=null&&!party.leader.equals(actor.getUUID())){fail(r,actor,"你没有权限进行该操作！");return;}
        if(target.getTeam()!=null){fail(r,actor,"对方已经在队伍中。");return;}
        if(party!=null&&party.members.size()>=party.capacity()){fail(r,actor,"你的队伍人数已满。");return;}
        if(invitations.containsKey(id)){fail(r,actor,"对方正被其他玩家邀请。");return;}
        invitations.put(id,new Invitation(actor.getUUID(),id,party==null?"":party.id,r.now()+INVITE_TICKS));
        r.result(actor,true,"你向“"+target.getScoreboardName()+"”发出了组队邀请。");send(r,List.of(actor.getUUID(),id));
    }
    private void reply(RpgServer r,ServerPlayer recipient,RpgNetwork.PartyAction request){
        var invitation=invitations.get(recipient.getUUID());
        if(invitation==null||!invitation.token.equals(request.invitation())){fail(r,recipient,"组队邀请已失效");return;}
        if(request.action()==Action.DECLINE){invitations.remove(recipient.getUUID());send(r,List.of(invitation.sender,recipient.getUUID()));return;}
        var sender=online(r,invitation.sender);var party=sender==null?null:current(sender);
        if(r.now()>=invitation.expires||sender==null||!sender.isAlive()||sender.isSpectator()||recipient.getTeam()!=null
                ||(!invitation.party.isEmpty()&&(party==null||!party.id.equals(invitation.party)||!party.leader.equals(sender.getUUID())))
                ||invitation.party.isEmpty()&&sender.getTeam()!=null){
            invitations.remove(recipient.getUUID());fail(r,recipient,"组队邀请已失效");return;
        }
        if(party!=null&&party.members.size()>=party.capacity()){invitations.remove(recipient.getUUID());fail(r,recipient,"队伍人数已满。");return;}
        if(party==null){
            String id;do{id="mme_"+UUID.randomUUID().toString().replace("-","").substring(0,12);}while(r.server.getScoreboard().getPlayerTeam(id)!=null||parties.containsKey(id));
            party=new Party(id,sender.getUUID());party.members.put(sender.getUUID(),new Member(sender.getUUID(),sender.getScoreboardName(),0));parties.put(id,party);membership.put(sender.getUUID(),party);
            var team=r.server.getScoreboard().addPlayerTeam(id);team.setAllowFriendlyFire(r.rules.friendlyFire);r.server.getScoreboard().addPlayerToTeam(sender.getScoreboardName(),team);
            for(var pending:invitations.values())if(pending.sender.equals(sender.getUUID())&&pending.party.isEmpty())pending.party=id;
        }
        int slot=-1;for(int group=0;group<(party.raid?RAID_GROUPS:1)&&slot<0;group++)slot=party.free(group);
        if(slot<0){fail(r,recipient,"队伍人数已满。");return;}
        party.members.put(recipient.getUUID(),new Member(recipient.getUUID(),recipient.getScoreboardName(),slot));membership.put(recipient.getUUID(),party);
        r.server.getScoreboard().addPlayerToTeam(recipient.getScoreboardName(),r.server.getScoreboard().getPlayerTeam(party.id));invitations.remove(recipient.getUUID());changed(party);send(r,ids(party));
    }
    private void remove(RpgServer r,Party party,UUID id){
        var member=party.members.remove(id);if(member==null)return;membership.remove(id);cancelInvites(r,id);party.marks.values().removeIf(mark->mark.target.equals(id));
        var board=r.server.getScoreboard();var team=board.getPlayerTeam(party.id);
        if(team!=null&&board.getPlayersTeam(member.name)==team)board.removePlayerFromTeam(member.name,team);
        if(party.members.size()<2){
            for(var remaining:party.members.values()){membership.remove(remaining.id);cancelInvites(r,remaining.id);}
            parties.remove(party.id);if(team!=null)board.removePlayerTeam(team);setDirty();return;
        }
        UUID distributor=party.distributor(),marker=party.marker();
        if(party.leader.equals(id))party.leader=party.members.values().stream().min(Comparator.comparingInt(m->m.slot)).orElseThrow().id;
        // A departing holder falls back to the remaining leader; other grants survive.
        party.distributor=distributor.equals(id)||distributor.equals(party.leader)?null:distributor;
        party.marker=marker.equals(id)||marker.equals(party.leader)?null:marker;
        changed(party);
    }
    private void reconcile(RpgServer r){
        for(var party:new ArrayList<>(parties.values())){
            var board=r.server.getScoreboard();var team=board.getPlayerTeam(party.id);
            if(team!=null)team.setAllowFriendlyFire(r.rules.friendlyFire);
            for(var m:new ArrayList<>(party.members.values()))if(parties.containsKey(party.id)&&(team==null||board.getPlayersTeam(m.name)!=team))remove(r,party,m.id);
        }
    }
    public void tick(RpgServer r){
        if(r.now()%20!=0)return;reconcile(r);
        for(var party:parties.values())if(party.marks.values().removeIf(mark->{
            var level=r.server.getLevel(mark.dimension);var target=level==null?null:level.getEntity(mark.target);
            return target==null||target.isRemoved()||target.isSpectator();
        }))send(r,ids(party));
        var expired=new ArrayList<UUID>();
        invitations.values().removeIf(i->{if(i.expires<=r.now()||online(r,i.sender)==null||online(r,i.recipient)==null){expired.add(i.recipient);return true;}return false;});send(r,expired);
    }
    public void logout(RpgServer r,ServerPlayer player){
        invitations.remove(player.getUUID());cancelInvites(r,player.getUUID());lastRequest.remove(player.getUUID());
        for(var party:parties.values()){
            boolean removed=party.marks.values().removeIf(mark->mark.target.equals(player.getUUID()));
            if(party==current(player)&&party.ready!=null){party.ready.answers.put(player.getUUID(),0);removed=true;}
            if(removed)send(r,ids(party));
        }
    }
    public void login(RpgServer r,ServerPlayer player){
        var p=membership.get(player.getUUID());if(p==null)return;var member=p.members.get(player.getUUID());var board=r.server.getScoreboard();var team=board.getPlayerTeam(p.id);
        if(!member.name.equals(player.getScoreboardName())&&team!=null&&player.getTeam()==null&&board.getPlayersTeam(member.name)==team){
            board.removePlayerFromTeam(member.name,team);member.name=player.getScoreboardName();board.addPlayerToTeam(member.name,team);changed(p);
        }
        reconcile(r);
    }
    public Map<String,Object> metadata(RpgServer r,ServerPlayer viewer){
        var p=current(viewer);var result=new LinkedHashMap<String,Object>();
        result.put("managed",p!=null);result.put("revision",p==null?0:p.revision);result.put("leader",p==null?"":p.leader.toString());result.put("raid",p!=null&&p.raid);result.put("capacity",p==null?0:p.capacity());result.put("canInvite",p==null?viewer.getTeam()==null:p.leader.equals(viewer.getUUID())&&p.members.size()<p.capacity());
        result.put("distributor",p==null?"":p.distributor().toString());result.put("marker",p==null?"":p.marker().toString());
        result.put("teamMarks",p==null?List.of():p.marks.entrySet().stream().sorted(Map.Entry.comparingByKey())
                .map(entry->Map.of("index",entry.getKey(),"target",entry.getValue().target.toString(),"dimension",entry.getValue().dimension.location().toString())).toList());
        result.put("worldMarks",p==null?List.of():p.worldMarks.entrySet().stream().sorted(Map.Entry.comparingByKey())
                .map(entry->Map.of("index",entry.getKey(),"dimension",entry.getValue().dimension,
                        "x",entry.getValue().point.x,"y",entry.getValue().point.y,"z",entry.getValue().point.z,"name",entry.getValue().name)).toList());
        var check=p==null?null:p.ready;
        result.put("readyCheck",check==null?Map.of():Map.of("token",check.token.toString(),"initiator",check.initiator.toString(),
                "name",check.name,"selfState",check.answers.getOrDefault(viewer.getUUID(),0)));
        var invitation=invitations.get(viewer.getUUID());
        var sender=invitation==null?null:online(r,invitation.sender);
        result.put("invitation",sender==null?Map.of():Map.of("token",invitation.token.toString(),"sender",invitation.sender.toString(),"name",sender.getDisplayName().getString(),"role",r.character(sender).role,"level",r.character(sender).stats.level,"remaining",Math.max(0,invitation.expires-r.now())));
        return result;
    }
    public int readyState(ServerPlayer viewer,UUID member){
        var party=current(viewer);return party==null||party.ready==null?1:party.ready.answers.getOrDefault(member,0);
    }
    public UUID memberId(ServerPlayer viewer,String account){var p=current(viewer);return p==null?null:p.members.values().stream().filter(m->m.name.equals(account)).map(m->m.id).findFirst().orElse(null);}
    public int memberSlot(ServerPlayer viewer,String account,int fallback){var p=current(viewer);return p==null?fallback:p.members.values().stream().filter(m->m.name.equals(account)).mapToInt(m->m.slot).findFirst().orElse(fallback);}
    @Override public CompoundTag save(CompoundTag root){
        root.putInt("Version",1);var list=new ListTag();
        for(var p:parties.values()){
            var entry=new CompoundTag();entry.putString("Id",p.id);entry.putUUID("Leader",p.leader);entry.putBoolean("Raid",p.raid);entry.putLong("Revision",p.revision);var members=new ListTag();
            if(p.distributor!=null)entry.putUUID("Distributor",p.distributor);
            if(p.marker!=null)entry.putUUID("Marker",p.marker);
            for(var m:p.members.values()){var member=new CompoundTag();member.putUUID("Id",m.id);member.putString("Name",m.name);member.putInt("Slot",m.slot);members.add(member);}entry.put("Members",members);list.add(entry);
        }
        root.put("Parties",list);return root;
    }
    public static RpgParties load(CompoundTag root){
        var result=new RpgParties();if(root.getInt("Version")!=1)return result;var loadedNames=new HashSet<String>();
        for(var tag:root.getList("Parties",Tag.TAG_COMPOUND)){
            var value=(CompoundTag)tag;String id=value.getString("Id");if(!id.matches("mme_[0-9a-f]{12}")||!value.hasUUID("Leader")||result.parties.containsKey(id))continue;
            var p=new Party(id,value.getUUID("Leader"));p.raid=value.getBoolean("Raid");p.revision=Math.max(1,value.getLong("Revision"));var occupied=new HashSet<Integer>();var names=new HashSet<String>();boolean valid=true;
            for(var item:value.getList("Members",Tag.TAG_COMPOUND)){
                var m=(CompoundTag)item;if(!m.hasUUID("Id")){valid=false;break;}UUID uuid=m.getUUID("Id");String account=m.getString("Name");int slot=m.getInt("Slot");
                if(!name(account)||loadedNames.contains(account)||slot<0||slot>=p.capacity()||!occupied.add(slot)||!names.add(account)||p.members.containsKey(uuid)||result.membership.containsKey(uuid)){valid=false;break;}
                p.members.put(uuid,new Member(uuid,account,slot));
            }
            if(!valid||p.members.size()<2||p.members.size()>p.capacity()||!p.members.containsKey(p.leader))continue;
            // Optional fields preserve Version 1 saves. Invalid grants cannot authorize outsiders.
            if(value.hasUUID("Distributor")&&p.members.containsKey(value.getUUID("Distributor"))&&!p.leader.equals(value.getUUID("Distributor")))p.distributor=value.getUUID("Distributor");
            if(value.hasUUID("Marker")&&p.members.containsKey(value.getUUID("Marker"))&&!p.leader.equals(value.getUUID("Marker")))p.marker=value.getUUID("Marker");
            result.parties.put(id,p);loadedNames.addAll(names);p.members.keySet().forEach(uuid->result.membership.put(uuid,p));
        }
        return result;
    }
}
