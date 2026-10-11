package com.ultimate_kevin.mirror_moon_engine.rpg;

import com.ultimate_kevin.mirror_moon_engine.rpg.model.*;
import com.ultimate_kevin.mirror_moon_engine.rpg.runtime.PlayerProgress;
import net.minecraft.world.phys.Vec3;
import org.junit.jupiter.api.Test;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;
import static com.ultimate_kevin.mirror_moon_engine.rpg.model.SkillDefinition.*;

class CustomerFeedbackTest {
    @Test void differentTargetHeightsPreserveConstantThreeDimensionalSpeed(){
        var m=new Movement();m.direction=TravelDirection.TARGET;m.speed=20;
        var start=new Vec3(1,8,2);var aim=new Vec3(1,2,10);var end=MovementTrajectory.endpoint(m,start,aim,0,0,16,1.2);
        assertEquals(2,end.y,1e-9);assertEquals(8.8,end.z,1e-9);Vec3 previous=start;
        for(int i=1;i<=5;i++){var next=MovementTrajectory.position(m,start,end,i);assertEquals(1,next.distanceTo(previous),1e-8);assertTrue(next.y<previous.y);previous=next;}
        assertEquals(end,MovementTrajectory.position(m,start,end,MovementTrajectory.durationTicks(m,start,end)));
    }
    @Test void inclinedArcsUseTrueLengthRatherThanTheHorizontalArcApproximation(){
        var m=new Movement();m.arcHeight=2;m.speed=8;var end=new Vec3(6,4,0);double numerical=0;Vec3 last=Vec3.ZERO;
        for(int i=1;i<=10000;i++){double t=i/10000d;var p=end.scale(t).add(0,4*t*(1-t)*m.arcHeight,0);numerical+=p.distanceTo(last);last=p;}
        assertEquals(numerical,MovementTrajectory.pathLength(m,Vec3.ZERO,end),1e-6);last=Vec3.ZERO;
        for(int tick=1;tick<=12;tick++){var p=MovementTrajectory.position(m,Vec3.ZERO,end,tick);assertEquals(.4,p.distanceTo(last),.003);last=p;}
    }
    @Test void verticalArcsRemainFiniteAcrossTheirTurningPoint(){
        var m=new Movement();m.arcHeight=3;m.speed=4;var end=new Vec3(0,2,0);
        double previous=0;for(double tick=0;tick<=80;tick+=.25){var p=MovementTrajectory.position(m,Vec3.ZERO,end,tick);assertTrue(Double.isFinite(p.y));previous=p.y;}
        assertEquals(2,previous,1e-8);assertTrue(MovementTrajectory.pathLength(m,Vec3.ZERO,end)>6);
    }
    @Test void rotatedConeCanHitBehindWithoutRotatingTheActor(){
        assertTrue(TargetingGeometry.inCone(0,180,new Vec3(0,0,-3),100));assertFalse(TargetingGeometry.inCone(0,180,new Vec3(0,0,3),100));
        assertTrue(TargetingGeometry.inCone(0,90,new Vec3(-3,0,0),40));assertFalse(TargetingGeometry.inCone(0,90,new Vec3(3,0,0),40));
    }
    @Test void oldSkillsRetainManualTargetingAndHorizontalMovement(){
        var skill=SkillCodec.decode("{\"id\":\"test:legacy\",\"effects\":[{\"type\":\"DASH\",\"amount\":8}]}");
        assertEquals(GroundCast.MANUAL,skill.groundCast);assertEquals(TravelDirection.HORIZONTAL,skill.effects.get(0).movement.direction);assertFalse(skill.effects.get(0).movement.chain);
        skill.groundCast=GroundCast.TARGET_FEET;skill.angleOffset=180;skill.mountPolicy=MountPolicy.MOUNTED;skill.effects.get(0).movement.direction=TravelDirection.TARGET;
        var copy=SkillCodec.copy(skill);assertEquals(GroundCast.TARGET_FEET,copy.groundCast);assertEquals(180,copy.angleOffset);assertEquals(MountPolicy.MOUNTED,copy.mountPolicy);
        skill.angleOffset=Double.NaN;assertFalse(SkillCodec.validate(skill).isEmpty());
    }
    @Test void olderRulesGainLightfootWithoutChangingExistingResources(){
        var rules=RuleDocument.decode("{\"combat\":{\"resources\":{\"mana\":{\"name\":\"真气\",\"maximum\":240,\"initial\":13,\"regenerationPerSecond\":3},\"energy\":{\"name\":\"剑意\",\"maximum\":8,\"initial\":2,\"regenerationPerSecond\":0}}}}");
        assertEquals("真气",rules.combat.resources.get("mana").name());assertEquals(13,rules.combat.resources.get("mana").initial());assertEquals(100,rules.combat.resources.get("stamina").maximum());assertEquals(3,rules.combat.lightfoot.stages.size());
    }
    @Test void savedCharactersReceiveNewResourcesWithoutRefillingExistingOnes(){
        var data=new PlayerProgress();var rules=new RpgRules();var id=UUID.randomUUID();var character=data.character(id,rules);character.resources.put("mana",7d);character.resources.remove("stamina");
        assertEquals(100,data.character(id,rules).resources.get("stamina"));assertEquals(7,character.resources.get("mana"));
    }
    @Test void oldHudLayoutsKeepTheirPositionsWhenCooldownAndEnergyPanelsAreAdded(){
        var hud=new HudLayout();hud.parts.remove(HudLayout.Part.GCD);hud.parts.remove(HudLayout.Part.RESOURCES);hud.parts.get(HudLayout.Part.PLAYER).x=.43;hud.validate();
        assertEquals(.43,hud.parts.get(HudLayout.Part.PLAYER).x);assertNotNull(hud.parts.get(HudLayout.Part.GCD));assertNotNull(hud.parts.get(HudLayout.Part.RESOURCES));
    }
    @Test void lightfootClipsAndExamplesUseEditableOrdinarySkillDefinitions()throws Exception{
        for(String name:List.of("lightfoot_rise","lightfoot_soar","lightfoot_glide","mounted_rise","mounted_soar","mounted_glide")){
            try(var in=getClass().getResourceAsStream("/data/mirror_moon_engine/rpg/skills/"+name+".json")){
                var s=SkillCodec.decode(new String(in.readAllBytes(),java.nio.charset.StandardCharsets.UTF_8));var fx=s.effects.get(0);assertEquals(EffectType.DASH,fx.type);assertTrue(fx.movement.chain);assertFalse(s.participatesInGcd);
                try(var asset=getClass().getResourceAsStream("/assets/mirror_moon_engine/workshop/"+s.motion.asset+".mma")){var model=com.ultimate_kevin.mirror_moon_engine.rpg.asset.AssetBundle.decode(asset.readAllBytes()).model();assertTrue(model.animations.containsKey(s.motion.animation));assertEquals(6,model.bones.size());}
            }
        }
    }
    @Test void eachEnergyBarKeepsItsOwnSavedPlacementAndDragPermission(){
        var h=new HudLayout();h.parts.get(HudLayout.Part.RESOURCES).x=.35;h.parts.get(HudLayout.Part.RESOURCES).dragOutsideEdit=true;h.parts.get(HudLayout.Part.RESOURCE2).x=.73;
        var restored=SkillCodec.GSON.fromJson(SkillCodec.GSON.toJson(h),HudLayout.class);restored.validate();assertEquals(.35,restored.parts.get(HudLayout.Part.RESOURCES).x);assertTrue(restored.parts.get(HudLayout.Part.RESOURCES).dragOutsideEdit);
        assertEquals(.73,restored.parts.get(HudLayout.Part.RESOURCE2).x);assertFalse(restored.parts.get(HudLayout.Part.PLAYER).dragOutsideEdit);assertFalse(restored.parts.get(HudLayout.Part.RESOURCE2).dragOutsideEdit);
        var first=restored.rect(HudLayout.Part.RESOURCES,1440,900);var second=restored.rect(HudLayout.Part.RESOURCE2,1440,900);assertNotEquals(first.x(),second.x());assertEquals(27,first.height());
    }
    @Test void glideAuthorsCanChooseDurationSteeringDrainAndMatchingLoopedAnimation()throws Exception{
        try(var input=getClass().getResourceAsStream("/data/mirror_moon_engine/rpg/skills/lightfoot_sustain.json")){
            var s=SkillCodec.decode(new String(input.readAllBytes(),java.nio.charset.StandardCharsets.UTF_8));var m=s.effects.get(0).movement;assertEquals(TravelMode.GLIDE,m.mode);assertEquals(1200,MovementTrajectory.durationTicks(m,2));
            m.turnRate=90;m.sinkSpeed=.6;m.upkeepResource="energy";m.upkeepCost=.5;m.ticks=200;var copy=SkillCodec.copy(s).effects.get(0).movement;
            assertEquals(90,copy.turnRate);assertEquals("energy",copy.upkeepResource);assertEquals(.5,copy.upkeepCost);assertEquals(200,copy.ticks);assertEquals(0,new Vec3(0,-.3,9).distanceTo(MovementTrajectory.position(copy,Vec3.ZERO,new Vec3(0,0,2),10)),1e-6);
            try(var asset=getClass().getResourceAsStream("/assets/mirror_moon_engine/workshop/"+s.motion.asset+".mma")){var clip=com.ultimate_kevin.mirror_moon_engine.rpg.asset.AssetBundle.decode(asset.readAllBytes()).model().animations.get(s.motion.animation);assertTrue(clip.loop());assertEquals(6,clip.bones().size());for(var track:clip.bones().values())assertEquals(track.rotation().sample(0),track.rotation().sample(clip.length()));}
            m.sinkSpeed=-1;assertFalse(SkillCodec.validate(s).isEmpty());m.sinkSpeed=.6;m.upkeepCost=Double.NaN;assertFalse(SkillCodec.validate(s).isEmpty());
        }
    }
    @Test void glideSteeringAndPoseBlendsTakeTheShortRouteAcrossTheAngleBoundary(){
        assertEquals(181,GlideMotion.steer(179,-179,160),1e-5);assertEquals(-181,GlideMotion.steer(-179,179,160),1e-5);
        float from=(float)Math.toRadians(179),to=(float)Math.toRadians(-179);
        assertEquals(180,Math.toDegrees(com.ultimate_kevin.mirror_moon_engine.rpg.client.PlayerAnimations.blendAngle(from,to,.5f)),1e-4);
        var m=new Movement();m.speed=18;m.sinkSpeed=1.2;assertEquals(.9,GlideMotion.velocity(30,m).horizontalDistance(),1e-6);assertEquals(-.06,GlideMotion.velocity(30,m).y,1e-8);
    }
    @Test void standingCastGraceCanBeDisabledOrEditedWithoutChangingChannelRules(){
        var s=SkillCodec.decode("{\"id\":\"test:standing\",\"castMode\":\"CAST\",\"castTicks\":20}");assertEquals(6,s.stationaryGraceTicks);s.stationaryGraceTicks=0;assertEquals(0,SkillCodec.copy(s).stationaryGraceTicks);
        s.stationaryGraceTicks=21;assertFalse(SkillCodec.validate(s).isEmpty());
    }

