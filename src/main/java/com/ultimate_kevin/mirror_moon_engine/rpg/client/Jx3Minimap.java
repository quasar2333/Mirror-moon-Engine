package com.ultimate_kevin.mirror_moon_engine.rpg.client;

import com.ultimate_kevin.mirror_moon_engine.rpg.model.HudLayout;
import com.ultimate_kevin.mirror_moon_engine.rpg.model.Jx3MapProjection;
import com.ultimate_kevin.mirror_moon_engine.rpg.network.RpgNetwork;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import org.joml.Quaternionf;
import java.util.Locale;

/** Original minimap frame, circle mask, heading cone and complete nine-frame ping animation. */
public final class Jx3Minimap {
    private static final Jx3MapTerrain terrain=new Jx3MapTerrain(true);
    private static double pingX,pingZ;
    private static long pingReceived;
    private static String pingDimension="";
    private Jx3Minimap(){}
    public static boolean ready(){return Jx3UiSkin.layout("minimap")!=null&&Jx3UiSkin.has("minimap/mask")&&Jx3UiSkin.has("minimap/self");}
    private static Jx3Layout source(){return Jx3UiSkin.layout("minimap");}
    private static int half(int value){return (int)Math.round(value*.5);}
    public static Jx3Layout.Rect box(String section){
        var sprite=Jx3UiSkin.sprite("minimap/"+section.toLowerCase(Locale.ROOT));
        var r=section.equals("CheckBox_Switch")||section.equals("Image_Coner")?source().rectangle(section,sprite==null?0:sprite.width,sprite==null?0:sprite.height):
                source().within(section,"Wnd_Minimap",sprite==null?0:sprite.width,sprite==null?0:sprite.height);
        // INI Left=-200 is the folded/animated starting position. The opened
        // window is at X=0, Y=30, matching the original screenshot and script.
        int y=section.equals("CheckBox_Switch")||section.equals("Image_Coner")?0:15;
        return new Jx3Layout.Rect(half(r.x()),half(r.y())+y,half(r.width()),half(r.height()));
    }
    public static void tick(){
        var mc=Minecraft.getInstance();if(!ready()||mc.player==null||mc.level==null||HudSettings.get().minimapCollapsed||!HudSettings.get().parts.get(HudLayout.Part.MINIMAP).visible)return;
        terrain.sample(mc.player.getX(),mc.player.getZ(),64<<HudSettings.get().minimapZoom);
    }
    static void debugSnapshot(java.nio.file.Path path)throws java.io.IOException{terrain.debugSnapshot(path);}
    public static void reset(){terrain.close();pingReceived=0;}
    public static void receive(com.google.gson.JsonObject data){pingX=data.get("x").getAsDouble();pingZ=data.get("z").getAsDouble();pingDimension=data.get("dimension").getAsString();pingReceived=System.nanoTime();}
    static boolean receivedPing(double x,double z){return pingReceived>0&&Math.abs(pingX-x)<.001&&Math.abs(pingZ-z)<.001;}
    public static void ping(double x,double z){if(RpgClient.connected())RpgNetwork.CHANNEL.sendToServer(new RpgNetwork.MapPing(x,z));}
    public static void render(GuiGraphics graphics,boolean edit){
        if(!ready())return;
        var corner=box("Image_Coner");Jx3UiSkin.draw(graphics,"minimap/image_coner",corner.x(),corner.y(),corner.width(),corner.height());
        var toggle=box("CheckBox_Switch");Jx3UiSkin.drawState(graphics,"minimap/checkbox_switch",HudSettings.get().minimapCollapsed?"normal":"checked",toggle.x(),toggle.y(),toggle.width(),toggle.height());
        if(HudSettings.get().minimapCollapsed&&!edit)return;
        var map=box("Minimap_Map");terrain.draw(graphics,map.x(),map.y(),map.width(),map.height());
        drawMarkers(graphics,terrain.projection(),map.x(),map.y(),map.width(),map.height(),true);
        var frame=box("Image_Bg");Jx3UiSkin.draw(graphics,"minimap/image_bg",frame.x(),frame.y(),frame.width(),frame.height());
        for(String name:new String[]{"Btn_BigMap","Btn_ZoomIn","Btn_ZoomOut"}){var r=box(name);Jx3UiSkin.drawState(graphics,"minimap/"+name.toLowerCase(Locale.ROOT),"normal",r.x(),r.y(),r.width(),r.height());}
        var mc=Minecraft.getInstance();var name=box("Text_Name");var font=Jx3UiSkin.font(source().number("Text_Name","FontScheme",18));
        String text=mc.level==null?"地图":mc.level.getBiome(mc.player.blockPosition()).unwrapKey().map(key->Component.translatable("biome."+key.location().getNamespace()+"."+key.location().getPath()).getString()).orElse("地图");
        text=font.plainSubstrByWidth(text,name.width());graphics.drawString(font,text,name.x()+(name.width()-font.width(text))/2,name.y(),0xFFFFFFFF,false);
    }
    static void drawMarkers(GuiGraphics g,Jx3MapProjection map,int x,int y,int width,int height,boolean circular){
        drawMarkers(g,map,x,y,width,height,circular,null);
    }
    static void drawMarkers(GuiGraphics g,Jx3MapProjection map,int x,int y,int width,int height,boolean circular,Jx3MapFlags.Preview preview){
        var mc=Minecraft.getInstance();if(map==null||mc.player==null)return;
        Jx3GuiGraphics.localScissor(g,x,y,x+width,y+height);
        float[] maskBounds=circular?Jx3MaskedSprite.bounds(g,x,y,width,height):null;
        for(var entry:RpgClient.PARTY){
            if(!entry.get("online").getAsBoolean()||!entry.get("sameDimension").getAsBoolean()||!entry.has("x")||entry.get("uuid").getAsString().equals(mc.player.getUUID().toString()))continue;
            var at=map.pixel(entry.get("x").getAsDouble(),entry.get("z").getAsDouble());
            if(at.x()<0||at.x()>=128||at.z()<0||at.z()>=128||circular&&terrain.alpha(at.x()/128,at.z()/128)<128)continue;
            marker(g,"minimap/teammate",x+(int)Math.round(at.x()/128*width)-6,y+(int)Math.round(at.z()/128*height)-6,12,12,maskBounds);
        }
        for(var mark:Jx3WorldMarks.current()){
            if(mark.index()==11&&preview!=null&&preview.replacesGather())continue;
            var point=map.pixel(mark.point().x,mark.point().z);
            if(point.x()<0||point.x()>=128||point.z()<0||point.z()>=128||circular&&terrain.alpha(point.x()/128,point.z()/128)<128)continue;
            String key=mark.index()==11?Jx3MapFlags.sprite(-1):Jx3WorldMarks.sprite(mark.index());var sprite=Jx3UiSkin.sprite(key);if(sprite==null)continue;
            int w=mark.index()==11?half(sprite.width):16,h=mark.index()==11?half(sprite.height):16;
            marker(g,key,x+(int)Math.round(point.x()/128*width)-w/2,y+(int)Math.round(point.z()/128*height)-h/2,w,h,maskBounds);
        }
        for(var flag:Jx3MapFlags.current()){
            if(preview!=null&&flag.id().equals(preview.replacing()))continue;
            var point=map.pixel(flag.x(),flag.z());
            if(point.x()<0||point.x()>=128||point.z()<0||point.z()>=128||circular&&terrain.alpha(point.x()/128,point.z()/128)<128)continue;
            String key=Jx3MapFlags.sprite(flag.type());var sprite=Jx3UiSkin.sprite(key);if(sprite==null)continue;
            marker(g,key,x+(int)Math.round(point.x()/128*width)-half(sprite.width)/2,y+(int)Math.round(point.z()/128*height)-half(sprite.height)/2,half(sprite.width),half(sprite.height),maskBounds);
        }
        if(preview!=null){
            var point=map.pixel(preview.x(),preview.z());String key=Jx3MapFlags.sprite(preview.type());var sprite=Jx3UiSkin.sprite(key);
            if(sprite!=null&&point.x()>=0&&point.x()<128&&point.z()>=0&&point.z()<128)
                marker(g,key,x+(int)Math.round(point.x()/128*width)-half(sprite.width)/2,y+(int)Math.round(point.z()/128*height)-half(sprite.height)/2,half(sprite.width),half(sprite.height),maskBounds);
        }
        var at=map.pixel(mc.player.getX(),mc.player.getZ());
        if(at.x()>=0&&at.x()<128&&at.z()>=0&&at.z()<128){
            var sprite=Jx3UiSkin.sprite("minimap/self");g.pose().pushPose();g.pose().translate(x+at.x()/128*width,y+at.z()/128*height,0);
            g.pose().mulPose(new Quaternionf().rotationZ((float)Math.toRadians(mc.player.getYRot()+90)));
            marker(g,"minimap/self",-half(sprite.width)/2,-half(sprite.height)/2,half(sprite.width),half(sprite.height),maskBounds);g.pose().popPose();
        }
        long elapsed=(System.nanoTime()-pingReceived)/1000000;
        if(pingReceived>0&&elapsed<6000&&mc.level.dimension().location().toString().equals(pingDimension)){
            var point=map.pixel(pingX,pingZ);String key=Jx3UiSkin.animationFrame("minimap/ping",elapsed);var sprite=key==null?null:Jx3UiSkin.sprite(key);
            if(sprite!=null&&point.x()>=0&&point.x()<128&&point.z()>=0&&point.z()<128)marker(g,key,x+(int)Math.round(point.x()/128*width)-half(sprite.width)/2,y+(int)Math.round(point.z()/128*height)-half(sprite.height)/2,half(sprite.width),half(sprite.height),maskBounds);
        }
        g.disableScissor();
    }
    private static void marker(GuiGraphics g,String key,int x,int y,int width,int height,float[] bounds){if(bounds==null)Jx3UiSkin.draw(g,key,x,y,width,height);else Jx3MaskedSprite.draw(g,key,x,y,width,height,bounds);}
    public static boolean click(Minecraft mc,double x,double y){
        if(!ready()||!HudSettings.get().parts.get(HudLayout.Part.MINIMAP).visible)return false;
        var r=Jx3Hud.rectangle(HudSettings.get(),HudLayout.Part.MINIMAP,mc.getWindow().getGuiScaledWidth(),mc.getWindow().getGuiScaledHeight());x=(x-r.x())/r.scale();y=(y-r.y())/r.scale();
        if(contains(box("CheckBox_Switch"),x,y)){HudSettings.get().minimapCollapsed=!HudSettings.get().minimapCollapsed;HudSettings.save();return true;}
        if(HudSettings.get().minimapCollapsed)return false;
        if(contains(box("Btn_BigMap"),x,y)){Jx3MiddleMapScreen.open();return true;}
        if(contains(box("Btn_ZoomIn"),x,y)){HudSettings.get().minimapZoom=Math.max(0,HudSettings.get().minimapZoom-1);HudSettings.save();return true;}
        if(contains(box("Btn_ZoomOut"),x,y)){HudSettings.get().minimapZoom=Math.min(3,HudSettings.get().minimapZoom+1);HudSettings.save();return true;}
        var map=box("Minimap_Map");
        if(contains(map,x,y)&&terrain.projection()!=null&&terrain.alpha((x-map.x())/map.width(),(y-map.y())/map.height())>128){var point=terrain.projection().world((x-map.x())/map.width()*128,(y-map.y())/map.height()*128);ping(point.x(),point.z());return true;}
        return false;
    }
    private static boolean contains(Jx3Layout.Rect r,double x,double y){return x>=r.x()&&x<r.x()+r.width()&&y>=r.y()&&y<r.y()+r.height();}
}
