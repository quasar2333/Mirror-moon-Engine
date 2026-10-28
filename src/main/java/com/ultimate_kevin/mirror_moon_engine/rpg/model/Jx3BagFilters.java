package com.ultimate_kevin.mirror_moon_engine.rpg.model;

import java.nio.charset.Charset;
import java.util.ArrayList;
import java.util.List;

/** Reads the native BigBagFilterSetting table, retaining class/subclass ordering. */
public final class Jx3BagFilters {
    public record Filter(int category,int subcategory,String label,int normalFrame,int selectedFrame,int disabledFrame) {}
    private Jx3BagFilters() {}
    public static List<Filter> read(byte[] bytes) {
        if(bytes.length==0||bytes.length>65536)throw new IllegalArgumentException("原背包分类表大小无效");
        var lines=new String(bytes,Charset.forName("GB18030")).split("[\\r\\n]+");
        if(!lines[0].startsWith("nClass\tnSub\tszClassName\tszSubName\t"))throw new IllegalArgumentException("原背包分类表头无效");
        var result=new ArrayList<Filter>();var seen=new java.util.HashSet<String>();
        for(int i=1;i<lines.length;i++) {
            var fields=lines[i].split("\t",-1);if(fields.length<8||fields[0].isBlank())continue;
            int category=Integer.parseInt(fields[0]),sub=fields[1].isBlank()?0:Integer.parseInt(fields[1]);
            String label=fields[sub==0?2:3];
            if(category<1||category>32||sub<0||sub>32||label.isBlank()||label.length()>32||!seen.add(category+":"+sub))throw new IllegalArgumentException("原背包分类行无效");
            result.add(new Filter(category,sub,label,Integer.parseInt(fields[5]),Integer.parseInt(fields[6]),Integer.parseInt(fields[7])));
        }
        if(result.isEmpty()||result.size()>128)throw new IllegalArgumentException("原背包分类为空或过多");return List.copyOf(result);
    }
}
