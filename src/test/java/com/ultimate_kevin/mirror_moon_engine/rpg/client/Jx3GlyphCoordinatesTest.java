package com.ultimate_kevin.mirror_moon_engine.rpg.client;

import com.ultimate_kevin.mirror_moon_engine.rpg.client.font.Jx3GlyphCoordinates;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class Jx3GlyphCoordinatesTest {
    @Test void fullBrightAndDarkLightSurviveSignedShortAtlasOrigins(){
        for(int x:new int[]{0,1,127,128,255})for(int y:new int[]{0,127,128,255})for(int block=0;block<16;block++)for(int sky=0;sky<16;sky++){
            int light=(block*16)|((sky*16)<<16),packed=Jx3GlyphCoordinates.lightAndOrigin(light,x,y);
            int u=(short)packed,v=(short)(packed>>>16);
            assertEquals(x,(u>>8)&255);assertEquals(y,(v>>8)&255);
            assertEquals(block,(u&255)/16);assertEquals(sky,(v&255)/16);
        }
    }
    @Test void allAtlasSizedGlyphsCarryExactExtentAndEndpointInFloatAttributes(){
        for(int size=1;size<=256;size++)for(boolean far:new boolean[]{false,true}){
            float value=Jx3GlyphCoordinates.endpoint(size,far);int packed=(int)value;
            assertEquals(packed,value);assertEquals(size,packed>>1);assertEquals(far?1:0,packed&1);
        }
    }
    @Test void invalidAtlasCoordinatesCannotOverwriteLightBits(){
        assertThrows(IllegalArgumentException.class,()->Jx3GlyphCoordinates.lightAndOrigin(0,-1,0));
        assertThrows(IllegalArgumentException.class,()->Jx3GlyphCoordinates.lightAndOrigin(0,0,256));
        assertThrows(IllegalArgumentException.class,()->Jx3GlyphCoordinates.endpoint(0,false));
        assertThrows(IllegalArgumentException.class,()->Jx3GlyphCoordinates.endpoint(257,true));
    }
}
