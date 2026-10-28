package com.ultimate_kevin.mirror_moon_engine.rpg.client;

import java.nio.charset.Charset;
import java.util.*;

/** Original INI hierarchy. Coordinates stay in client pixels until rendering. */
public final class Jx3Layout {
    public record Rect(int x, int y, int width, int height) {
        public boolean contains(double px,double py){return px>=x&&px<x+width&&py>=y&&py<y+height;}
        public Rect scaled(double factor){
            if(!Double.isFinite(factor)||factor<=0)throw new IllegalArgumentException("原布局缩放无效");
            int left=(int)Math.round(x*factor),top=(int)Math.round(y*factor);
            return new Rect(left,top,(int)Math.round((x+width)*factor)-left,(int)Math.round((y+height)*factor)-top);
        }
    }
    private final Map<String, Map<String, String>> sections;
    private final String root;

    private Jx3Layout(Map<String, Map<String, String>> sections, String root) {
        this.sections = sections;
        this.root = root;
    }

    public static Jx3Layout read(byte[] bytes) {
        if (bytes.length == 0 || bytes.length > 4 * 1024 * 1024) throw new IllegalArgumentException("原界面配置大小无效");
        var sections = new LinkedHashMap<String, Map<String, String>>();
        Map<String, String> current = null;
        for (String raw : new String(bytes, Charset.forName("GB18030")).split("[\\r\\n]+")) {
            String line = raw.strip();
            if (line.startsWith("[") && line.endsWith("]")) {
                current = sections.computeIfAbsent(line.substring(1, line.length() - 1), ignored -> new LinkedHashMap<>());
            } else if (current != null && !line.startsWith(";") && !line.startsWith("#")) {
                int equals = line.indexOf('=');
                if (equals > 0) current.put(line.substring(0, equals).strip(), line.substring(equals + 1).strip());
            }
        }
        String root = sections.entrySet().stream().filter(e -> e.getValue().getOrDefault("._WndType", "").equals("WndFrame"))
                .map(Map.Entry::getKey).findFirst().orElseThrow(() -> new IllegalArgumentException("原界面缺少根窗口"));
        var result = new Jx3Layout(sections, root);
        for (String name : sections.keySet()) result.rectangle(name, 0, 0);
        return result;
    }

    public String value(String section, String field, String fallback) {
        return sections.getOrDefault(section, Map.of()).getOrDefault(field, fallback);
    }

    public int number(String section, String field, int fallback) {
        String value = value(section, field, "");
        if (value.isBlank()) return fallback;
        int result = Integer.parseInt(value);
        if (Math.abs((long) result) > 8192) throw new IllegalArgumentException("原布局坐标越界");
        return result;
    }

    public double decimal(String section, String field, double fallback) {
        String value = value(section, field, "");
        double result = value.isBlank() ? fallback : Double.parseDouble(value);
        if (!Double.isFinite(result) || Math.abs(result) > 8192)
            throw new IllegalArgumentException("Invalid original layout decimal");
        return result;
    }

    public boolean contains(String section) { return sections.containsKey(section); }
    public Set<String> names(){return Collections.unmodifiableSet(sections.keySet());}
    public int width() { return number(root, "Width", 0); }
    public int height() { return number(root, "Height", 0); }
    public String root() { return root; }
    public com.ultimate_kevin.mirror_moon_engine.rpg.model.Jx3Anchor anchor() {
        String args=value(root,"AnchorArgs","");
        return args.isBlank()?null:com.ultimate_kevin.mirror_moon_engine.rpg.model.Jx3Anchor.parse(args);
    }
    public Jx3Layout withNumbers(Map<String,Map<String,Integer>> changes) {
        var adjusted=new LinkedHashMap<String,Map<String,String>>();
        sections.forEach((name,fields)->adjusted.put(name,new LinkedHashMap<>(fields)));
        changes.forEach((name,fields)->{
            if(!adjusted.containsKey(name))throw new IllegalArgumentException("原动态布局控件不存在："+name);
            fields.forEach((key,value)->{
                if(!Set.of("Left","Top","Width","Height").contains(key) || Math.abs((long)value)>8192)
                    throw new IllegalArgumentException("原动态布局字段无效");
                adjusted.get(name).put(key,Integer.toString(value));
            });
        });
        return new Jx3Layout(adjusted,root);
    }

    public Jx3Layout withFontScheme(String section,int scheme) {
        if(!contains(section)||scheme<0||scheme>1023)throw new IllegalArgumentException("Invalid original text font override");
        var adjusted=new LinkedHashMap<>(sections);
        var fields=new LinkedHashMap<>(sections.get(section));
        fields.put("FontScheme",Integer.toString(scheme));adjusted.put(section,fields);
        return new Jx3Layout(adjusted,root);
    }

    public Rect rectangle(String section, int fallbackWidth, int fallbackHeight) {
        return rectangle(section,fallbackWidth,fallbackHeight,new HashSet<>());
    }
    private Rect rectangle(String section,int fallbackWidth,int fallbackHeight,Set<String> anchors) {
        if(!anchors.add(section))throw new IllegalArgumentException("原布局锚点成环");
        String destination=value(section,"AnchorDst","");
        String arguments=value(section,"AnchorArgs","");
        if(!section.equals(root)&&destination.startsWith("../")&&!arguments.isBlank()) {
            String sibling=destination.substring(3);
            if(sections.containsKey(sibling)) {
                var anchor=com.ultimate_kevin.mirror_moon_engine.rpg.model.Jx3Anchor.parse(arguments);
                var relative=rectangle(sibling,0,0,anchors);
                int width=number(section,"Width",fallbackWidth),height=number(section,"Height",fallbackHeight);
                var at=anchor.relativePosition(relative.width(),relative.height(),width,height,1);
                return new Rect(relative.x()+at.x(),relative.y()+at.y(),width,height);
            }
        }
        int x=0,y=0;
        if(!section.equals(root)&&sections.containsKey(section)) {
            String parent=value(section,"._Parent","");
            var origin=sections.containsKey(parent)?rectangle(parent,0,0,anchors):new Rect(0,0,0,0);
            x=origin.x()+number(section,"Left",0);y=origin.y()+number(section,"Top",0);
        }
        if (Math.abs((long)x)>16384 || Math.abs((long)y)>16384) throw new IllegalArgumentException("原布局层级坐标越界");
        return new Rect(x, y, number(section, "Width", fallbackWidth), number(section, "Height", fallbackHeight));
    }

    public Rect within(String section, String ancestor, int fallbackWidth, int fallbackHeight) {
        int x=0,y=0;
        String cursor=section;
        var seen=new HashSet<String>();
        while(!cursor.equals(ancestor)) {
            if(!sections.containsKey(cursor)||!seen.add(cursor))throw new IllegalArgumentException("原模板父子关系无效");
            x+=number(cursor,"Left",0);y+=number(cursor,"Top",0);
            cursor=value(cursor,"._Parent","");
        }
        if(Math.abs((long)x)>16384||Math.abs((long)y)>16384)throw new IllegalArgumentException("原模板坐标越界");
        return new Rect(x,y,number(section,"Width",fallbackWidth),number(section,"Height",fallbackHeight));
    }
}
