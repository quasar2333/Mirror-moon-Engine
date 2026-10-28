package com.ultimate_kevin.mirror_moon_engine.rpg.client;

import com.ultimate_kevin.mirror_moon_engine.rpg.model.*;
import java.util.*;

/** Client display quote from the same immutable original tables as the server. */
final class Jx3TalentPrices {
    private Jx3TalentPrices() {}
    static long change(List<String> ids){
        var before=new LinkedHashMap<String,String>();var values=RpgClient.state.getAsJsonObject("talentSelections");
        if(values!=null)values.entrySet().forEach(e->before.put(e.getKey(),e.getValue().getAsString()));
        var chosen=ids.stream().map(RpgClient.LIBRARY::get).toList();
        try{return NativeTalentCosts.quoteChosen(RpgClient.LIBRARY.get(Jx3KungfuBars.currentId()),before,chosen,RpgClient.LIBRARY,Jx3TalentRules.bundled());}
        catch(java.io.IOException invalid){throw new IllegalStateException("内置奇穴费用规则无法读取",invalid);}
    }
    static long total(List<String> ids){
        long learning=0;for(String id:ids){var skill=RpgClient.LIBRARY.get(id);
            if(skill==null)throw new IllegalArgumentException("奇穴定义已改变，请重新打开");
            if(SkillBookScreen.rank(skill)==0)learning+=skill.growth.costFor(1);
        }
        return Math.addExact(learning,change(ids));
    }
}
