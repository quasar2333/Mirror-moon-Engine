package com.ultimate_kevin.mirror_moon_engine.rpg.client;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class Jx3NpcPortraitTest {
    @Test void knownSpeciesUseTheirOriginalDistinctFrames() {
        var species=Jx3NpcPortrait.Species.values();
        int[] frames={47,50,52,54,67,69,60,65,47,47,64};
        for(int i=0;i<species.length;i++)assertEquals(frames[i],Jx3NpcPortrait.frame(species[i],false),species[i].name());
    }

    @Test void hostilityOnlyReplacesTheSharedHumanoidFrame() {
        for(var species:Jx3NpcPortrait.Species.values()){
            int normal=Jx3NpcPortrait.frame(species,false);
            assertEquals(normal==47?57:normal,Jx3NpcPortrait.frame(species,true),species.name());
        }
    }

    @Test void unknownSpeciesDoesNotInheritTheMissingNpcOrHumanPortrait() {
        assertEquals(64,Jx3NpcPortrait.frame(Jx3NpcPortrait.Species.UNKNOWN,false));
        assertEquals(64,Jx3NpcPortrait.frame(Jx3NpcPortrait.Species.UNKNOWN,true));
    }
}
