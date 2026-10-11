package com.ultimate_kevin.mirror_moon_engine.rpg.asset;

import java.util.*;

public final class MotionBindings {
    private MotionBindings(){}
    public static Map<String,String> infer(BedrockModel model){
        var result=new LinkedHashMap<String,String>();String[] parts={"head","body","right_arm","left_arm","right_leg","left_leg"};
        for(String part:parts){String key=part.replace("_","");String found="";for(String name:model.bones.keySet()){String n=name.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9]","");if(n.equals(key)||n.endsWith(key)||part.equals("body")&&(n.endsWith("torso")||n.endsWith("chest"))){found=name;break;}}result.put(part,found);}return result;
    }
}
