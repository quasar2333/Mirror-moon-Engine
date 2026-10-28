package com.ultimate_kevin.mirror_moon_engine.rpg.client;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.world.item.ItemStack;
import java.util.List;
import java.util.ArrayList;

/** Original DrawItemMoneyBuy's required-item count/icon rows, backed by server quotes. */
final class Jx3ShopItemCosts {
    record Cost(ItemStack item,int available) {}
    record Hit(Cost cost,int x,int y,int width) {boolean contains(double mx,double my){return mx>=x&&mx<x+width&&my>=y-1&&my<y+10;}}
    private Jx3ShopItemCosts() {}
    static List<Hit> draw(GuiGraphics g,List<Cost> costs,int amount,int x,int y,int width,int scheme,boolean balance){
        var font=Jx3UiSkin.font(scheme);var numbers=costs.stream().map(c->Integer.toString(balance?c.available:c.item.getCount()*amount)).toList();
        int size=0;for(String text:numbers)size+=font.width(text)+12;
        int cursor=x+Math.max(0,width-size);
        var hits=new ArrayList<Hit>();
        for(int i=0;i<costs.size();i++){
            var cost=costs.get(i);String text=numbers.get(i);int color=!balance&&(long)cost.item.getCount()*amount>cost.available?0xFFDF7770:0xFFE3D9BA;
            hits.add(new Hit(cost,cursor,y,font.width(text)+12));
            g.drawString(font,text,cursor,y,color,false);cursor+=font.width(text)+1;
            g.pose().pushPose();g.pose().translate(cursor,y-1,0);g.pose().scale(.5f,.5f,1);Jx3GuiGraphics.objectIcon(g,cost.item,0,0,null);g.pose().popPose();cursor+=11;
        }
        return List.copyOf(hits);
    }
}
