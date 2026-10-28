package com.ultimate_kevin.mirror_moon_engine.rpg;

import com.ultimate_kevin.mirror_moon_engine.rpg.model.Jx3MenuButtons;
import io.netty.buffer.Unpooled;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.protocol.game.ServerboundContainerButtonClickPacket;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class Jx3MenuButtonsTest {
    @Test void everyGroupAndPurchaseSurvivesActualVanillaPacketEncoding() {
        for(int start:new int[]{Jx3MenuButtons.BAG_GROUP,Jx3MenuButtons.BANK_GROUP,Jx3MenuButtons.BANK_BUY}) {
            int count=start==Jx3MenuButtons.BANK_BUY?5:6;
            for(int index=0;index<count;index++) {
                var buffer=new FriendlyByteBuf(Unpooled.buffer());
                try {
                    new ServerboundContainerButtonClickPacket(42,start+index).write(buffer);
                    var decoded=new ServerboundContainerButtonClickPacket(buffer);
                    assertEquals(42,decoded.getContainerId());assertEquals(start+index,decoded.getButtonId());
                }finally{buffer.release();}
            }
        }
    }
}
