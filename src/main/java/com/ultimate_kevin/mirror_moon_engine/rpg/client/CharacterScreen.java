package com.ultimate_kevin.mirror_moon_engine.rpg.client;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.world.entity.EquipmentSlot;
import java.util.*;
import static com.ultimate_kevin.mirror_moon_engine.rpg.client.WorkshopTheme.*;

/** Live equipment and derived attributes, with a readable actor portrait. */
public final class CharacterScreen extends WorkshopScreen {
    public static net.minecraft.client.gui.screens.Screen create() {
        if(Jx3UiSkin.layout("character")!=null&&Jx3UiSkin.layout("charinfo")!=null&&Jx3UiSkin.layout("charinfomore")!=null){
            if(RpgClient.connected()){
                com.ultimate_kevin.mirror_moon_engine.rpg.network.RpgNetwork.CHANNEL.sendToServer(new com.ultimate_kevin.mirror_moon_engine.rpg.network.RpgNetwork.OpenCharacter());
                return null;
            }
            return new Jx3CharacterScreen(net.minecraft.client.Minecraft.getInstance().player);
        }
        return new CharacterScreen();
    }
    private boolean detail;
    public CharacterScreen(){super("镜月 · 角色");}
    @Override protected void init(){super.init();addRenderableWidget(button(870,25,102,26,"返回江湖",false,this::onClose));addRenderableWidget(button(724,497,238,28,detail?"收起详细属性":"查看详细属性",false,()->{detail=!detail;rebuildWidgets();}));addRenderableWidget(button(35,499,182,28,"打开背包 / 更换装备",true,()->minecraft.setScreen(RpgInventoryScreen.create(minecraft.player))));addRenderableWidget(button(227,499,138,28,"武学与奇穴",false,()->minecraft.setScreen(new SkillBookScreen())));}
    @Override protected void canvas(GuiGraphics g,int mx,int my,float dt){var p=minecraft.player;if(p==null)return;title(g,p.getName().getString(),32,27);var state=RpgClient.state;String role=state.has("role")?state.get("role").getAsString():"江湖";int level=state.has("stats")?state.getAsJsonObject("stats").get("level").getAsInt():1;text(g,role+" · "+level+"级",240,33,JADE);divider(g,24,63,952);panel(g,24,77,677,466);panel(g,716,77,260,466);
        g.fillGradient(116,92,609,481,0xE019242F,0xE009121C);ring(g,359,443,139,30,0,LINE);g.flush();InventoryScreen.renderEntityInInventoryFollowsAngle(g,359,435,148,.20f,.03f,p);
        EquipmentSlot[] slots={EquipmentSlot.HEAD,EquipmentSlot.CHEST,EquipmentSlot.LEGS,EquipmentSlot.FEET,EquipmentSlot.MAINHAND,EquipmentSlot.OFFHAND};String[] labels={"头部","上衣","下装","鞋履","主手","副手"};for(int i=0;i<slots.length;i++){int x=i<4?47:622,y=132+(i<4?i:i-4)*76;g.fill(x,y,x+49,y+49,SHADOW);frame(g,x,y,49,49,BRONZE);var stack=p.getItemBySlot(slots[i]);g.pose().pushPose();g.pose().translate(x+7,y+7,0);g.pose().scale(2.2f,2.2f,1);g.renderItem(stack,0,0);g.pose().popPose();text(g,labels[i],x+10,y+55,MUTED);if(mx>=x&&mx<x+49&&my>=y&&my<y+49&&!stack.isEmpty())g.renderTooltip(font,stack,mx,my);}
        text(g,"气血",733,96,GOLD);meter(g,733,114,224,10,p.getHealth()/p.getMaxHealth(),JADE);text(g,(int)Math.ceil(p.getHealth())+" / "+(int)p.getMaxHealth(),733,135,TEXT);
        var stats=state.getAsJsonObject("stats");String[] keys=detail?new String[]{"constitution","strength","agility","intellect","spirit","attack","spell","defense","critChance","critMultiplier","haste","tenacity","gcdTicks"}:new String[]{"attack","spell","defense","critChance","haste","fixedAttack","gcdTicks"};String[] names=detail?new String[]{"体质","力量","敏捷","智力","精神","攻击","法强","防御","会心","会效","加速","韧性","公共冷却"}:new String[]{"攻击","法强","防御","会心","加速","破招","公共冷却"};for(int i=0;i<keys.length;i++){int y=169+i*(detail?24:39);text(g,names[i],735,y,MUTED);double v=stats!=null&&stats.has(keys[i])?stats.get(keys[i]).getAsDouble():0;if(stats!=null){var derived=com.ultimate_kevin.mirror_moon_engine.rpg.model.SkillCodec.GSON.fromJson(stats,com.ultimate_kevin.mirror_moon_engine.rpg.model.CombatStats.class);v=switch(keys[i]){case "attack"->derived.power(com.ultimate_kevin.mirror_moon_engine.rpg.model.SkillDefinition.DamageKind.PHYSICAL,RpgClient.rules);case "spell"->derived.power(com.ultimate_kevin.mirror_moon_engine.rpg.model.SkillDefinition.DamageKind.SPELL,RpgClient.rules);case "critChance"->derived.criticalChance(RpgClient.rules);case "gcdTicks"->RpgClient.rules.gcd(derived)/20.0;default->v;};}String value=String.format(Locale.ROOT,keys[i].equals("critChance")||keys[i].equals("critMultiplier")||keys[i].equals("tenacity")?"%.1f%%":"%.1f",keys[i].equals("critChance")||keys[i].equals("critMultiplier")||keys[i].equals("tenacity")?v*100:v);if(keys[i].equals("gcdTicks"))value+=" 秒";g.drawString(font,value,955-font.width(value),y,TEXT,false);}
        if(!detail){text(g,"成长进度",733,423,GOLD);double xp=state.has("experience")?state.get("experience").getAsDouble():0,next=state.has("nextLevelExperience")?state.get("nextLevelExperience").getAsDouble():100;meter(g,733,445,224,6,xp/next,GOLD);text(g,(int)xp+" / "+(int)next+" · 修为 "+(state.has("cultivation")?state.get("cultivation").getAsLong():0),733,464,MUTED);}
        text(g,"C 角色 · E 背包 · P 武学",31,572,MUTED);
    }
}
