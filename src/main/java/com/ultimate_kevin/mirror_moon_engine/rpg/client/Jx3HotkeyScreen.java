package com.ultimate_kevin.mirror_moon_engine.rpg.client;

import com.mojang.blaze3d.platform.InputConstants;
import com.ultimate_kevin.mirror_moon_engine.ClientInit;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraftforge.client.settings.KeyModifier;
import org.lwjgl.glfw.GLFW;
import java.util.*;

/** HotkeyPanel.ini list templates over Forge's real, persistent key mappings. */
public final class Jx3HotkeyScreen extends Jx3OriginalPanelScreen {
    private record Binding(KeyMapping mapping,InputConstants.Key key,KeyModifier modifier) {}
    private final List<Binding> draft=new ArrayList<>();
    private final List<Jx3Layout.Rect> hits=new ArrayList<>();
    private int group,scroll,waiting=-1,selected=-1;
    private static final String[] GROUPS={"主快捷栏","副快捷栏","自定义快捷栏一","自定义快捷栏二","操作与界面"};
    public Jx3HotkeyScreen(Screen parent){
        super("hotkeys","快捷键设置",parent);
        for(var mapping:ClientInit.skills)draft.add(new Binding(mapping,mapping.getKey(),mapping.getKeyModifier()));
        for(var mapping:List.of(ClientInit.character,ClientInit.skillBook,ClientInit.lifeCraft,ClientInit.hudLayout,ClientInit.cancelCast,ClientInit.cycleTarget,
                ClientInit.focusTarget,ClientInit.primaryActionBinding,ClientInit.useActionBinding,ClientInit.lockOn,ClientInit.cancelLock,
                ClientInit.moveCameraBinding,ClientInit.controlModeBinding,ClientInit.skillAssistant))draft.add(new Binding(mapping,mapping.getKey(),mapping.getKeyModifier()));
    }
    @Override protected void initContents(){
        center();button("Btn_Sure","确定",()->apply(true));button("Btn_Apply","应用",()->apply(false));
        button("Btn_Cancel","取消",this::onClose);button("Btn_Close","",this::onClose);button("Btn_Back","",this::onClose);
        button("Btn_Clear","清除",()->{if(selected>=0)replace(selected,InputConstants.UNKNOWN,KeyModifier.NONE);waiting=-1;});
        button("Btn_Default","恢复默认",()->{for(int i=0;i<draft.size();i++){var b=draft.get(i).mapping();replace(i,b.getDefaultKey(),b.getDefaultKeyModifier());}waiting=-1;});
    }
    private void replace(int index,InputConstants.Key key,KeyModifier modifier){draft.set(index,new Binding(draft.get(index).mapping(),key,modifier));}
    private void apply(boolean close){for(var b:draft)b.mapping().setKeyModifierAndCode(b.modifier(),b.key());KeyMapping.resetMapping();minecraft.options.save();if(close)onClose();}
    private Jx3Layout.Rect list(){return rect("Handle_List");}
    private int begin(){return group*16;}
    private int end(){return Math.min(draft.size(),group==4?draft.size():begin()+16);}
    private Jx3Layout.Rect area(){var r=rect("Handle_Hotkey");return new Jx3Layout.Rect(r.x(),Math.max(r.y(),top+half(98)),half(485),half(344));}
    private String display(Binding b){return b.key().equals(InputConstants.UNKNOWN)?"未设置":(b.modifier()==KeyModifier.NONE?"":b.modifier().name()+"+")+b.key().getDisplayName().getString();}
    public Jx3Layout.Rect bindingHit(int position){var r=hits.get(position);return screenRectangle(r);}
    @Override protected void renderContents(GuiGraphics graphics,int mx,int my,float partial){
        background(graphics);label(graphics,"Text_PanelTitle_770x500","快捷键设置");
        label(graphics,"Text_Tip",waiting>=0?"按下要绑定的按键，Esc 清除；支持 Shift、Ctrl、Alt。":"点击快捷键进行设置；红色表示存在相同绑定。");
        var side=list();
        for(int i=0;i<GROUPS.length;i++){
            if(group==i)graphics.fill(side.x(),side.y()+i*18,side.x()+side.width(),side.y()+i*18+17,0x503B607E);
            graphics.drawString(Jx3UiSkin.font(100),GROUPS[i],side.x()+5,side.y()+i*18+3,group==i?0xFFEBD19C:0xFFFFFFFF,false);
        }
        var area=area();int rowHeight=half(original.number("Handle_Binding","Height",30)),visible=Math.max(1,area.height()/rowHeight);
        scroll=Math.max(0,Math.min(scroll,Math.max(0,end()-begin()-visible)));hits.clear();
        for(int row=0;row<visible&&begin()+scroll+row<end();row++){
            int index=begin()+scroll+row,y=area.y()+row*rowHeight;var b=draft.get(index);
            var name=net.minecraft.network.chat.Component.translatable(b.mapping().getName()).getString();
            graphics.drawString(Jx3UiSkin.font(162),Jx3UiSkin.font(162).plainSubstrByWidth(name,half(140)),area.x(),y+3,0xFFFFFFFF,false);
            var key=original.within("Image_Key1","Handle_Binding",160,24);
            var box=new Jx3Layout.Rect(area.x()+half(key.x()),y+half(key.y()),half(key.width()),half(key.height()));hits.add(box);
            Jx3UiSkin.draw(graphics,"hotkeys/image_key1",box.x(),box.y(),box.width(),box.height());
            String text=waiting==index?"按下按键…":display(b);
            boolean conflict=!b.key().equals(InputConstants.UNKNOWN)&&draft.stream().anyMatch(other->other!=b&&other.key().equals(b.key())&&other.modifier()==b.modifier());
            graphics.drawCenteredString(Jx3UiSkin.font(162),Jx3UiSkin.font(162).plainSubstrByWidth(text,box.width()-4),box.x()+box.width()/2,box.y()+1,conflict?0xFFFF7272:0xFFFFFFFF);
        }
        super.renderContents(graphics,mx,my,partial);
    }
    @Override protected boolean clickContents(double x,double y,int button){
        if(waiting>=0){replace(waiting,InputConstants.Type.MOUSE.getOrCreate(button),modifier());waiting=-1;return true;}
        if(super.clickContents(x,y,button))return true;
        var side=list();if(button==0&&x>=side.x()&&x<side.x()+side.width()&&y>=side.y()&&y<side.y()+GROUPS.length*18){group=(int)((y-side.y())/18);scroll=0;selected=-1;return true;}
        if(button==0)for(int i=0;i<hits.size();i++){var r=hits.get(i);if(x>=r.x()&&x<r.x()+r.width()&&y>=r.y()&&y<r.y()+r.height()){waiting=selected=begin()+scroll+i;return true;}}
        return false;
    }
    private static KeyModifier modifier(){long window=net.minecraft.client.Minecraft.getInstance().getWindow().getWindow();int modifiers=0;for(int key:List.of(GLFW.GLFW_KEY_LEFT_SHIFT,GLFW.GLFW_KEY_RIGHT_SHIFT))if(InputConstants.isKeyDown(window,key))modifiers|=GLFW.GLFW_MOD_SHIFT;for(int key:List.of(GLFW.GLFW_KEY_LEFT_CONTROL,GLFW.GLFW_KEY_RIGHT_CONTROL))if(InputConstants.isKeyDown(window,key))modifiers|=GLFW.GLFW_MOD_CONTROL;for(int key:List.of(GLFW.GLFW_KEY_LEFT_ALT,GLFW.GLFW_KEY_RIGHT_ALT))if(InputConstants.isKeyDown(window,key))modifiers|=GLFW.GLFW_MOD_ALT;return modifier(modifiers);}
    private static KeyModifier modifier(int modifiers){return (modifiers&GLFW.GLFW_MOD_SHIFT)!=0?KeyModifier.SHIFT:(modifiers&GLFW.GLFW_MOD_CONTROL)!=0?KeyModifier.CONTROL:(modifiers&GLFW.GLFW_MOD_ALT)!=0?KeyModifier.ALT:KeyModifier.NONE;}
    @Override public boolean keyPressed(int key,int scan,int modifiers){
        if(waiting<0)return super.keyPressed(key,scan,modifiers);
        if(key==GLFW.GLFW_KEY_LEFT_SHIFT||key==GLFW.GLFW_KEY_RIGHT_SHIFT||key==GLFW.GLFW_KEY_LEFT_CONTROL||key==GLFW.GLFW_KEY_RIGHT_CONTROL||key==GLFW.GLFW_KEY_LEFT_ALT||key==GLFW.GLFW_KEY_RIGHT_ALT)return true;
        replace(waiting,key==GLFW.GLFW_KEY_ESCAPE?InputConstants.UNKNOWN:InputConstants.getKey(key,scan),key==GLFW.GLFW_KEY_ESCAPE?KeyModifier.NONE:modifier(modifiers));waiting=-1;return true;
    }
    @Override protected boolean scrollContents(double x,double y,double delta){scroll=Math.max(0,scroll+(delta>0?-3:3));return true;}
}
