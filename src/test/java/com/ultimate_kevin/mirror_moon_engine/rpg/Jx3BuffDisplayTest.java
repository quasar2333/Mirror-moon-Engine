package com.ultimate_kevin.mirror_moon_engine.rpg;

import com.google.gson.JsonParser;
import com.ultimate_kevin.mirror_moon_engine.rpg.model.Jx3BuffDisplay;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class Jx3BuffDisplayTest {
    @Test void originalTimeChangesUnitAndFontAtMinuteAndHourBoundaries(){
        assertEquals(new Jx3BuffDisplay.Time("0''",166),Jx3BuffDisplay.time(1,false));
        assertEquals(new Jx3BuffDisplay.Time("59''",166),Jx3BuffDisplay.time(1199,false));
        assertEquals(new Jx3BuffDisplay.Time("1'",163),Jx3BuffDisplay.time(1200,false));
        assertEquals(new Jx3BuffDisplay.Time("2'",163),Jx3BuffDisplay.time(1220,false));
        assertEquals(new Jx3BuffDisplay.Time("1",162),Jx3BuffDisplay.time(72000,false));
        assertEquals(new Jx3BuffDisplay.Time("2",162),Jx3BuffDisplay.time(72020,false));
    }
    @Test void persistentAndExpiredHaveNoInventedCountdownLabel(){
        assertEquals("",Jx3BuffDisplay.time(0,true).text());assertEquals("",Jx3BuffDisplay.time(0,false).text());
    }
    @Test void splitListsKeepServerOrderAndRespectExplicitNativePolarity(){
        var array=JsonParser.parseString("[{type:'SHIELD',key:'a',remaining:30},{type:'BUFF',key:'native',negative:true,remaining:50},{type:'DOT',key:'dot',remaining:40},{type:'BUFF',key:'permanent',remaining:0,persistent:true},{type:'STUN',key:'expired',remaining:2}]").getAsJsonArray();
        assertEquals(java.util.List.of("a","permanent"),Jx3BuffDisplay.select(array,false,3).stream().map(v->v.get("key").getAsString()).toList());
        assertEquals(java.util.List.of("native","dot"),Jx3BuffDisplay.select(array,true,3).stream().map(v->v.get("key").getAsString()).toList());
    }
    @Test void rowsKeepIconSizeAndLeaveSpaceForCountdown(){
        assertEquals(18.5,Jx3BuffDisplay.x(1,true,16));assertEquals(21,Jx3BuffDisplay.x(1,false,16));
        assertEquals(0,Jx3BuffDisplay.x(16,true,16));assertEquals(27.5,Jx3BuffDisplay.y(16,true,16));assertEquals(30,Jx3BuffDisplay.y(16,false,16));
        assertEquals(79,Jx3BuffDisplay.height(17,false,16,19));
    }
    @Test void narrowScreenWrapsInsteadOfShrinkingOrLosingStatuses(){
        assertEquals(16,Jx3BuffDisplay.columns(500,false));assertEquals(11,Jx3BuffDisplay.columns(233,false));
        assertEquals(230,Jx3BuffDisplay.width(false,11));assertEquals(1,Jx3BuffDisplay.columns(10,false));
        assertEquals(0,Jx3BuffDisplay.x(11,false,11));assertEquals(30,Jx3BuffDisplay.y(11,false,11));
    }
}
