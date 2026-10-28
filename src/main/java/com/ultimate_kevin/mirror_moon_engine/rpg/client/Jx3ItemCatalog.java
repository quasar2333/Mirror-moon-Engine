package com.ultimate_kevin.mirror_moon_engine.rpg.client;

import com.ultimate_kevin.mirror_moon_engine.rpg.network.RpgNetwork;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import org.lwjgl.glfw.GLFW;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** Vanilla item browser inside the bag; all grants are checked and performed by the server. */
final class Jx3ItemCatalog {
    private static final int COLUMNS=10,ROWS=5,STEP=23,WIDTH=252,HEIGHT=194;
    private final Runnable close;
    private final List<ItemStack> items=new ArrayList<>();
    private final List<Jx3OriginalButton> buttons=new ArrayList<>();
    private Jx3OriginalEditBox search;
    private int left,top,page;
    private List<ItemStack> filtered=List.of();

    Jx3ItemCatalog(int width,int height,Runnable close){
        this.close=close;
        var mc=Minecraft.getInstance();
        for(var item:BuiltInRegistries.ITEM){
            if(!BuiltInRegistries.ITEM.getKey(item).getNamespace().equals("minecraft")||!item.isEnabled(mc.level.enabledFeatures()))continue;
            var stack=new ItemStack(item);if(!stack.isEmpty())items.add(stack);
        }
        resize(width,height);filter("");
    }
    void resize(int width,int height){
        String value=search==null?"":search.getValue();boolean focus=search==null||search.isFocused();
        left=Math.max(0,(width-WIDTH)/2);top=Math.max(0,(height-HEIGHT)/2);
        search=new Jx3OriginalEditBox(Jx3UiSkin.layout("backpack"),"Edit_Search",new Jx3Layout.Rect(left+13,top+23,WIDTH-26,12),Component.literal("搜索原版物品"));
        search.setMaxLength(128);search.setHint(Component.literal("名称或 minecraft:物品ID"));search.setValue(value);search.setResponder(this::filter);search.setFocused(focus);
        buttons.clear();
        buttons.add(new Jx3OriginalButton(left+WIDTH-19,top+1,15,15,"backpack/btn_close","",close));
        buttons.add(new Jx3OriginalButton(left+10,top+HEIGHT-22,40,12,"backpack/btn_cu","上一页",()->turn(-1)));
        buttons.add(new Jx3OriginalButton(left+WIDTH-50,top+HEIGHT-22,40,12,"backpack/btn_cu","下一页",()->turn(1)));
    }
    private void filter(String value){
        String query=value.strip().toLowerCase(Locale.ROOT);
        filtered=items.stream().filter(s->s.getHoverName().getString().toLowerCase(Locale.ROOT).contains(query)
                ||BuiltInRegistries.ITEM.getKey(s.getItem()).toString().contains(query)).toList();page=0;
    }
    private int pages(){return Math.max(1,(filtered.size()+COLUMNS*ROWS-1)/(COLUMNS*ROWS));}
    private void turn(int direction){page=Math.max(0,Math.min(pages()-1,page+direction));}
    boolean contains(double x,double y){return x>=left&&x<left+WIDTH&&y>=top&&y<top+HEIGHT;}
    boolean typing(){return search.isFocused();}
    Jx3OriginalEditBox input(){return search;}
    int matches(){return filtered.size();}
    Jx3Layout.Rect cell(int index){return new Jx3Layout.Rect(left+11+index%COLUMNS*STEP,top+42+index/COLUMNS*STEP,22,22);}
    private int itemAt(double x,double y){for(int i=0;i<COLUMNS*ROWS;i++)if(cell(i).contains(x,y)&&page*COLUMNS*ROWS+i<filtered.size())return page*COLUMNS*ROWS+i;return -1;}
    boolean key(int key,int scan,int modifiers){
        if(key==GLFW.GLFW_KEY_ESCAPE){close.run();return true;}
        if(key==GLFW.GLFW_KEY_ENTER){search.setFocused(false);return true;}
        return search.isFocused()&&(search.keyPressed(key,scan,modifiers)||key!=GLFW.GLFW_KEY_TAB);
    }
    boolean typed(char value,int modifiers){return search.charTyped(value,modifiers);}
    void scroll(double amount){if(amount!=0)turn(amount>0?-1:1);}
    void click(double x,double y,int button){
        for(var control:buttons)if(control.mouseClicked(x,y,button))return;
        search.setFocused(search.isMouseOver(x,y));if(search.isFocused()){search.mouseClicked(x,y,button);return;}
        int index=itemAt(x,y);
        if(index>=0&&(button==0||button==1)){
            if(!Minecraft.getInstance().player.isCreative()){RpgClient.notify("生存模式可查看物品；取用需要创造模式",false);return;}
            RpgNetwork.CHANNEL.sendToServer(new RpgNetwork.InventoryAction(button==1?"catalog_all":"catalog_one",BuiltInRegistries.ITEM.getId(filtered.get(index).getItem())));
        }
    }
    void render(GuiGraphics g,int mx,int my,float partial){
        g.flush();g.pose().pushPose();g.pose().translate(0,0,700);
        try{
            Jx3OriginalImage.draw(g,"backpack/image_hbg",10,255,left,top+16.5f,WIDTH,HEIGHT-16.5f,.5f);
            Jx3OriginalImage.draw(g,"backpack/image_bg_title",10,255,left,top,WIDTH,16.5f,.5f);
            var font=Jx3UiSkin.font(18);
            g.drawString(font,"原版物品",left+11,top+6,0xFFF0E6CE,false);
            Jx3OriginalImage.draw(g,"backpack/image_search",10,230,left+10,top+21,WIDTH-20,16,.5f);
            search.render(g,mx,my,partial);
            for(int i=0;i<COLUMNS*ROWS;i++){
                int index=page*COLUMNS*ROWS+i;var box=cell(i);
                Jx3OriginalImage.draw(g,"backpack/image_bg",0,255,box.x(),box.y(),22,22,.5f);
                if(index>=filtered.size())continue;
                g.pose().pushPose();g.pose().translate(box.x(),box.y(),0);g.pose().scale(22f/16,22f/16,1);
                Jx3GuiGraphics.objectIcon(g,filtered.get(index),0,0,null);g.flush();g.pose().popPose();
                if(box.contains(mx,my))Jx3OriginalImage.draw(g,"box/mouse_over",0,255,box.x(),box.y(),22,22,.5f);
            }
            if(filtered.isEmpty())g.drawString(font,"没有匹配的原版物品",left+12,top+45,0xFFDDD8C1,false);
            String hint=Minecraft.getInstance().player.isCreative()?"左键取 1 个 · 右键取一组":"生存模式 · 仅浏览";
            g.drawString(font,hint,left+11,top+158,0xFFDDD8C1,false);
            g.drawCenteredString(font,(page+1)+" / "+pages(),left+WIDTH/2,top+HEIGHT-20,0xFFE5E5DF);
            buttons.get(1).active=page>0;buttons.get(2).active=page+1<pages();
            for(var button:buttons)button.render(g,mx,my,partial);
            int index=itemAt(mx,my);if(index>=0)g.renderTooltip(font,filtered.get(index),mx,my);
        }finally{g.flush();g.pose().popPose();}
    }
}
