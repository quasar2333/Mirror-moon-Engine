package com.ultimate_kevin.mirror_moon_engine.rpg.asset;

import com.google.gson.*;
import java.util.*;

/** Edits real Bedrock keyframes; committing produces a new immutable, content addressed asset. */
public final class AnimationDocument {
    private final JsonObject root;
    public final AssetBundle source;
    private BedrockModel cached;private String cachedJson;
    public AnimationDocument(AssetBundle source){this.source=source;root=source.animation().isBlank()?new JsonObject():JsonParser.parseString(source.animation()).getAsJsonObject();if(!root.has("animations"))root.add("animations",new JsonObject());}
    /** Start a fresh clip without changing the rig or any of its existing animations. */
    public static AssetBundle playerTemplate(AssetBundle rig){
        for(String part:List.of("head","body","right_arm","left_arm","right_leg","left_leg"))if(!rig.model().bones.containsKey(part))throw new IllegalArgumentException("玩家模板缺少骨骼："+part);
        var document=new AnimationDocument(AssetBundle.create("玩家骨架模板",rig.geometry(),"",rig.texture()));
        document.createClip("animation.custom.player",1);
        return document.commit();
    }
    public String json(){return root.toString();}
    public void restore(String json){root.getAsJsonObject("animations").entrySet().clear();var parsed=JsonParser.parseString(json).getAsJsonObject();parsed.getAsJsonObject("animations").entrySet().forEach(e->root.getAsJsonObject("animations").add(e.getKey(),e.getValue().deepCopy()));}
    public List<String> clips(){return new ArrayList<>(root.getAsJsonObject("animations").keySet());}
    public void createClip(String name,double seconds){if(clips().contains(name)||!Double.isFinite(seconds)||seconds<.05||seconds>60||clips().size()>=64||name.isBlank()||name.length()>96)throw new IllegalArgumentException("动画名称无效或数量超限");var clip=new JsonObject();clip.addProperty("animation_length",seconds);clip.addProperty("loop",false);clip.add("bones",new JsonObject());root.getAsJsonObject("animations").add(name,clip);}
    public void duration(String clip,double length){if(!Double.isFinite(length)||length<.05||length>60)throw new IllegalArgumentException("动画长度为 0.05–60 秒");animation(clip).addProperty("animation_length",length);}
    public void loop(String clip,boolean loop){animation(clip).addProperty("loop",loop);}
    public List<Float> times(String clip,String bone,String channel){return model().animations.get(clip).bones().containsKey(bone)?track(model().animations.get(clip).bones().get(bone),channel).frames().stream().map(BedrockModel.Frame::time).toList():List.of();}
    public BedrockModel.Vec sample(String clip,String bone,String channel,float time){var a=model().animations.get(clip);var tr=a==null?null:a.bones().get(bone);return tr==null?(channel.equals("scale")?BedrockModel.Vec.ONE:BedrockModel.Vec.ZERO):track(tr,channel).sample(time);}
    private static BedrockModel.Channel track(BedrockModel.BoneAnimation a,String channel){return switch(channel){case "position"->a.position();case "scale"->a.scale();default->a.rotation();};}
    private JsonObject animation(String name){var a=root.getAsJsonObject("animations").getAsJsonObject(name);if(a==null)throw new IllegalArgumentException("动画不存在");if(!a.has("bones"))a.add("bones",new JsonObject());return a;}
    private JsonObject channel(String clip,String bone,String channel){
        if(!source.model().bones.containsKey(bone)||!Set.of("position","rotation","scale").contains(channel))throw new IllegalArgumentException("骨骼或通道无效");
        var bones=animation(clip).getAsJsonObject("bones");if(!bones.has(bone))bones.add(bone,new JsonObject());var b=bones.getAsJsonObject(bone);var data=b.get(channel);
        if(data==null)b.add(channel,new JsonObject());else if(!data.isJsonObject()){var keys=new JsonObject();keys.add("0.0",data);b.add(channel,keys);}return b.getAsJsonObject(channel);
    }
    public void set(String clip,String bone,String channel,float time,BedrockModel.Vec value,String interpolation){
        if(!Float.isFinite(time)||time<0||time>60||!Set.of("linear","catmullrom","step").contains(interpolation))throw new IllegalArgumentException("关键帧时间或插值无效");
        float limit=channel.equals("scale")?64:channel.equals("rotation")?36000:4096;
        if(!Float.isFinite(value.x())||!Float.isFinite(value.y())||!Float.isFinite(value.z())||Math.abs(value.x())>limit||Math.abs(value.y())>limit||Math.abs(value.z())>limit)throw new IllegalArgumentException("关键帧坐标超出限制");
        String before=json();var tr=channel(clip,bone,channel);String key=key(time);tr.entrySet().removeIf(e->Math.abs(Float.parseFloat(e.getKey())-time)<.0005f);
        var frame=new JsonObject();var v=new JsonArray();v.add(value.x());v.add(value.y());v.add(value.z());frame.add("post",v);frame.addProperty("lerp_mode",interpolation);tr.add(key,frame);
        try{model();}catch(RuntimeException ex){restore(before);throw ex;}
    }
    public void remove(String clip,String bone,String channel,float time){var tr=channel(clip,bone,channel);tr.entrySet().removeIf(e->Math.abs(Float.parseFloat(e.getKey())-time)<.0005f);}
    public void move(String clip,String bone,String channel,float from,float to){
        if(!Float.isFinite(to)||to<0||to>60)throw new IllegalArgumentException("关键帧时间应为 0–60 秒");
        var tr=channel(clip,bone,channel);var found=tr.entrySet().stream().filter(e->Math.abs(Float.parseFloat(e.getKey())-from)<.0005f).findFirst().orElse(null);if(found==null)return;
        var data=found.getValue().deepCopy();tr.remove(found.getKey());tr.entrySet().removeIf(e->Math.abs(Float.parseFloat(e.getKey())-to)<.0005f);tr.add(key(to),data);
    }
    private static String key(float time){return String.format(Locale.ROOT,"%.3f",time);}
    public BedrockModel model(){String data=json();if(cached==null||!data.equals(cachedJson)){cached=BedrockModel.parse(source.geometry(),data);cachedJson=data;}return cached;}
    public AssetBundle commit(){return AssetBundle.create(source.name(),source.geometry(),json(),source.texture());}
}
