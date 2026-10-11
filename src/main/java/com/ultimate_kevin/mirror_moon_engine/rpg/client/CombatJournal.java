package com.ultimate_kevin.mirror_moon_engine.rpg.client;

import com.google.gson.JsonObject;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import java.util.*;
import static com.ultimate_kevin.mirror_moon_engine.rpg.client.WorkshopTheme.*;

/** A bounded rolling combat log from server confirmed outcomes. */
public final class CombatJournal {
    private record Entry(String target,double amount,boolean heal,boolean crit,boolean incoming,long time){}
    private static final Deque<Entry> entries=new ArrayDeque<>();
    private CombatJournal(){}
    public static void receive(JsonObject data){var mc=Minecraft.getInstance();if(mc.level==null||mc.player==null)return;if(data.has("source")&&data.get("source").getAsInt()!=mc.player.getId()&&data.get("target").getAsInt()!=mc.player.getId())return;boolean incoming=data.has("source")&&data.get("source").getAsInt()!=mc.player.getId();var target=mc.level.getEntity(data.get(incoming?"source":"target").getAsInt());entries.addFirst(new Entry(target==null?"目标":target.getName().getString(),data.get("amount").getAsDouble(),data.get("heal").getAsBoolean(),data.get("critical").getAsBoolean(),incoming,System.currentTimeMillis()));while(entries.size()>64)entries.removeLast();RpgChat.add((incoming?"受到 ":"")+(data.get("heal").getAsBoolean()?"治疗 +":"伤害 −")+Math.round(data.get("amount").getAsDouble())+" · "+(target==null?"目标":target.getName().getString()),"战斗");}
    public static void render(GuiGraphics g,boolean edit){long now=System.currentTimeMillis();entries.removeIf(e->now-e.time>30000);if(entries.isEmpty()&&!edit)return;panel(g,0,0,174,edit?74:Math.max(39,26+Math.min(4,entries.size())*11));double damage=entries.stream().filter(e->!e.heal&&!e.incoming).mapToDouble(e->e.amount).sum();text(g,"战斗记录",7,7,GOLD);text(g,"输出 "+Math.round(damage),95,7,JADE);int i=0;for(var e:entries){if(i>=4)break;text(g,UiFonts.get().plainSubstrByWidth((e.incoming?"受到 ":"")+(e.heal?"+":"−")+Math.round(e.amount)+(e.crit?" 会心":"")+"  "+e.target,159),7,24+i++*11,e.heal?JADE:e.crit?GOLD:TEXT);}}
    public static void clear(){entries.clear();}
}
