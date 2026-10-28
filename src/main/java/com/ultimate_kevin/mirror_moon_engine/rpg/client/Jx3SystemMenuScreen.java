package com.ultimate_kevin.mirror_moon_engine.rpg.client;

import net.minecraft.client.gui.GuiGraphics;
import java.util.LinkedHashMap;
import java.util.Map;

/** Original OptionPanel replaces the in-world Minecraft pause menu. */
public final class Jx3SystemMenuScreen extends Jx3OriginalPanelScreen {
    private final Map<String,String> labels=new LinkedHashMap<>();
    public Jx3SystemMenuScreen(){super("option","系统设置",null);}
    public static boolean ready(){return Jx3UiSkin.layout("option")!=null&&Jx3UiSkin.layout("custom_ui")!=null&&Jx3UiSkin.layout("hotkeys")!=null;}
    private void icon(String button,String text,String label,Runnable action){button(button,"",action);labels.put(text,label);}
    @Override protected void initContents(){
        center();labels.clear();
        icon("Btn_Video","Text_Video","画面设置",()->minecraft.setScreen(new Jx3GraphicsSettingsScreen(this)));
        icon("Btn_Game","Text_sys","界面设置",()->minecraft.setScreen(new Jx3UiSettingsScreen(this)));
        icon("Btn_Sound","Text_Sound","声音设置",()->minecraft.setScreen(new Jx3SoundSettingsScreen(this)));
        icon("Btn_UICustomMode","Text_UICustomMode","自定义界面",()->minecraft.setScreen(new Jx3HudLayoutScreen(this)));
        icon("Btn_Chat","Text_Chat","聊天设置",()->minecraft.setScreen(new Jx3ChatSettingsScreen(this)));
        icon("Btn_HotKey","Text_HotKey","快捷键设置",()->minecraft.setScreen(new Jx3HotkeyScreen(this)));
        button("Btn_ReturnGame","返回游戏",this::onClose);button("Btn_Close","",this::onClose);
        button("Btn_ReturnLogin","返回登录",()->minecraft.setScreen(new Jx3ExitScreen(this,false)));
        button("Btn_Quit","退出游戏",()->minecraft.setScreen(new Jx3ExitScreen(this,true)));
    }
    @Override protected void renderContents(GuiGraphics graphics,int mx,int my,float partial){background(graphics);label(graphics,"Text_Title","系统设置");labels.forEach((section,value)->label(graphics,section,value));super.renderContents(graphics,mx,my,partial);}
}
