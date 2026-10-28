package com.ultimate_kevin.mirror_moon_engine.rpg.client;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.sounds.SoundSource;
import java.util.EnumMap;
import java.util.List;

/** Original sound slider artwork bound to actual Minecraft sound categories. */
public final class Jx3SoundSettingsScreen extends Jx3OriginalPanelScreen {
    private record Row(String track,String thumb,String label,String text,SoundSource source) {}
    private static final List<Row> ROWS=List.of(
            new Row("Image_MV","Btn_SpliteMainVolume","Text_MainVolume","总音量",SoundSource.MASTER),
            new Row("Image_Bg","Btn_SpliteBgVolume","Text_BgSound","背景音乐",SoundSource.MUSIC),
            new Row("Image_CV","Btn_SpliteChVolume","Text_RoleSound","角色音效",SoundSource.PLAYERS),
            new Row("Image_SVLeft","Btn_SpliteSceneVolume","Text_SceneSound","环境音效",SoundSource.AMBIENT),
            new Row("Image_UV","Btn_SpliteUIVolume","Text_UISound","方块音效",SoundSource.BLOCKS),
            new Row("Image_TipVolume","Btn_TipVolume","Text_Tip","生物音效",SoundSource.NEUTRAL),
            new Row("Image_SpeakVolume","Btn_SpeakVolume","Text_Speak","敌对音效",SoundSource.HOSTILE),
            new Row("Image_EV","Btn_SpliteErrorVolume","Text_ErrorSound","天气音效",SoundSource.WEATHER),
            new Row("Image_HelpVolume","Btn_SpliteHelpVolume","Text_Help","唱片音效",SoundSource.RECORDS));
    private final EnumMap<SoundSource,Float> draft=new EnumMap<>(SoundSource.class);
    public Jx3SoundSettingsScreen(Screen parent){super("sound","声音设置",parent);for(var source:SoundSource.values())draft.put(source,net.minecraft.client.Minecraft.getInstance().options.getSoundSourceVolume(source));}
    @Override protected void initContents(){
        center();button("Btn_Sure","确定",()->apply(true));button("Btn_Apply","应用",()->apply(false));button("Btn_Cancel","取消",this::onClose);button("Btn_Close","",this::onClose);button("Btn_Back","",this::onClose);
        button("Btn_Default","恢复默认",()->{for(var source:SoundSource.values())draft.put(source,1f);rebuildWidgets();});
        for(var row:ROWS)slider(row.track(),row.thumb(),draft.get(row.source()),value->draft.put(row.source(),(float)value));
    }
    private void apply(boolean close){draft.forEach((source,value)->minecraft.options.getSoundSourceOptionInstance(source).set((double)value));minecraft.options.save();if(close)onClose();}
    @Override protected void renderContents(GuiGraphics graphics,int mx,int my,float partial){background(graphics);label(graphics,"Text_PanelTitle_770x500","声音设置");label(graphics,"Text_Title1","总音量");label(graphics,"Text_Title2","音效");label(graphics,"Text_Title3","其他音效");for(var row:ROWS){label(graphics,row.label(),row.text());}super.renderContents(graphics,mx,my,partial);}
}
