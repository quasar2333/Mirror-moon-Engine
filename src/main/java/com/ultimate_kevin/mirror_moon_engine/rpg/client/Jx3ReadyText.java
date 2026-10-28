package com.ultimate_kevin.mirror_moon_engine.rpg.client;

import com.ultimate_kevin.mirror_moon_engine.rpg.model.Jx3AttributeText;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;

/** Literal text runs in STR_RAID_MSG_READY_CONFIRM; substitute the player name after parsing markup. */
final class Jx3ReadyText {
    private static final Pattern RUN=Pattern.compile("<text>text=\"((?:\\\\.|[^\"\\\\])*)\"\\s*(?:font=([0-9]{1,4})\\s*)?</text>",Pattern.DOTALL);
    private Jx3ReadyText() {}
    static List<Jx3AttributeText.Fragment> format(String source,String name){
        if(source.length()>8192)throw new IllegalArgumentException("Oversized ready-confirm template");
        var result=new ArrayList<Jx3AttributeText.Fragment>();var matcher=RUN.matcher(source);int end=0;
        while(matcher.find()){
            if(!source.substring(end,matcher.start()).isBlank()||result.size()>=32)throw new IllegalArgumentException("Unsupported ready-confirm markup");
            String body=matcher.group(1).replace("\\n","\n").replace("\\\"","\"").replace("{D0}",name);
            result.add(new Jx3AttributeText.Fragment(body,matcher.group(2)==null?18:Integer.parseInt(matcher.group(2))));end=matcher.end();
        }
        if(result.isEmpty()||!source.substring(end).isBlank())throw new IllegalArgumentException("Missing ready-confirm template");
        return List.copyOf(result);
    }
}
