package com.ultimate_kevin.mirror_moon_engine.rpg.client;

import com.google.gson.JsonObject;
import com.ultimate_kevin.mirror_moon_engine.mod.Mod;
import com.ultimate_kevin.mirror_moon_engine.rpg.model.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.world.entity.LivingEntity;
import java.util.*;
import static com.ultimate_kevin.mirror_moon_engine.rpg.client.WorkshopTheme.*;

/** Scoreboard allies use authoritative health/status snapshots and can be targeted directly. */
public final class PartyFrames {
    private record Member(LivingEntity entity,JsonObject state){}
    private PartyFrames(){}
    private static List<Member> members(){var mc=Minecraft.getInstance();var result=new ArrayList<Member>();if(mc.player==null)return result;
        result.add(new Member(mc.player,RpgClient.state));RpgClient.WATCHED.entrySet().stream().sorted(Map.Entry.comparingByKey()).forEach(e->{var state=e.getValue();if(state.has("ally")&&state.get("ally").getAsBoolean()&&mc.level.getEntity(e.getKey()) instanceof net.minecraft.world.entity.player.Player p)result.add(new Member(p,state));});return result.subList(0,Math.min(25,result.size()));}
    public static void render(GuiGraphics g,boolean edit){var list=members();if(list.size()<2&&!edit)return;int count=edit?25:list.size();panel(g,0,0,320,25+(count+4)/5*32);text(g,"团队 · "+list.size()+" / 25",7,7,GOLD);
        for(int i=0;i<count;i++){int x=5+i%5*63,y=25+i/5*32;g.fill(x,y,x+60,y+29,0xD5101B25);frame(g,x,y,60,29,LINE);if(i>=list.size()){text(g,"空位",x+22,y+5,MUTED);continue;}
            var m=list.get(i);String icon=m.state.has("roleIcon")?m.state.get("roleIcon").getAsString():"SWORD";SkillDefinition.VisualShape shape;try{shape=SkillDefinition.VisualShape.valueOf(icon);}catch(RuntimeException ex){shape=SkillDefinition.VisualShape.SWORD;}
            if(!Jx3UiSkin.draw(g,"role/"+icon.toLowerCase(Locale.ROOT),x+2,y+2,12,12)){var symbol=new SkillDefinition();symbol.id="mirror_moon_engine:forms/role";symbol.visual.shape=shape;SkillIcons.draw(g,symbol,x+2,y+2,12);}
            text(g,UiFonts.get().plainSubstrByWidth(m.entity.getName().getString(),42),x+16,y+3,TEXT);double hp=m.state.has("health")?m.state.get("health").getAsDouble():m.entity.getHealth();double max=m.state.has("maxHealth")?m.state.get("maxHealth").getAsDouble():m.entity.getMaxHealth();meter(g,x+3,y+14,54,7,hp/Math.max(1,max),m.entity.isAlive()?JADE:RED);
            g.pose().pushPose();g.pose().translate(x+30,y+14,2);g.pose().scale(.65f,.65f,1);g.drawCenteredString(UiFonts.get(),Integer.toString((int)Math.ceil(hp)),0,0,TEXT);g.pose().popPose();
            var buffs=m.state.getAsJsonArray("buffs");int n=0;if(buffs!=null)for(var v:buffs){var b=v.getAsJsonObject();if(Set.of("DOT","STUN","KNOCKDOWN","SLOW","SILENCE","DISARM","VULNERABILITY","HEALING_REDUCTION").contains(b.get("type").getAsString())){SkillIcons.effectIcon(g,b.get("type").getAsString(),x+2+n++*7,y+22,6);if(n==7)break;}}
            if(Mod.lockOnTarget==m.entity)frame(g,x-1,y-1,62,31,GOLD);
        }
    }
    public static boolean click(Minecraft mc,double mx,double my){var layout=HudSettings.get();if(!layout.parts.get(HudLayout.Part.PARTY).visible)return false;var r=layout.rect(HudLayout.Part.PARTY,mc.getWindow().getGuiScaledWidth(),mc.getWindow().getGuiScaledHeight());double x=(mx-r.x())/r.scale()-5,y=(my-r.y())/r.scale()-25;var list=members();if(list.size()<2||x<0||x>=315||y<0||y>=160)return false;int i=(int)(y/32)*5+(int)(x/63);if(i<list.size()&&x%63<60&&y%32<29){Mod.lockOnTarget=list.get(i).entity;return true;}return false;}
}
