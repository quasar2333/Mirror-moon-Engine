package com.ultimate_kevin.mirror_moon_engine.rpg.client;

import com.ultimate_kevin.mirror_moon_engine.rpg.model.HudLayout;
import com.ultimate_kevin.mirror_moon_engine.rpg.model.SkillCodec;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import java.util.List;

/** Original ChatSettingPanel page over the canonical chat pane preferences. */
public final class Jx3ChatSettingsScreen extends Jx3OriginalPanelScreen {
    // Original fzht_GBK schemes at 14/16/18/20/24 source pixels.
    private static final List<Integer> SIZES=List.of(50,0,10,20,248);
    private final HudLayout draft;
    public Jx3ChatSettingsScreen(Screen parent){super("chat_settings","聊天设置",parent);draft=SkillCodec.GSON.fromJson(SkillCodec.GSON.toJson(HudSettings.get()),HudLayout.class);}
    @Override protected void initContents(){
        center();button("Btn_Sure","确定",()->apply(true));button("Btn_Use","应用",()->apply(false));button("Btn_Cancel","取消",this::onClose);button("Btn_Close","",this::onClose);button("Btn_Back_1","",this::onClose);
        button("Btn_Size","",()->{draft.chatFontScheme=SIZES.get((SIZES.indexOf(draft.chatFontScheme)+1)%SIZES.size());});
        button("Btn_Default","恢复默认",()->{draft.chatFontScheme=0;draft.chatBackgroundAlpha=140;draft.chatBackgroundShown=true;draft.parts.get(HudLayout.Part.CHAT).dragOutsideEdit=false;rebuildWidgets();});
        checkBox("CheckBox_BGColor",()->draft.chatBackgroundShown,()->draft.chatBackgroundShown=!draft.chatBackgroundShown);
        checkBox("CheckBox_WindowSize",()->!draft.parts.get(HudLayout.Part.CHAT).dragOutsideEdit,()->draft.parts.get(HudLayout.Part.CHAT).dragOutsideEdit=!draft.parts.get(HudLayout.Part.CHAT).dragOutsideEdit);
        slider("Image_VDLeft","Btn_SplitVD",draft.chatBackgroundAlpha/255d,value->draft.chatBackgroundAlpha=(int)Math.round(value*255));
    }
    private void apply(boolean close){draft.chatSettingsOverride=true;HudSettings.set(SkillCodec.GSON.fromJson(SkillCodec.GSON.toJson(draft),HudLayout.class));if(HudSettings.save()&&close)onClose();}
    @Override protected void renderContents(GuiGraphics graphics,int mx,int my,float partial){
        background(graphics);label(graphics,"Text_PanelTitle_770x500","聊天设置");label(graphics,"Text_FontSetting","文字设置");label(graphics,"Text_Font","字体");label(graphics,"Text_Font1","方正黑体");label(graphics,"Text_Size","大小");label(graphics,"Text_Size1",Integer.toString((int)Math.round(Jx3UiSkin.fontHeight(draft.chatFontScheme)*2)));
        label(graphics,"Text_BGAlpha","背景设置");label(graphics,"Text_Depth","不透明度");label(graphics,"Text_Num",Integer.toString(draft.chatBackgroundAlpha*100/255));label(graphics,"Text_BgColor","显示背景");
        label(graphics,"Text_WindowSize","窗口设置");label(graphics,"Text_WindowSize_1","锁定窗口位置");
        super.renderContents(graphics,mx,my,partial);
    }
}
