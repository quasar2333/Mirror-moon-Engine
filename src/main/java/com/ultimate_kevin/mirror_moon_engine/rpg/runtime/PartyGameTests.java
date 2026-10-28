package com.ultimate_kevin.mirror_moon_engine.rpg.runtime;

import com.ultimate_kevin.mirror_moon_engine.rpg.network.RpgNetwork;
import net.minecraft.gametest.framework.*;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.gametest.*;
import java.util.*;
import static com.ultimate_kevin.mirror_moon_engine.rpg.runtime.RpgParties.Action.*;

@GameTestHolder("mirror_moon_party")
@PrefixGameTestTemplate(false)
public final class PartyGameTests {
    private static final UUID NONE=new UUID(0,0);
    private static ServerPlayer player(GameTestHelper h,String name){
        var p=new net.minecraftforge.common.util.FakePlayer(h.getLevel(),new com.mojang.authlib.GameProfile(UUID.randomUUID(),name));
        var previous=h.getLevel().getScoreboard().getPlayersTeam(name);if(previous!=null)h.getLevel().getScoreboard().removePlayerFromTeam(name,previous);
        h.getLevel().addNewPlayer(p);var pos=h.absolutePos(new net.minecraft.core.BlockPos(2,2,2));p.moveTo(pos.getX()+.5,pos.getY(),pos.getZ()+.5,0,0);p.setNoGravity(true);p.setHealth(p.getMaxHealth());RpgServer.get(p.server).trainingReset(p);return p;
    }
    private static void action(RpgServer r,ServerPlayer p,RpgParties.Action action,UUID target,int group){
        var m=r.parties.metadata(r,p);r.parties.request(r,p,new RpgNetwork.PartyAction(action,target,p.getTeam()==null?"":p.getTeam().getName(),((Number)m.get("revision")).longValue(),NONE,group));
    }
    @SuppressWarnings("unchecked") private static UUID invitation(RpgServer r,ServerPlayer p){return UUID.fromString((String)((Map<String,Object>)r.parties.metadata(r,p).get("invitation")).get("token"));}
    private static void reply(RpgServer r,ServerPlayer p,UUID token,boolean yes){r.parties.request(r,p,new RpgNetwork.PartyAction(yes?ACCEPT:DECLINE,NONE,"",0,token,0));}
    private static void done(GameTestHelper h,ServerPlayer... players){for(var p:players){var team=p.getTeam();if(team!=null)p.getScoreboard().removePlayerFromTeam(p.getScoreboardName(),(net.minecraft.world.scores.PlayerTeam)team);RpgServer.get(p.server).logout(p);p.discard();}h.succeed();}
    @GameTest(template="test_arena",timeoutTicks=70,batch="party")
    public static void invitationIsRecipientBoundAndAcceptanceCreatesRealAlliance(GameTestHelper h){
        var a=player(h,"p_invite_a");var b=player(h,"p_invite_b");var third=player(h,"p_invite_c");var r=RpgServer.get(a.server);UUID[] token={null};
        h.runAtTickTime(1,()->{action(r,a,INVITE,b.getUUID(),0);token[0]=invitation(r,b);h.assertTrue(a.getTeam()==null&&b.getTeam()==null,"Invite mutated membership before consent");reply(r,third,token[0],true);h.assertTrue(third.getTeam()==null,"Third player accepted another UUID's invitation");});
        h.runAtTickTime(6,()->{reply(r,b,token[0],true);h.assertTrue(a.getTeam()!=null&&a.isAlliedTo(b)&&a.getTeam()==b.getTeam(),"Accepted invitation did not create real skill/chat/map alliance");h.assertTrue(((Number)r.parties.metadata(r,a).get("capacity")).intValue()==5,"Party capacity changed");});
        h.runAtTickTime(12,()->{reply(r,third,token[0],true);h.assertTrue(third.getTeam()==null,"Replayed invitation joined an unrelated player");done(h,a,b,third);});
    }
    @GameTest(template="test_arena",timeoutTicks=75,batch="party")
    public static void declineAndLogoutInvalidateInvitationWithoutChangingInventoryOrWallet(GameTestHelper h){
        var a=player(h,"p_decline_a");var b=player(h,"p_decline_b");var r=RpgServer.get(a.server);r.character(a).copper=731;UUID[] old={null};
        h.runAtTickTime(1,()->{action(r,a,INVITE,b.getUUID(),0);old[0]=invitation(r,b);reply(r,b,old[0],false);});
        h.runAtTickTime(6,()->{reply(r,b,old[0],true);h.assertTrue(a.getTeam()==null&&b.getTeam()==null,"Declined invitation was reusable");action(r,a,INVITE,b.getUUID(),0);old[0]=invitation(r,b);r.parties.logout(r,a);});
        h.runAtTickTime(12,()->{reply(r,b,old[0],true);h.assertTrue(a.getTeam()==null&&b.getTeam()==null&&r.character(a).copper==731&&a.getInventory().isEmpty(),"Logout invitation changed membership/items/wallet");done(h,a,b);});
    }
    @GameTest(template="test_arena",timeoutTicks=80,batch="party")
    public static void leaderAuthorityStaleRevisionAndTransferAreServerChecked(GameTestHelper h){
        var a=player(h,"p_leader_a");var b=player(h,"p_leader_b");var r=RpgServer.get(a.server);long[] before={0};String[] team={""};
        h.runAtTickTime(1,()->action(r,a,INVITE,b.getUUID(),0));
        h.runAtTickTime(5,()->reply(r,b,invitation(r,b),true));
        h.runAtTickTime(10,()->{team[0]=a.getTeam().getName();before[0]=((Number)r.parties.metadata(r,a).get("revision")).longValue();action(r,b,KICK,a.getUUID(),0);h.assertTrue(a.getTeam()==b.getTeam(),"Member removed leader without authority");action(r,a,PROMOTE,b.getUUID(),0);h.assertTrue(r.parties.metadata(r,b).get("leader").equals(b.getUUID().toString()),"Leader transfer failed");});
        h.runAtTickTime(16,()->{r.parties.request(r,a,new RpgNetwork.PartyAction(KICK,b.getUUID(),team[0],before[0],NONE,0));h.assertTrue(a.getTeam()==b.getTeam(),"Stale former-leader request removed member");action(r,b,KICK,a.getUUID(),0);h.assertTrue(a.getTeam()==null&&b.getTeam()==null,"Two-member party did not dissolve cleanly");done(h,a,b);});
    }
    @GameTest(template="test_arena",timeoutTicks=80,batch="party")
    public static void raidConversionMovesActualSparseSlotsAndPersistsOfflineUuids(GameTestHelper h){
        var a=player(h,"p_raid_a");var b=player(h,"p_raid_b");var r=RpgServer.get(a.server);
        h.runAtTickTime(1,()->action(r,a,INVITE,b.getUUID(),0));h.runAtTickTime(5,()->reply(r,b,invitation(r,b),true));
        h.runAtTickTime(10,()->{action(r,a,MOVE,b.getUUID(),4);h.assertTrue(r.parties.memberSlot(a,b.getScoreboardName(),-1)==1,"Party moved into an unavailable raid group");});
        h.runAtTickTime(15,()->action(r,a,RAID,NONE,0));
        h.runAtTickTime(20,()->{action(r,a,MOVE,b.getUUID(),4);h.assertTrue(r.parties.memberSlot(a,b.getScoreboardName(),-1)==20,"Sparse group slot was compacted");var saved=RpgParties.load(r.parties.save(new CompoundTag()));h.assertTrue(saved.memberSlot(a,b.getScoreboardName(),-1)==20&&saved.memberId(a,b.getScoreboardName()).equals(b.getUUID())&&((Number)saved.metadata(r,a).get("capacity")).intValue()==25,"Raid/offline identity did not persist");});
        h.runAtTickTime(25,()->{action(r,a,MOVE,b.getUUID(),5);h.assertTrue(r.parties.memberSlot(a,b.getScoreboardName(),-1)==20,"Out-of-range group changed saved position");done(h,a,b);});
    }
    @GameTest(template="test_arena",timeoutTicks=70,batch="party")
    public static void externalScoreboardTeamsAreNeverTakenOverAndAdminChangesAreRespected(GameTestHelper h){
        var a=player(h,"p_external_a");var b=player(h,"p_external_b");var r=RpgServer.get(a.server);var board=a.server.getScoreboard();var external=board.addPlayerTeam("p_ext_"+a.getId());
        h.runAtTickTime(1,()->{board.addPlayerToTeam(a.getScoreboardName(),external);action(r,a,INVITE,b.getUUID(),0);h.assertTrue(a.getTeam()==external&&b.getTeam()==null&&!(Boolean)r.parties.metadata(r,a).get("managed"),"External team was taken over");board.removePlayerFromTeam(a.getScoreboardName(),external);});
        h.runAtTickTime(6,()->action(r,a,INVITE,b.getUUID(),0));h.runAtTickTime(10,()->reply(r,b,invitation(r,b),true));
        h.runAtTickTime(15,()->{board.addPlayerToTeam(b.getScoreboardName(),external);action(r,a,RAID,NONE,0);h.assertTrue(b.getTeam()==external&&a.getTeam()==null,"Reconciliation reversed external admin team assignment");board.removePlayerTeam(external);done(h,a,b);});
    }
    @GameTest(template="test_arena",timeoutTicks=160,batch="party_capacity")
    public static void fiveAndTwentyFiveMemberLimitsFullGroupsAndOfflineKickAreEnforced(GameTestHelper h){
        var players=new ArrayList<ServerPlayer>();for(int i=0;i<26;i++)players.add(player(h,"p_capacity_"+i));
        var a=players.get(0);var r=RpgServer.get(a.server);
        for(int i=1;i<5;i++){var member=players.get(i);int tick=1+(i-1)*4;h.runAtTickTime(tick,()->action(r,a,INVITE,member.getUUID(),0));h.runAtTickTime(tick+1,()->reply(r,member,invitation(r,member),true));}
        h.runAtTickTime(18,()->{action(r,a,INVITE,players.get(5).getUUID(),0);h.assertTrue(((Map<?,?>)r.parties.metadata(r,players.get(5)).get("invitation")).isEmpty()&&a.getTeam().getPlayers().size()==5,"Five-member party overflowed");});
        h.runAtTickTime(23,()->action(r,a,RAID,NONE,0));
        for(int i=5;i<25;i++){var member=players.get(i);int tick=28+(i-5)*4;h.runAtTickTime(tick,()->action(r,a,INVITE,member.getUUID(),0));h.runAtTickTime(tick+1,()->reply(r,member,invitation(r,member),true));}
        h.runAtTickTime(110,()->{h.assertTrue(a.getTeam().getPlayers().size()==25,"Raid did not fill twenty-five slots");action(r,a,INVITE,players.get(25).getUUID(),0);h.assertTrue(((Map<?,?>)r.parties.metadata(r,players.get(25)).get("invitation")).isEmpty(),"Full raid accepted invitation");});
        h.runAtTickTime(115,()->{action(r,a,MOVE,players.get(1).getUUID(),4);h.assertTrue(r.parties.memberSlot(a,players.get(1).getScoreboardName(),-1)==1,"Move into full group displaced an existing member");r.parties.logout(r,players.get(24));players.get(24).discard();});
        h.runAtTickTime(120,()->{action(r,a,KICK,players.get(24).getUUID(),0);h.assertTrue(a.getTeam().getPlayers().size()==24&&r.parties.memberId(a,players.get(24).getScoreboardName())==null,"Offline UUID could not be removed");done(h,players.toArray(ServerPlayer[]::new));});
    }
    @GameTest(template="test_arena",timeoutTicks=1260,batch="party_expiry")
    public static void elapsedInvitationCannotBeAccepted(GameTestHelper h){
        var a=player(h,"p_expiry_a");var b=player(h,"p_expiry_b");var r=RpgServer.get(a.server);UUID[] token={null};
        h.runAtTickTime(1,()->{action(r,a,INVITE,b.getUUID(),0);token[0]=invitation(r,b);});
        h.runAtTickTime(RpgParties.INVITE_TICKS+5,()->{reply(r,b,token[0],true);h.assertTrue(a.getTeam()==null&&b.getTeam()==null,"Expired invitation joined a party");done(h,a,b);});
    }
}