    @Test void pathPointsRoundTripWithoutChangingLegacyGeometry(){
        var s=SkillCodec.decode("{\"id\":\"test:path\",\"effects\":[{\"type\":\"DASH\",\"amount\":8}]}");var m=s.effects.get(0).movement;assertTrue(m.points.isEmpty());
        m.points.add(new PathPoint(.75,3,2));m.points.add(new PathPoint(.25,-2,0));var restored=SkillCodec.copy(s).effects.get(0).movement;
        assertEquals(.75,restored.points.get(0).progress);assertEquals(-2,restored.points.get(1).side);assertEquals(2,restored.points.get(0).height);
        m.points.get(0).height=Double.NaN;assertFalse(SkillCodec.validate(s).isEmpty());m.points.get(0).height=0;
        while(m.points.size()<17)m.points.add(new PathPoint());assertFalse(SkillCodec.validate(s).isEmpty());
    }
    @Test void foldedPathsUseTheirWholeLengthAndSweepEveryCrossedCorner(){
        var m=new Movement();m.speed=20;m.points.add(new PathPoint(.5,4,0));var end=new Vec3(0,0,6);
        assertEquals(10,MovementTrajectory.pathLength(m,Vec3.ZERO,end),1e-8);assertEquals(10,MovementTrajectory.durationTicks(m,Vec3.ZERO,end));
        assertEquals(new Vec3(4,0,3),MovementTrajectory.position(m,Vec3.ZERO,end,5));
        for(int i=1;i<=10;i++)assertEquals(1,MovementTrajectory.position(m,Vec3.ZERO,end,i).distanceTo(MovementTrajectory.position(m,Vec3.ZERO,end,i-1)),1e-8);
        var crossed=MovementTrajectory.samples(m,Vec3.ZERO,end,4,6);assertEquals(2,crossed.size());assertEquals(new Vec3(4,0,3),crossed.get(0));assertEquals(new Vec3(3.2,0,3.6),crossed.get(1));
        m.timing=TravelTiming.DURATION;m.ticks=20;assertEquals(new Vec3(4,0,3),MovementTrajectory.position(m,Vec3.ZERO,end,10));
    }
    @Test void localPathOffsetsRotateWithTheirEndpointAndPermitBacktracking(){
        var m=new Movement();m.points.add(new PathPoint(.75,3,2));m.points.add(new PathPoint(.25,-3,1));var end=new Vec3(-8,4,0);var nodes=MovementTrajectory.nodes(m,Vec3.ZERO,end);
        assertEquals(new Vec3(-6,5,3),nodes.get(1));assertEquals(new Vec3(-2,2,-3),nodes.get(2));
        assertTrue(MovementTrajectory.pathLength(m,Vec3.ZERO,end)>end.length());assertEquals(end,MovementTrajectory.position(m,Vec3.ZERO,end,MovementTrajectory.durationTicks(m,Vec3.ZERO,end)));
    }
    @Test void lightfootBranchesPreserveDefaultsButAllowExplicitlyEmptyAndThirtyTwoStages(){
        var rules=RuleDocument.decode("{}").combat.lightfoot;assertEquals(2,rules.branches.size());assertTrue(rules.branches.get(0).matches(LightfootRules.Input.SHIFT,1,false));assertFalse(rules.branches.get(0).matches(LightfootRules.Input.SHIFT,0,true));
        rules.branches.clear();while(rules.stages.size()<32){rules.stages.add("mirror_moon_engine:lightfoot_rise");rules.mountedStages.add("mirror_moon_engine:mounted_rise");}assertDoesNotThrow(()->rules.validate(new RpgRules().resources));
        var copy=RuleDocument.decode("{\"combat\":{\"lightfoot\":"+SkillCodec.GSON.toJson(rules)+"}}");assertTrue(copy.combat.lightfoot.branches.isEmpty());assertEquals(32,copy.combat.lightfoot.stages.size());
    }
    @Test void ridingStateCannotBeForgedOrConsumedAndPlayerQuickCastingPersists(){
        var s=new SkillDefinition();s.effects.get(0).type=EffectType.BUFF;s.effects.get(0).key=RIDING_BUFF;assertFalse(SkillCodec.validate(s).isEmpty());
        s.effects.get(0).type=EffectType.MOUNT;s.effects.get(0).recipient=Recipient.CASTER;s.requiresBuff=RIDING_BUFF;s.consumeRequiredBuff=true;assertFalse(SkillCodec.validate(s).isEmpty());s.consumeRequiredBuff=false;assertTrue(SkillCodec.validate(s).isEmpty());
        var hud=new HudLayout();assertFalse(hud.quickGroundCast);hud.quickGroundCast=true;var restored=SkillCodec.GSON.fromJson(SkillCodec.GSON.toJson(hud),HudLayout.class);restored.validate();assertTrue(restored.quickGroundCast);
    }

}
