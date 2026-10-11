package com.ultimate_kevin.mirror_moon_engine.rpg.client;

import com.ultimate_kevin.mirror_moon_engine.rpg.model.*;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import java.util.*;
import java.util.function.*;
import static com.ultimate_kevin.mirror_moon_engine.rpg.model.SkillDefinition.*;
import static com.ultimate_kevin.mirror_moon_engine.rpg.client.WorkshopTheme.*;

/** Travel remains ordinary editable data; its path preview uses the same shared evaluator. */
public final class MovementEditorScreen extends WorkshopScreen {
    private final Screen parent;
    private final SkillDefinition copy;
    private final int index;
    private final Consumer<Effect> apply;
    private final PreviewStage.Camera camera=new PreviewStage.Camera();
    private final SkillRehearsal.Scenario scenario=new SkillRehearsal.Scenario();
    private final Map<String,String> errors=new LinkedHashMap<>();
    private final List<Caption> captions=new ArrayList<>();
    private record Caption(String text,int x,int y) {}
    private float playhead;
    private boolean playing=true,dragging;
    private long lastFrame=System.nanoTime();

    public MovementEditorScreen(Screen parent,SkillDefinition skill,int index,Consumer<Effect> apply) {
        super("位移轨迹");this.parent=parent;this.index=index;this.apply=apply;copy=SkillCodec.GSON.fromJson(SkillCodec.encode(skill),SkillDefinition.class);
        scenario.distance=Math.max(6,copy.effects.get(index).amount+1.2);camera.paths=true;camera.colliders=true;
    }
    @Override protected void init() {
        super.init();captions.clear();var fx=copy.effects.get(index);var path=fx.movement;
        addRenderableWidget(button(802,25,78,26,"返回",false,this::onClose));
        addRenderableWidget(button(892,25,78,26,"应用轨迹",true,()->{
            var validation=SkillCodec.validate(copy);if(!errors.isEmpty()||!validation.isEmpty()){RpgClient.notify(errors.isEmpty()?validation.get(0):errors.values().iterator().next(),false);return;}
            apply.accept(fx);onClose();
        }));
        addRenderableWidget(button(652,25,138,26,"编辑路径 · "+path.points.size()+" 点",path.mode==TravelMode.TRAVEL,()->{if(path.mode!=TravelMode.TRAVEL){RpgClient.notify("连续移动支持路径点；滑翔由镜头转向，瞬移直达终点",false);return;}minecraft.setScreen(new MovementPathScreen(this,copy,index,v->path.points=v));}));
        choose(48,122,286,"移动方式",path.mode,TravelMode.values(),value->{path.mode=value;if(value==TravelMode.GLIDE&&path.ticks<20){path.ticks=600;if(path.speed==32)path.speed=18;}});
        if(path.mode==TravelMode.GLIDE){
            addRenderableWidget(button(48,164,286,30,"保持前进键 · "+(path.requireForward?"需要":"不需要"),false,()->{path.requireForward=!path.requireForward;rebuildWidgets();}));
            number(48,210,136,"水平速度 / 格/秒",path.speed,v->path.speed=v);number(198,210,136,"持续上限 / 秒",path.ticks/20.0,v->path.ticks=(int)Math.round(v*20));
            number(48,270,136,"下沉速度 / 格/秒",path.sinkSpeed,v->path.sinkSpeed=v);number(198,270,136,"转向速度 / 度/秒",path.turnRate,v->path.turnRate=v);
            number(48,330,136,"每秒消耗",path.upkeepCost,v->path.upkeepCost=v);
            addRenderableWidget(button(198,349,136,29,"消耗 · "+(RpgClient.rules.resources.containsKey(path.upkeepResource)?RpgClient.rules.resources.get(path.upkeepResource).name():path.upkeepResource),false,()->{var keys=new ArrayList<>(RpgClient.rules.resources.keySet());if(!keys.isEmpty())path.upkeepResource=keys.get((keys.indexOf(path.upkeepResource)+1)%keys.size());rebuildWidgets();}));
            addRenderableWidget(button(48,392,136,28,"动作随位移 · "+(path.matchAnimation?"开":"关"),false,()->{path.matchAnimation=!path.matchAnimation;rebuildWidgets();}));
            addRenderableWidget(button(198,392,136,28,"面向路径 · "+(path.faceTravel?"开":"关"),false,()->{path.faceTravel=!path.faceTravel;rebuildWidgets();}));
            addRenderableWidget(button(48,434,286,28,"接续当前位移 · "+(path.chain?"开":"关"),path.chain,()->{path.chain=!path.chain;rebuildWidgets();}));
        }else{
            choose(48,164,286,"移动方向",path.direction,TravelDirection.values(),value->path.direction=value);
            number(48,210,136,"距离 / 格",fx.amount,value->fx.amount=value);
            if(path.timing==TravelTiming.SPEED)number(198,210,136,"速度 / 格/秒",path.speed,value->path.speed=value);
            else number(198,210,136,"时长 / 秒",path.ticks/20.0,value->path.ticks=(int)Math.round(value*20));
            number(48,270,136,"弧高 / 格（0 直线）",path.arcHeight,value->path.arcHeight=value);
            number(198,270,136,"高度变化 / 格",path.verticalOffset,value->path.verticalOffset=value);
            choose(48,329,286,"速度设定",path.timing,TravelTiming.values(),value->path.timing=value);
            if(path.timing==TravelTiming.DURATION)choose(48,370,136,"速度曲线",path.curve,TravelCurve.values(),value->path.curve=value);
            addRenderableWidget(button(path.timing==TravelTiming.DURATION?198:48,370,path.timing==TravelTiming.DURATION?136:286,28,"动作随位移 · "+(path.matchAnimation?"开":"关"),false,()->{path.matchAnimation=!path.matchAnimation;rebuildWidgets();}));
            addRenderableWidget(button(48,411,286,28,"接续当前位移 · "+(path.chain?"开":"关"),path.chain,()->{path.chain=!path.chain;rebuildWidgets();}));
            number(48,450,136,"跨台阶高度 / 格",path.stepHeight,v->path.stepHeight=v);
            addRenderableWidget(button(198,469,136,28,"面向路径 · "+(path.faceTravel?"开":"关"),false,()->{path.faceTravel=!path.faceTravel;rebuildWidgets();}));
        }
        addRenderableWidget(button(398,492,92,27,"播放 / 暂停",false,()->playing=!playing));
        addRenderableWidget(button(502,492,80,27,"重播",false,()->{playhead=0;playing=true;}));
        addRenderableWidget(button(594,492,90,27,"重置镜头",false,camera::reset));
        addRenderableWidget(button(696,492,256,27,"预览整招 · 条件与事件",true,()->minecraft.setScreen(new WorkshopPreviewScreen(this,copy,()->{}))));
    }
    private void number(int x,int y,int w,String label,double value,DoubleConsumer setter) {
        captions.add(new Caption(label,x,y));var field=edit(font,x,y+19,w,29,label);
        field.setValue(String.format(Locale.ROOT,"%.2f",value));field.setMaxLength(12);field.setResponder(text->{
            try{double number=Double.parseDouble(text);if(!Double.isFinite(number))throw new NumberFormatException();setter.accept(number);errors.remove(label);}
            catch(Exception exception){errors.put(label,label+"：请输入有效数字");}
        });addRenderableWidget(field);
    }
    private <E extends Enum<E>>void choose(int x,int y,int w,String label,E value,E[] values,Consumer<E> setter) {
        addRenderableWidget(button(x,y,w,30,label+" · "+SkillEditorScreen.label(value),false,
                ()->minecraft.setScreen(new EffectPalette<>(this,values,v->{setter.accept(v);playhead=0;},label.equals("移动方式")?()->minecraft.setScreen(new MovementPathScreen(this,copy,index,v->{copy.effects.get(index).movement.mode=TravelMode.TRAVEL;copy.effects.get(index).movement.points=v;})):null))));
    }
    @Override protected void canvas(GuiGraphics g,int mx,int my,float partial) {
        long now=System.nanoTime();double elapsed=Math.min(.1,(now-lastFrame)/1e9);lastFrame=now;
        var fx=copy.effects.get(index);var forecast=WorkshopCombatPreview.trace(copy,scenario);int duration=SkillRehearsal.resolvedMovement(copy,forecast.starts(),index,scenario.distance).ticks;if(playing)playhead=(float)((playhead+elapsed*20)%Math.max(20,fx.at+duration+8));
        title(g,"位移轨迹",30,28);text(g,"事件 #"+(index+1)+" · "+copy.name,220,34,MUTED);divider(g,24,64,952);
        panel(g,30,85,324,446);panel(g,376,85,594,446);text(g,"路径与节奏",48,101,JADE);
        for(var caption:captions)text(g,caption.text,caption.x,caption.y,MUTED);
        if(fx.movement.mode==TravelMode.GLIDE)text(g,"转动镜头可转向，松开前进键结束",48,483,TEXT);
        else text(g,fx.movement.timing==TravelTiming.SPEED?"恒速沿三维轨迹移动":"按时长移动，可保留速度曲线",48,507,TEXT);
        text(g,"上限 / 预计 "+String.format(Locale.ROOT,"%.2f",duration/20.0)+" 秒",48,520,MUTED);

        if(errors.isEmpty()&&SkillCodec.validate(copy).isEmpty())WorkshopCombatPreview.render(g,copy,playhead,scenario,camera,392,103,562,373,-1,false);
        else text(g,"参数有效后恢复预览",414,260,RED);
        text(g,"左键旋转 · 右键平移 · 滚轮缩放",399,459,MUTED);
        text(g,errors.isEmpty()?"轨迹、人物动作和抵达事件随技能包保存。":errors.values().iterator().next(),30,568,errors.isEmpty()?MUTED:RED);
    }
    private boolean inScene(double x,double y) { return vx(x)>=392&&vx(x)<954&&vy(y)>=103&&vy(y)<476; }
    @Override public boolean mouseClicked(double x,double y,int button) { if(inScene(x,y)){dragging=true;return true;}return super.mouseClicked(x,y,button); }
    @Override public boolean mouseDragged(double x,double y,int button,double dx,double dy) { if(dragging){if(button==0)camera.orbit(dx/scale,dy/scale);else camera.pan(dx/scale,dy/scale);return true;}return super.mouseDragged(x,y,button,dx,dy); }
    @Override public boolean mouseReleased(double x,double y,int button) { dragging=false;return super.mouseReleased(x,y,button); }
    @Override public boolean mouseScrolled(double x,double y,double amount) { if(inScene(x,y)){camera.zoom(amount);return true;}return super.mouseScrolled(x,y,amount); }
    @Override public void onClose() { minecraft.setScreen(parent); }
}
