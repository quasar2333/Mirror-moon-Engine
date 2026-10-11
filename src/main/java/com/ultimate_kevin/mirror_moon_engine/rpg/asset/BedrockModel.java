package com.ultimate_kevin.mirror_moon_engine.rpg.asset;

import com.google.gson.*;
import java.util.*;

/** Deliberately bounded Bedrock cube geometry and numeric keyframe animation, independent of Minecraft. */
public final class BedrockModel {
    public record Vec(float x,float y,float z) {
        public static final Vec ZERO=new Vec(0,0,0),ONE=new Vec(1,1,1);
        public Vec mix(Vec b,float t){return new Vec(x+(b.x-x)*t,y+(b.y-y)*t,z+(b.z-z)*t);}
        public Vec add(Vec b){return new Vec(x+b.x,y+b.y,z+b.z);}
    }
    public record UV(float u,float v,float width,float height) {}
    public record Cube(Vec origin,Vec size,Vec pivot,Vec rotation,float inflate,boolean mirror,Map<String,UV> faces) {}
    public record Bone(String name,String parent,Vec pivot,Vec rotation,List<Cube> cubes) {}
    public record Frame(float time,Vec pre,Vec post,String interpolation) {}
    public record Channel(List<Frame> frames,Vec fallback) {
        public Vec sample(float time) {
            if(frames.isEmpty())return fallback;
            if(time<frames.get(0).time)return frames.get(0).pre;
            for(int i=0;i<frames.size()-1;i++) {
                Frame a=frames.get(i),b=frames.get(i+1);
                if(time>=b.time)continue;
                float t=(time-a.time)/Math.max(.000001f,b.time-a.time);
                if(a.interpolation.equals("step"))return a.post;
                if(a.interpolation.equals("catmullrom")||b.interpolation.equals("catmullrom")) {
                    Vec p0=frames.get(Math.max(0,i-1)).post,p3=frames.get(Math.min(frames.size()-1,i+2)).pre;
                    return new Vec(cat(p0.x,a.post.x,b.pre.x,p3.x,t),cat(p0.y,a.post.y,b.pre.y,p3.y,t),cat(p0.z,a.post.z,b.pre.z,p3.z,t));
                }
                return a.post.mix(b.pre,t);
            }
            return frames.get(frames.size()-1).post;
        }
        private static float cat(float a,float b,float c,float d,float t){return .5f*((2*b)+(-a+c)*t+(2*a-5*b+4*c-d)*t*t+(-a+3*b-3*c+d)*t*t*t);}
    }
    public record BoneAnimation(Channel position,Channel rotation,Channel scale) {}
    public record Animation(String name,float length,boolean loop,Map<String,BoneAnimation> bones) {
        public float time(float seconds){return loop&&length>0?seconds%length:Math.min(seconds,length);}
    }
    public final int textureWidth,textureHeight;
    public final boolean blockbenchCoordinates;
    public final Map<String,Bone> bones;
    public final Map<String,Animation> animations;
    private BedrockModel(int tw,int th,boolean blockbench,Map<String,Bone> bones,Map<String,Animation> animations){textureWidth=tw;textureHeight=th;blockbenchCoordinates=blockbench;this.bones=Collections.unmodifiableMap(bones);this.animations=Collections.unmodifiableMap(animations);}
    public static BedrockModel parse(String geometry,String animation) {
        JsonObject root=json(geometry);
        if(!root.has("minecraft:geometry")||!root.get("minecraft:geometry").isJsonArray()||root.getAsJsonArray("minecraft:geometry").size()!=1)throw bad("需要一个 Bedrock geometry 模型；请在 Blockbench 导出 .geo.json");
        JsonObject geo=root.getAsJsonArray("minecraft:geometry").get(0).getAsJsonObject();
        JsonObject desc=geo.getAsJsonObject("description");if(desc==null)throw bad("模型缺少 description");
        int tw=(int)number(desc,"texture_width",64,1,1024),th=(int)number(desc,"texture_height",64,1,1024);
        // The previous native importer used this identifier before source metadata
        // existed. Keep its immutable packages readable without a forced reimport.
        boolean blockbench=string(desc,"mirror_moon:source_format","").equals("blockbench")
                || string(desc,"identifier","").equals("geometry.mirror_moon.imported");
        var bones=new LinkedHashMap<String,Bone>();int count=0;
        JsonArray array=geo.getAsJsonArray("bones");if(array==null||array.isEmpty()||array.size()>128)throw bad("模型最多 128 根骨骼");
        for(JsonElement entry:array) {
            JsonObject b=entry.getAsJsonObject();String name=string(b,"name",""),parent=string(b,"parent","");
            if(name.isBlank()||name.length()>96||bones.containsKey(name))throw bad("骨骼名称为空或重复");
            Vec pivot=vec(b.get("pivot"),Vec.ZERO,4096),rotation=vec(b.get("rotation"),Vec.ZERO,36000);
            List<Cube> cubes=new ArrayList<>();
            if(b.has("poly_mesh"))throw bad("当前导入器支持立方体模型；请把网格转换为 Bedrock cube");
            if(b.has("cubes"))for(var ce:b.getAsJsonArray("cubes")) {
                if(++count>1024)throw bad("模型最多 1024 个立方体");
                var cube=ce.getAsJsonObject();Vec size=vec(cube.get("size"),Vec.ZERO,4096),origin=vec(cube.get("origin"),Vec.ZERO,4096);
                if(size.x<0||size.y<0||size.z<0)throw bad("立方体尺寸不能为负");
                var faces=new LinkedHashMap<String,UV>();JsonElement uv=cube.get("uv");
                if(uv==null||uv.isJsonArray()) {
                    float u=0,v=0;if(uv!=null){var a=uv.getAsJsonArray();if(a.size()!=2)throw bad("box UV 需要两个数");u=scalar(a.get(0),16384);v=scalar(a.get(1),16384);}
                    faces.put("west",new UV(u,v+size.z,size.z,size.y));faces.put("north",new UV(u+size.z,v+size.z,size.x,size.y));
                    faces.put("east",new UV(u+size.z+size.x,v+size.z,size.z,size.y));faces.put("south",new UV(u+2*size.z+size.x,v+size.z,size.x,size.y));
                    faces.put("up",new UV(u+size.z,v,size.x,size.z));faces.put("down",new UV(u+size.z+size.x,v,size.x,size.z));
                }else if(uv.isJsonObject()) {
                    for(var face:uv.getAsJsonObject().entrySet()) {
                        if(!Set.of("north","south","east","west","up","down").contains(face.getKey()))continue;
                        JsonObject f=face.getValue().getAsJsonObject();var xy=f.getAsJsonArray("uv");
                        if(xy==null||xy.size()!=2)throw bad("面 UV 需要两个数");
                        float fw=(face.getKey().equals("east")||face.getKey().equals("west"))?size.z:size.x;
                        float fh=(face.getKey().equals("up")||face.getKey().equals("down"))?size.z:size.y;
                        if(f.has("uv_size")){var a=f.getAsJsonArray("uv_size");if(a.size()!=2)throw bad("uv_size 需要两个数");fw=scalar(a.get(0),16384);fh=scalar(a.get(1),16384);}
                        if(f.has("material_instance")&&!f.get("material_instance").getAsString().isBlank())throw bad("请使用单贴图模型，移除材质实例");
                        faces.put(face.getKey(),new UV(scalar(xy.get(0),16384),scalar(xy.get(1),16384),fw,fh));
                    }
                }else throw bad("UV 格式无效");
                boolean boxUv=uv==null||uv.isJsonArray(),mirror=bool(cube,"mirror",bool(b,"mirror",false));
                if(blockbench)faces=blockbenchFaces(faces,boxUv,mirror);
                cubes.add(new Cube(origin,size,vec(cube.get("pivot"),Vec.ZERO,4096),vec(cube.get("rotation"),Vec.ZERO,36000),
                        number(cube,"inflate",number(b,"inflate",0,-16,16),-16,16),mirror&&(!blockbench||boxUv),Collections.unmodifiableMap(faces)));
            }
            bones.put(name,new Bone(name,parent,pivot,rotation,List.copyOf(cubes)));
        }
        for(var b:bones.values()) {
            var seen=new HashSet<String>();var current=b;
            while(!current.parent.isEmpty()){
                if(!seen.add(current.name)||seen.size()>32)throw bad("骨骼父子关系有循环或超过 32 层");
                current=bones.get(current.parent);if(current==null)throw bad("父骨骼不存在："+b.parent);
            }
        }
        var anims=new LinkedHashMap<String,Animation>();
        if(animation!=null&&!animation.isBlank()) {
            var ar=json(animation).getAsJsonObject("animations");if(ar==null||ar.size()>64)throw bad("动画最多 64 段");
            int totalFrames=0;
            for(var entry:ar.entrySet()) {
                if(entry.getKey().length()>96)throw bad("动画名过长");
                var a=entry.getValue().getAsJsonObject();var tracks=new LinkedHashMap<String,BoneAnimation>();float max=0;
                if(a.has("anim_time_update")||a.has("scripts")||a.has("timeline"))throw bad("导入器只执行数值关键帧；请先烘焙表达式和事件");
                if(a.has("bones"))for(var be:a.getAsJsonObject("bones").entrySet()) {
                    if(!bones.containsKey(be.getKey()))throw bad("动画引用了不存在的骨骼："+be.getKey());
                    var tr=be.getValue().getAsJsonObject();
                    Channel position=channel(tr.get("position"),Vec.ZERO,4096),rotation=channel(tr.get("rotation"),Vec.ZERO,36000),scale=channel(tr.get("scale"),Vec.ONE,64);
                    for(var ch:List.of(position,rotation,scale)){totalFrames+=ch.frames.size();if(totalFrames>16384)throw bad("动画关键帧总数超过 16384");for(var f:ch.frames)max=Math.max(max,f.time);}
                    tracks.put(be.getKey(),new BoneAnimation(position,rotation,scale));
                }
                float length=number(a,"animation_length",Math.max(.05f,max),.001f,600);
                JsonElement loop=a.get("loop");boolean looping=loop!=null&&loop.isJsonPrimitive()&&loop.getAsJsonPrimitive().isBoolean()&&loop.getAsBoolean();
                anims.put(entry.getKey(),new Animation(entry.getKey(),length,looping,Collections.unmodifiableMap(tracks)));
            }
        }
        return new BedrockModel(tw,th,blockbench,bones,anims);
    }
    private static LinkedHashMap<String,UV> blockbenchFaces(Map<String,UV> source,boolean box,boolean mirror){
        var result=new LinkedHashMap<String,UV>();
        for(var entry:source.entrySet()){
            String name=entry.getKey();UV uv=entry.getValue();
            if(name.equals("up")||name.equals("down")){
                if(!box||name.equals("up"))uv=new UV(uv.u,uv.v+uv.height,uv.width,-uv.height);
            }else{
                uv=new UV(uv.u+uv.width,uv.v,-uv.width,uv.height);
                if(!box)name=switch(name){case "east"->"west";case "west"->"east";default->name;};
            }
            result.put(name,uv);
        }
        if(box&&mirror){var east=result.get("east");result.put("east",result.get("west"));result.put("west",east);}
        return result;
    }
    private static Channel channel(JsonElement data,Vec fallback,float limit) {
        if(data==null)return new Channel(List.of(),fallback);
        List<Frame> frames=new ArrayList<>();
        if(data.isJsonArray()||data.isJsonPrimitive())frames.add(new Frame(0,vec(data,fallback,limit),vec(data,fallback,limit),"linear"));
        else for(var e:data.getAsJsonObject().entrySet()){
            float time;try{time=Float.parseFloat(e.getKey());}catch(Exception ex){throw bad("动画时间需要数字");}
            if(!Float.isFinite(time)||time<0||time>600)throw bad("动画时间应为 0–600 秒");
            JsonElement value=e.getValue();Vec pre,post;String interpolation="linear";
            if(value.isJsonObject()) {
                var k=value.getAsJsonObject();pre=vec(k.has("pre")?k.get("pre"):k.get("post"),fallback,limit);post=vec(k.has("post")?k.get("post"):k.get("pre"),fallback,limit);
                interpolation=string(k,"lerp_mode","linear");if(!Set.of("linear","catmullrom","step").contains(interpolation))throw bad("不支持的插值："+interpolation);
            }else pre=post=vec(value,fallback,limit);
            frames.add(new Frame(time,pre,post,interpolation));
            if(frames.size()>2048)throw bad("单通道最多 2048 帧");
        }
        frames.sort(Comparator.comparingDouble(Frame::time));return new Channel(List.copyOf(frames),fallback);
    }
    private static Vec vec(JsonElement value,Vec fallback,float limit) {
        if(value==null)return fallback;
        if(value.isJsonPrimitive()){float n=scalar(value,limit);return new Vec(n,n,n);}
        if(!value.isJsonArray())throw bad("向量必须是数字数组");
        var a=value.getAsJsonArray();if(a.size()==1){float n=scalar(a.get(0),limit);return new Vec(n,n,n);}
        if(a.size()!=3)throw bad("向量需要三个数值");
        return new Vec(scalar(a.get(0),limit),scalar(a.get(1),limit),scalar(a.get(2),limit));
    }
    private static float scalar(JsonElement value,float limit) {
        try{if(!value.isJsonPrimitive()||!value.getAsJsonPrimitive().isNumber())throw bad("请将 Molang 表达式烘焙为数值关键帧");
            float n=value.getAsFloat();if(!Float.isFinite(n)||Math.abs(n)>limit)throw bad("模型数值超出范围");return n;
        }catch(UnsupportedOperationException|NumberFormatException ex){throw bad("无效的模型数值");}
    }
    private static float number(JsonObject o,String key,float fallback,float min,float max){float n=o.has(key)?scalar(o.get(key),Math.max(Math.abs(min),Math.abs(max))):fallback;if(n<min||n>max)throw bad(key+" 超出范围");return n;}
    private static String string(JsonObject o,String key,String fallback){return o.has(key)?o.get(key).getAsString():fallback;}
    private static boolean bool(JsonObject o,String key,boolean fallback){return o.has(key)?o.get(key).getAsBoolean():fallback;}
    public static JsonObject json(String text) {return json(text,1024*1024);}
    public static JsonObject json(String text,int limit) {
        if(text==null||text.length()>limit)throw bad("JSON 文件超过大小限制");
        int depth=0;boolean quote=false,escape=false;
        for(char c:text.toCharArray()){if(quote){if(escape)escape=false;else if(c=='\\')escape=true;else if(c=='"')quote=false;}else if(c=='"')quote=true;else if(c=='{'||c=='['){if(++depth>32)throw bad("JSON 嵌套过深");}else if(c=='}'||c==']')depth--;}
        try{return JsonParser.parseString(text).getAsJsonObject();}catch(Exception ex){throw bad("JSON 格式无效："+ex.getMessage());}
    }
    private static IllegalArgumentException bad(String message){return new IllegalArgumentException(message);}
}
