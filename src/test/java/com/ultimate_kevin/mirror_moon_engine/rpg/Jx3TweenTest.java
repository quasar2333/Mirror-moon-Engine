package com.ultimate_kevin.mirror_moon_engine.rpg;

import com.ultimate_kevin.mirror_moon_engine.rpg.model.Jx3Tween;
import com.ultimate_kevin.mirror_moon_engine.rpg.model.Jx3GuideTimeline;
import org.junit.jupiter.api.Test;
import java.nio.charset.StandardCharsets;
import static org.junit.jupiter.api.Assertions.*;

class Jx3TweenTest {
    private static byte[] source() throws Exception {
        try(var in=Jx3TweenTest.class.getResourceAsStream("/assets/mirror_moon_engine/ui/source_layouts/c1da51e432ad262cc7cc902ea170068fc29a60ff11b3dae2918509cc193670e2.ini")) {
            assertNotNull(in,"The shipped original TrackingTip tween must be embedded");return in.readAllBytes();
        }
    }
    @Test void slideUsesStepDurationAndAuthoredCurveWithoutCollapsingDisabledScales() throws Exception {
        var tween=Jx3Tween.read(source());
        assertEquals(250,tween.duration("Handle_TrackTarget_In"));
        assertEquals(new Jx3Tween.Sample(-300,0,0),tween.sample("Handle_TrackTarget_In",0));
        assertEquals(-102,tween.sample("Handle_TrackTarget_In",250d*13/35).x(),1e-8);
        assertEquals(.5,tween.sample("Handle_TrackTarget_In",50).alpha(),1e-8);
        assertEquals(Jx3Tween.Sample.IDENTITY,tween.sample("Handle_TrackTarget_In",250));
        assertEquals(Jx3Tween.Sample.IDENTITY,tween.sample("Handle_TrackTarget_In",5000));
    }
    @Test void closeButtonWaitsForTheSlideThenFadesAtItsOwnStaticPosition() throws Exception {
        var tween=Jx3Tween.read(source());
        assertEquals(new Jx3Tween.Sample(0,0,0),tween.sample("Btn_Close_In",249));
        assertEquals(new Jx3Tween.Sample(0,0,.5),tween.sample("Btn_Close_In",400));
        assertEquals(Jx3Tween.Sample.IDENTITY,tween.sample("Btn_Close_In",550));
        assertEquals(1,tween.sample("SFX_Appear1_Out",600).alpha());
        assertEquals(0,tween.sample("SFX_Appear1_Out",800).alpha());
    }
    @Test void cancellationFadesAndDuplicateStopsCannotRestartTheExit() throws Exception {
        var tween=Jx3Tween.read(source());var timeline=new Jx3GuideTimeline(0);
        timeline.stop(1_000_000_000L,false);timeline.stop(1_200_000_000L,true);
        assertTrue(timeline.closing());assertFalse(timeline.complete());
        assertEquals(.5,timeline.opacity(1_200_000_000L,tween),1e-8);
        assertFalse(timeline.finished(1_399_000_000L,tween));assertTrue(timeline.finished(1_400_000_000L,tween));
    }
    @Test void arrivalHoldsForCompletionThenFadesAndNewGuideStartsFresh() throws Exception {
        var tween=Jx3Tween.read(source());var timeline=new Jx3GuideTimeline(0);
        timeline.stop(1_000_000_000L,true);
        assertTrue(timeline.complete());assertEquals(1,timeline.opacity(2_800_000_000L,tween));
        assertEquals(.5,timeline.opacity(3_000_000_000L,tween),1e-8);
        assertFalse(timeline.finished(3_199_000_000L,tween));assertTrue(timeline.finished(3_200_000_000L,tween));
        var next=new Jx3GuideTimeline(3_000_000_000L);assertFalse(next.closing());assertEquals(0,next.opacity(3_000_000_000L,tween));
    }
    @Test void malformedAndUnsupportedProfilesFailInsteadOfDistortingTheWholeUi() throws Exception {
        String source=new String(source(),StandardCharsets.US_ASCII);
        for(String invalid:new String[]{source.replace("StepCount=1","StepCount=2"),source.replace("PosToX=0","PosToX=NaN"),
                source.replace("PosEnable=1","PosEnable=1\nScaleEnable=1"),source.replace("AlphaTime=300","AlphaTime=9999")})
            assertThrows(IllegalArgumentException.class,()->Jx3Tween.read(invalid.getBytes(StandardCharsets.US_ASCII)));
    }
}
