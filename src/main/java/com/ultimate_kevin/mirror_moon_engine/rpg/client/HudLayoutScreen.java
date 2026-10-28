package com.ultimate_kevin.mirror_moon_engine.rpg.client;

import com.ultimate_kevin.mirror_moon_engine.rpg.model.*;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import org.lwjgl.glfw.GLFW;
import static com.ultimate_kevin.mirror_moon_engine.rpg.client.WorkshopTheme.*;

/** Drag the real HUD, not a separate diagram. Edits can be saved or cancelled as one change. */
public final class HudLayoutScreen extends Screen {
    private final HudLayout original;private HudLayout layout;private final Screen parent;
    private HudLayout.Part selected=HudLayout.Part.PRIMARY,drag;
    private double dragX,dragY;private int toolbar;
    public HudLayoutScreen(){this(null);}
    public HudLayoutScreen(Screen parent){super(Component.literal("镜月 · 自定义战斗界面"));this.parent=parent;original=SkillCodec.GSON.fromJson(SkillCodec.GSON.toJson(HudSettings.get()),HudLayout.class);layout=SkillCodec.GSON.fromJson(SkillCodec.GSON.toJson(original),HudLayout.class);}
    @Override protected void init(){
        if(Jx3UiSkin.hudReady()){minecraft.setScreen(new Jx3HudLayoutScreen(parent));return;}
        font=UiFonts.get();toolbar=Math.max(6,width/2-146);
        addRenderableWidget(button(toolbar,7,58,20,"保存布局",true,()->{HudSettings.set(layout);if(!HudSettings.save())return;minecraft.setScreen(parent);RpgClient.notify("界面布局已保存",true);}));
        addRenderableWidget(button(toolbar+62,7,42,20,"取消",false,this::onClose));addRenderableWidget(button(toolbar+108,7,58,20,"恢复默认",false,()->{layout=new HudLayout();rebuildWidgets();}));
        addRenderableWidget(button(toolbar+170,7,62,20,"主题 · "+switch(layout.theme){case "GOLD"->"鎏金";case "INK"->"水墨";default->"青玉";},false,()->{layout.theme=switch(layout.theme){case "JADE"->"GOLD";case "GOLD"->"INK";default->"JADE";};rebuildWidgets();}));
        addRenderableWidget(button(toolbar+236,7,62,20,"显示 · "+(layout.parts.get(selected).visible?"开":"关"),false,()->{layout.parts.get(selected).visible=!layout.parts.get(selected).visible;rebuildWidgets();}));
        addRenderableWidget(button(toolbar,31,98,20,"原版状态 · "+(!layout.hideVanillaVitals?"显示":"替换"),false,()->{layout.hideVanillaVitals=!layout.hideVanillaVitals;rebuildWidgets();}));
        addRenderableWidget(button(toolbar+102,31,94,20,"数字键施法 · "+(layout.numberKeys?"开":"关"),false,()->{layout.numberKeys=!layout.numberKeys;rebuildWidgets();}));
        addRenderableWidget(button(toolbar+200,31,98,20,"头顶血条 · "+(layout.nameplates?"开":"关"),false,()->{layout.nameplates=!layout.nameplates;rebuildWidgets();}));
        addRenderableWidget(button(toolbar+102,55,196,20,"非编辑时拖动 · "+(layout.parts.get(selected).dragOutsideEdit?"开":"关"),layout.parts.get(selected).dragOutsideEdit,()->{layout.parts.get(selected).dragOutsideEdit=!layout.parts.get(selected).dragOutsideEdit;rebuildWidgets();}));
        addRenderableWidget(button(toolbar,55,98,20,"目标连线 · "+(layout.targetLine?"开":"关"),false,()->{layout.targetLine=!layout.targetLine;rebuildWidgets();}));
    }
    @Override public boolean isPauseScreen(){return false;}
    @Override public void render(GuiGraphics g,int mx,int my,float dt){g.fill(0,0,width,height,0x78080D14);RpgHud.render(g,dt,layout,true);
        for(var part:HudLayout.Part.values()){var r=RpgHud.rectangle(layout,part,width,height);frame(g,r.x(),r.y(),r.width(),r.height(),part==selected?GOLD:0x80668E83);if(!layout.parts.get(part).visible)g.fill(r.x(),r.y(),r.x()+r.width(),r.y()+r.height(),0x9C091018);text(g,RpgHud.partName(part),r.x()+3,r.y()+3,part==selected?GOLD:JADE);}
        panel(g,toolbar-5,3,308,77);super.render(g,mx,my,dt);String help=RpgHud.partName(selected)+" · 拖动移动 · 滚轮缩放 · Delete 隐藏 · Shift+U 保存";g.drawCenteredString(font,help,width/2,height-26,TEXT);
    }
    @Override public boolean mouseClicked(double x,double y,int button){if(super.mouseClicked(x,y,button))return true;if(button==0){var values=HudLayout.Part.values();for(int i=values.length-1;i>=0;i--){var part=values[i];var r=RpgHud.rectangle(layout,part,width,height);if(r.contains(x,y)){selected=part;drag=part;dragX=x-r.x();dragY=y-r.y();rebuildWidgets();return true;}}}return false;}
    @Override public boolean mouseDragged(double x,double y,int button,double dx,double dy){if(drag!=null){double nx=x-dragX,ny=y-dragY;if(hasShiftDown()){nx=Math.round(nx/8)*8;ny=Math.round(ny/8)*8;}RpgHud.move(layout,drag,nx,ny,width,height);return true;}return super.mouseDragged(x,y,button,dx,dy);}
    @Override public boolean mouseReleased(double x,double y,int button){drag=null;return super.mouseReleased(x,y,button);}
    @Override public boolean mouseScrolled(double x,double y,double amount){var p=layout.parts.get(selected);p.scale=Math.max(.5,Math.min(1.75,p.scale+amount*.05));return true;}
    @Override public boolean keyPressed(int key,int scan,int mods){if(key==GLFW.GLFW_KEY_DELETE){layout.parts.get(selected).visible=!layout.parts.get(selected).visible;rebuildWidgets();return true;}if(key==GLFW.GLFW_KEY_U&&hasShiftDown()){HudSettings.set(layout);if(HudSettings.save())minecraft.setScreen(parent);return true;}return super.keyPressed(key,scan,mods);}
    @Override public void onClose(){minecraft.setScreen(parent);}
}
