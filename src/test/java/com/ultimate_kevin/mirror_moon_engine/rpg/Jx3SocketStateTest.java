package com.ultimate_kevin.mirror_moon_engine.rpg;

import com.ultimate_kevin.mirror_moon_engine.rpg.model.*;
import java.util.LinkedHashMap;
import org.junit.jupiter.api.Test;
import static com.ultimate_kevin.mirror_moon_engine.rpg.model.Jx3EquipmentSlot.*;
import static org.junit.jupiter.api.Assertions.*;

class Jx3SocketStateTest {
    @Test void aBatchValidatesEveryHoleBeforeChangingAnySavedValue() throws Exception {
        var rules=Jx3RefiningRules.bundled();var state=new Jx3SocketState();var value=new Jx3SocketState.Progress(6210,43900);
        assertThrows(IllegalArgumentException.class,()->state.replaceAll(rules,CHEST,0,java.util.Map.of(0,value,2,value)));
        assertEquals(0,state.revision);assertTrue(state.slots.isEmpty());
        assertTrue(state.replaceAll(rules,BIG_SWORD,0,java.util.Map.of(0,value,1,value,2,value)));
        assertEquals(1,state.revision);for(int socket=0;socket<3;socket++)assertEquals(value,state.progress(MELEE_WEAPON,socket));
        var before=state.snapshot();assertFalse(state.replaceAll(rules,BIG_SWORD,0,java.util.Map.of(0,value)));assertEquals(before,state.snapshot());
    }
    @Test void independentHolesPersistWhileLightAndHeavySwordsShareTheNativeBox() throws Exception {
        var rules=Jx3RefiningRules.bundled();var state=new Jx3SocketState();
        assertTrue(state.replace(rules,BIG_SWORD,2,0,new Jx3SocketState.Progress(6223,43900)));
        assertTrue(state.replace(rules,MELEE_WEAPON,0,1,new Jx3SocketState.Progress(6210,22000)));
        assertEquals(new Jx3SocketState.Progress(6223,43900),state.progress(MELEE_WEAPON,2));
        assertEquals(new Jx3SocketState.Progress(6210,22000),state.progress(BIG_SWORD,0));
        assertEquals(Jx3SocketState.EMPTY,state.progress(BIG_SWORD,1));
        assertTrue(state.replace(rules,CHEST,0,2,new Jx3SocketState.Progress(6211,43900)));
        var restored=SkillCodec.GSON.fromJson(SkillCodec.GSON.toJson(state),Jx3SocketState.class);restored.sanitize();
        assertEquals(state.snapshot(),restored.snapshot());assertEquals(3,restored.revision);
        assertEquals(Jx3SocketState.EMPTY,restored.progress(HELM,0));
    }
    @Test void repeatedAndStaleUpdatesCannotAdvanceProgressOrRevision() throws Exception {
        var rules=Jx3RefiningRules.bundled();var state=new Jx3SocketState();var next=new Jx3SocketState.Progress(6223,43900);
        assertTrue(state.replace(rules,CHEST,0,0,next));var before=state.snapshot();
        assertFalse(state.replace(rules,CHEST,1,0,next));assertEquals(before,state.snapshot());
        state.revision=Long.MAX_VALUE;before=state.snapshot();
        assertFalse(state.replace(rules,CHEST,1,Long.MAX_VALUE,next));assertEquals(before,state.snapshot());
    }
    @Test void snapshotsCannotMutateLiveProgressAndKeepTheirCapturedValues() throws Exception {
        var state=new Jx3SocketState();var rules=Jx3RefiningRules.bundled();
        state.replace(rules,CHEST,0,0,new Jx3SocketState.Progress(6210,22000));var captured=state.snapshot();
        assertThrows(UnsupportedOperationException.class,()->captured.put("revision",100L));
        state.replace(rules,CHEST,0,1,new Jx3SocketState.Progress(6223,43900));
        assertEquals(1L,captured.get("revision"));assertNotEquals(captured,state.snapshot());
    }
    @Test void damagedEntriesAreDroppedIndividuallyAndUnknownFutureIdentitiesArePreserved() {
        var state=new Jx3SocketState();var row=new LinkedHashMap<Integer,Jx3SocketState.Slot>();
        row.put(0,new Jx3SocketState.Slot(new Jx3SocketState.Progress(999999,43900)));
        var broken=new Jx3SocketState.Slot();broken.enchant=6210;broken.quality=-1;row.put(1,broken);
        row.put(4,new Jx3SocketState.Slot(Jx3SocketState.EMPTY));row.put(null,null);
        state.slots.put(3,row);state.slots.put(13,new LinkedHashMap<>());state.slots.put(null,null);state.revision=-1;
        state.sanitize();assertEquals(0,state.revision);assertEquals(1,state.slots.size());assertEquals(1,row.size());
        assertEquals(new Jx3SocketState.Progress(999999,43900),state.progress(CHEST,0));
        assertEquals(Jx3SocketState.EMPTY,state.progress(CHEST,1));
        var legacy=SkillCodec.GSON.fromJson("{}",Jx3SocketState.class);legacy.sanitize();assertTrue(legacy.slots.isEmpty());
    }
    @Test void nonexistentNativeSocketsAndNegativeProgressAreRejectedWithoutDiscardingLegacyZeroQuality() throws Exception {
        var state=new Jx3SocketState();var rules=Jx3RefiningRules.bundled();
        assertThrows(IllegalArgumentException.class,()->state.replace(rules,CHEST,2,0,new Jx3SocketState.Progress(6210,43900)));
        assertThrows(IllegalArgumentException.class,()->state.replace(rules,LEFT_RING,0,0,new Jx3SocketState.Progress(6210,43900)));
        assertThrows(IllegalArgumentException.class,()->state.replace(rules,ARROW,0,0,new Jx3SocketState.Progress(6210,43900)));
        assertThrows(IllegalArgumentException.class,()->new Jx3SocketState.Progress(6210,-1));
        assertThrows(IllegalArgumentException.class,()->new Jx3SocketState.Progress(-1,43900));
        assertDoesNotThrow(()->new Jx3SocketState.Progress(6210,0));
        assertDoesNotThrow(()->new Jx3SocketState.Progress(0,43900));
        assertEquals(0,state.revision);assertTrue(state.slots.isEmpty());
    }
}
