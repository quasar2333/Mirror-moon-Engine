package com.ultimate_kevin.mirror_moon_engine.rpg.client;

import com.ultimate_kevin.mirror_moon_engine.mixin.ContainerInputAccessor;
import com.ultimate_kevin.mirror_moon_engine.mixin.InventorySlotAccessor;
import com.ultimate_kevin.mirror_moon_engine.rpg.model.*;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.inventory.Slot;
import java.util.*;

/** Original CharacterPanel/CharInfo/CharInfoMore geometry, live equipment and stats. */
public final class Jx3CharacterScreen extends AbstractContainerScreen<InventoryMenu> {
    private final int[][] origins;
    private double scale, dragX, dragY;
    private boolean more, dragging;
    private int statScroll;

    public Jx3CharacterScreen(Player player) {
        super(player.inventoryMenu,player.getInventory(),Component.literal("角色"));
        origins=Jx3BackpackScreen.originalSlots(menu);
    }

    private int px(double value) {return (int)Math.round(value*scale);}
    private Jx3Layout.Rect rect(String panel,String section) {
        var source=Jx3UiSkin.layout(panel);
        var sprite=Jx3UiSkin.sprite(panel+"/"+section.toLowerCase(Locale.ROOT));
        var original=source.rectangle(section,sprite==null?0:sprite.width,sprite==null?0:sprite.height);
        return new Jx3Layout.Rect(px(original.x()),px(original.y()),px(original.width()),px(original.height()));
    }

    @Override protected void init() {
        scale=Math.min(.5,Math.min(width/(more?832d:604d),height/522d));
        imageWidth=px(more?832:604);imageHeight=px(522);
        super.init();font=Jx3UiSkin.backpackFont(minecraft.font);
        leftPos=(int)Math.round(Math.max(0,width-imageWidth)*HudSettings.get().characterX);
        topPos=(int)Math.round(Math.max(0,height-imageHeight)*HudSettings.get().characterY);
        for(var slot:menu.slots){var access=(InventorySlotAccessor)slot;access.mirrorMoon$setX(-10000);access.mirrorMoon$setY(-10000);}
        bind(menu.slots.get(5),"Box_Helm");bind(menu.slots.get(6),"Box_Chest");
        bind(menu.slots.get(7),"Box_Pants");bind(menu.slots.get(8),"Box_Boots");
        menu.slots.stream().filter(s->s.container==minecraft.player.getInventory()&&s.getContainerSlot()==minecraft.player.getInventory().selected)
                .findFirst().ifPresent(s->bind(s,"Box_MeleeWeapon"));
        bind(menu.slots.get(45),"Box_RangeWeapon");
        clearWidgets();
        control("character","Btn_Close",0,"",this::onClose);
        control("charinfo","Btn_More",376,"详细",()->{more=!more;init(minecraft,width,height);});
        if(more)control("charinfomore","Btn_Close",604,"",()->{more=false;init(minecraft,width,height);});
    }

    private void bind(Slot slot,String section) {
        var r=rect("character",section);var access=(InventorySlotAccessor)slot;
        access.mirrorMoon$setX(r.x()+Math.max(0,(r.width()-16)/2));
        access.mirrorMoon$setY(r.y()+Math.max(0,(r.height()-16)/2));
    }

    private void control(String panel,String section,int offset,String label,Runnable action) {
        var r=rect(panel,section);
        addRenderableWidget(new Button(leftPos+px(offset)+r.x(),topPos+r.y(),r.width(),r.height(),Component.literal(label),ignored->action.run(),narration->narration.get()) {
            private boolean pressed;
            @Override public boolean mouseClicked(double x,double y,int button){boolean result=super.mouseClicked(x,y,button);pressed=result;return result;}
            @Override public boolean mouseReleased(double x,double y,int button){pressed=false;return super.mouseReleased(x,y,button);}
            @Override protected void renderWidget(GuiGraphics g,int mx,int my,float dt){
                Jx3UiSkin.drawState(g,panel+"/"+section.toLowerCase(Locale.ROOT),!active?"disabled":pressed?"pressed":isHoveredOrFocused()?"hover":"normal",getX(),getY(),getWidth(),getHeight());
                g.drawCenteredString(font,getMessage(),getX()+getWidth()/2,getY()+(getHeight()-9)/2,0xFFE6E1D3);
            }
        });
    }

