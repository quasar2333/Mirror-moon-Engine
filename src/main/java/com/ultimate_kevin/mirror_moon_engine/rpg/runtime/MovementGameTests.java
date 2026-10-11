package com.ultimate_kevin.mirror_moon_engine.rpg.runtime;

import com.ultimate_kevin.mirror_moon_engine.rpg.model.*;
import com.ultimate_kevin.mirror_moon_engine.rpg.network.RpgNetwork;
import net.minecraft.gametest.framework.*;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.*;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.gametest.*;
import java.util.*;
import static com.ultimate_kevin.mirror_moon_engine.rpg.model.SkillDefinition.*;

/** Real movement, swept body collision, event ordering and vanilla packet ownership. */
@GameTestHolder("mirror_moon_engine")
@PrefixGameTestTemplate(false)
public final class MovementGameTests {
    private static ServerPlayer player(GameTestHelper h) {
        var p=new net.minecraftforge.common.util.FakePlayer(h.getLevel(),new com.mojang.authlib.GameProfile(UUID.randomUUID(),"travel-test"));
        p.connection=new net.minecraft.server.network.ServerGamePacketListenerImpl(h.getLevel().getServer(),new net.minecraft.network.Connection(net.minecraft.network.protocol.PacketFlow.SERVERBOUND),p){
            @Override public void teleport(double x,double y,double z,float yaw,float pitch){p.moveTo(x,y,z,yaw,pitch);}
            @Override public void send(net.minecraft.network.protocol.Packet<?> packet){}
        };
        h.getLevel().addNewPlayer(p);var pos=h.absoluteVec(new Vec3(2.5,2,2.5));p.moveTo(pos.x,pos.y,pos.z,0,0);p.setNoGravity(false);
        RpgServer.get(p.server).trainingReset(p);return p;
    }
    private static SkillDefinition movement(String id,double distance,int ticks) {
        var s=new SkillDefinition();s.id="mirror_moon_engine:travel_test_"+id;s.name="Travel regression";s.targetMode=TargetMode.DIRECTION;s.durationTicks=1;s.cooldownTicks=0;s.gcdGroup=GcdGroup.NONE;s.costs.clear();
        var f=s.effects.get(0);f.type=EffectType.DASH;f.recipient=Recipient.CASTER;f.amount=distance;f.movement.timing=TravelTiming.DURATION;f.movement.ticks=ticks;
        var arrival=new Effect();arrival.type=EffectType.BUFF;arrival.recipient=Recipient.CASTER;arrival.trigger=Trigger.ON_ARRIVE;arrival.source=0;arrival.key="arrived";arrival.duration=100;s.effects.add(arrival);return s;
    }
    private static void cast(ServerPlayer p,SkillDefinition s) {
        var r=RpgServer.get(p.server);try{r.library.publish(s,r.library.revision(s.id));}catch(Exception exception){throw new RuntimeException(exception);}
        r.equip(p,new RpgNetwork.Equip(0,s.id));r.cast(p,new RpgNetwork.Cast(0,-1,0,0,0));
    }
    private static boolean arrived(ServerPlayer p){return RpgServer.get(p.server).requirementContext(p,0).buffStacks("arrived")>0;}
    private static void done(GameTestHelper h,ServerPlayer p){RpgServer.get(p.server).logout(p);p.discard();h.succeed();}

