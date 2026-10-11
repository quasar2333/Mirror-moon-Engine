package com.ultimate_kevin.mirror_moon_engine.rpg.client;

import com.ultimate_kevin.mirror_moon_engine.rpg.model.*;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import java.util.*;
import java.util.function.*;
import static com.ultimate_kevin.mirror_moon_engine.rpg.model.SkillDefinition.*;
import static com.ultimate_kevin.mirror_moon_engine.rpg.client.WorkshopTheme.*;

/** Direct manipulation of ordinary skill data; the 3D rehearsal uses the runtime evaluator. */
public final class MovementPathScreen extends WorkshopScreen {
    private final Screen parent;private final SkillDefinition copy;private final int index;private final Consumer<List<PathPoint>> apply;
    private final PreviewStage.Camera camera=new PreviewStage.Camera();private final SkillRehearsal.Scenario scenario=new SkillRehearsal.Scenario();
    private final Map<String,String> errors=new LinkedHashMap<>();private int selected=-1,view;private boolean dragging;private double dragSpan;
    private static final int GX=352,GY=148,GW=600,GH=314;
    public MovementPathScreen(Screen parent,SkillDefinition skill,int index,Consumer<List<PathPoint>> apply){
        super("编辑路径");this.parent=parent;this.index=index;this.apply=apply;copy=SkillCodec.copy(skill);scenario.distance=Math.max(6,copy.effects.get(index).amount+1.2);camera.paths=true;camera.colliders=true;
        if(!points().isEmpty())selected=0;
    }
    private List<PathPoint> points(){return copy.effects.get(index).movement.points;}
    @Override protected void init(){super.init();
        addRenderableWidget(button(802,25,78,26,"返回",false,this::onClose));
        addRenderableWidget(button(892,25,78,26,"应用路径",true,()->{var validation=SkillCodec.validate(copy);if(!errors.isEmpty()||!validation.isEmpty()){RpgClient.notify(errors.isEmpty()?validation.get(0):errors.values().iterator().next(),false);return;}apply.accept(new ArrayList<>(points()));onClose();}));
        addRenderableWidget(button(48,125,118,28,"+ 路径点",true,()->add(new PathPoint(.5,0,0))));
        addRenderableWidget(button(176,125,118,28,"恢复直线",false,()->{points().clear();selected=-1;errors.clear();rebuildWidgets();}));
        int first=Math.max(0,Math.min(selected-2,points().size()-5));for(int i=first;i<Math.min(first+5,points().size());i++){final int at=i;var p=points().get(i);addRenderableWidget(button(48,167+(i-first)*31,246,27,"#"+(i+1)+"  "+String.format(Locale.ROOT,"%.0f%%  左右 %.1f  高度 %.1f",p.progress*100,p.side,p.height),i==selected,()->{selected=at;errors.clear();rebuildWidgets();}));}
        addRenderableWidget(button(48,326,74,24,"‹ 上一个",false,()->{selected=Math.max(0,selected-1);errors.clear();rebuildWidgets();}));
        addRenderableWidget(button(128,326,86,24,"下一个 ›",false,()->{selected=Math.min(points().size()-1,selected+1);errors.clear();rebuildWidgets();}));
        addRenderableWidget(button(220,326,74,24,"删除点",false,()->{if(selected>=0&&selected<points().size()){points().remove(selected);selected=Math.min(selected,points().size()-1);errors.clear();rebuildWidgets();}}));
        if(selected>=0&&selected<points().size()){var p=points().get(selected);
            number(48,377,246,"位置进度 / %",p.progress*100,v->p.progress=v/100);number(48,433,118,"左右 / 格",p.side,v->p.side=v);number(176,433,118,"高度 / 格",p.height,v->p.height=v);
            addRenderableWidget(button(48,492,118,25,"顺序前移",false,()->reorder(-1)));addRenderableWidget(button(176,492,118,25,"顺序后移",false,()->reorder(1)));
        }
        for(int i=0;i<3;i++){final int choice=i;addRenderableWidget(button(352+i*204,105,192,27,new String[]{"俯视 · 左右偏移","侧视 · 高度偏移","3D · 人物与特效"}[i],view==i,()->{view=choice;rebuildWidgets();}));}
        addRenderableWidget(button(352,492,142,28,"示例 · 绕行",false,()->preset(0)));addRenderableWidget(button(506,492,142,28,"示例 · 爬升",false,()->preset(1)));addRenderableWidget(button(660,492,142,28,"示例 · 折返",false,()->preset(2)));
    }
    private void add(PathPoint p){if(points().size()>=16){RpgClient.notify("最多 16 个路径点",false);return;}points().add(p);selected=points().size()-1;errors.clear();rebuildWidgets();}
    private void reorder(int step){int next=selected+step;if(selected>=0&&next>=0&&next<points().size()){Collections.swap(points(),selected,next);selected=next;rebuildWidgets();}}
    private void preset(int kind){points().clear();if(kind==0){points().add(new PathPoint(.25,3,0));points().add(new PathPoint(.75,3,0));}else if(kind==1){points().add(new PathPoint(.15,0,5));points().add(new PathPoint(.7,0,5));}else{points().add(new PathPoint(.75,3,0));points().add(new PathPoint(.25,-3,0));}selected=0;errors.clear();rebuildWidgets();}
    private void number(int x,int y,int w,String label,double value,DoubleConsumer set){var field=edit(font,x,y+18,w,28,label);field.setValue(String.format(Locale.ROOT,"%.2f",value));field.setMaxLength(12);field.setResponder(t->{try{double v=Double.parseDouble(t);if(!Double.isFinite(v))throw new NumberFormatException();set.accept(v);errors.remove(label);}catch(Exception e){errors.put(label,"请输入有效数字");}});addRenderableWidget(field);}
    private double span(){double n=4;for(var p:points())n=Math.max(n,Math.min(32,Math.abs(view==0?p.side:p.height))+1);return n;}
    private double px(double progress){return GX+24+Math.max(0,Math.min(1,progress))*(GW-48);}
    private double py(double offset){return GY+GH*.5-Math.max(-span(),Math.min(span(),offset))/span()*(GH*.5-24);}
    private static void line(GuiGraphics g,double x,double y,double ex,double ey,int color){int n=Math.max(1,(int)Math.ceil(Math.max(Math.abs(ex-x),Math.abs(ey-y))));for(int i=0;i<=n;i++){int xx=(int)Math.round(x+(ex-x)*i/n),yy=(int)Math.round(y+(ey-y)*i/n);g.fill(xx,yy,xx+2,yy+2,color);}}
    @Override protected void canvas(GuiGraphics g,int mx,int my,float dt){title(g,"编辑路径",30,28);text(g,copy.name+" · 事件 #"+(index+1),228,34,MUTED);divider(g,24,64,952);panel(g,30,85,282,446);panel(g,332,85,638,446);
        text(g,"路径点 · "+points().size()+" / 16",48,101,JADE);if(points().isEmpty())text(g,"直线 / 弧线 · 尚未添加路径点",48,190,MUTED);
        if(selected>=0&&selected<points().size()){text(g,"位置进度 / %",48,377,MUTED);text(g,"左右 / 格",48,433,MUTED);text(g,"高度 / 格",176,433,MUTED);}
        if(view==2){var trace=WorkshopCombatPreview.trace(copy,scenario);int duration=SkillRehearsal.resolvedMovement(copy,trace.starts(),index,scenario.distance).ticks;float age=(float)((System.nanoTime()/1e9*20)%Math.max(20,duration+8));if(errors.isEmpty()&&SkillCodec.validate(copy).isEmpty())WorkshopCombatPreview.render(g,copy,age,scenario,camera,GX,GY,GW,GH,-1,false);}
        else{g.fill(GX,GY,GX+GW,GY+GH,0xFF101922);for(int i=0;i<=10;i++){int x=(int)px(i/10d);g.fill(x,GY,x+1,GY+GH,0xFF24333B);}for(int i=-4;i<=4;i++){int y=(int)py(span()*i/4);g.fill(GX,y,GX+GW,y+1,i==0?0xFF507668:0xFF24333B);}
            double x=px(0),y=py(0);for(var p:points()){double nx=px(p.progress),ny=py(view==0?p.side:p.height);line(g,x,y,nx,ny,JADE);x=nx;y=ny;}line(g,x,y,px(1),py(0),JADE);
            g.fill((int)px(0)-4,(int)py(0)-4,(int)px(0)+5,(int)py(0)+5,GOLD);g.fill((int)px(1)-4,(int)py(0)-4,(int)px(1)+5,(int)py(0)+5,GOLD);
            for(int i=0;i<points().size();i++){var p=points().get(i);int xx=(int)px(p.progress),yy=(int)py(view==0?p.side:p.height);g.fill(xx-6,yy-6,xx+7,yy+7,i==selected?GOLD:JADE);text(g,""+(i+1),xx+9,yy-5,TEXT);}
            text(g,"起点",GX+5,GY+GH-17,GOLD);text(g,"终点",GX+GW-36,GY+GH-17,GOLD);
        }
        text(g,view==2?"左键旋转 · 右键平移 · 滚轮缩放":"点击空白添加点 · 拖动修改 · 另一视图编辑第三维",352,470,MUTED);
        text(g,"点按列表顺序连接，可绕行与折返；偏移相对起点 → 终点",30,553,MUTED);text(g,errors.isEmpty()?"恒速按完整路径长度计算，碰到障碍会截停；应用后随技能保存":errors.values().iterator().next(),30,575,errors.isEmpty()?MUTED:RED);
    }
    private boolean graph(double x,double y){return vx(x)>=GX&&vx(x)<GX+GW&&vy(y)>=GY&&vy(y)<GY+GH;}
    private void drag(double x,double y){if(selected<0||selected>=points().size())return;var p=points().get(selected);p.progress=Math.max(0,Math.min(1,(vx(x)-GX-24)/(GW-48)));double offset=Math.max(-32,Math.min(32,(GY+GH*.5-vy(y))/(GH*.5-24)*dragSpan));if(view==0)p.side=offset;else p.height=offset;}
    @Override public boolean mouseClicked(double x,double y,int b){if(b==0&&view!=2&&graph(x,y)){dragSpan=span();selected=-1;for(int i=0;i<points().size();i++){var p=points().get(i);if(Math.hypot(px(p.progress)-vx(x),py(view==0?p.side:p.height)-vy(y))<12){selected=i;break;}}if(selected<0){if(points().size()>=16)return true;points().add(new PathPoint());selected=points().size()-1;drag(x,y);}dragging=true;errors.clear();return true;}if(view==2&&graph(x,y)){dragging=true;return true;}return super.mouseClicked(x,y,b);}
    @Override public boolean mouseDragged(double x,double y,int b,double dx,double dy){if(dragging){if(view==2){if(b==0)camera.orbit(dx/scale,dy/scale);else camera.pan(dx/scale,dy/scale);}else drag(x,y);return true;}return super.mouseDragged(x,y,b,dx,dy);}
    @Override public boolean mouseReleased(double x,double y,int b){if(dragging){dragging=false;if(view!=2)rebuildWidgets();return true;}return super.mouseReleased(x,y,b);}
    @Override public boolean mouseScrolled(double x,double y,double amount){if(view==2&&graph(x,y)){camera.zoom(amount);return true;}return super.mouseScrolled(x,y,amount);}
    @Override public void onClose(){minecraft.setScreen(parent);}
}
