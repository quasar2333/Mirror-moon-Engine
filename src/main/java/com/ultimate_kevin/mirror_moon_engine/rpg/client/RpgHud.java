package com.ultimate_kevin.mirror_moon_engine.rpg.client;

import com.google.gson.*;
import com.mojang.blaze3d.vertex.*;
import com.mojang.blaze3d.systems.RenderSystem;
import com.ultimate_kevin.mirror_moon_engine.ClientInit;
import com.ultimate_kevin.mirror_moon_engine.mod.Mod;
import com.ultimate_kevin.mirror_moon_engine.rpg.model.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.LivingEntity;
import java.util.*;
import static com.ultimate_kevin.mirror_moon_engine.rpg.client.WorkshopTheme.*;
import static com.ultimate_kevin.mirror_moon_engine.rpg.model.HudLayout.Part.*;

/** Movable MMO unit frames, two action bars, focus, statuses, encounter list and combat feedback. */
public final class RpgHud {
    private RpgHud(){}
    private static int accent=JADE,trim=BRONZE;
    private static void hudPanel(GuiGraphics g,int x,int y,int w,int h){panel(g,x,y,w,h);frame(g,x,y,w,h,trim);g.fill(x+4,y+3,x+w-4,y+4,accent&0xFFFFFF|0x60000000);}

