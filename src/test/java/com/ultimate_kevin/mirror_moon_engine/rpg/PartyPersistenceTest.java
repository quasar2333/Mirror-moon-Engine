package com.ultimate_kevin.mirror_moon_engine.rpg;

import com.ultimate_kevin.mirror_moon_engine.rpg.runtime.RpgParties;
import net.minecraft.nbt.*;
import org.junit.jupiter.api.Test;
import java.util.UUID;
import static org.junit.jupiter.api.Assertions.*;

class PartyPersistenceTest {
    private static CompoundTag member(UUID id,String name,int slot){var m=new CompoundTag();m.putUUID("Id",id);m.putString("Name",name);m.putInt("Slot",slot);return m;}
    private static CompoundTag party(String id,boolean raid){
        var leader=UUID.randomUUID();var p=new CompoundTag();p.putString("Id",id);p.putUUID("Leader",leader);p.putBoolean("Raid",raid);p.putLong("Revision",73);
        var members=new ListTag();members.add(member(leader,"Leader",0));members.add(member(UUID.randomUUID(),"Member",raid?24:4));p.put("Members",members);return p;
    }
    private static CompoundTag root(CompoundTag... parties){var root=new CompoundTag();root.putInt("Version",1);var list=new ListTag();for(var p:parties)list.add(p);root.put("Parties",list);return root;}
    private static ListTag saved(CompoundTag source){return RpgParties.load(source).save(new CompoundTag()).getList("Parties",Tag.TAG_COMPOUND);}
    @Test void roundTripPreservesOfflineUuidsLeaderRevisionAndSparseRaidSlots(){
        var original=party("mme_012345abcdef",true);assertEquals(original,saved(root(original)).getCompound(0));
    }
    @Test void corruptPartyDoesNotPartiallyReserveIdentitiesForFollowingValidParty(){
        var valid=party("mme_012345abcdef",false);var invalid=valid.copy();invalid.putString("Id","mme_abcdef012345");invalid.getList("Members",Tag.TAG_COMPOUND).getCompound(1).putInt("Slot",0);
        assertEquals(1,saved(root(invalid,valid)).size());assertEquals(valid,saved(root(invalid,valid)).getCompound(0));
    }
    @Test void rejectsDuplicateUuidAccountLeaderAndSlotCollisions(){
        for(int error=0;error<5;error++){
            var p=party("mme_012345abcdef",false);var members=p.getList("Members",Tag.TAG_COMPOUND);var other=members.getCompound(1);
            switch(error){case 0->other.putUUID("Id",p.getUUID("Leader"));case 1->other.putString("Name","Leader");case 2->other.putInt("Slot",0);case 3->p.putUUID("Leader",UUID.randomUUID());case 4->other.putInt("Slot",5);}
            assertTrue(saved(root(p)).isEmpty(),"Corrupt roster accepted: "+error);
        }
    }
    @Test void rejectsCrossPartyIdentityOrAccountReuseAndUnknownSaveVersion(){
        var first=party("mme_012345abcdef",true);var second=party("mme_abcdef012345",true);
        assertEquals(1,saved(root(first,second)).size());
        var source=root(first);source.putInt("Version",2);assertTrue(saved(source).isEmpty());
    }
}
