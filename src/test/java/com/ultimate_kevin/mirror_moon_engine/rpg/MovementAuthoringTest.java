package com.ultimate_kevin.mirror_moon_engine.rpg;

import com.ultimate_kevin.mirror_moon_engine.rpg.model.*;
import net.minecraft.world.phys.Vec3;
import org.junit.jupiter.api.Test;
import static com.ultimate_kevin.mirror_moon_engine.rpg.model.SkillDefinition.*;
import static org.junit.jupiter.api.Assertions.*;

class MovementAuthoringTest {
    @Test void movementPacketsUseExplicitCoordinateNamesInsteadOfMinecraftReflection() {
        var point=new Vec3(1.25,64,-8.5);var json=SkillCodec.GSON.toJson(java.util.Map.of("origin",point,"end",point.add(0,0,8)));
        var origin=com.google.gson.JsonParser.parseString(json).getAsJsonObject().getAsJsonObject("origin");
        assertEquals(java.util.Set.of("x","y","z"),origin.keySet());assertEquals(1.25,origin.get("x").getAsDouble());
        assertEquals(point,SkillCodec.GSON.fromJson(origin,Vec3.class));
        assertThrows(com.google.gson.JsonParseException.class,()->SkillCodec.GSON.fromJson("{\"x\":1,\"y\":2}",Vec3.class));
    }
    private static SkillDefinition move() {
        var s=new SkillDefinition();s.targetMode=TargetMode.DIRECTION;
        var f=s.effects.get(0);f.type=EffectType.DASH;f.recipient=Recipient.CASTER;f.amount=8;
        f.movement.timing=TravelTiming.DURATION;f.movement.ticks=20;return s;
    }
    @Test void oldMovementDocumentsBecomeContinuousAndRoundTrip() {
        var s=SkillCodec.decode("{\"id\":\"test:old_dash\",\"effects\":[{\"type\":\"DASH\",\"recipient\":\"CASTER\",\"amount\":6}]}");
        assertEquals(TravelMode.TRAVEL,s.effects.get(0).movement.mode);
        assertEquals(5,s.effects.get(0).movement.ticks);
        assertTrue(s.effects.get(0).movement.matchAnimation);
        var f=SkillCodec.copy(s).effects.get(0);f.movement.arcHeight=2.5;f.movement.ticks=30;f.movement.curve=TravelCurve.EASE_OUT;
        var copy=SkillCodec.copy(s);assertEquals(0,copy.effects.get(0).movement.arcHeight);
        s.effects.set(0,f);var restored=SkillCodec.decode(SkillCodec.encode(s)).effects.get(0).movement;
        assertEquals(2.5,restored.arcHeight);assertEquals(30,restored.ticks);assertEquals(TravelCurve.EASE_OUT,restored.curve);
    }
    @Test void parabolicPathHasExactEndpointsAndEditableApex() {
        var m=move().effects.get(0).movement;m.arcHeight=3;
        var start=new Vec3(2,4,6);var end=new Vec3(10,4,6);
        assertEquals(start,MovementTrajectory.position(m,start,end,-2));
        assertEquals(new Vec3(6,7,6),MovementTrajectory.position(m,start,end,10));
        assertEquals(end,MovementTrajectory.position(m,start,end,99));
    }
    @Test void speedCurvesChangeTimingWithoutChangingDestination() {
        var m=move().effects.get(0).movement;var end=new Vec3(8,0,0);
        m.curve=TravelCurve.LINEAR;assertEquals(2,MovementTrajectory.position(m,Vec3.ZERO,end,5).x);
        m.curve=TravelCurve.EASE_IN;assertEquals(.5,MovementTrajectory.position(m,Vec3.ZERO,end,5).x);
        m.curve=TravelCurve.EASE_OUT;assertEquals(3.5,MovementTrajectory.position(m,Vec3.ZERO,end,5).x);
        for(var curve:TravelCurve.values()){m.curve=curve;assertEquals(end,MovementTrajectory.position(m,Vec3.ZERO,end,20));}
    }
    @Test void displacementSpeedIsIndependentOfDistanceAndClippedDestination() {
        var path=new Movement();path.speed=20;
        assertEquals(4,MovementTrajectory.durationTicks(path,4));assertEquals(12,MovementTrajectory.durationTicks(path,12));
        for(double distance:new double[]{4,12})for(int tick=1;tick<=3;tick++)assertEquals(tick,MovementTrajectory.position(path,Vec3.ZERO,new Vec3(distance,0,0),tick).x,1e-8);
        assertEquals(new Vec3(2.4,0,0),MovementTrajectory.position(path,Vec3.ZERO,new Vec3(2.4,0,0),3));
        var resolved=MovementTrajectory.resolve(path,2.4);assertEquals(3,resolved.ticks);assertEquals(5,path.ticks);
        assertEquals(20,resolved.speed);assertEquals(TravelTiming.SPEED,resolved.timing);
    }
    @Test void optionalArcAlsoUsesConstantPathSpeedAndExactEndpoint() {
        var path=new Movement();path.speed=10;path.arcHeight=2;var end=new Vec3(6,0,0);
        assertTrue(MovementTrajectory.pathLength(path,6)>6);var previous=Vec3.ZERO;
        for(int tick=1;tick<=10;tick++){var next=MovementTrajectory.position(path,Vec3.ZERO,end,tick);assertEquals(.5,next.distanceTo(previous),.007);previous=next;}
        assertEquals(end,MovementTrajectory.position(path,Vec3.ZERO,end,MovementTrajectory.durationTicks(path,6)));
    }
    @Test void targetClippingShortensBothArrivalAndMatchingAnimation() {
        var skill=move();skill.targetMode=TargetMode.ENEMY;var fx=skill.effects.get(0);fx.amount=12;fx.movement.timing=TravelTiming.SPEED;fx.movement.speed=16;
        var follow=new Effect();follow.type=EffectType.SHIELD;follow.recipient=Recipient.CASTER;follow.trigger=Trigger.ON_ARRIVE;follow.source=0;skill.effects.add(follow);
        var scenario=new SkillRehearsal.Scenario();scenario.distance=3.6;var trace=SkillRehearsal.evaluate(skill,scenario);
        assertEquals(3,trace.starts()[1]);assertEquals(1.6,SkillRehearsal.casterAt(skill,trace.starts(),2,scenario.distance).z,1e-8);
        var resolved=SkillRehearsal.resolvedMovement(skill,trace.starts(),0,scenario.distance);assertEquals(3,resolved.ticks);
        assertEquals(.15,1/MovementMotion.fit(new Motion(),resolved,1).speed,1e-8);
        fx.movement.speed=0;assertFalse(SkillCodec.validate(skill).isEmpty());
    }
    @Test void previousAuthoredDurationAndCurveRemainEditableOnUpgrade() {
        var skill=SkillCodec.decode("{\"id\":\"test:old_curve\",\"effects\":[{\"type\":\"DASH\",\"amount\":8,\"movement\":{\"ticks\":20,\"curve\":\"EASE_IN\"}}]}");
        var path=skill.effects.get(0).movement;assertEquals(TravelTiming.DURATION,path.timing);assertEquals(8,path.speed);
        assertEquals(.5,MovementTrajectory.position(path,Vec3.ZERO,new Vec3(8,0,0),5).x,1e-8);
        path.timing=TravelTiming.SPEED;assertEquals(2,MovementTrajectory.position(path,Vec3.ZERO,new Vec3(8,0,0),5).x,1e-8);
        assertEquals(8,SkillCodec.copy(skill).effects.get(0).movement.speed);
    }
    @Test void previewWaitsForArrivalBeforeFollowingUp() {
        var s=move();s.effects.get(0).at=4;
        var f=new Effect();f.type=EffectType.SHIELD;f.recipient=Recipient.CASTER;f.trigger=Trigger.ON_ARRIVE;f.source=0;f.at=3;s.effects.add(f);
        var trace=SkillRehearsal.evaluate(s,new SkillRehearsal.Scenario());
        assertEquals(4,trace.starts()[0]);assertEquals(27,trace.starts()[1]);
        assertEquals(0,SkillRehearsal.casterAt(s,trace.starts(),4,6).z);
        assertEquals(4,SkillRehearsal.casterAt(s,trace.starts(),14,6).z);
        assertEquals(8,SkillRehearsal.casterAt(s,trace.starts(),24,6).z);
    }
    @Test void invalidTravelAndArrivalSourcesCannotBePublished() {
        var s=move();s.effects.get(0).movement.ticks=0;assertFalse(SkillCodec.validate(s).isEmpty());
        s.effects.get(0).movement.ticks=20;s.effects.get(0).movement.arcHeight=Double.NaN;assertFalse(SkillCodec.validate(s).isEmpty());
        s.effects.get(0).movement.arcHeight=0;var f=new Effect();f.trigger=Trigger.ON_ARRIVE;f.source=0;s.effects.add(f);assertTrue(SkillCodec.validate(s).isEmpty());
        s.effects.get(0).type=EffectType.DAMAGE;assertFalse(SkillCodec.validate(s).isEmpty());
    }
    @Test void libraryCompositionUsesTheChosenMovementAsItsArrivalSource() {
        var s=move();var module=new SkillDefinition();module.effects.get(0).amount=17;
        SkillComposer.append(s,module,Trigger.ON_ARRIVE,0);
        assertEquals(Trigger.ON_ARRIVE,s.effects.get(1).trigger);assertEquals(0,s.effects.get(1).source);assertEquals(17,s.effects.get(1).amount);
        assertTrue(SkillCodec.validate(s).isEmpty());
        assertThrows(IllegalArgumentException.class,()->SkillComposer.append(module,module,Trigger.ON_ARRIVE,0));
    }
    @Test void trimmedCustomMotionRetimesWithoutMutatingTheAuthoredClip() {
        var s=move();var effect=s.effects.get(0);effect.movement.ticks=6;
        var authored=s.motion;authored.asset="a".repeat(64);authored.animation="animation.custom";authored.trimStart=.2;authored.trimEnd=1.4;authored.speed=.7;authored.blendIn=.2;
        var fitted=MovementMotion.fit(MovementMotion.source(s,effect),effect.movement,2);
        assertEquals(4,fitted.speed,1e-8);assertEquals(.2,fitted.trimStart);assertEquals(1.4,fitted.trimEnd);assertEquals(.045,fitted.blendIn,1e-8);
        assertEquals(.7,authored.speed);assertEquals(.2,authored.blendIn);assertNotSame(authored,fitted);
        effect.motion=new Motion();effect.motion.animation="animation.override";
        assertSame(effect.motion,MovementMotion.source(s,effect));
        effect.movement.matchAnimation=false;assertEquals(1,MovementMotion.fit(effect.motion,effect.movement,2).speed);
        effect.motion=null;assertNull(MovementMotion.source(s,effect));
        var restored=SkillCodec.decode(SkillCodec.encode(s));assertFalse(restored.effects.get(0).movement.matchAnimation);
    }
    @Test void shippedDashHasAForwardLeanAndSettlesAllSixPartsAtArrival() throws Exception {
        var asset=com.ultimate_kevin.mirror_moon_engine.rpg.asset.AssetImporter.read(java.util.List.of(java.nio.file.Path.of("examples/workshop/form-actor.zip")));
        var clip=asset.model().animations.get("animation.forms.jade_dash");assertEquals(6,clip.bones().size());assertFalse(clip.loop());
        assertTrue(clip.bones().get("body").rotation().sample(.28f).x()>25);
        assertNotEquals(clip.bones().get("right_leg").rotation().sample(.12f).x(),clip.bones().get("left_leg").rotation().sample(.12f).x());
        for(var track:clip.bones().values())assertEquals(new com.ultimate_kevin.mirror_moon_engine.rpg.asset.BedrockModel.Vec(0,0,0),track.rotation().sample(clip.length()));
        var effect=move().effects.get(0);effect.movement.ticks=5;var fitted=MovementMotion.fit(new Motion(),effect.movement,clip.length());
        assertEquals(.25,clip.length()/fitted.speed,1e-8);
    }
}