    public static boolean shown(){var mc=Minecraft.getInstance();return RpgClient.ready&&RpgClient.connected()&&mc.player!=null&&!mc.options.hideGui&&mc.screen==null;}
    private static double elapsed(){return Math.max(0,Math.min(20,(System.nanoTime()-RpgClient.stateReceived)/1e9*20));}
    public static String partName(HudLayout.Part part){return switch(part){case PLAYER->"角色头像";case TARGET->"目标头像";case FOCUS->"焦点目标";case PRIMARY->"主技能栏";case SECONDARY->"副技能栏";case CUSTOM1->"自定义快捷栏一";case CUSTOM2->"自定义快捷栏二";case CAST->"运功进度";case BUFFS->"自身增益";case DEBUFFS->"自身负面效果";case TARGET_BUFFS->"目标增益";case TARGET_DEBUFFS->"目标负面效果";case ENEMIES->"附近敌人";case FEED->"战斗统计";case PARTY->"队伍 / 团队";case CHAT->"聊天频道";case GCD->"角色公共冷却";case MOUNT_RESOURCE->"坐骑气力";case MINIMAP->"小地图";case RESOURCES,RESOURCE2,RESOURCE3,RESOURCE4->resourceName(part);};}
    public static void render(GuiGraphics g,float partial){var mc=Minecraft.getInstance();if(mc.screen instanceof Jx3HudLayoutScreen||mc.screen instanceof HudLayoutScreen)return;if(Jx3UiSkin.hudReady()&&RpgClient.ready&&RpgClient.connected()&&mc.player!=null&&!mc.options.hideGui){Jx3Hud.render(g,partial,HudSettings.get(),false);return;}if(shown())render(g,partial,HudSettings.get(),false);}
    public static void render(GuiGraphics g,float partial,HudLayout layout,boolean edit){
        if(Jx3UiSkin.hudReady()){Jx3Hud.render(g,partial,layout,edit);return;}var mc=Minecraft.getInstance();if(mc.player==null)return;accent=switch(layout.theme){case "GOLD"->GOLD;case "INK"->0xFFB6CBD3;default->JADE;};trim=switch(layout.theme){case "GOLD"->0xFFAF8B4D;case "INK"->0xFF657D89;default->BRONZE;};
        for(var part:HudLayout.Part.values()){
            var settings=layout.parts.get(part);if(!settings.visible&&!edit||part==SECONDARY&&!layout.showSecondBar&&!edit)continue;
            var r=layout.rect(part,g.guiWidth(),g.guiHeight());g.pose().pushPose();g.pose().translate(r.x(),r.y(),0);g.pose().scale(r.scale(),r.scale(),1);
            switch(part){
                case PLAYER->unit(g,mc.player,RpgClient.state,false,false,edit);
                case TARGET->{if(Mod.lockOnTarget instanceof LivingEntity target&&target.isAlive())unit(g,target,RpgClient.WATCHED.get(target.getId()),true,false,edit);else if(edit)placeholder(g,"目标头像",176,60);}
                case FOCUS->{var e=mc.level.getEntity(RpgClient.focusId);if(e instanceof LivingEntity target&&target.isAlive())unit(g,target,RpgClient.WATCHED.get(target.getId()),true,true,edit);else if(edit)placeholder(g,"H 设置焦点",176,60);}
                case PRIMARY->bar(g,0,layout,edit);
                case SECONDARY->bar(g,8,layout,edit);
                case CAST->{if(!cast(g,RpgClient.state.getAsJsonObject("cast"),212,elapsed())&&edit)placeholder(g,"运功进度 / 引导",212,29);}
                case BUFFS->buffs(g,RpgClient.state.getAsJsonArray("buffs"),0,0,8,edit);
                case ENEMIES->enemies(g,edit);
                case FEED->CombatJournal.render(g,edit);
                case PARTY->PartyFrames.render(g,edit);
                case CHAT->RpgChat.render(g,edit);
                case GCD->globalCooldown(g,edit);
                case RESOURCES,RESOURCE2,RESOURCE3,RESOURCE4,MOUNT_RESOURCE->resource(g,part,edit);
            }
            g.pose().popPose();
        }
        if(!edit){
            if(System.currentTimeMillis()<RpgClient.messageUntil){String message=UiFonts.get().plainSubstrByWidth(RpgClient.message,Math.min(310,g.guiWidth()-40));int w=UiFonts.get().width(message)+28,x=(g.guiWidth()-w)/2,y=Math.min(76,Math.max(6,g.guiHeight()/4));int color=RpgClient.messageSuccess?JADE:RED;g.fillGradient(x,y,x+w,y+22,0xEE17262C,0xDD0D171E);frame(g,x,y,w,22,0x80687E73);g.fill(x,y+2,x+2,y+20,color);diamond(g,x+11,y+10,2,color);text(g,message,x+21,y+7,TEXT);}
            double mx=mc.mouseHandler.xpos()*g.guiWidth()/mc.getWindow().getScreenWidth(),my=mc.mouseHandler.ypos()*g.guiHeight()/mc.getWindow().getScreenHeight();
            if(Mod.isCameraActive(mc)){int slot=slotAt(layout,mx,my,g.guiWidth(),g.guiHeight());if(slot>=0&&RpgClient.slot(slot)!=null)tooltip(g,RpgClient.slot(slot),(int)mx,(int)my);else hover(g,layout,mx,my);}
            String entry="P 武学  F7 工坊  Shift+U 布局";text(g,entry,Math.max(4,g.guiWidth()-UiFonts.get().width(entry)-6),g.guiHeight()-12,MUTED);
        }
    }
    public static HudLayout.Rect rectangle(HudLayout layout,HudLayout.Part part,int width,int height){return Jx3UiSkin.hudReady()?Jx3Hud.rectangle(layout,part,width,height):layout.rect(part,width,height);}
    public static void move(HudLayout layout,HudLayout.Part part,double x,double y,int width,int height){var r=rectangle(layout,part,width,height);var p=layout.parts.get(part);p.originalAnchor=false;p.x=Math.max(0,Math.min(1,x/Math.max(1,width-r.width())));int reserved=part==CHAT&&Jx3ChatPane.ready()?(int)Math.ceil(Jx3ChatPane.reserveDesignHeight()*r.scale()):0;p.y=Math.max(0,Math.min(1,y/Math.max(1,height-r.height()-reserved)));}
    private static void placeholder(GuiGraphics g,String label,int w,int h){panel(g,0,0,w,h);text(g,label,8,8,MUTED);}
    private static void globalCooldown(GuiGraphics g,boolean edit){
        var clocks=RpgClient.state.getAsJsonObject("gcd");if(clocks==null&&!edit)return;
        hudPanel(g,0,0,212,34);double total=clocks==null?30:clocks.get("total").getAsDouble();
        for(int i=0;i<2;i++){String key=i==0?"attack":"movement";double remaining=clocks==null?(i==0?18:8):Math.max(0,clocks.get(key).getAsDouble()-elapsed());int y=5+i*15,color=i==0?accent:GOLD;
            text(g,i==0?"攻击公冷":"位移公冷",7,y,color);meter(g,66,y+1,102,7,remaining/Math.max(1,total),color);text(g,remaining<=0?"就绪":String.format(Locale.ROOT,"%.1fs",remaining/20),174,y,remaining<=0?MUTED:TEXT);
        }
    }
    public static String resourceKey(HudLayout.Part part){
        int index=part==RESOURCES?0:part==RESOURCE2?1:part==RESOURCE3?2:3;
        if(part==MOUNT_RESOURCE)return RpgClient.rules.lightfoot.mountedResource;
        return RpgClient.rules.resources.keySet().stream().filter(key->!key.equals("mana")&&!key.equals(RpgClient.rules.lightfoot.mountedResource)).skip(index).findFirst().orElse("");
    }
    private static String resourceName(HudLayout.Part part){String key=resourceKey(part);return key.isEmpty()?"自定义能量条 "+(part==RESOURCES?1:part==RESOURCE2?2:part==RESOURCE3?3:4):RpgClient.rules.resources.get(key).name()+" · 独立能量条";}
    public static boolean partActive(HudLayout.Part part){var mc=Minecraft.getInstance();return switch(part){
        case RESOURCES,RESOURCE2,RESOURCE3,RESOURCE4->!resourceKey(part).isEmpty();
        case MINIMAP->Jx3Minimap.ready();
        case MOUNT_RESOURCE->mc.player!=null&&mc.player.isPassenger()&&RpgClient.rules.resources.containsKey(resourceKey(part));
        case TARGET->Mod.lockOnTarget instanceof LivingEntity target&&target.isAlive();
        case FOCUS->mc.level!=null&&mc.level.getEntity(RpgClient.focusId) instanceof LivingEntity target&&target.isAlive();
        case CAST->RpgClient.state.has("cast")&&RpgClient.state.getAsJsonObject("cast").has("total");
        default->true;
    };}
    private static void resource(GuiGraphics g,HudLayout.Part part,boolean edit){
        String key=resourceKey(part);if(key.isEmpty()){if(edit)placeholder(g,resourceName(part),176,27);return;}
        if(part==MOUNT_RESOURCE&&!edit&&!partActive(part))return;
        var definition=RpgClient.rules.resources.get(key);var values=RpgClient.state.getAsJsonObject("resources");
        if(definition==null){if(edit)placeholder(g,"坐骑气力",176,27);return;}
        double value=values!=null&&values.has(key)?values.get(key).getAsDouble():0;
        int color=part==MOUNT_RESOURCE?0xFF88CFFA:key.equals(RpgClient.rules.lightfoot.resource)?JADE:part==RESOURCES?GOLD:0xFFBFA7E8;
        hudPanel(g,0,0,176,27);text(g,UiFonts.get().plainSubstrByWidth(definition.name(),72),7,5,color);
        String amount=String.format(Locale.ROOT,"%.0f / %.0f",value,definition.maximum());text(g,UiFonts.get().plainSubstrByWidth(amount,85),86,5,TEXT);
        meter(g,7,18,162,5,value/definition.maximum(),color);
    }
    private static void unit(GuiGraphics g,LivingEntity entity,JsonObject state,boolean target,boolean focus,boolean edit){
        var mc=Minecraft.getInstance();hudPanel(g,0,0,176,60);g.fillGradient(3,3,48,56,0xD040524D,0xD00B1B21);frame(g,3,3,45,54,BRONZE);
        g.flush();InventoryScreen.renderEntityInInventoryFollowsAngle(g,26,52,19,.2f,.03f,entity);
        String name=UiFonts.get().plainSubstrByWidth(entity.getDisplayName().getString(),106);text(g,name,54,6,focus?GOLD:TEXT);
        String level=entity instanceof net.minecraft.world.entity.player.Player p?"Lv "+(state!=null&&state.has("level")?state.get("level").getAsInt():state!=null&&state.has("stats")?state.getAsJsonObject("stats").get("level").getAsInt():1):entity.getMobType()==net.minecraft.world.entity.MobType.UNDEAD?"异兽":"江湖";text(g,level,7,48,GOLD);
        boolean mount=RpgClient.protectedMount(entity);
        int healthColor=target&&!mc.player.isAlliedTo(entity)?0xFFD17F70:0xFF78C3A5;
        if(mount){text(g,"坐骑",54,23,JADE);text(g,"无敌",144,23,GOLD);g.fill(54,38,169,39,0x605B7E71);}
        else{meter(g,54,19,115,11,entity.getHealth()/entity.getMaxHealth(),healthColor);g.drawCenteredString(UiFonts.get(),(int)Math.ceil(entity.getHealth())+" / "+(int)entity.getMaxHealth(),111,21,TEXT);}
        JsonObject resources=state==null?null:state.getAsJsonObject("resources");
        var mana=RpgClient.rules.resources.get("mana");if(mana!=null&&!mount){double value=resources!=null&&resources.has("mana")?resources.get("mana").getAsDouble():0;
            meter(g,54,35,115,5,value/mana.maximum(),0xFF61B9D8);
        }
        if(target){text(g,String.format(Locale.ROOT,"%.1f 格",mc.player.distanceTo(entity)),125,49,MUTED);text(g,focus?"焦点 · H":"选中目标",54,49,focus?GOLD:MUTED);}
        else {text(g,"饱食 "+mc.player.getFoodData().getFoodLevel()+"  护甲 "+mc.player.getArmorValue(),54,49,MUTED);if(mc.player.getAirSupply()<mc.player.getMaxAirSupply())text(g,"气息 "+mc.player.getAirSupply()/20,54,42,RED);}
        if(state!=null&&target){buffs(g,state.getAsJsonArray("buffs"),0,64,8,false);var casting=state.getAsJsonObject("cast");g.pose().pushPose();g.pose().translate(0,116,0);cast(g,casting,176,Math.min(20,(System.nanoTime()-RpgClient.watchedReceived)/1e9*20));g.pose().popPose();
            if(state.has("target")){var victim=mc.level.getEntity(state.get("target").getAsInt());if(victim!=null)text(g,"→ "+UiFonts.get().plainSubstrByWidth(victim.getName().getString(),100),5,148,MUTED);}
        }
    }
    private static void bar(GuiGraphics g,int offset,HudLayout layout,boolean edit){
        var mc=Minecraft.getInstance();g.fillGradient(0,0,262,37,0xEA253832,0xE80C191D);frame(g,0,0,262,37,trim);g.fill(4,1,258,2,0x707EBAA3);g.fill(5,35,257,36,0x806C7D65);
        for(int i=0;i<8;i++){
            int slot=offset+i,x=8+i*31,y=3;var skill=RpgClient.slot(slot);if(skill==null){g.fill(x,y,x+28,y+28,0xFF101B23);frame(g,x,y,28,28,LINE);}else{
                SkillIcons.draw(g,skill,x,y,28);JsonObject status=RpgClient.state.getAsJsonArray("slots").get(slot).getAsJsonObject();double cd=Math.max(0,status.get("cooldown").getAsDouble()-elapsed()),gcd=Math.max(0,status.get("gcd").getAsDouble()-elapsed());int charges=status.get("charges").getAsInt();
                if(charges==0&&cd>0){radial(g,x,y,28,cd/Math.max(1,skill.cooldownTicks),0xD508101B);g.drawCenteredString(UiFonts.get(),String.format(Locale.ROOT,cd>40?"%.0f":"%.1f",cd/20),x+14,y+11,TEXT);}
                else if(gcd>0)radial(g,x,y,28,gcd/Math.max(1,status.has("gcdTotal")?status.get("gcdTotal").getAsDouble():30),0x98101A23);
                if(skill.charges>1){g.fill(x+19,y+18,x+28,y+28,0xBA091018);text(g,""+charges,x+21,y+19,GOLD);}
                boolean enough=hasCastResources(skill);
                boolean required=skill.requiresBuff.isEmpty()||RpgClient.state.has("buffs")&&java.util.stream.StreamSupport.stream(RpgClient.state.getAsJsonArray("buffs").spliterator(),false).anyMatch(b->b.getAsJsonObject().get("key").getAsString().equals(skill.requiresBuff));
                required=required&&castReady(skill);
                if(!enough||!required)g.fill(x,y,x+28,y+28,0x90383B52);
                if(skill.targetMode==SkillDefinition.TargetMode.ENEMY&&Mod.lockOnTarget!=null&&mc.player.distanceTo(Mod.lockOnTarget)>skill.range)frame(g,x,y,28,28,RED);
                if(!skill.requiresBuff.isEmpty()&&required&&charges>0){frame(g,x-1,y-1,30,30,GOLD);g.fill(x,y,x+28,y+1,0xFFFFE5A2);}
                if(RpgClient.aimingSlot==slot)glowFrame(g,x-1,y-1,30,30,JADE);
            }
            String key=layout.numberKeys&&offset==0?""+(i+1):binding(slot);String label=UiFonts.get().plainSubstrByWidth(key,28);g.fill(x,y+25,x+Math.min(28,UiFonts.get().width(label)+4),y+34,0xCB0B1319);text(g,label,x+2,28,TEXT);
        }
    }
    public static boolean castReady(SkillDefinition skill){
        if(RpgClient.inCombat()&&RpgClient.rules.lightfoot.containsSkill(skill.id))return false;
        if(!SkillBookScreen.active(skill)||SkillBookScreen.rank(skill)<1)return false;
        var state=RpgClient.state;var buffs=new java.util.LinkedHashMap<String,Integer>();
        if(state.has("buffs"))for(var v:state.getAsJsonArray("buffs")){var b=v.getAsJsonObject();if(persistent(b)||b.get("remaining").getAsDouble()>elapsed())buffs.put(b.get("key").getAsString(),b.get("stacks").getAsInt());}
        var mc=Minecraft.getInstance();var context=new SkillRequirements.Context(){
            public int buffStacks(String key){return buffs.getOrDefault(key,0);}public double resource(String key){var r=state.getAsJsonObject("resources");return r!=null&&r.has(key)?r.get(key).getAsDouble():0;}
            public double healthRatio(){return mc.player.getHealth()/mc.player.getMaxHealth();}public int level(){return state.has("stats")?state.getAsJsonObject("stats").get("level").getAsInt():1;}
            public int rank(String id){var s=RpgClient.LIBRARY.get(id);return s==null?0:SkillBookScreen.rank(s);}public boolean tag(String key){return mc.player.getTags().contains(key);}
            public String heldItem(){return net.minecraftforge.registries.ForgeRegistries.ITEMS.getKey(mc.player.getMainHandItem().getItem()).toString();}public double distance(){return Mod.lockOnTarget==null?0:mc.player.distanceTo(Mod.lockOnTarget);}
        };
        return context.level()>=skill.growth.minimumLevel&&(skill.forbidsBuff.isEmpty()||context.buffStacks(skill.forbidsBuff)==0)&&skill.castRequirements.matches(context);
    }
    public static String binding(int slot){int keySlot=Jx3ActionBars.expanded()&&slot>=80?slot-64:slot;if(keySlot<0||keySlot>=ClientInit.skills.length)return "";var b=ClientInit.skills[keySlot];if(b==null||b.isUnbound())return "";String key=b.getKey().getDisplayName().getString();if(b.getKeyModifier()!=net.minecraftforge.client.settings.KeyModifier.NONE)key=b.getKeyModifier().name().substring(0,1)+"+"+key;return key;}
    private static boolean cast(GuiGraphics g,JsonObject cast,int w,double elapsed){if(cast==null||!cast.has("total"))return false;hudPanel(g,0,0,w,29);var skill=cast.has("id")?RpgClient.LIBRARY.get(cast.get("id").getAsString()):null;SkillIcons.draw(g,skill,3,3,23);double total=cast.get("total").getAsDouble(),remaining=Math.max(0,total-cast.get("elapsed").getAsDouble()-elapsed),fraction=1-remaining/Math.max(1,total);if(cast.get("channel").getAsBoolean())fraction=1-fraction;meter(g,31,17,w-38,7,fraction,accent);text(g,UiFonts.get().plainSubstrByWidth(ServerDisplayNames.cast(cast),w-74),32,5,TEXT);text(g,String.format(Locale.ROOT,"%.1fs",remaining/20),w-33,5,GOLD);return true;}
    private static boolean persistent(JsonObject buff){return buff.has("persistent")&&buff.get("persistent").getAsBoolean();}
    private static void buffs(GuiGraphics g,JsonArray buffs,int x,int y,int columns,boolean edit){
        if(buffs==null||buffs.isEmpty()){if(edit)placeholder(g,"状态图标 / 层数 / 剩余时间",160,48);return;}
        int count=0;for(var value:buffs){if(count>=columns*2)break;var b=value.getAsJsonObject();int bx=x+(count%columns)*20,by=y+(count/columns)*25;count++;if(CombatState.KEY.equals(b.get("key").getAsString()))SkillIcons.tile(g,0,bx,by,18);else SkillIcons.statusIcon(g,b,bx,by,18);int stacks=b.get("stacks").getAsInt();if(stacks>1)text(g,""+stacks,bx+10,by+8,GOLD);double seconds=Math.max(0,b.get("remaining").getAsDouble()-elapsed())/20;text(g,persistent(b)?"常驻":seconds>=60?(int)(seconds/60)+"m":""+(int)Math.ceil(seconds),bx+2,by+18,JADE);}
    }
    private static void enemies(GuiGraphics g,boolean edit){var mc=Minecraft.getInstance();var list=CombatViewCache.enemies();if(list.isEmpty()&&!edit)return;panel(g,0,0,117,edit?112:Math.max(42,23+list.size()*17));text(g,"附近目标",7,7,GOLD);for(int i=0;i<list.size();i++){var e=list.get(i);int y=25+i*17;boolean selected=Mod.lockOnTarget==e;if(selected)g.fill(3,y-3,114,y+13,0x803D5E53);text(g,UiFonts.get().plainSubstrByWidth(e.getName().getString(),85),7,y,TEXT);meter(g,7,y+10,103,3,e.getHealth()/e.getMaxHealth(),selected?GOLD:0xFFC66B5C);}}
    public static boolean hasCastResources(SkillDefinition skill){
        var player=Minecraft.getInstance().player;var values=RpgClient.state.getAsJsonObject("resources");
        return RpgClient.rules.lightfoot.castCosts(skill,player!=null&&player.isPassenger()).entrySet().stream().allMatch(e->values!=null&&values.has(e.getKey())&&values.get(e.getKey()).getAsDouble()>=e.getValue());
    }
    public static void tooltip(GuiGraphics g,SkillDefinition skill,int mouseX,int mouseY){
        var mc=Minecraft.getInstance();int w=Math.min(232,g.guiWidth()-12);var allLines=UiFonts.get().split(Component.literal(skill.description),w-18);var lines=allLines.subList(0,Math.min(allLines.size(),Math.max(1,(g.guiHeight()-94)/10)));int h=75+lines.size()*10;int x=Math.max(4,Math.min(g.guiWidth()-w-4,mouseX-w/2)),y=Math.max(4,mouseY-h-9);g.pose().pushPose();g.pose().translate(0,0,500);panel(g,x,y,w,h);SkillIcons.draw(g,skill,x+7,y+7,31);text(g,UiFonts.get().plainSubstrByWidth(skill.name,w-54),x+46,y+9,GOLD);text(g,SkillEditorScreen.label(skill.castMode)+" · "+SkillEditorScreen.label(skill.targetMode),x+46,y+23,MUTED);divider(g,x+8,y+43,w-16);text(g,"距离 "+skill.range+"格  调息 "+skill.cooldownTicks/20.0+"s",x+9,y+50,JADE);for(int i=0;i<lines.size();i++)g.drawString(UiFonts.get(),lines.get(i),x+9,y+65+i*10,TEXT,false);g.pose().popPose();
    }
    private static void hover(GuiGraphics g,HudLayout layout,double mx,double my){
        var mc=Minecraft.getInstance();for(var part:List.of(BUFFS,PLAYER,TARGET,FOCUS)){
            if(!layout.parts.get(part).visible)continue;var rect=layout.rect(part,g.guiWidth(),g.guiHeight());double x=(mx-rect.x())/rect.scale(),y=(my-rect.y())/rect.scale();
            JsonObject state=part==BUFFS||part==PLAYER?RpgClient.state:part==TARGET&&Mod.lockOnTarget!=null?RpgClient.WATCHED.get(Mod.lockOnTarget.getId()):part==FOCUS?RpgClient.WATCHED.get(RpgClient.focusId):null;if(state==null)continue;
            if(part==BUFFS||part==TARGET||part==FOCUS){var list=state.getAsJsonArray("buffs");double by=y-(part==BUFFS?0:64);if(list!=null&&x>=0&&x<160&&by>=0&&by<50){int index=(int)(by/25)*8+(int)(x/20);if(index<Math.min(16,list.size())&&x%20<18&&by%25<18){var b=list.get(index).getAsJsonObject();double clock=part==BUFFS?elapsed():Math.min(20,(System.nanoTime()-RpgClient.watchedReceived)/1e9*20);popup(g,List.of(ServerDisplayNames.effect(b),SkillEditorScreen.label(SkillDefinition.EffectType.valueOf(b.get("type").getAsString())),persistent(b)?(b.has("nativeEffect")?"常驻状态":"随实际上下坐骑自动变化"):CombatState.KEY.equals(b.get("key").getAsString())?"战斗中禁用大轻功，伤害重置 20 秒":(b.has("nativeEffect")?"等级 ":"层数 ")+b.get("stacks").getAsInt()+" · 剩余 "+String.format(Locale.ROOT,"%.1f",Math.max(0,b.get("remaining").getAsDouble()-clock)/20)+" 秒"),(int)mx,(int)my);return;}}}
            if(part!=BUFFS&&x>=54&&x<=169&&y>=35&&y<41&&state.has("resources")&&state.getAsJsonObject("resources").has("mana")&&RpgClient.rules.resources.containsKey("mana")){var mana=RpgClient.rules.resources.get("mana");double value=state.getAsJsonObject("resources").get("mana").getAsDouble();popup(g,List.of(mana.name(),String.format(Locale.ROOT,"%.0f / %.0f",value,mana.maximum())),(int)mx,(int)my);return;}
        }
    }
    private static void popup(GuiGraphics g,List<String> lines,int mx,int my){var f=UiFonts.get();int w=Math.min(g.guiWidth()-10,lines.stream().mapToInt(f::width).max().orElse(90)+18),h=lines.size()*13+14,x=Math.max(4,Math.min(g.guiWidth()-w-4,mx-w/2)),y=Math.max(4,my-h-6);g.pose().pushPose();g.pose().translate(0,0,500);panel(g,x,y,w,h);for(int i=0;i<lines.size();i++)text(g,f.plainSubstrByWidth(lines.get(i),w-16),x+8,y+8+i*13,i==0?GOLD:TEXT);g.pose().popPose();}
    public static int slotAt(HudLayout layout,double mx,double my,int w,int h){if(Jx3UiSkin.hudReady())return Jx3Hud.slotAt(layout,mx,my,w,h);for(var part:List.of(PRIMARY,SECONDARY)){if(!layout.parts.get(part).visible||part==SECONDARY&&!layout.showSecondBar)continue;var r=layout.rect(part,w,h);double x=(mx-r.x())/r.scale(),y=(my-r.y())/r.scale();if(y>=3&&y<31&&x>=8&&x<253){int i=(int)((x-8)/31);if(i<8&&x<8+i*31+28)return i+(part==SECONDARY?8:0);}}return -1;}
    public static boolean click(Minecraft mc,int button){if(!shown())return false;double mx=mc.mouseHandler.xpos()*mc.getWindow().getGuiScaledWidth()/mc.getWindow().getScreenWidth(),my=mc.mouseHandler.ypos()*mc.getWindow().getGuiScaledHeight()/mc.getWindow().getScreenHeight();
        if(Jx3UiSkin.hudReady()&&Jx3PartyFrames.click(mc,mx,my,button))return true;
        if(Jx3UiSkin.hudReady()&&Jx3Buffs.click(mc,mx,my,button))return true;
        if(button!=0)return Jx3UiSkin.hudReady()&&(Jx3Hud.clickUnits(mc,mx,my,button)||Jx3ActionBars.clickControls(mc,mx,my,button));
        // The raid frame must receive clicks before covered action-bar cells.
        if(Jx3UiSkin.hudReady()&&Jx3Minimap.click(mc,mx,my))return true;
        if(Jx3UiSkin.hudReady()&&Jx3ActionBars.clickControls(mc,mx,my))return true;
        int slot=slotAt(HudSettings.get(),mx,my,mc.getWindow().getGuiScaledWidth(),mc.getWindow().getGuiScaledHeight());if(slot>=0){RpgClient.castSlot(slot);return true;}
        if(Jx3UiSkin.hudReady())return Jx3Hud.clickUnits(mc,mx,my)||Jx3ChatPane.click(mx,my,button);if(PartyFrames.click(mc,mx,my)||RpgChat.click(mc,mx,my))return true;
        var r=HudSettings.get().rect(ENEMIES,mc.getWindow().getGuiScaledWidth(),mc.getWindow().getGuiScaledHeight());if(HudSettings.get().parts.get(ENEMIES).visible&&r.contains(mx,my)){var targets=CombatViewCache.enemies();double row=(my-r.y())/r.scale()-22;int i=(int)(row/17);if(row>=0&&row<85&&i>=0&&i<targets.size()){Mod.lockOnTarget=targets.get(i);return true;}}
        var focus=HudSettings.get().rect(FOCUS,mc.getWindow().getGuiScaledWidth(),mc.getWindow().getGuiScaledHeight());if(HudSettings.get().parts.get(FOCUS).visible&&focus.contains(mx,my)&&mc.level.getEntity(RpgClient.focusId) instanceof LivingEntity e){Mod.lockOnTarget=e;return true;}return false;}
    static void radial(GuiGraphics g,int x,int y,int size,double fraction,int color){fraction=Math.max(0,Math.min(1,fraction));if(fraction<=0)return;g.flush();RenderSystem.enableBlend();RenderSystem.defaultBlendFunc();RenderSystem.setShader(GameRenderer::getPositionColorShader);var b=Tesselator.getInstance().getBuilder();b.begin(VertexFormat.Mode.TRIANGLES,DefaultVertexFormat.POSITION_COLOR);var matrix=g.pose().last().pose();float cx=x+size/2f,cy=y+size/2f;int steps=Math.max(1,(int)Math.ceil(fraction*64));for(int i=0;i<steps;i++){double a=-Math.PI/2+Math.PI*2*fraction*i/steps,z=-Math.PI/2+Math.PI*2*fraction*(i+1)/steps;double ra=size/2.0/Math.max(Math.abs(Math.cos(a)),Math.abs(Math.sin(a))),rz=size/2.0/Math.max(Math.abs(Math.cos(z)),Math.abs(Math.sin(z)));b.vertex(matrix,cx,cy,0).color(color>>16&255,color>>8&255,color&255,color>>>24).endVertex();b.vertex(matrix,cx+(float)(Math.cos(a)*ra),cy+(float)(Math.sin(a)*ra),0).color(color>>16&255,color>>8&255,color&255,color>>>24).endVertex();b.vertex(matrix,cx+(float)(Math.cos(z)*rz),cy+(float)(Math.sin(z)*rz),0).color(color>>16&255,color>>8&255,color&255,color>>>24).endVertex();}BufferUploader.drawWithShader(b.end());RenderSystem.disableBlend();}
    /** Shared shape symbol for rule diagrams and VFX previews; actual skills use painted icons. */
    public static void icon(GuiGraphics g,SkillDefinition.VisualShape shape,int x,int y,int r,int color){ring(g,x,y,r,r,0,color);diamond(g,x,y,3,GOLD);}
}
