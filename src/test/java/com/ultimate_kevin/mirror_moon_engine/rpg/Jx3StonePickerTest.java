package com.ultimate_kevin.mirror_moon_engine.rpg;

import com.ultimate_kevin.mirror_moon_engine.rpg.model.Jx3StonePicker;
import java.util.List;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class Jx3StonePickerTest {
    @Test void ownedRowsUseNativeBindingThenIdentityOrderBeforeMissingExamples(){
        var rows=Jx3StonePicker.entries(List.of(new Jx3StonePicker.Source(0,24423,false,3,0),new Jx3StonePicker.Source(1,24447,true,1,0),new Jx3StonePicker.Source(2,24442,true,2,0)));
        assertEquals(List.of(2,1,0),rows.subList(0,3).stream().map(Jx3StonePicker.Entry::address).toList());
        assertTrue(rows.subList(3,rows.size()).stream().allMatch(row->row.address()==-1&&!row.enabled()));
        assertEquals(1,rows.stream().filter(row->row.id()==24423).count());
    }
    @Test void separateSourceStacksRemainSeparateAndOnlyFullyReservedRowsAreDisabled(){
        var rows=Jx3StonePicker.entries(List.of(new Jx3StonePicker.Source(10,24423,false,2,2),new Jx3StonePicker.Source(11,24423,false,3,2)));
        assertEquals(2,rows.stream().filter(row->row.id()==24423).count());
        assertFalse(rows.get(0).enabled());assertTrue(rows.get(1).enabled());
        assertEquals(9,rows.size());
    }
    @Test void emptyOwnedBagStillShowsAllEightDisabledOriginalLevelExamples(){
        var rows=Jx3StonePicker.entries(List.of());assertEquals(8,rows.size());
        assertEquals(Jx3StonePicker.EXAMPLES,rows.stream().map(Jx3StonePicker.Entry::id).toList());assertTrue(rows.stream().noneMatch(Jx3StonePicker.Entry::enabled));
    }
    @Test void duplicateBagAddressCannotExposeTwoSelectableCopiesOfOneSource(){
        var row=new Jx3StonePicker.Source(0,24423,false,1,0);
        assertThrows(IllegalArgumentException.class,()->Jx3StonePicker.entries(List.of(row,row)));
    }
}
