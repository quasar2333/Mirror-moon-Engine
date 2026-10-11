package com.ultimate_kevin.mirror_moon_engine.rpg.client;

import com.ultimate_kevin.mirror_moon_engine.rpg.model.*;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractSliderButton;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import java.util.*;
import java.util.function.*;
import static com.ultimate_kevin.mirror_moon_engine.rpg.client.WorkshopTheme.*;
import static com.ultimate_kevin.mirror_moon_engine.rpg.model.SkillDefinition.*;

/** Dedicated live material/shape inspector, with exact numeric fields alongside bounded sliders. */
public final class VisualEditorScreen extends WorkshopScreen {
    private final Screen parent;private final Visual draft;private final Consumer<Visual> apply;
    private final List<String> errors=new ArrayList<>();private final List<Caption> captions=new ArrayList<>();private int page;private float time,previewYaw=28,previewZoom=1;private long lastNanos=System.nanoTime();private boolean rotating,playing=true;private final PreviewStage.Camera camera=new PreviewStage.Camera();private int dragButton;
    private record Caption(String text,int x,int y){}
    public VisualEditorScreen(Screen parent,Visual visual,Consumer<Visual> apply){super("表现编辑");this.parent=parent;draft=SkillCodec.GSON.fromJson(SkillCodec.GSON.toJson(visual),Visual.class);this.apply=apply;}
    @Override protected void init(){super.init();errors.clear();captions.clear();
        addRenderableWidget(button(796,25,80,26,"返回",false,this::onClose));addRenderableWidget(button(888,25,80,26,"应用表现",true,()->{var s=new SkillDefinition();s.visual=draft;var e=SkillCodec.validate(s);if(!errors.isEmpty()||!e.isEmpty()){RpgClient.notify(errors.isEmpty()?e.get(0):errors.get(0),false);return;}apply.accept(draft);onClose();}));
        addRenderableWidget(button(680,91,86,26,"形态 / 材质",page==0,()->{page=0;rebuildWidgets();}));addRenderableWidget(button(774,91,86,26,"轨迹 / 变化",page==1,()->{page=1;rebuildWidgets();}));addRenderableWidget(button(868,91,86,26,"模型 / 挂点",page==2,()->{page=2;rebuildWidgets();}));
        addRenderableWidget(button(460,554,194,24,"导入此表现的模型 / 动画",false,()->{String chosen=org.lwjgl.util.tinyfd.TinyFileDialogs.tinyfd_openFileDialog("导入特效模型与动画","",null,"模型、动画、贴图或 ZIP",true);if(chosen!=null)onFilesDrop(Arrays.stream(chosen.split("\\|",-1)).map(java.nio.file.Path::of).toList());}));
        addRenderableWidget(button(36,123,52,22,playing?"暂停":"播放",true,()->{playing=!playing;rebuildWidgets();}));
        addRenderableWidget(button(94,123,52,22,"重播",false,()->time=0));
        addRenderableWidget(button(152,123,42,22,"−1帧",false,()->{playing=false;time=Math.max(0,Math.round(time)-1);rebuildWidgets();}));
        addRenderableWidget(button(200,123,42,22,"+1帧",false,()->{playing=false;time=Math.min(draft.lifeTicks,Math.round(time)+1);rebuildWidgets();}));
        addRenderableWidget(button(250,123,54,22,"重置",false,camera::reset));
        if(page==0){choose(680,135,274,"形态",draft.shape,VisualShape.values(),v->draft.shape=v);choose(680,169,274,"材质",draft.material,Material.values(),v->draft.material=v);
            string(680,208,130,"主色 HEX",draft.color,6,v->draft.color=v);string(824,208,130,"辅色 HEX",draft.accent,6,v->draft.accent=v);
            slider(680,260,"宽度 / 格",draft.width,.1,16,v->draft.width=v);slider(680,316,"厚度 / 格",draft.thickness,.01,3,v->draft.thickness=v);slider(680,372,"透明度",draft.opacity,0,1,v->draft.opacity=v);slider(680,428,"辉光",draft.glow,0,3,v->draft.glow=v);
        }else if(page==1){choose(680,135,274,"轨迹",draft.trajectory,Trajectory.values(),v->draft.trajectory=v);
            slider(680,181,"速度 / 格每秒",draft.speed,.1,64,v->draft.speed=v);slider(680,237,"飞行距离 / 格",draft.length,.1,64,v->draft.length=v);slider(680,293,"起始缩放",draft.scale,.05,8,v->draft.scale=v);slider(680,349,"结束缩放",draft.endScale,.05,8,v->draft.endScale=v);
            string(680,411,82,"数量",Integer.toString(draft.count),2,v->draft.count=Integer.parseInt(v));string(775,411,82,"扩散角",fmt(draft.spread),8,v->draft.spread=Double.parseDouble(v));string(870,411,84,"寿命 / 秒",fmt(draft.lifeTicks/20.0),8,v->draft.lifeTicks=(int)Math.round(Double.parseDouble(v)*20));
            addRenderableWidget(button(680,467,274,25,"穿透 · "+(draft.piercing?"开":"关"),draft.piercing,()->{draft.piercing=!draft.piercing;rebuildWidgets();}));
        }else{choose(680,135,274,"挂点",draft.anchor,Anchor.values(),v->draft.anchor=v);
            string(680,181,82,"偏移 X",fmt(draft.offsetX),10,v->draft.offsetX=Double.parseDouble(v));string(775,181,82,"偏移 Y",fmt(draft.offsetY),10,v->draft.offsetY=Double.parseDouble(v));string(870,181,84,"偏移 Z",fmt(draft.offsetZ),10,v->draft.offsetZ=Double.parseDouble(v));
            slider(680,241,"初始旋转 / 度",draft.rotation,-180,180,v->draft.rotation=v);slider(680,297,"自转 / 度每秒",draft.spin,-360,360,v->draft.spin=v);slider(680,353,"抛物线高度 / 格",draft.arcHeight,0,16,v->draft.arcHeight=v);
            string(680,417,274,"模型动画",draft.animation,96,v->draft.animation=v);string(680,471,274,"音效",draft.sound,128,v->draft.sound=v);
        }
    }
    private static String fmt(double n){return String.format(Locale.ROOT,"%.2f",n);}
    private void string(int x,int y,int w,String label,String value,int max,Consumer<String> setter){captions.add(new Caption(label,x,y));var field=edit(font,x,y+15,w,25,label);field.setMaxLength(max);field.setValue(value);field.moveCursorToStart();field.setResponder(v->{try{setter.accept(v);errors.removeIf(e->e.startsWith(label+"："));}catch(Exception ex){errors.removeIf(e->e.startsWith(label+"："));errors.add(label+"：请输入有效数值");}});addRenderableWidget(field);}
    private <E extends Enum<E>>void choose(int x,int y,int w,String label,E value,E[] values,Consumer<E> setter){addRenderableWidget(button(x,y,w,26,label+" · "+SkillEditorScreen.label(value),false,()->minecraft.setScreen(new EffectPalette<>(this,values,v->{setter.accept(v);}))));}
    private void slider(int x,int y,String label,double current,double min,double max,DoubleConsumer setter){
        captions.add(new Caption(label,x,y));
        var field=edit(font,x+201,y+16,73,24,label);field.setMaxLength(10);field.setValue(fmt(current));
        class LiveSlider extends AbstractSliderButton {
            LiveSlider(){super(x,y+16,188,24,Component.literal(label),Math.max(0,Math.min(1,(current-min)/(max-min))));}
            void sync(double n){value=Math.max(0,Math.min(1,(n-min)/(max-min)));updateMessage();}
            protected void updateMessage(){setMessage(Component.literal(fmt(min+value*(max-min))));}
            protected void applyValue(){double n=min+value*(max-min);setter.accept(n);field.setValue(fmt(n));}
            @Override public void renderWidget(GuiGraphics g,int mx,int my,float dt){g.fill(getX(),getY()+10,getX()+width,getY()+14,SHADOW);int end=getX()+(int)(value*width);g.fillGradient(getX(),getY()+10,end,getY()+14,0xFF165E50,JADE);diamond(g,end,getY()+12,4,isHoveredOrFocused()?TEXT:JADE);}
        }var slider=new LiveSlider();field.setResponder(v->{try{double n=Double.parseDouble(v);if(!Double.isFinite(n))throw new NumberFormatException();setter.accept(n);slider.sync(n);errors.removeIf(e->e.startsWith(label+"："));}catch(Exception ex){errors.removeIf(e->e.startsWith(label+"："));errors.add(label+"：请输入有效数值");}});addRenderableWidget(slider);addRenderableWidget(field);
    }
    @Override protected void canvas(GuiGraphics g,int mx,int my,float dt){title(g,"招式表现",30,28);text(g,"即时调节 · 应用后回到招式时间轴",170,33,MUTED);divider(g,24,63,952);panel(g,24,76,632,472);panel(g,668,76,308,472);
        text(g,SkillEditorScreen.label(draft.shape),44,98,TEXT);text(g,SkillEditorScreen.label(draft.material)+" · 内置 GLSL",470,98,JADE);
        long now=System.nanoTime();if(playing)time=(float)((time+Math.min(.1,(now-lastNanos)/1e9)*20)%Math.max(1,draft.lifeTicks));lastNanos=now;double age=time;
        double height=switch(draft.shape){case LIGHTNING,CHAIN->draft.length;case METEOR->draft.arcHeight+2;case PORTAL->draft.width;case SWORD_RAIN,TORNADO->6;default->3;};
        double extent=Math.max(4,Math.max(draft.width,height)*Math.max(draft.scale,draft.endScale));
        PreviewStage.begin(g,35,153,611,357,extent,camera);
        try{var buffers=minecraft.renderBuffers().bufferSource();g.pose().translate(draft.offsetX,draft.offsetY,draft.offsetZ);
            EffectMeshes.lit(g.pose(),buffers,draft.shape,draft,age,age/Math.max(1,draft.lifeTicks),1);
            if(!draft.asset.isEmpty()){var model=ClientAssets.get(draft.asset);if(model!=null){g.pose().mulPose(com.mojang.math.Axis.YP.rotationDegrees((float)(draft.rotation+draft.spin*age/20)));float size=(float)EffectTrajectory.scale(draft,age,draft.lifeTicks);g.pose().scale(size,size,size);AssetRenderer.render(model,draft.animation,(float)age/20,g.pose(),buffers,15728880);}}
        }finally{PreviewStage.end(g);}
        text(g,"左键旋转 · 中键 / 右键平移 · 滚轮缩放",44,521,MUTED);text(g,"宽 "+fmt(draft.width)+" 格 · "+fmt(time/20)+" s",432,521,JADE);
        for(var caption:captions)text(g,caption.text,caption.x,caption.y,MUTED);
        text(g,errors.isEmpty()?"独立模型、材质与参数随技能包一起保存。":errors.get(0),30,563,errors.isEmpty()?MUTED:RED);
    }
    @Override public void onClose(){minecraft.setScreen(parent);}
    @Override public void onFilesDrop(List<java.nio.file.Path> paths){try{
        com.ultimate_kevin.mirror_moon_engine.rpg.asset.AssetBundle asset;
        if(paths.size()==1&&paths.get(0).toString().endsWith(".animation.json")){var base=ClientAssets.get(draft.asset.isEmpty()?HumanoidRig.ID:draft.asset);if(base==null)throw new IllegalArgumentException("请先导入模型");asset=ClientAssets.importAnimation(paths.get(0),base.bundle());}
        else asset=ClientAssets.importFiles(paths);
        draft.asset=asset.id();draft.animation=asset.model().animations.keySet().stream().findFirst().orElse("");time=0;RpgClient.notify("此表现已导入模型，可独立随事件播放",true);
    }catch(Exception ex){RpgClient.notify("导入失败："+ex.getMessage(),false);}}
    @Override public boolean mouseClicked(double x,double y,int button){if(vx(x)<656&&vx(x)>24&&vy(y)>153&&vy(y)<510){rotating=true;dragButton=button;return true;}return super.mouseClicked(x,y,button);}
    @Override public boolean mouseDragged(double x,double y,int button,double dx,double dy){if(rotating){if(dragButton==0)camera.orbit(dx/scale,dy/scale);else camera.pan(dx/scale,dy/scale);return true;}return super.mouseDragged(x,y,button,dx,dy);}
    @Override public boolean mouseReleased(double x,double y,int button){if(rotating){rotating=false;return true;}return super.mouseReleased(x,y,button);}
    @Override public boolean mouseScrolled(double x,double y,double amount){if(vx(x)<656&&vx(x)>24&&vy(y)>127&&vy(y)<510){camera.zoom(amount);return true;}return super.mouseScrolled(x,y,amount);}
}