    @GameTest(template="test_arena",timeoutTicks=40)
    public static void continuousMovementOutlivesTimelineAndArrivesOnlyAtTheEnd(GameTestHelper h) {
        var p=player(h);var start=p.position();cast(p,movement("continuous",6,8));
        h.assertTrue(p.position().distanceToSqr(start)<.001,"Movement teleported at cast time");
        h.runAfterDelay(3,()->{double z=p.getZ()-start.z;h.assertTrue(z>.1&&z<5.9,"No intermediate position: "+z);h.assertTrue(!arrived(p),"Arrival effect ran before arrival");});
        h.runAfterDelay(12,()->{h.assertTrue(Math.abs(p.getZ()-start.z-6)<.05,"Movement stopped with the short skill timeline");h.assertTrue(arrived(p),"Completed movement did not trigger arrival");h.assertTrue(!p.isNoGravity()&&!RpgServer.traveling(p),"Movement ownership or gravity not restored");done(h,p);});
    }
    @GameTest(template="test_arena",timeoutTicks=40)
    public static void parabolicMovementRaisesTheActorAndReturnsToItsLandingHeight(GameTestHelper h) {
        var p=player(h);var start=p.position();var s=movement("arc",6,12);s.effects.get(0).movement.arcHeight=2;cast(p,s);
        h.runAfterDelay(6,()->h.assertTrue(p.getY()>start.y+1.5,"Arc never lifted the player"));
        h.runAfterDelay(16,()->{h.assertTrue(Math.abs(p.getY()-start.y)<.1&&Math.abs(p.getZ()-start.z-6)<.05,"Arc did not land at the endpoint");h.assertTrue(arrived(p)&&!p.isNoGravity(),"Arc failed to restore normal movement");done(h,p);});
    }
    @GameTest(template="test_arena",timeoutTicks=30)
    public static void highSpeedMovementCannotTunnelThroughAWall(GameTestHelper h) {
        var p=player(h);var start=p.position();for(int y=2;y<5;y++)h.setBlock(2,y,4,Blocks.STONE);cast(p,movement("wall",32,2));
        h.runAfterDelay(6,()->{double d=p.getZ()-start.z;h.assertTrue(d>0&&d<1.3,"Swept body collision missed wall: "+d);h.assertTrue(!arrived(p)&&!RpgServer.traveling(p)&&!p.isNoGravity(),"Collision triggered arrival or retained movement");done(h,p);});
    }
    @GameTest(template="test_arena",timeoutTicks=40)
    public static void anObstacleAddedDuringMovementStopsItBeforeArrival(GameTestHelper h) {
        var p=player(h);var start=p.position();cast(p,movement("dynamic_wall",7,16));
        h.runAfterDelay(3,()->{for(int y=2;y<5;y++)h.setBlock(2,y,6,Blocks.STONE);});
        h.runAfterDelay(20,()->{h.assertTrue(p.getZ()-start.z<3.3,"Dynamic obstacle ignored");h.assertTrue(!arrived(p)&&!p.isNoGravity(),"Blocked movement emitted arrival");done(h,p);});
    }
    @GameTest(template="test_arena",timeoutTicks=30)
    public static void arcChecksTheWholeBodyAgainstLowCeilings(GameTestHelper h) {
        var p=player(h);for(int z=2;z<=9;z++)h.setBlock(2,4,z,Blocks.STONE);var s=movement("ceiling",6,12);s.effects.get(0).movement.arcHeight=2;cast(p,s);
        h.runAfterDelay(16,()->{h.assertTrue(!arrived(p)&&!p.isNoGravity(),"Arc passed through ceiling or retained gravity lock");h.assertTrue(p.getY()<h.absoluteVec(new Vec3(0,2.3,0)).y,"Player clipped into ceiling");done(h,p);});
    }
    @GameTest(template="test_arena",timeoutTicks=30)
    public static void cancellationLeavesTheActorAtItsCurrentPositionWithoutArrival(GameTestHelper h) {
        var p=player(h);cast(p,movement("cancel",6,16));double[] stopped={0};
        h.runAfterDelay(4,()->{RpgServer.get(p.server).cancel(p,"test cancellation");stopped[0]=p.getZ();h.assertTrue(!p.isNoGravity(),"Cancellation did not restore gravity");});
        h.runAfterDelay(20,()->{h.assertTrue(Math.abs(p.getZ()-stopped[0])<.01&&!arrived(p),"Canceled travel continued or ran arrival");done(h,p);});
    }
    @GameTest(template="test_arena",timeoutTicks=30)
    public static void transitionClearsMovementOwnershipWithoutResettingSavedCooldowns(GameTestHelper h) {
        var p=player(h);var s=movement("transition",6,16);s.cooldownTicks=100;cast(p,s);
        h.runAfterDelay(4,()->{var r=RpgServer.get(p.server);r.transition(p);h.assertTrue(!RpgServer.traveling(p)&&!p.isNoGravity(),"Transition retained movement");h.assertTrue(!r.character(p).clock.recovery().getOrDefault(s.id,List.of()).isEmpty(),"Transition reset cooldown");});
        h.runAfterDelay(20,()->{h.assertTrue(!arrived(p),"Removed movement later triggered arrival");done(h,p);});
    }
    @GameTest(template="test_arena",timeoutTicks=30)
    public static void logoutRestoresGravityAndStopsActiveMovement(GameTestHelper h) {
        var p=player(h);cast(p,movement("logout",6,16));
        h.runAfterDelay(4,()->{RpgServer.get(p.server).logout(p);h.assertTrue(!RpgServer.traveling(p)&&!p.isNoGravity(),"Logout retained movement state");p.discard();h.succeed();});
    }
    @GameTest(template="test_arena",timeoutTicks=30)
    public static void explicitTeleportRemainsAnEditableOption(GameTestHelper h) {
        var p=player(h);var start=p.position();var s=movement("teleport",4,8);s.effects.get(0).movement.mode=TravelMode.TELEPORT;cast(p,s);
        h.assertTrue(Math.abs(p.getZ()-start.z-4)<.05&&arrived(p),"Explicit teleport failed");h.assertTrue(!RpgServer.traveling(p)&&!p.isNoGravity(),"Teleport acquired continuous travel state");done(h,p);
    }
    @GameTest(template="test_arena",timeoutTicks=35)
    public static void movementPacketsCannotOverwriteTravelButRotationStillWorks(GameTestHelper h) {
        var p=player(h);
        int[] teleportId={0};
        p.connection=new net.minecraft.server.network.ServerGamePacketListenerImpl(p.server,new net.minecraft.network.Connection(net.minecraft.network.protocol.PacketFlow.SERVERBOUND),p){
            @Override public void send(net.minecraft.network.protocol.Packet<?> packet){if(packet instanceof net.minecraft.network.protocol.game.ClientboundPlayerPositionPacket position)teleportId[0]=position.getId();}
        };
        var start=p.position();cast(p,movement("packets",6,8));
        p.connection.handleMovePlayer(new net.minecraft.network.protocol.game.ServerboundMovePlayerPacket.PosRot(start.x+8,start.y,start.z,70,20,true));
        h.assertTrue(p.position().distanceToSqr(start)<.001,"Client packet overrode server travel");h.assertTrue(Math.abs(p.getYRot()-70)<.01,"Travel blocked rotation");
        h.runAfterDelay(12,()->{h.assertTrue(Math.abs(p.getZ()-start.z-6)<.05,"Travel endpoint changed with client packet");
            p.connection.handleAcceptTeleportPacket(new net.minecraft.network.protocol.game.ServerboundAcceptTeleportationPacket(teleportId[0]));
            var end=p.position();p.connection.handleMovePlayer(new net.minecraft.network.protocol.game.ServerboundMovePlayerPacket.Pos(end.x+.1,end.y,end.z,true));
            h.assertTrue(p.getX()>end.x+.05,"Normal movement remained blocked after arrival");done(h,p);});
    }
    @GameTest(template="test_arena",timeoutTicks=40)
    public static void ownMovementDoesNotInterruptAStationaryChannel(GameTestHelper h) {
        var p=player(h);var s=movement("channel",4,8);s.castMode=CastMode.CHANNEL;s.allowMovement=false;s.durationTicks=16;cast(p,s);
        h.runAfterDelay(12,()->{h.assertTrue(arrived(p),"Skill's own movement interrupted channel");h.assertTrue(RpgServer.get(p.server).casting(p),"Channel ended before its duration");done(h,p);});
    }
    private static SkillDefinition free(String id){
        var skill=new SkillDefinition();skill.id="mirror_moon_engine:cooldown_test_"+id;skill.targetMode=TargetMode.SELF;skill.participatesInGcd=false;skill.cooldownTicks=40;skill.costs.put("mana",3d);
        var effect=skill.effects.get(0);effect.type=EffectType.BUFF;effect.recipient=Recipient.CASTER;effect.key=id;effect.duration=100;return skill;
    }
    @GameTest(template="test_arena",timeoutTicks=40)
    public static void constantSpeedMovesEquallyFarEachTickForDifferentDistances(GameTestHelper h){
        var first=player(h);var second=player(h);second.setPos(second.getX()+4,second.getY(),second.getZ());
        var a=movement("speed_short",4,20);a.effects.get(0).movement.timing=TravelTiming.SPEED;a.effects.get(0).movement.speed=16;
        var b=SkillCodec.copy(a);b.id="mirror_moon_engine:travel_test_speed_long";b.effects.get(0).amount=8;
        var start=first.position();cast(first,a);cast(second,b);double[] previous={0,0};
        h.runAfterDelay(3,()->{previous[0]=first.getZ();previous[1]=second.getZ();h.assertTrue(Math.abs(previous[0]-previous[1])<.001,"Distance changed speed");});
        h.runAfterDelay(4,()->{h.assertTrue(Math.abs(first.getZ()-previous[0]-.8)<.001&&Math.abs(second.getZ()-previous[1]-.8)<.001,"Dash did not maintain 16 blocks/second");});
        h.runAfterDelay(14,()->{h.assertTrue(Math.abs(first.getZ()-start.z-4)<.05&&Math.abs(second.getZ()-start.z-8)<.05,"Constant-speed endpoints wrong");h.assertTrue(arrived(first)&&arrived(second),"Constant-speed arrival missing");RpgServer.get(second.server).logout(second);second.discard();done(h,first);});
    }
    @GameTest(template="test_arena",timeoutTicks=40)
    public static void actorGcdClocksStaySeparateAndFreeSkillDoesNotRefreshThem(GameTestHelper h){
        var p=player(h);var runtime=RpgServer.get(p.server);var stats=runtime.character(p).stats;stats.haste=400;runtime.setStats(p,stats);
        var attack=free("attack_clock");attack.participatesInGcd=true;attack.cooldownTicks=0;cast(p,attack);long normal=runtime.character(p).clock.normalReady();
        h.assertTrue(normal-runtime.now()==24,"Attack GCD was not owned by hasted actor");
        h.runAfterDelay(3,()->{var dash=movement("movement_clock",4,10);dash.participatesInGcd=true;dash.gcdGroup=GcdGroup.NORMAL;cast(p,dash);
            var clock=runtime.character(p).clock;h.assertTrue(clock.normalReady()==normal&&clock.movementReady()-runtime.now()==24,"Movement shared or ignored actor GCD");});
        h.runAfterDelay(6,()->{var before=runtime.character(p).clock;cast(p,free("free_during_gcd"));var after=runtime.character(p).clock;
            h.assertTrue(runtime.requirementContext(p,0).buffStacks("free_during_gcd")==1,"Off-GCD cast was blocked");h.assertTrue(after.normalReady()==before.normalReady()&&after.movementReady()==before.movementReady(),"Off-GCD cast refreshed a clock");h.assertTrue(RpgServer.traveling(p),"Off-GCD cast interrupted dash");});
        h.runAfterDelay(18,()->done(h,p));
    }
    @GameTest(template="test_arena",timeoutTicks=40)
    public static void offGcdSkillsCannotBypassCastOrChannelLocks(GameTestHelper h){
        var casting=player(h);var channeling=player(h);channeling.setPos(channeling.getX()+4,channeling.getY(),channeling.getZ());
        var read=free("read_lock");read.castMode=CastMode.CAST;read.castTicks=20;var channel=free("channel_lock");channel.castMode=CastMode.CHANNEL;channel.durationTicks=20;
        cast(casting,read);cast(channeling,channel);
        h.runAfterDelay(3,()->{cast(casting,free("forbidden_read"));cast(channeling,free("forbidden_channel"));
            h.assertTrue(RpgServer.get(casting.server).requirementContext(casting,0).buffStacks("forbidden_read")==0,"Off-GCD bypassed cast lock");
            h.assertTrue(RpgServer.get(channeling.server).requirementContext(channeling,0).buffStacks("forbidden_channel")==0,"Off-GCD bypassed channel lock");
            h.assertTrue(!RpgServer.get(casting.server).character(casting).clock.recovery().containsKey("mirror_moon_engine:cooldown_test_forbidden_read"),"Rejected skill spent cooldown");
            RpgServer.get(channeling.server).logout(channeling);channeling.discard();done(h,casting);});
    }
    @GameTest(template="test_arena",timeoutTicks=40)
    public static void aNewCastDuringDashSurvivesItsMovementAndLanding(GameTestHelper h){
        var p=player(h);var s=movement("read_during_dash",4,10);cast(p,s);
        h.runAfterDelay(3,()->{var read=free("read_while_traveling");read.castMode=CastMode.CAST;read.castTicks=16;read.allowMovement=false;cast(p,read);});
        h.runAfterDelay(14,()->h.assertTrue(RpgServer.get(p.server).casting(p),"Landing interrupted cast begun during dash"));
        h.runAfterDelay(24,()->{h.assertTrue(arrived(p)&&RpgServer.get(p.server).requirementContext(p,0).buffStacks("read_while_traveling")==1,"Dash or concurrent cast did not complete");done(h,p);});
    }
    @GameTest(template="test_arena",timeoutTicks=40)
    public static void offGcdSkillStillChecksResourcesAndItsOwnCooldown(GameTestHelper h){
        var p=player(h);var r=RpgServer.get(p.server);var s=free("resource_clock");s.costs.put("mana",80d);cast(p,s);
        h.runAfterDelay(3,()->{double mana=r.requirementContext(p,0).resource("mana");long recovery=r.character(p).clock.recovery().get(s.id).get(0);cast(p,s);
            h.assertTrue(Math.abs(r.requirementContext(p,0).resource("mana")-mana)<.001&&r.character(p).clock.recovery().get(s.id).size()==1,"Own cooldown was bypassed");
            var costly=free("insufficient_mana");costly.costs.put("mana",80d);
            h.runAfterDelay(3,()->{cast(p,costly);h.assertTrue(r.requirementContext(p,0).buffStacks("insufficient_mana")==0,"Resource cost was bypassed");h.assertTrue(r.character(p).clock.recovery().get(s.id).get(0)==recovery,"Rejected cast changed existing recovery");done(h,p);});});
    }
}