    private void image(GuiGraphics g,String panel,String section,int offset) {
        var r=rect(panel,section);float alpha=Jx3UiSkin.layout(panel).number(section,"Alpha",255)/255f;
        g.setColor(1,1,1,alpha);
        Jx3UiSkin.draw(g,panel+"/"+section.toLowerCase(Locale.ROOT),leftPos+px(offset)+r.x(),topPos+r.y(),r.width(),r.height());
        g.setColor(1,1,1,1);
    }
    private void label(GuiGraphics g,String panel,String section,int offset,String text,int color) {
        var r=rect(panel,section);var source=Jx3UiSkin.layout(panel);
        String visible=font.plainSubstrByWidth(text,r.width()>0?r.width():px(100));
        int align=source.number(section,"HAlign",0),vertical=source.number(section,"VAlign",0);
        int x=leftPos+px(offset)+r.x()+(align==1?(r.width()-font.width(visible))/2:align==2?r.width()-font.width(visible):0);
        int y=topPos+r.y()+(vertical==1?(r.height()-font.lineHeight)/2:vertical==2?r.height()-font.lineHeight:0);
        g.drawString(font,visible,x,y,color,false);
    }
    private static String statValue(int index,double value) {
        if(index>=6&&index<=9)return String.format(Locale.ROOT,"%.1f%%",value*100);
        if(index==10)return String.format(Locale.ROOT,"%.2f秒",value);
        return String.format(Locale.ROOT,"%.1f",value);
    }

