package com.ultimate_kevin.mirror_moon_engine.rpg.client;

import com.ultimate_kevin.mirror_moon_engine.rpg.model.HudLayout;
import com.ultimate_kevin.mirror_moon_engine.rpg.model.SkillCodec;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import org.lwjgl.glfw.GLFW;

/** UICustomModePanel over the live original HUD, with transactional save/cancel. */
public final class Jx3HudLayoutScreen extends Jx3OriginalPanelScreen {
    private HudLayout draft;
    private HudLayout.Part selected=HudLayout.Part.PRIMARY,drag;
    private double offsetX,offsetY;
    public Jx3HudLayoutScreen(Screen parent){super("custom_ui","自定义界面",parent);draft=SkillCodec.GSON.fromJson(SkillCodec.GSON.toJson(HudSettings.get()),HudLayout.class);}
    @Override protected void initContents(){
        center();top=8;
        button("Btn_Sure","确定",()->{HudSettings.set(draft);if(HudSettings.save())onClose();});
        button("Btn_Default","恢复默认",()->{draft=new HudLayout();rebuildWidgets();});
    }
    @Override protected void renderContents(GuiGraphics graphics,int mx,int my,float partial){
        RpgHud.render(graphics,partial,draft,true);
        graphics.flush();
        graphics.pose().pushPose();
        // HUD portraits use the inventory entity layer; editor controls must sit above it.
        graphics.pose().translate(0,0,2000);
        try {
            for(var part:HudLayout.Part.values()) {
                if(part==HudLayout.Part.ENEMIES||part==HudLayout.Part.FEED)continue;
                var r=Jx3Hud.rectangleDesign(draft,part,width,height);
                int c=part==selected?0xFFE6C574:visible(part)?0x806E8796:0x406E8796;
                graphics.renderOutline(r.x(),r.y(),r.width(),r.height(),c);
            }
            image(graphics,"Image_Bg");image(graphics,"Image_Bg_OrnamentCenterUp");image(graphics,"Image_Bg_OrnamentCenterDown");
            label(graphics,"Text_Title","自定义界面");
            label(graphics,"Text_Msg",RpgHud.partName(selected)+(visible(selected)?"":"（隐藏）")
                    +"\n拖动 · 滚轮缩放 · Delete 开关 · Esc 取消");
            super.renderContents(graphics,mx,my,partial);
        } finally {
            graphics.flush();
            graphics.pose().popPose();
        }
    }
    @Override protected boolean clickContents(double x,double y,int button){
        if(super.clickContents(x,y,button))return true;
        if(button==0){
            var parts=HudLayout.Part.values();
            // Hidden placeholders remain selectable, but cannot intercept a visible HUD component.
            for(int pass=0;pass<2;pass++)for(int i=parts.length-1;i>=0;i--){
                var part=parts[i];
                if(part==HudLayout.Part.ENEMIES||part==HudLayout.Part.FEED||visible(part)!=(pass==0))continue;
                var r=Jx3Hud.rectangleDesign(draft,part,width,height);
                if(r.contains(x,y)){selected=part;drag=part;offsetX=x-r.x();offsetY=y-r.y();return true;}
            }
        }
        return false;
    }
    private boolean visible(HudLayout.Part part){return draft.parts.get(part).visible&&(part!=HudLayout.Part.SECONDARY||draft.showSecondBar);}
    @Override protected boolean dragContents(double x,double y,int button,double dx,double dy){if(drag==null)return super.dragContents(x,y,button,dx,dy);Jx3Hud.moveDesign(draft,drag,x-offsetX,y-offsetY,width,height);return true;}
    @Override protected boolean releaseContents(double x,double y,int button){drag=null;return super.releaseContents(x,y,button);}
    @Override protected boolean scrollContents(double x,double y,double delta){var placement=draft.parts.get(selected);placement.scale=Math.max(.5,Math.min(1.75,placement.scale+delta*.05));return true;}
    @Override public boolean keyPressed(int key,int scan,int modifiers){if(key==GLFW.GLFW_KEY_DELETE){
        if(selected==HudLayout.Part.SECONDARY){draft.showSecondBar=!visible(selected);draft.parts.get(selected).visible=true;}
        else draft.parts.get(selected).visible=!draft.parts.get(selected).visible;
        return true;
    }return super.keyPressed(key,scan,modifiers);}
}
