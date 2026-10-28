package com.ultimate_kevin.mirror_moon_engine.rpg.client;

import com.ultimate_kevin.mirror_moon_engine.rpg.model.SkillDefinition;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceLocation;
import static com.ultimate_kevin.mirror_moon_engine.rpg.client.WorkshopTheme.*;

public final class SkillIcons {
    public static final ResourceLocation ATLAS=new ResourceLocation("mirror_moon_engine","textures/gui/skills.png");
    private static final ResourceLocation FORM_ATLAS=new ResourceLocation("mirror_moon_engine","textures/gui/skill-forms-v3.png");
    private static final java.util.Map<String,Integer> FORM_TILES=new java.util.LinkedHashMap<>();
    static {try(var in=SkillIcons.class.getResourceAsStream("/assets/mirror_moon_engine/workshop/forms.json")){if(in!=null){String[] ids=com.ultimate_kevin.mirror_moon_engine.rpg.model.SkillCodec.GSON.fromJson(new String(in.readAllBytes(),java.nio.charset.StandardCharsets.UTF_8),String[].class);for(int i=0;i<ids.length;i++)FORM_TILES.put("animation."+ids[i].replace('/','.'),i);}}catch(Exception ex){com.mojang.logging.LogUtils.getLogger().warn("Icon manifest unavailable",ex);}}
    private SkillIcons(){}
    public static void draw(GuiGraphics g,SkillDefinition s,int x,int y,int size){
        if(Jx3UiSkin.hudReady()){original(g,s,x,y,size);return;}
        if(s!=null&&!s.icon.isEmpty()){var icon=ClientAssets.getIcon(s.icon);if(icon!=null){g.blit(icon.texture(),x,y,size,size,0,0,icon.icon().width(),icon.icon().height(),icon.icon().width(),icon.icon().height());frame(g,x,y,size,size,BRONZE);return;}}
        if(s!=null&&Jx3UiSkin.draw(g,"skill/"+s.id,x,y,size,size))return;
        if(s!=null&&(s.id.contains(":forms/")||s.motion.animation.startsWith("animation.forms."))){Integer index=FORM_TILES.get(s.motion.animation);if(index!=null){double cell=1254/8d;int u=(int)Math.round(index%8*cell),v=(int)Math.round(index/8*cell),uw=(int)Math.round((index%8+1)*cell)-u,vh=(int)Math.round((index/8+1)*cell)-v;g.blit(FORM_ATLAS,x,y,size,size,u,v,uw,vh,1254,1254);frame(g,x,y,size,size,BRONZE);}else form(g,s,x,y,size);return;}
        tile(g,s==null?15:s.iconIndex,x,y,size);
    }
    private static void original(GuiGraphics g,SkillDefinition skill,int x,int y,int size){
        if(skill==null){Jx3UiSkin.draw(g,"actionbar/slot_background",x,y,size,size);return;}
        if(Jx3UiSkin.draw(g,"skill/"+skill.id,x,y,size,size))return;
        if(skill.ui.iconId>0&&(Jx3UiSkin.draw(g,"icon/"+skill.ui.iconId,x,y,size,size)
                ||Jx3UiSkin.draw(g,"guide_icon/"+skill.ui.iconId,x,y,size,size)))return;
        if(!skill.icon.isEmpty()){
            var icon=ClientAssets.getIcon(skill.icon);
            if(icon!=null){g.blit(icon.texture(),x,y,size,size,0,0,icon.icon().width(),icon.icon().height(),icon.icon().width(),icon.icon().height());return;}
        }
        Jx3UiSkin.draw(g,"actionbar/slot_background",x,y,size,size);
        var font=Jx3UiSkin.backpackFont(net.minecraft.client.Minecraft.getInstance().font);
        g.drawCenteredString(font,font.plainSubstrByWidth(skill.name,size-2),x+size/2,y+(size-9)/2,0xFFE6DFBE);
    }
    private static void form(GuiGraphics g,SkillDefinition s,int x,int y,int size){
        int c=0xFF000000|EffectMeshes.color(s.visual.color,0x72D8CB),a=0xFF000000|EffectMeshes.color(s.visual.accent,0xF4D99A);
        g.pose().pushPose();g.pose().translate(x,y,0);g.pose().scale(size/40f,size/40f,1);
        g.fillGradient(0,0,40,40,0xFF183B30,0xFF061512);frame(g,0,0,40,40,c&0xFFFFFF|0x88000000);
        switch(s.visual.shape){
            case CRESCENT,SWORD,FLAME_WAVE,FROST_NOVA -> {for(int i=0;i<40;i++){double t=-1.15+i*.058,u=t+.058;int xx=(int)(18+Math.sin(t)*14),yy=(int)(10+Math.cos(t)*19);line(g,xx,yy,(int)(18+Math.sin(u)*14),(int)(10+Math.cos(u)*19),c);line(g,xx-2,yy-2,(int)(16+Math.sin(u)*13),(int)(8+Math.cos(u)*17),a);}line(g,6,30,32,10,a);}
            case CROSS_SLASH -> {line(g,8,8,32,32,c);line(g,7,8,31,32,a);line(g,8,32,32,8,c);line(g,7,32,31,8,a);diamond(g,20,20,3,a);}
            case LIGHTNING,CHAIN -> {line(g,24,6,13,20,a);line(g,13,20,26,18,c);line(g,26,18,15,34,a);line(g,21,10,11,18,c);if(s.visual.shape==com.ultimate_kevin.mirror_moon_engine.rpg.model.SkillDefinition.VisualShape.CHAIN){line(g,13,20,7,14,c);line(g,26,18,33,26,c);}}
            case THRUST,SWORD_RAIN,ICE_SPIKE,ROCK_SPIRE -> {for(int i=0;i<Math.min(3,s.visual.count);i++){int xx=20+(i-(Math.min(3,s.visual.count)-1)/2)*9;line(g,xx,7,xx,32,c);line(g,xx+1,8,xx+1,32,a);line(g,xx-4,26,xx+4,26,a);}}
            case HEAL_WISP,LOTUS -> {for(int i=0;i<6;i++){double t=i*Math.PI/3;ring(g,20+Math.cos(t)*8,20+Math.sin(t)*8,5,7,t,c);}line(g,20,11,20,29,a);line(g,11,20,29,20,a);}
            case SHIELD,DOME -> {line(g,10,10,20,6,c);line(g,20,6,30,10,c);line(g,30,10,28,25,a);line(g,28,25,20,34,c);line(g,20,34,12,25,c);line(g,12,25,10,10,a);diamond(g,20,20,4,a);}
            case FIREBALL,METEOR -> {ring(g,20,22,9,9,0,c);diamond(g,20,22,4,a);line(g,13,15,7,7,c);line(g,17,13,10,5,a);}
            case TRAIL -> {for(int i=0;i<4;i++)line(g,8,10+i*6,31-i*3,10+i*6,c);line(g,26,10,32,19,a);line(g,32,19,26,27,a);}
            default -> {for(int i=0;i<3;i++)ring(g,20,20,7+i*4,7+i*3,i*.3,i%2==0?c:a);diamond(g,20,20,3,a);}
        }
        for(int i=0;i<Math.min(5,s.visual.count);i++)g.fill(4+i*3,36,6+i*3,38,c);
        g.pose().popPose();
    }
    public static void tile(GuiGraphics g,int index,int x,int y,int size){int n=Math.floorMod(index,16);g.blit(ATLAS,x,y,size,size,n%4*256f,n/4*256f,256,256,1024,1024);}
    public static void statusIcon(GuiGraphics g,com.google.gson.JsonObject status,int x,int y,int size){
        if(status.has("skill")&&!status.get("skill").getAsString().isEmpty()){
            var skill=new SkillDefinition();skill.id=status.get("skill").getAsString();skill.name=ServerDisplayNames.effect(status);
            skill.icon=status.has("icon")?status.get("icon").getAsString():"";skill.ui.iconId=status.has("iconId")?status.get("iconId").getAsInt():0;
            draw(g,skill,x,y,size);return;
        }
        if(!status.has("nativeEffect")){effectIcon(g,status.get("type").getAsString(),x,y,size);return;}
        String name="effect/native_"+status.get("nativeEffect").getAsString().replace(':','_').replace('/','_');
        if(Jx3UiSkin.draw(g,name,x,y,size,size))return;
        // No semantic icon mapping has been verified for this native effect.
        // Keep the original empty slot and actual translated name, not another skill's picture.
        Jx3UiSkin.draw(g,"actionbar/slot_background",x,y,size,size);
        var font=Jx3UiSkin.backpackFont(net.minecraft.client.Minecraft.getInstance().font);
        g.drawCenteredString(font,font.plainSubstrByWidth(ServerDisplayNames.effect(status),Math.max(1,size-2)),x+size/2,y+(size-9)/2,0xFFE6DFBE);
    }
    public static int effect(String type){return switch(type){case "HEAL","HOT"->9;case "DOT","VULNERABILITY"->11;case "STUN","KNOCKDOWN","SILENCE","DISARM"->15;case "SHIELD","RESISTANCE","INVULNERABLE","CONTROL_IMMUNITY"->7;case "SPEED","DASH"->6;default->4;};}
    public static void effectIcon(GuiGraphics g,String type,int x,int y,int size){if(Jx3UiSkin.draw(g,"effect/"+type.toLowerCase(java.util.Locale.ROOT),x,y,size,size))return;if(Jx3UiSkin.hudReady()){String id=type.equals("HEAL")||type.equals("HOT")?"324":type.equals("SHIELD")?"325":"13";if(!Jx3UiSkin.draw(g,"icon/"+id,x,y,size,size))Jx3UiSkin.draw(g,"actionbar/slot_background",x,y,size,size);return;}tile(g,effect(type),x,y,size);}
}
