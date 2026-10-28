package com.ultimate_kevin.mirror_moon_engine.rpg.client;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.*;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.*;
import net.minecraft.world.item.*;
import com.ultimate_kevin.mirror_moon_engine.rpg.network.RpgNetwork;
import java.util.*;
import static com.ultimate_kevin.mirror_moon_engine.rpg.client.WorkshopTheme.*;

/** The native inventory menu retains crafting, armor, recipes, drag, shift-click and hotbar keys. */
public final class RpgInventoryScreen extends InventoryScreen {
    private String search="",category="全部";private boolean lock,split;private EditBox filter;private Button categories,organize,stack,locking,splitting,character;
    public RpgInventoryScreen(Player player){super(player);}
    public static net.minecraft.client.gui.screens.Screen create(Player player) {
        return Jx3UiSkin.backpack() != null ? new Jx3BackpackScreen(player) : new RpgInventoryScreen(player);
    }
    @Override protected void init(){super.init();font=UiFonts.get();topPos=Math.max(34,Math.min(topPos,height-213));filter=edit(font,leftPos,topPos-32,120,22,"搜索物品");filter.setValue(search);filter.setHint(Component.literal("搜索物品"));filter.setResponder(v->search=v);addRenderableWidget(filter);
        categories=addRenderableWidget(button(leftPos+125,topPos-32,50,22,category,false,()->{String[] values={"全部","装备","材料","消耗","其他"};category=values[(Arrays.asList(values).indexOf(category)+1)%values.length];categories.setMessage(Component.literal(category));}));
        organize=addRenderableWidget(button(leftPos,topPos+171,40,20,"整理",true,()->send("sort",-1)));stack=addRenderableWidget(button(leftPos+45,topPos+171,40,20,"堆叠",false,()->send("stack",-1)));
        splitting=addRenderableWidget(button(leftPos+90,topPos+171,40,20,"拆分",false,()->{split=!split;lock=false;splitting.setMessage(Component.literal(split?"拆分 ✓":"拆分"));locking.setMessage(Component.literal("锁定"));}));
        locking=addRenderableWidget(button(leftPos+135,topPos+171,40,20,"锁定",false,()->{lock=!lock;split=false;locking.setMessage(Component.literal(lock?"锁定 ✓":"锁定"));splitting.setMessage(Component.literal("拆分"));}));
        character=addRenderableWidget(button(leftPos+119,Math.max(2,topPos-52),49,17,"角色",false,()->minecraft.setScreen(new CharacterScreen())));
    }
    private void send(String action,int slot){if(RpgClient.connected())RpgNetwork.CHANNEL.sendToServer(new RpgNetwork.InventoryAction(action,slot));}
    private boolean match(ItemStack item){if(item.isEmpty())return search.isBlank()&&category.equals("全部");boolean equipment=item.getItem() instanceof Equipable||item.getItem() instanceof TieredItem;boolean food=item.isEdible()||item.getItem() instanceof PotionItem;boolean material=item.isStackable()&&!food&&!equipment;String kind=equipment?"装备":food?"消耗":material?"材料":"其他";return (category.equals("全部")||kind.equals(category))&&(search.isBlank()||item.getHoverName().getString().toLowerCase(Locale.ROOT).contains(search.toLowerCase(Locale.ROOT))||net.minecraftforge.registries.ForgeRegistries.ITEMS.getKey(item.getItem()).toString().contains(search.toLowerCase(Locale.ROOT)));}
    private Set<Integer> locks(){var result=new HashSet<Integer>();if(RpgClient.state.has("lockedInventory"))for(var v:RpgClient.state.getAsJsonArray("lockedInventory"))result.add(v.getAsInt());return result;}
    @Override protected void renderBg(GuiGraphics g,float partial,int mx,int my){panel(g,leftPos-7,Math.max(2,topPos-56),190,Math.min(height-4,topPos+213)-Math.max(2,topPos-56));if(topPos>=52)text(g,"背 包",leftPos+5,topPos-48,GOLD);text(g,"装备 / 合成",leftPos+78,topPos+5,MUTED);g.fillGradient(leftPos+25,topPos+8,leftPos+77,topPos+79,0xFF233A3A,0xFF0B161F);g.flush();renderEntityInInventoryFollowsMouse(g,leftPos+51,topPos+75,30,leftPos+51-mx,topPos+25-my,minecraft.player);
        text(g,"→",leftPos+137,topPos+38,JADE);
        for(var s:menu.slots){if(!Jx3UiSkin.draw(g,"slot",leftPos+s.x-1,topPos+s.y-1,18,18)){g.fill(leftPos+s.x-1,topPos+s.y-1,leftPos+s.x+17,topPos+s.y+17,SHADOW);frame(g,leftPos+s.x-1,topPos+s.y-1,18,18,LINE);}}
    }
    @Override protected void renderLabels(GuiGraphics g,int mx,int my){}
    @Override public void render(GuiGraphics g,int mx,int my,float partial){filter.setX(leftPos+6);filter.setY(topPos-26);categories.setX(leftPos+125);categories.setY(topPos-32);int[] xx={0,45,90,135};Button[] controls={organize,stack,splitting,locking};for(int i=0;i<controls.length;i++){controls[i].setX(leftPos+xx[i]);controls[i].setY(topPos+171);}character.setX(leftPos+119);character.setY(Math.max(2,topPos-52));
        super.render(g,mx,my,partial);var locked=locks();for(var s:menu.slots)if(s.container==minecraft.player.getInventory()&&s.getContainerSlot()<36){int x=leftPos+s.x,y=topPos+s.y;if(!match(s.getItem()))g.fill(x,y,x+16,y+16,0xB9060C13);if(locked.contains(s.getContainerSlot())){frame(g,x-1,y-1,18,18,GOLD);diamond(g,x+13,y+3,2,GOLD);}}
        if(lock||split){text(g,lock?"点击物品格锁定 / 解锁":"点击物品格取出一半",leftPos,topPos+198,MUTED);}
        else{long copper=RpgClient.state.has("copper")?RpgClient.state.get("copper").getAsLong():0;currency(g,"gold",copper/10000,"金",leftPos+2,topPos+198,GOLD);currency(g,"silver",copper/100%100,"银",leftPos+68,topPos+198,TEXT);currency(g,"copper",copper%100,"铜",leftPos+127,topPos+198,0xFFBD947C);}

    }
    private static void currency(GuiGraphics g,String icon,long value,String label,int x,int y,int color){if(Jx3UiSkin.draw(g,"currency/"+icon,x,y-1,10,10))text(g,Long.toString(value),x+12,y,color);else text(g,value+" "+label,x,y,color);}
    @Override protected void slotClicked(Slot slot,int id,int button,ClickType type){if(slot!=null&&lock&&slot.container==minecraft.player.getInventory()&&slot.getContainerSlot()<36&&type==ClickType.PICKUP){send("lock",slot.getContainerSlot());return;}super.slotClicked(slot,id,split&&type==ClickType.PICKUP&&menu.getCarried().isEmpty()?1:button,type);}
    @Override protected boolean hasClickedOutside(double x,double y,int left,int top,int button){return !(x>=leftPos-7&&x<leftPos+183&&y>=topPos-56&&y<topPos+213)&&super.hasClickedOutside(x,y,left,top,button);}
    @Override public boolean keyPressed(int key,int scan,int mods){if(filter.isFocused()&&key!=org.lwjgl.glfw.GLFW.GLFW_KEY_ESCAPE&&key!=org.lwjgl.glfw.GLFW.GLFW_KEY_TAB){if(key==org.lwjgl.glfw.GLFW.GLFW_KEY_ENTER)filter.setFocused(false);else filter.keyPressed(key,scan,mods);return true;}return super.keyPressed(key,scan,mods);}
}
