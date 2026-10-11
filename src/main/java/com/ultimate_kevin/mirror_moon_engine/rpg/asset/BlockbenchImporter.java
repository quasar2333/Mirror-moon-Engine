package com.ultimate_kevin.mirror_moon_engine.rpg.asset;

import com.google.gson.*;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.*;

/** Converts single-texture cube bbmodel projects using Blockbench's Bedrock coordinate convention. */
public final class BlockbenchImporter {
    private final JsonObject project;
    private final Map<String,JsonObject> elements=new LinkedHashMap<>(),groups=new LinkedHashMap<>();
    private final Map<String,String> boneNames=new LinkedHashMap<>();
    private final Set<String> usedElements=new HashSet<>(),usedNames=new HashSet<>();
    private final JsonArray bones=new JsonArray();
    private BlockbenchImporter(String json){project=BedrockModel.json(json,3*1024*1024);if(project.has("elements"))for(var e:project.getAsJsonArray("elements")){var item=e.getAsJsonObject();if(elements.put(item.get("uuid").getAsString(),item)!=null)throw bad("元素编号重复");}if(elements.size()>1024)throw bad("最多 1024 个立方体");if(project.has("groups"))for(var e:project.getAsJsonArray("groups")){var item=e.getAsJsonObject();groups.put(item.get("uuid").getAsString(),item);}}
    public static AssetBundle read(String display,byte[] bytes)throws IOException{try{return new BlockbenchImporter(new String(bytes,StandardCharsets.UTF_8)).convert(display);}catch(RuntimeException ex){throw new IOException("Blockbench 导入失败："+ex.getMessage(),ex);}}
    private AssetBundle convert(String display){
        var textures=project.getAsJsonArray("textures");if(textures==null||textures.size()!=1)throw bad("请使用一张 PNG 贴图的立方体模型");var texture=textures.get(0).getAsJsonObject();String source=texture.has("source")?texture.get("source").getAsString():"";
        if(!source.startsWith("data:image/png;base64,"))throw bad("请在 Blockbench 中保存并内嵌 PNG 贴图");byte[] png=Base64.getDecoder().decode(source.substring(source.indexOf(',')+1));
        JsonArray outliner=project.getAsJsonArray("outliner");if(outliner==null)throw bad("缺少骨骼层级");for(var node:outliner){if(node.isJsonObject())group(node.getAsJsonObject(),"",0);else if(groups.containsKey(node.getAsString()))group(groups.get(node.getAsString()),"",0);}
        var loose=new JsonArray();for(var e:elements.entrySet())if(!usedElements.contains(e.getKey()))loose.add(cube(e.getValue()));if(!loose.isEmpty()){var b=new JsonObject();b.addProperty("name","__ungrouped");b.add("pivot",array(0,0,0));b.add("cubes",loose);bones.add(b);}
        var resolution=project.getAsJsonObject("resolution");int width=resolution==null?64:resolution.get("width").getAsInt(),height=resolution==null?64:resolution.get("height").getAsInt();
        var description=new JsonObject();description.addProperty("identifier","geometry.mirror_moon.imported");description.addProperty("mirror_moon:source_format","blockbench");description.addProperty("texture_width",width);description.addProperty("texture_height",height);var geo=new JsonObject();geo.add("description",description);geo.add("bones",bones);var geometries=new JsonArray();geometries.add(geo);var geometry=new JsonObject();geometry.addProperty("format_version","1.12.0");geometry.add("minecraft:geometry",geometries);
        var animationRoot=new JsonObject();animationRoot.addProperty("format_version","1.8.0");var animations=new JsonObject();animationRoot.add("animations",animations);
        if(project.has("animations"))for(var e:project.getAsJsonArray("animations")){
            var a=e.getAsJsonObject();String name=a.get("name").getAsString();if(animations.has(name))throw bad("动画名称重复");var clip=new JsonObject();clip.addProperty("animation_length",Math.max(.05,a.has("length")?a.get("length").getAsDouble():1));clip.addProperty("loop",a.has("loop")&&a.get("loop").getAsString().equals("loop"));var tracks=new JsonObject();clip.add("bones",tracks);
            if(a.has("animators"))for(var trackEntry:a.getAsJsonObject("animators").entrySet()){
                if(trackEntry.getKey().equals("effects")){var events=trackEntry.getValue().getAsJsonObject().getAsJsonArray("keyframes");if(events!=null&&!events.isEmpty())throw bad("请将声音和特效事件添加到技能时间轴");continue;}String bone=boneNames.get(trackEntry.getKey());if(bone==null)throw bad("动画引用了缺失的骨骼");var tr=new JsonObject();var track=trackEntry.getValue().getAsJsonObject();
                if(track.has("keyframes"))for(var frame:track.getAsJsonArray("keyframes")){
                    var f=frame.getAsJsonObject();String channel=f.get("channel").getAsString();if(!Set.of("rotation","position","scale").contains(channel))throw bad("请在技能时间轴添加非骨骼事件");if(!tr.has(channel))tr.add(channel,new JsonObject());var values=f.getAsJsonArray("data_points");if(values==null||values.isEmpty()||values.size()>2)throw bad("关键帧需要一至两个数值点");var key=new JsonObject();key.add("pre",point(values.get(0).getAsJsonObject(),channel));key.add("post",point(values.get(values.size()-1).getAsJsonObject(),channel));String mode=f.has("interpolation")?f.get("interpolation").getAsString():"linear";if(!Set.of("linear","catmullrom","step").contains(mode))throw bad("请烘焙 Bezier 关键帧后导入");key.addProperty("lerp_mode",mode);tr.getAsJsonObject(channel).add(f.get("time").getAsString(),key);
                }tracks.add(bone,tr);
            }if(!a.has("length")||a.get("length").getAsDouble()<=0){double last=.05;for(var tr:tracks.entrySet())for(var ch:tr.getValue().getAsJsonObject().entrySet())for(String t:ch.getValue().getAsJsonObject().keySet())last=Math.max(last,Double.parseDouble(t));clip.addProperty("animation_length",last);}animations.add(name,clip);
        }
        return AssetBundle.create(display,geometry.toString(),animationRoot.toString(),png);
    }
    private void group(JsonObject node,String parent,int depth){
        if(depth>32||bones.size()>=128)throw bad("骨骼层级或数量超出限制");String uuid=node.get("uuid").getAsString();JsonObject meta=node.has("name")?node:groups.get(uuid);if(meta==null)throw bad("骨骼信息缺失");String name=meta.get("name").getAsString();if(!usedNames.add(name)){name+="_"+uuid.substring(0,8);if(!usedNames.add(name))throw bad("骨骼编号重复");}if(boneNames.put(uuid,name)!=null)throw bad("骨骼层级重复");var b=new JsonObject();b.addProperty("name",name);if(!parent.isEmpty())b.addProperty("parent",parent);b.add("pivot",flip(vec(meta,"origin",0),true,false));b.add("rotation",flip(vec(meta,"rotation",0),true,true));var cubes=new JsonArray();b.add("cubes",cubes);bones.add(b);
        if(node.has("children"))for(var child:node.getAsJsonArray("children")){if(child.isJsonObject())group(child.getAsJsonObject(),name,depth+1);else{String id=child.getAsString();if(groups.containsKey(id)){group(groups.get(id),name,depth+1);continue;}var element=elements.get(id);if(element==null)throw bad("元素不存在");if(!usedElements.add(id))throw bad("一个元素绑定到多个骨骼");cubes.add(cube(element));}}
    }
    private JsonObject cube(JsonObject element){
        if(element.has("type")&&!element.get("type").getAsString().equals("cube"))throw bad("当前支持立方体；请先将网格转换为立方体");float[] from=vec(element,"from",0),to=vec(element,"to",0),origin=vec(element,"origin",0);var c=new JsonObject();c.add("origin",array(-to[0],from[1],from[2]));c.add("size",array(to[0]-from[0],to[1]-from[1],to[2]-from[2]));c.add("pivot",flip(origin,true,false));c.add("rotation",flip(vec(element,"rotation",0),true,true));if(element.has("inflate"))c.add("inflate",element.get("inflate"));c.addProperty("mirror",element.has("mirror_uv")&&element.get("mirror_uv").getAsBoolean());
        boolean box=element.has("box_uv")?element.get("box_uv").getAsBoolean():project.has("box_uv")&&project.get("box_uv").getAsBoolean();
        if(box)c.add("uv",element.has("uv_offset")?element.get("uv_offset"):array(0,0));
        else {var faces=new JsonObject();if(element.has("faces"))for(var e:element.getAsJsonObject("faces").entrySet()){var f=e.getValue().getAsJsonObject();if(!f.has("texture")||f.get("texture").isJsonNull())continue;if(f.has("rotation")&&f.get("rotation").getAsInt()!=0)throw bad("请烘焙面 UV 旋转后导入");var uv=f.getAsJsonArray("uv");if(uv==null||uv.size()!=4)throw bad("面 UV 无效");var face=new JsonObject();boolean vertical=e.getKey().equals("up")||e.getKey().equals("down");face.add("uv",array(uv.get(vertical?2:0).getAsFloat(),uv.get(vertical?3:1).getAsFloat()));float direction=vertical?-1:1;face.add("uv_size",array((uv.get(2).getAsFloat()-uv.get(0).getAsFloat())*direction,(uv.get(3).getAsFloat()-uv.get(1).getAsFloat())*direction));faces.add(e.getKey(),face);}c.add("uv",faces);}return c;
    }
    private static JsonArray point(JsonObject p,String channel){float fallback=channel.equals("scale")?1:0;float[] v={scalar(p,"x",fallback),scalar(p,"y",fallback),scalar(p,"z",fallback)};return flip(v,!channel.equals("scale"),channel.equals("rotation"));}
    private static float scalar(JsonObject p,String key,float fallback){if(!p.has(key))return fallback;try{float n=Float.parseFloat(p.get(key).getAsString());if(!Float.isFinite(n))throw bad("数值无效");return n;}catch(NumberFormatException ex){throw bad("请先将 Molang 表达式烘焙为数值关键帧");}}
    private static float[] vec(JsonObject o,String key,float fallback){if(!o.has(key))return new float[]{fallback,fallback,fallback};var a=o.getAsJsonArray(key);if(a.size()!=3)throw bad("需要三个坐标");return new float[]{a.get(0).getAsFloat(),a.get(1).getAsFloat(),a.get(2).getAsFloat()};}
    private static JsonArray flip(float[] v,boolean x,boolean y){return array(x?-v[0]:v[0],y?-v[1]:v[1],v[2]);}
    private static JsonArray array(float... values){var a=new JsonArray();for(float v:values)a.add(v);return a;}
    private static IllegalArgumentException bad(String message){return new IllegalArgumentException(message);}
}
