package com.ultimate_kevin.mirror_moon_engine.rpg;

import com.ultimate_kevin.mirror_moon_engine.rpg.model.*;
import com.ultimate_kevin.mirror_moon_engine.rpg.network.*;
import io.netty.buffer.Unpooled;
import net.minecraft.network.FriendlyByteBuf;
import org.junit.jupiter.api.Test;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;

class TalentPlanChangeCodecTest {
    @Test void confirmationRoundTripPreservesBothSnapshotsFeesAndVersionGuards(){
        var value=new TalentPlanChange(UUID.randomUUID(),"test:heart",1,5,TalentRecommendation.fingerprint(Map.of("pool","test:a")),
                TalentRecommendation.fingerprint(Map.of("pool","test:b")),300,Map.of("test:heart",7,"test:a",2,"test:b",3),true);
        var b=new FriendlyByteBuf(Unpooled.buffer());
        try{TalentPlanChangeCodec.write(b,value);assertEquals(value,TalentPlanChangeCodec.read(b));assertEquals(0,b.readableBytes());}finally{b.release();}
    }
    @Test void emptyLegacyHeartAndEmptyTargetDoNotRequireAnInventedSkillId(){
        var value=new TalentPlanChange(UUID.randomUUID(),"",2,3,TalentRecommendation.fingerprint(Map.of()),TalentRecommendation.fingerprint(Map.of()),0,Map.of(),false);
        var b=new FriendlyByteBuf(Unpooled.buffer());
        try{TalentPlanChangeCodec.write(b,value);assertEquals(value,TalentPlanChangeCodec.read(b));}finally{b.release();}
    }
    @Test void boundedWireRejectsExcessiveCollectionsAndDuplicateVersions(){
        for(int size:new int[]{-1,258,2}){
            var b=new FriendlyByteBuf(Unpooled.buffer());
            try{
                b.writeUUID(UUID.randomUUID());b.writeUtf("test:heart");b.writeVarInt(1);b.writeVarInt(2);
                b.writeUtf(TalentRecommendation.fingerprint(Map.of()));b.writeUtf(TalentRecommendation.fingerprint(Map.of()));b.writeVarLong(300);b.writeBoolean(true);b.writeVarInt(size);
                if(size==2){b.writeUtf("test:a");b.writeVarInt(1);b.writeUtf("test:a");b.writeVarInt(2);}
                assertThrows(IllegalArgumentException.class,()->TalentPlanChangeCodec.read(b));
            }finally{b.release();}
        }
    }
    @Test void previewRejectsInvalidHeartOrNumberBeforeLookingUpAnyCharacter(){
        assertThrows(IllegalArgumentException.class,()->new RpgNetwork.TalentPlanPreview(UUID.randomUUID(),"../heart",1));
        assertThrows(IllegalArgumentException.class,()->new RpgNetwork.TalentPlanPreview(UUID.randomUUID(),"test:heart",6));
    }
}
