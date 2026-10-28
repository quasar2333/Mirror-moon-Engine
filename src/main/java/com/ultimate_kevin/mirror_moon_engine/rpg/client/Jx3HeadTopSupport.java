package com.ultimate_kevin.mirror_moon_engine.rpg.client;

import com.google.gson.*;
import com.ultimate_kevin.mirror_moon_engine.mixin.FontAccessor;
import com.ultimate_kevin.mirror_moon_engine.rpg.client.font.Jx3FreeTypeGlyphProvider;
import com.ultimate_kevin.mirror_moon_engine.rpg.model.HudLayout;
import com.ultimate_kevin.mirror_moon_engine.rpg.model.UiSkinDefinition;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.font.FontSet;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;
import java.nio.charset.StandardCharsets;
import java.util.*;

/** Source head-top tables and lazily owned native font sets; original Lua is never executed. */
final class Jx3HeadTopSupport {
    private static JsonObject definition;
    private static ResourceManager resources;
    private static final Map<String,Font> fonts=new HashMap<>();
    private static final List<FontSet> owned=new ArrayList<>();
    private Jx3HeadTopSupport(){}

    static void reload(ResourceManager next){
        owned.forEach(FontSet::close);owned.clear();fonts.clear();definition=null;resources=next;
        var resource=next.getResource(new ResourceLocation("mirror_moon_engine","ui/jx3_headtop.json"));
        if(resource.isEmpty())return;
        try(var in=resource.get().open()){
            byte[] bytes=in.readNBytes(131073);
            if(bytes.length>131072)throw new IllegalArgumentException("头顶原配置过大");
            var data=JsonParser.parseString(new String(bytes,StandardCharsets.UTF_8)).getAsJsonObject();
            var font=data.getAsJsonObject("font");
            String hash=font.get("sha256").getAsString();
            if(font.get("units").getAsInt()<=0||font.get("ascent").getAsInt()<=0||font.get("line").getAsInt()<=0
                    ||font.get("descent").getAsInt()>=font.get("ascent").getAsInt()
                    ||!hash.matches("[a-f0-9]{64}")||!font.get("file").getAsString().equals("mirror_moon_engine:"+hash+".ttf"))
                throw new IllegalArgumentException("头顶原字体度量无效");
            data.getAsJsonObject("labels");
            var scrolls=data.getAsJsonObject("tables").getAsJsonObject("scrolls");
            for(String control:List.of("Scroll_Size","Scroll_Boder","Scroll_Span","Scroll_PHHeight","Scroll_PHWidth","Scroll_PH")){
                var entry=scrolls.getAsJsonObject(control);
                if(entry.get("step").getAsInt()<=0)throw new IllegalArgumentException("头顶原滑条范围无效");
            }
            if(data.has("colorTable")){
                var colors=data.getAsJsonObject("colorTable");int columns=colors.get("columns").getAsInt();
                var palette=colors.getAsJsonArray("headTopPalette");
                if(columns<1||columns>32||palette.size()==0||palette.size()>256)throw new IllegalArgumentException("原颜色表无效");
                for(var value:palette)if(value.getAsInt()<0||value.getAsInt()>0xFFFFFF)throw new IllegalArgumentException("原颜色值无效");
            }
            definition=data;
        }catch(Exception error){com.mojang.logging.LogUtils.getLogger().warn("Original head-top configuration unavailable",error);}
    }
    static boolean ready(){return definition!=null;}
    static JsonObject table(String name){return definition.getAsJsonObject("tables").getAsJsonObject(name);}
    static String label(String section){return definition.getAsJsonObject("labels").get(section).getAsString();}
    static int minimum(String slider){return table("scrolls").getAsJsonObject(slider).get("start").getAsInt();}
    static int maximum(String slider){return minimum(slider)+table("scrolls").getAsJsonObject(slider).get("step").getAsInt();}
    static String valueLabel(String slider){return table("scrolls").getAsJsonObject(slider).get("textname").getAsString();}
    static boolean colorReady(){return ready()&&definition.has("colorTable")&&Jx3ColorTablePopup.ready();}
    static int colorColumns(){return definition.getAsJsonObject("colorTable").get("columns").getAsInt();}
    static List<Integer> colorPalette(){
        var result=new ArrayList<Integer>();for(var value:definition.getAsJsonObject("colorTable").getAsJsonArray("headTopPalette"))result.add(value.getAsInt());return List.copyOf(result);
    }

    static void preset(HudLayout layout,String section){
        var preset=table("presets").getAsJsonObject("options").getAsJsonObject(section);
        var values=preset.getAsJsonObject("scrolls");var head=layout.headTop;
        head.size=values.get("Scroll_Size").getAsInt();head.border=values.get("Scroll_Boder").getAsInt();
        head.span=values.get("Scroll_Span").getAsInt();head.width=values.get("Scroll_PHWidth").getAsInt();
        head.height=values.get("Scroll_PHHeight").getAsInt();head.barBorder=values.get("Scroll_PH").getAsInt();
        var rgb=preset.getAsJsonObject("shadows").getAsJsonObject("Shadow_Color");
        head.color=rgb.get("1").getAsInt()<<16|rgb.get("2").getAsInt()<<8|rgb.get("3").getAsInt();
        layout.nameplatePercent=preset.getAsJsonObject("chks").get("CheckBox_PHPercent").getAsBoolean();
        head.preset=section;head.validate();
    }

    static Font font(int size,int border){
        if(!ready())return border==0?Jx3UiSkin.font(248):Jx3UiSkin.borderFont(Jx3UiSkin.font(248));
        if(size<20||size>32||border<0||border>4)throw new IllegalArgumentException("Invalid caption font");
        String key=size+"/"+border;
        return fonts.computeIfAbsent(key,ignored->{
            var source=definition.getAsJsonObject("font");
            float units=source.get("units").getAsFloat(),ascent=source.get("ascent").getAsFloat(),descent=source.get("descent").getAsFloat();
            String name="jx3_"+source.get("sha256").getAsString().substring(0,16)+"_"+Float.toString(size/2f).replace('.','_')+(border==0?"":"_border"+border);
            var id=new ResourceLocation("mirror_moon_engine",name);FontSet set;
            if(resources.getResource(id.withPrefix("font/").withSuffix(".json")).isPresent()){
                set=((FontAccessor)Minecraft.getInstance().font).mirrorMoon$getFontSet(id);
            }else{
                try{
                    var provider=Jx3FreeTypeGlyphProvider.loadOriginal(resources,new ResourceLocation(source.get("file").getAsString()),size*(ascent-descent)/units/2,4,border);
                    if(provider==null)throw new IllegalArgumentException("Original caption face is unavailable");
                    set=new FontSet(Minecraft.getInstance().getTextureManager(),id);
                    try{set.reload(List.of(provider));}catch(RuntimeException|Error error){set.close();throw error;}
                    owned.add(set);
                }catch(java.io.IOException error){throw new IllegalStateException("Original caption font could not be loaded",error);}
            }
            var selected=set;var font=new Font(unused->selected,false);
            var metrics=new UiSkinDefinition.OriginalFont();metrics.face=id.toString();metrics.height=size/2f;
            metrics.ascent=size*ascent/units/2;metrics.baseline=(float)Math.ceil(size*ascent/units)/2;
            metrics.lineHeight=(float)Math.ceil(size*source.get("line").getAsFloat()/units)/2;
            Jx3UiSkin.registerFontMetrics(font,metrics);return font;
        });
    }
    static int ownedFontSets(){return owned.size();}
}
