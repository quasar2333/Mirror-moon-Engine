package com.ultimate_kevin.mirror_moon_engine.rpg;

import com.ultimate_kevin.mirror_moon_engine.rpg.model.Jx3BankExpansion;
import com.ultimate_kevin.mirror_moon_engine.rpg.model.RpgRules;
import com.ultimate_kevin.mirror_moon_engine.rpg.model.SkillCodec;
import com.ultimate_kevin.mirror_moon_engine.rpg.runtime.PlayerProgress;
import net.minecraft.nbt.CompoundTag;
import org.junit.jupiter.api.Test;
import java.nio.charset.Charset;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.UUID;
import static org.junit.jupiter.api.Assertions.*;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

class Jx3BankExpansionTest {
    @Test void pricesMatchTheCurrentOriginalItemConstantInCopper() throws Exception {
        String source=System.getenv("JX3_MATERIAL_RESOURCES");assumeTrue(source!=null);
        var lines=Files.readAllLines(Path.of(source,"settings","GameWorldConstList.ini"),Charset.forName("GB18030"));
        boolean item=false;String value=null;
        for(String line:lines){if(line.startsWith("["))item=line.trim().equals("[ITEM]");if(item&&line.startsWith("BankPackagePrice="))value=line.substring(line.indexOf('=')+1).trim();}
        assertNotNull(value);var prices=value.split(";",2)[0].split(",");assertEquals(Jx3BankExpansion.MAX_PACKAGES,prices.length);
        for(int index=0;index<prices.length;index++)assertEquals(Long.parseLong(prices[index].trim()),Jx3BankExpansion.nextPrice(index));
    }
    @Test void alreadyFullyExpandedAndInvalidCountsCannotQuoteAnotherPurchase(){
        assertThrows(IllegalArgumentException.class,()->Jx3BankExpansion.nextPrice(-1));
        assertThrows(IllegalArgumentException.class,()->Jx3BankExpansion.nextPrice(5));
    }
    @Test void purchasedCountAndMoneySurviveTheSameCharacterRecord(){
        var data=new PlayerProgress();var id=UUID.randomUUID();var rules=new RpgRules();var character=data.character(id,rules);
        character.copper=450000;character.bankPackages=5;
        var restored=PlayerProgress.load(data.save(new CompoundTag())).character(id,rules);
        assertEquals(450000,restored.copper);assertEquals(5,restored.bankPackages);
    }
    @Test void oldSavesStartUnexpandedAndMalformedCountsStayWithinFive(){
        var id=UUID.randomUUID();var character=new PlayerProgress.Character();var json=SkillCodec.GSON.toJsonTree(character).getAsJsonObject();
        json.remove("bankPackages");var root=new CompoundTag();root.putString(id.toString(),json.toString());
        assertEquals(0,PlayerProgress.load(root).character(id,new RpgRules()).bankPackages);
        json.addProperty("bankPackages",999);root.putString(id.toString(),json.toString());
        assertEquals(5,PlayerProgress.load(root).character(id,new RpgRules()).bankPackages);
        json.addProperty("bankPackages",-4);root.putString(id.toString(),json.toString());
        assertEquals(0,PlayerProgress.load(root).character(id,new RpgRules()).bankPackages);
    }
}
