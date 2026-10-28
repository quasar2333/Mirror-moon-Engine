package com.ultimate_kevin.mirror_moon_engine.rpg.client;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.*;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import org.lwjgl.glfw.GLFW;
import java.util.*;
import java.util.function.IntConsumer;

/** Original ItemBuySure art, quantity controls and total quote. Submitting sends intent only. */
final class Jx3ShopPurchaseDialog {
    private final Jx3Layout layout=Jx3UiSkin.layout("shop_buy");
    private final List<AbstractWidget> widgets=new ArrayList<>();
    private final ItemStack item;
    private final List<Jx3ShopItemCosts.Cost> costs;
    private final int maximum,step;
    private final long copper,coin;
    private final IntConsumer accept;
    private final Runnable cancel;
    private int x,y;
    private final EditBox input;
    private final Jx3OriginalButton sure,less,more,moreStep;
    Jx3ShopPurchaseDialog(ItemStack item,long copper,long coin,List<Jx3ShopItemCosts.Cost> costs,int maximum,int step,int width,int height,IntConsumer accept,Runnable cancel){
        Jx3Tooltip.dismiss();
        this.item=item;this.costs=List.copyOf(costs);this.copper=copper;this.coin=coin;this.maximum=maximum;this.step=step;this.accept=accept;this.cancel=cancel;
        x=(width-layout.width()/2)/2;y=(height-layout.height()/2)/2;
        var r=rect("Edit_Quantity");
        input=new Jx3OriginalNumberField(layout,"Edit_Quantity",r,Component.literal("购买数量"));
        input.setValue("1");input.setFocused(true);input.setHighlightPos(0);widgets.add(input);
        less=button("Btn_Less","",()->change(-1));more=button("Btn_More","",()->change(1));
        moreStep=button("Btn_MoreStep","",()->input.setValue(Integer.toString(com.ultimate_kevin.mirror_moon_engine.rpg.model.Jx3ShopFilters.step(Math.max(1,number()),step,maximum))));
        sure=button("Btn_Sure","确定",()->{if(number()>0&&number()<=maximum)accept.accept(number());});button("Btn_Cancel","取消",cancel);
        input.setResponder(s->{
            if(!s.isEmpty()){
                int bounded=Math.max(1,Math.min(maximum,number()));
                if(bounded!=number()){input.setValue(Integer.toString(bounded));return;}
            }
            updateButtons();
        });updateButtons();
    }
    private Jx3Layout.Rect rect(String section){var r=layout.rectangle(section,0,0);return new Jx3Layout.Rect(x+Math.round(r.x()/2f),y+Math.round(r.y()/2f),Math.round(r.width()/2f),Math.round(r.height()/2f));}
    private int number(){try{return new java.math.BigInteger(input.getValue()).min(java.math.BigInteger.valueOf(Integer.MAX_VALUE)).intValue();}catch(NumberFormatException ignored){return 1;}}
    private void updateButtons(){sure.active=number()>0&&number()<=maximum;less.active=number()>1;more.active=moreStep.active=number()<maximum;}
    private void change(int amount){input.setValue(Integer.toString(Math.max(1,Math.min(maximum,number()+amount))));}
    private Jx3OriginalButton button(String section,String label,Runnable action){var r=rect(section);var b=new Jx3OriginalButton(r.x(),r.y(),r.width(),r.height(),"shop_buy/"+section.toLowerCase(Locale.ROOT),label,18,action);widgets.add(b);return b;}
    void resize(int width,int height){int nextX=(width-layout.width()/2)/2,nextY=(height-layout.height()/2)/2;for(var w:widgets)w.setPosition(w.getX()+nextX-x,w.getY()+nextY-y);x=nextX;y=nextY;}
    void render(GuiGraphics g,int mx,int my,float partial){
        if(Jx3ScreenLayers.defer(g,Jx3UiSkin.layout("shop_buy"),()->render(g,mx,my,partial)))return;
        List<Jx3ShopItemCosts.Hit> costHits=List.of();
        g.pose().pushPose();g.pose().translate(0,0,750);
        for(String section:List.of("Image_BgPopUp_Glassmorphism","Image_BgPopUp","Image_BgPopUp_OrnamentCenterUp","Image_BgPopUp_OrnamentCenterDown","Image_Line","Image_PriceBg","Image_SaleItemBg","Image_Quantity")){
            var r=rect(section);Jx3UiSkin.draw(g,"shop_buy/"+section.toLowerCase(Locale.ROOT),r.x(),r.y(),r.width(),r.height());
        }
        Jx3OriginalText.draw(g,layout,"Text_PurchaseTitle","购买物品",x,y,0xFFEAE2CE);
        Jx3OriginalText.draw(g,layout,"Text_Name",item.getHoverName().getString(),x,y,0xFFEAE2CE);
        Jx3OriginalText.draw(g,layout,"Text_Quantity_Title","数量",x,y,0xFFEAE2CE);
        var icon=rect("Box_Item");Jx3ShopScreen.item(g,item,icon);
        var cost=rect("Handle_MoneyBuy");
        if(costs.isEmpty())Jx3ShopScreen.money(g,copper*Math.max(0,number()),coin*Math.max(0,number()),cost.x(),cost.y()+2,cost.width());
        else costHits=Jx3ShopItemCosts.draw(g,costs,Math.max(0,number()),cost.x(),cost.y()+2,cost.width(),layout.number("Text_MoneyBuy1","FontScheme",212),false);
        for(var widget:widgets)widget.render(g,mx,my,partial);
        String image=number()<step?(moreStep.active?"Image_To":"Image_To_Gray"):(moreStep.active?"Image_Add":"Image_Add_Gray");
        var arrow=rect(image);Jx3UiSkin.draw(g,"shop_buy/"+image.toLowerCase(Locale.ROOT),arrow.x(),arrow.y(),arrow.width(),arrow.height());
        Jx3OriginalText.draw(g,layout,"Text_More1",Integer.toString(step),x,y,0xFFEAE2CE);g.pose().popPose();
        for(var hit:costHits)if(hit.contains(mx,my)){g.renderTooltip(Jx3UiSkin.font(18),hit.cost().item(),mx,my);return;}
        if(mx>=icon.x()&&mx<icon.x()+icon.width()&&my>=icon.y()&&my<icon.y()+icon.height())g.renderTooltip(Jx3UiSkin.font(18),item,mx,my);
    }
    void click(double x,double y,int button){for(var w:widgets)if(w.mouseClicked(x,y,button)){input.setFocused(w==input);return;}}
    void release(double x,double y,int button){widgets.forEach(w->w.mouseReleased(x,y,button));}
    boolean key(int key,int scan,int modifiers){if(key==GLFW.GLFW_KEY_ESCAPE){cancel.run();return true;}if(key==GLFW.GLFW_KEY_ENTER||key==GLFW.GLFW_KEY_KP_ENTER){if(sure.active)accept.accept(number());return true;}input.keyPressed(key,scan,modifiers);return true;}
    boolean typed(char value,int modifiers){return input.charTyped(value,modifiers);}
    EditBox input(){return input;}
    Jx3Layout.Rect controlHit(String section){return rect(section);}
}