    @Override protected void renderBg(GuiGraphics g,float dt,int mx,int my) {
        for(String name:List.of("Image_Bg_376x500","Image_Bg_Title_376x500","Image_Bg_376x500_Ornament"))image(g,"character",name,0);
        for(String name:List.of("Image_Bg_Title_228x500","Image_Bg_228x500","Image_Bg_Title_228x500_Ornament","Image_Bg","Image_Bg_6","Image_ClassBg"))image(g,"charinfo",name,376);
        if(more)for(String name:List.of("Image_Bg_Title_228x500","Image_Bg_228x500","Image_Bg_Title_228x500_Ornament"))image(g,"charinfomore",name,604);
        for(String name:List.of("Image_Helm","Image_Chest","Image_Pants","Image_Boots","Image_MeleeWeapon","Image_RangeWeapon"))image(g,"character",name,0);
        var player=minecraft.player;
        g.flush();InventoryScreen.renderEntityInInventoryFollowsAngle(g,leftPos+px(189),topPos+px(427),px(135),.15f,.03f,player);
        label(g,"character","Text_Title",0,"角色",0xFFF1E4C5);
        label(g,"character","Text_Playername",0,player.getName().getString(),0xFFEFE9D9);
        var stats=RpgClient.state.getAsJsonObject("stats");if(stats==null)return;
        var derived=SkillCodec.GSON.fromJson(stats,CombatStats.class);
        label(g,"character","Text_Lv",0,derived.level+"级",0xFFE7D998);
        label(g,"charinfo","Text_Title",376,"角色属性",0xFFF1E4C5);
        label(g,"charinfo","Text_Score",376,Math.round(player.getHealth())+" / "+Math.round(player.getMaxHealth()),0xFFDDD8C1);
        label(g,"charinfo","Text_Equipmentscore",376,"气血",0xFFEAE2C7);
        label(g,"charinfo","Text_T1",376,"攻击",0xFFCFCABB);
        g.drawString(font,String.format(Locale.ROOT,"%.1f",derived.power(SkillDefinition.DamageKind.PHYSICAL,RpgClient.rules)),leftPos+px(525),topPos+px(170),0xFFE1DFC9,false);
        label(g,"charinfo","Text_T2",376,"防御",0xFFCFCABB);
        g.drawString(font,String.format(Locale.ROOT,"%.1f",derived.defense),leftPos+px(525),topPos+px(198),0xFFE1DFC9,false);
        label(g,"charinfo","Text_Class",376,RpgClient.state.has("role")?RpgClient.state.get("role").getAsString():"",0xFFE1DFC9);
        String[] names={"体质","力量","身法","元气","根骨","法强","会心","会效","加速","韧性","公共冷却"};
        double[] values={derived.constitution,derived.strength,derived.agility,derived.intellect,derived.spirit,
                derived.power(SkillDefinition.DamageKind.SPELL,RpgClient.rules),derived.criticalChance(RpgClient.rules),derived.critMultiplier,derived.haste,derived.tenacity,RpgClient.rules.gcd(derived)/20d};
        var name=rect("charinfo","Text_ClassInfoLabel");var value=rect("charinfo","Text_ClassInfoValue");
        int rowHeight=px(Jx3UiSkin.layout("charinfo").number("Handle_Item","Height",30));
        for(int i=statScroll;i<Math.min(names.length,statScroll+7);i++){
            int y=topPos+name.y()+(i-statScroll)*rowHeight;
            g.drawString(font,names[i],leftPos+px(376)+name.x(),y,0xFFCBC9BA,false);
            String number=statValue(i,values[i]);
            g.drawString(font,number,leftPos+px(376)+value.x(),y,0xFFE1DFC9,false);
        }
        if(more){
            label(g,"charinfomore","Text_Title",604,"详细属性",0xFFF1E4C5);
            var line=rect("charinfomore","Text_ClassInfoLabel");int h=px(Jx3UiSkin.layout("charinfomore").number("Handle_Property","Height",26));
            for(int i=0;i<names.length;i++){int y=topPos+line.y()+i*h;g.drawString(font,names[i],leftPos+px(604)+line.x(),y,0xFFCBC9BA,false);g.drawString(font,statValue(i,values[i]),leftPos+px(755),y,0xFFE1DFC9,false);}
        }
    }
    @Override protected void renderLabels(GuiGraphics g,int x,int y) {}
    @Override protected boolean isHovering(int x,int y,int w,int h,double mx,double my) {
        if(w==16&&h==16){int extra=Math.max(0,(px(44)-16)/2);return super.isHovering(x-extra,y-extra,px(44),px(44),mx,my);}
        return super.isHovering(x,y,w,h,mx,my);
    }
    @Override public void render(GuiGraphics g,int x,int y,float dt){renderBackground(g);super.render(g,x,y,dt);renderTooltip(g,x,y);}
    @Override public boolean mouseClicked(double x,double y,int button) {
        if(button==0&&menu.getCarried().isEmpty()&&children().stream().noneMatch(w->w.isMouseOver(x,y))&&x>=leftPos&&x<leftPos+px(310)&&y>=topPos&&y<topPos+px(30)){
            dragging=true;dragX=x-leftPos;dragY=y-topPos;return true;
        }
        ((ContainerInputAccessor)(Object)this).mirrorMoon$setLastClickTime(0);return super.mouseClicked(x,y,button);
    }
    @Override public boolean mouseDragged(double x,double y,int button,double dx,double dy) {
        if(!dragging)return super.mouseDragged(x,y,button,dx,dy);
        HudSettings.get().characterX=Math.max(0,Math.min(1,(x-dragX)/Math.max(1,width-imageWidth)));
        HudSettings.get().characterY=Math.max(0,Math.min(1,(y-dragY)/Math.max(1,height-imageHeight)));
        init(minecraft,width,height);return true;
    }
    @Override public boolean mouseReleased(double x,double y,int button){if(dragging){dragging=false;HudSettings.save();return true;}return super.mouseReleased(x,y,button);}
    @Override public boolean mouseScrolled(double x,double y,double amount){if(x>=leftPos+px(376)&&x<leftPos+px(604)){statScroll=Math.max(0,Math.min(4,statScroll+(amount<0?1:-1)));return true;}return super.mouseScrolled(x,y,amount);}
    @Override public boolean keyPressed(int key,int scan,int mods){if(key==org.lwjgl.glfw.GLFW.GLFW_KEY_C){onClose();return true;}return super.keyPressed(key,scan,mods);}
    @Override public void removed(){for(int i=0;i<origins.length;i++){var access=(InventorySlotAccessor)menu.slots.get(i);access.mirrorMoon$setX(origins[i][0]);access.mirrorMoon$setY(origins[i][1]);}super.removed();}
}
