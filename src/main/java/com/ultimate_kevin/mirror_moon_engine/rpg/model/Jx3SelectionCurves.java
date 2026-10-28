package com.ultimate_kevin.mirror_moon_engine.rpg.model;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.charset.Charset;
import java.util.ArrayList;
import java.util.List;

/** The verified compiled billboard profile in the original TargetBraceBos PSS.
 * Reads its actual sampled size curves, rather than guessing the editor's time units.
 * Emitter scheduling and other particle profiles are outside this reader.
 */
public final class Jx3SelectionCurves {
    public record Size(float x,float y,float z) {}
    public record Color(float red,float green,float blue,float alpha) {}
    public record Layer(float lifetimeSeconds,Size baseSize,Color color,List<Size> sizeSamples) {
        public Layer { sizeSamples=List.copyOf(sizeSamples); }
        public Size sizeAt(double ageSeconds) {
            double phase=Math.max(0,ageSeconds)%lifetimeSeconds/lifetimeSeconds;
            double sample=phase*(sizeSamples.size()-1);
            int index=(int)sample;float fraction=(float)(sample-index);
            var a=sizeSamples.get(index);var b=sizeSamples.get(Math.min(index+1,sizeSamples.size()-1));
            return new Size(lerp(a.x(),b.x(),fraction)/baseSize.x(),lerp(a.y(),b.y(),fraction)/baseSize.y(),lerp(a.z(),b.z(),fraction)/baseSize.z());
        }
    }
    private Jx3SelectionCurves() {}
    private static float lerp(float a,float b,float t){return a+(b-a)*t;}
    public static List<Layer> read(byte[] original) {
        if(original==null||original.length<76||original.length>4*1024*1024)throw invalid("PSS大小");
        var data=ByteBuffer.wrap(original).order(ByteOrder.LITTLE_ENDIAN);
        if(data.getInt(0)!=0x00524150||data.getInt(4)!=0x10032||data.getInt(12)!=5)throw invalid("选中PSS版本/分段数量");
        int primary=data.getInt(8),cursor=76;
        if(primary<cursor||primary>original.length)throw invalid("选中PSS主体边界");
        var layers=new ArrayList<Layer>();
        for(int i=0;i<5;i++) {
            int kind=data.getInt(16+i*12),offset=data.getInt(20+i*12),length=data.getInt(24+i*12);
            if(kind<0||kind>2||offset!=cursor||length<1||length>primary-offset)throw invalid("选中PSS分段边界");
            if(kind==2)layers.add(layer(data,offset,length));
            cursor=offset+length;
        }
        if(cursor!=primary||layers.size()!=2)throw invalid("选中PSS双层结构");
        return List.copyOf(layers);
    }
    private static Layer layer(ByteBuffer data,int start,int length) {
        if(length!=1616)throw invalid("未核实的选中粒子布局");
        var name=new byte[260];data.get(start,name);
        int end=0;while(end<name.length&&name[end]!=0)end++;
        if(!new String(name,0,end,Charset.forName("GB18030")).equals("选中角色"))throw invalid("选中粒子名称");
        // Original module IDs and dimensions are checked before their data is read.
        if(data.getInt(start+296)!=7||data.getInt(start+492)!=13||data.getInt(start+532)!=15
                ||data.getInt(start+556)!=14||data.getInt(start+800)!=16||data.getInt(start+848)!=17||data.getInt(start+868)!=3
                ||data.getInt(start+880)!=60)throw invalid("未核实的选中粒子模块");
        float lifetime=number(data,start+520,0.001f,120);
        var color=new Color(number(data,start+560,0,1),number(data,start+564,0,1),number(data,start+568,0,1),number(data,start+572,0,1));
        // This profile's compiled colour is constant. Reject new animated colour
        // profiles until their sampling structure has been verified.
        for(int sample=1;sample<=14;sample++)for(int channel=0;channel<4;channel++)
            if(data.getInt(start+560+sample*16+channel*4)!=data.getInt(start+560+channel*4))throw invalid("尚未支持的选中颜色动画");
        var base=new Size(number(data,start+836,.001f,10000),number(data,start+840,.001f,10000),number(data,start+844,.001f,10000));
        var samples=new ArrayList<Size>(61);
        for(int i=0;i<=60;i++)samples.add(new Size(number(data,start+884+i*12,0,10000),number(data,start+888+i*12,0,10000),number(data,start+892+i*12,0,10000)));
        return new Layer(lifetime,base,color,samples);
    }
    private static float number(ByteBuffer data,int offset,float low,float high) {
        float value=data.getFloat(offset);
        if(!Float.isFinite(value)||value<low||value>high)throw invalid("选中粒子浮点值");
        return value;
    }
    private static IllegalArgumentException invalid(String reason){return new IllegalArgumentException(reason);}
}
