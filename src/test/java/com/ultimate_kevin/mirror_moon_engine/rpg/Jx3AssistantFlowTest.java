package com.ultimate_kevin.mirror_moon_engine.rpg;

import com.ultimate_kevin.mirror_moon_engine.rpg.model.*;
import java.util.*;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class Jx3AssistantFlowTest {
    @Test void customQueueWalksLeftToRightAndWrapsAfterAnAcceptedSkill(){
        var flow=new Jx3AssistantFlow(List.of("a","b","c"),true);
        assertEquals("a",flow.next(s->true).orElseThrow());assertEquals("b",flow.next(s->true).orElseThrow());
        assertEquals("c",flow.next(s->true).orElseThrow());assertEquals("a",flow.next(s->true).orElseThrow());
    }
    @Test void unavailableSkillsAreSkippedWithoutBlockingTheFollowingReadySkill(){
        var flow=new Jx3AssistantFlow(List.of("missing","cooldown","ready"),true);
        assertEquals("ready",flow.next(s->s.equals("ready")).orElseThrow());
        assertTrue(flow.next(s->false).isEmpty());assertEquals("ready",flow.next(s->s.equals("ready")).orElseThrow());
    }
    @Test void defaultModeRestartsAtHighestPriorityEveryAttempt(){
        var flow=new Jx3AssistantFlow(List.of("high","low"),false);
        assertEquals("low",flow.next(s->s.equals("low")).orElseThrow());
        assertEquals("high",flow.next(s->true).orElseThrow());assertEquals("high",flow.next(s->true).orElseThrow());
    }
    @Test void emptyAndRepeatedCustomCellsAreBoundedAndRetained(){
        assertTrue(new Jx3AssistantFlow(List.of(),true).next(s->{fail("Empty queue called a skill");return true;}).isEmpty());
        var flow=new Jx3AssistantFlow(List.of("a","a","b"),true);
        assertEquals("a",flow.next(s->true).orElseThrow());assertEquals("a",flow.next(s->true).orElseThrow());assertEquals("b",flow.next(s->true).orElseThrow());
    }
    @Test void absentPriorityExcludesLegacySkillsButZeroIsAnOriginalValidPriority(){
        var legacy=new SkillDefinition();legacy.id="test:legacy";
        var low=new SkillDefinition();low.id="test:low";low.ui.autoPriority=0;
        var high=new SkillDefinition();high.id="test:high";high.ui.autoPriority=40;
        var heart=new SkillDefinition();heart.id="test:heart";heart.kungfu.mountId=10026;heart.ui.autoPriority=99;
        assertEquals(List.of("test:high","test:low"),Jx3AssistantFlow.defaults(List.of(legacy,low,high,heart,high)));
        assertTrue(low.ui.valid());low.ui.autoPriority=1000001;assertFalse(low.ui.valid());
    }
}
