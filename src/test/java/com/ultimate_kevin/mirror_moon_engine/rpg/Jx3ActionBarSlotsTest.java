package com.ultimate_kevin.mirror_moon_engine.rpg;

import com.ultimate_kevin.mirror_moon_engine.rpg.model.Jx3ActionBarSlots;
import java.util.List;
import java.util.stream.IntStream;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class Jx3ActionBarSlotsTest {
    @Test void oldSixteenSlotsKeepTheirSavedIdsAndNewPagesStartEmpty() {
        var old = IntStream.range(0,16).mapToObj(i -> "mirror_moon_engine:test_"+i).toList();
        var migrated = Jx3ActionBarSlots.upgrade(old);
        assertEquals(old,migrated.subList(0,16));
        assertEquals(128,migrated.size());
        assertTrue(migrated.subList(16,128).stream().allMatch(String::isEmpty));
        migrated.set(127,"mirror_moon_engine:last");
        assertEquals(migrated,Jx3ActionBarSlots.upgrade(migrated));
    }
    @Test void oldEightSlotMigrationRetainsExistingSecondaryDefaults() {
        var migrated=Jx3ActionBarSlots.upgrade(java.util.Collections.nCopies(8,""));
        assertEquals("mirror_moon_engine:healing_dance",migrated.get(8));
        assertEquals("mirror_moon_engine:last_stand",migrated.get(13));
        assertEquals("",migrated.get(14));
    }
    @Test void pageWrapAndIndependentBarsNeverShareStorage() {
        assertEquals(5,Jx3ActionBarSlots.page(1,-1));
        assertEquals(1,Jx3ActionBarSlots.page(5,1));
        assertEquals(79,Jx3ActionBarSlots.main(5,15));
        assertEquals(80,Jx3ActionBarSlots.SECONDARY);
        assertEquals(96,Jx3ActionBarSlots.CUSTOM_ONE);
        assertEquals(112,Jx3ActionBarSlots.CUSTOM_TWO);
        assertEquals(-1,Jx3ActionBarSlots.main(6,0));
        assertThrows(IllegalArgumentException.class,()->Jx3ActionBarSlots.upgrade(List.of("invalid")));
    }
}
