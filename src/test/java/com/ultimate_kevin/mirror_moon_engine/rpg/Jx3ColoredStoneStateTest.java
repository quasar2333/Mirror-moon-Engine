package com.ultimate_kevin.mirror_moon_engine.rpg;

import com.ultimate_kevin.mirror_moon_engine.rpg.model.*;
import java.util.*;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class Jx3ColoredStoneStateTest {
    private Jx3EquipmentCatalog.Entry weapon(int id){return new Jx3EquipmentCatalog.Entry(6,id,0,Map.of("SubType","0","Level","43900"),Map.of());}
    @Test void fourSlotsAreIndependentAndOverwritingOnePreservesWeaponBindings() throws Exception {
        var state=new Jx3ColoredStoneState();
        for(int i=1;i<=4;i++)assertTrue(state.mount(i,state.revision,Jx3ColoredStoneRules.prepare(12000+i)));
        assertTrue(state.bind(1,4,new Jx3ColoredStoneState.Binding(6,367,2)));
        var binding=state.binding(1);var other=state.progress(1);
        assertTrue(state.mount(2,5,Jx3ColoredStoneRules.prepare(75298)));
        assertEquals(other,state.progress(1));assertEquals(binding,state.binding(1));assertEquals(2,state.activePlan(weapon(367)));
        assertEquals(15777,state.progress(2).enchant());assertEquals(43900,state.progress(2).quality());
    }
    @Test void weaponDefinitionIdentityIsUniqueAndSixEntriesCanBeEditedClearedAndReused() throws Exception {
        var state=new Jx3ColoredStoneState();state.mount(1,0,Jx3ColoredStoneRules.prepare(75298));
        for(int i=1;i<=6;i++)assertTrue(state.bind(i,state.revision,new Jx3ColoredStoneState.Binding(6,100+i,1)));
        assertEquals(0,state.availableBinding(weapon(200)));assertEquals(3,state.availableBinding(weapon(103)));
        var captured=state.snapshot();assertThrows(IllegalArgumentException.class,()->state.bind(2,state.revision,new Jx3ColoredStoneState.Binding(6,103,1)));assertEquals(captured,state.snapshot());
        assertTrue(state.bind(3,state.revision,null));assertEquals(3,state.availableBinding(weapon(200)));assertEquals(0,state.activePlan(weapon(103)));
        assertTrue(state.bind(3,state.revision,new Jx3ColoredStoneState.Binding(6,200,0)));assertEquals(0,state.activePlan(weapon(200)));
        assertTrue(state.bind(3,state.revision,new Jx3ColoredStoneState.Binding(6,200,1)));assertEquals(1,state.activePlan(weapon(200)));
    }
    @Test void staleAndExhaustedRevisionsCannotConsumeASecondMountOrChangeBindings() throws Exception {
        var state=new Jx3ColoredStoneState();var value=Jx3ColoredStoneRules.prepare(75298);state.mount(1,0,value);var before=state.snapshot();
        assertFalse(state.mount(1,0,value));assertFalse(state.bind(1,0,new Jx3ColoredStoneState.Binding(6,367,1)));assertEquals(before,state.snapshot());
        assertThrows(IllegalArgumentException.class,()->state.mount(5,1,value));assertThrows(IllegalArgumentException.class,()->state.bind(0,1,null));
        assertThrows(IllegalArgumentException.class,()->state.bind(1,1,new Jx3ColoredStoneState.Binding(6,367,2)));
        state.revision=Long.MAX_VALUE;assertFalse(state.mount(1,Long.MAX_VALUE,value));
    }
    @Test void savedStateAndSnapshotsRetainUnknownFutureIdsWithoutLeakingMutableMaps() throws Exception {
        var state=new Jx3ColoredStoneState();state.mount(1,0,new Jx3SocketState.Progress(999999,0));state.bind(2,1,new Jx3ColoredStoneState.Binding(6,888888,1));
        var saved=SkillCodec.GSON.fromJson(SkillCodec.GSON.toJson(state),Jx3ColoredStoneState.class);saved.sanitize();assertEquals(state.snapshot(),saved.snapshot());
        var captured=state.snapshot();assertThrows(UnsupportedOperationException.class,()->captured.put("revision",100));
        state.mount(1,2,Jx3ColoredStoneRules.prepare(75298));assertNotEquals(captured,state.snapshot());
        var legacy=SkillCodec.GSON.fromJson("{}",Jx3ColoredStoneState.class);legacy.sanitize();assertEquals(0,legacy.revision);assertEquals(0,legacy.activePlan(weapon(367)));
    }
    @Test void corruptSlotsAndDuplicateWeaponDefinitionsAreRemovedIndividually() {
        var state=new Jx3ColoredStoneState();state.slots.put(0,new Jx3SocketState.Slot());state.slots.put(1,new Jx3SocketState.Slot(new Jx3SocketState.Progress(999999,0)));
        state.bindings.put(3,new Jx3ColoredStoneState.Binding(6,367,1));state.bindings.put(1,new Jx3ColoredStoneState.Binding(6,367,1));state.bindings.put(6,new Jx3ColoredStoneState.Binding(7,20,0));state.revision=-1;
        state.sanitize();assertEquals(1,state.slots.size());assertEquals(1,state.bindings.size());assertEquals(1,state.bindingFor(weapon(367)));assertEquals(0,state.revision);
    }
}
