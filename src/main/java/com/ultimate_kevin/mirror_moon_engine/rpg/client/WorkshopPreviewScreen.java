package com.ultimate_kevin.mirror_moon_engine.rpg.client;

import com.ultimate_kevin.mirror_moon_engine.rpg.model.*;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import org.lwjgl.glfw.GLFW;
import java.util.*;
import java.util.function.*;
import static com.ultimate_kevin.mirror_moon_engine.rpg.client.WorkshopTheme.*;

/** Navigation, transport, editable test fixtures and event diagnostics for a skill document. */
public final class WorkshopPreviewScreen extends WorkshopScreen {
    private final Screen parent;private final SkillDefinition skill;private final Runnable trial;
    private final PreviewStage.Camera camera=new PreviewStage.Camera();private final SkillRehearsal.Scenario scenario;
    private final List<String> invalid=new ArrayList<>();private float playhead,rate=1;private long previous=System.nanoTime();
    private boolean playing=true,loop=true,isolate,scrub;private int selected,drag=-1;
    public WorkshopPreviewScreen(Screen parent,SkillDefinition skill,Runnable trial){super("镜月 · 三维预演");this.parent=parent;this.skill=skill;this.trial=trial;scenario=WorkshopCombatPreview.defaults(skill,false);}
    @Override protected void init(){super.init();invalid.clear();
        addRenderableWidget(button(776,23,90,26,"实战试放",true,()->{minecraft.setScreen(parent);trial.run();}));addRenderableWidget(button(874,23,102,26,"返回工坊",false,this::onClose));
        String[] views={"三维","正面","侧面","俯视"};for(int i=0;i<views.length;i++){int view=i;addRenderableWidget(button(33+i*57,79,51,22,views[i],false,()->{camera.reset();if(view==1){camera.yaw=0;camera.pitch=0;}if(view==2){camera.yaw=90;camera.pitch=0;}if(view==3){camera.yaw=0;camera.pitch=-88;}}));}
        addRenderableWidget(button(274,79,53,22,"重置",false,camera::reset));toggle(340,79,66,"网格",()->camera.grid,v->camera.grid=v);toggle(412,79,80,"碰撞范围",()->camera.colliders,v->camera.colliders=v);toggle(498,79,68,"轨迹",()->camera.paths,v->camera.paths=v);
        addRenderableWidget(button(32,424,66,24,playing?"暂停":"播放",true,()->{playing=!playing;rebuildWidgets();}));addRenderableWidget(button(105,424,56,24,"重播",false,()->{playhead=0;playing=true;rebuildWidgets();}));
        addRenderableWidget(button(168,424,39,24,"−1帧",false,()->step(-1)));addRenderableWidget(button(214,424,39,24,"+1帧",false,()->step(1)));
        addRenderableWidget(button(264,424,76,24,rate+"×",false,()->{rate=rate==.25f?.5f:rate==.5f?1:rate==1?2:.25f;rebuildWidgets();}));toggle(347,424,65,"循环",()->loop,v->loop=v);
        field(776,102,92,"目标距离 / 格",Double.toString(scenario.distance),v->{double n=Double.parseDouble(v);if(!Double.isFinite(n)||n<1||n>32)throw new IllegalArgumentException();scenario.distance=n;});
        field(776,156,92,"目标生命 / %",Double.toString(scenario.health*100),v->{double n=Double.parseDouble(v);if(n<0||n>100||!Double.isFinite(n))throw new IllegalArgumentException();scenario.health=n/100;});
        field(876,102,92,"招式重数",Integer.toString(scenario.rank),v->{int n=Integer.parseInt(v);if(n<0||n>skill.growth.maxRank)throw new IllegalArgumentException();scenario.rank=n;});
        field(876,156,92,"自身生命 / %",Double.toString(scenario.casterHealth*100),v->{double n=Double.parseDouble(v);if(n<0||n>100||!Double.isFinite(n))throw new IllegalArgumentException();scenario.casterHealth=n/100;});
        field(776,210,58,"角色等级",Integer.toString(scenario.level),v->{int n=Integer.parseInt(v);if(n<1||n>10000)throw new IllegalArgumentException();scenario.level=n;});
        field(843,210,58,"内力",Double.toString(scenario.mana),v->scenario.mana=positive(v));field(910,210,58,"战意",Double.toString(scenario.energy),v->scenario.energy=positive(v));
        field(776,264,192,"施法者状态 · 标识=层数",scenario.casterBuffs,v->scenario.casterBuffs=v);field(776,318,192,"目标状态 · 标识=层数",scenario.targetBuffs,v->scenario.targetBuffs=v);
        toggle(776,376,92,"会心命中",()->scenario.critical,v->scenario.critical=v);toggle(876,376,92,"隔离事件",()->isolate,v->isolate=v);
        field(776,414,192,"目标标签 · 逗号分隔",scenario.tags,v->scenario.tags=v);field(776,468,192,"手持物品标识",scenario.heldItem,v->scenario.heldItem=v);field(776,520,192,"前置技能 · 标识=重数",scenario.skillRanks,v->scenario.skillRanks=v);
    }
    private static double positive(String v){double n=Double.parseDouble(v);if(n<0||n>1000000||!Double.isFinite(n))throw new IllegalArgumentException();return n;}
    private void toggle(int x,int y,int w,String label,BooleanSupplier get,Consumer<Boolean> set){addRenderableWidget(button(x,y,w,22,label+(get.getAsBoolean()?" ✓":""),get.getAsBoolean(),()->{set.accept(!get.getAsBoolean());rebuildWidgets();}));}
    private void field(int x,int y,int w,String label,String value,Consumer<String> set){var input=edit(font,x,y+16,w,25,label);input.setMaxLength(160);input.setValue(value);input.setResponder(v->{try{set.accept(v);invalid.remove(label);}catch(RuntimeException ex){if(!invalid.contains(label))invalid.add(label);}});addRenderableWidget(input);}
    private void step(int delta){playing=false;playhead=Math.max(0,Math.min(WorkshopCombatPreview.trace(skill,scenario).length(),Math.round(playhead)+delta));rebuildWidgets();}
    @Override protected void canvas(GuiGraphics g,int mx,int my,float dt){var trace=WorkshopCombatPreview.trace(skill,scenario);long now=System.nanoTime();if(playing){playhead+=Math.min(.1,(now-previous)/1e9)*20*rate;if(playhead>=trace.length()){if(loop)playhead%=trace.length();else{playhead=trace.length();playing=false;}}}previous=now;
        title(g,"三维预演",28,26);text(g,skill.name+" · 动作 / 表现 / 命中 / 事件",159,33,MUTED);divider(g,24,63,952);panel(g,24,72,724,383);panel(g,760,72,216,496);panel(g,24,466,724,86);
        WorkshopCombatPreview.render(g,skill,playhead,scenario,camera,32,108,708,307,selected,isolate);text(g,"左键旋转 · 中键 / 右键平移 · 滚轮缩放",45,390,MUTED);text(g,String.format(Locale.ROOT,"%.2fs / %.2fs · 第 %d 帧",playhead/20,trace.length()/20d,(int)playhead),441,432,JADE);
        String[] labels={"目标距离 / 格","招式重数","目标生命 / %","自身生命 / %","角色等级","内力","战意","施法者状态 · 标识=层数","目标状态 · 标识=层数","目标标签 · 逗号分隔","手持物品标识","前置技能 · 标识=重数"};int[] xx={776,876,776,876,776,843,910,776,776,776,776,776},yy={102,102,156,156,210,210,210,264,318,414,468,520};for(int i=0;i<labels.length;i++)text(g,labels[i],xx[i],yy[i],invalid.contains(labels[i])?RED:MUTED);
        text(g,"测试场景",776,82,GOLD);text(g,"时间线 · 点击定位 / 选择事件",38,476,GOLD);
        int start=196,end=731;for(int i=0;i<=10;i++){int px=start+(end-start)*i/10;g.fill(px,494,px+1,538,0xFF273340);text(g,String.format(Locale.ROOT,"%.1f",trace.length()/20d*i/10),px-5,539,MUTED);}
        text(g,"动作",38,499,MUTED);text(g,"效果",38,515,MUTED);text(g,"触发后",38,531,MUTED);
        for(int i=0;i<skill.effects.size();i++){var fx=skill.effects.get(i);double at=trace.starts()[i];int lane=fx.trigger==SkillDefinition.Trigger.ON_HIT||fx.trigger==SkillDefinition.Trigger.ON_CRIT||fx.trigger==SkillDefinition.Trigger.ON_ARRIVE?2:fx.type==SkillDefinition.EffectType.ANIMATION?0:1;int px=start+(int)(Math.min(trace.length(),Double.isFinite(at)?at:fx.at)/(double)trace.length()*(end-start));int py=495+lane*16;int color=!Double.isFinite(at)?RED:playhead>=at?JADE:0xFF728DA9;g.fill(px,py,Math.min(end,px+Math.max(10,(int)(fx.duration/(double)trace.length()*(end-start)))),py+12,color&0xFFFFFF|0x90000000);if(i==selected)frame(g,px-1,py-1,16,14,GOLD);text(g,Integer.toString(i+1),px+2,py+2,TEXT);}
        int cursor=start+(int)(playhead/trace.length()*(end-start));g.fill(cursor,491,cursor+1,538,GOLD);diamond(g,cursor,490,3,GOLD);
        if(!skill.effects.isEmpty()){var fx=skill.effects.get(Math.min(selected,skill.effects.size()-1));text(g,"#"+(selected+1)+" "+SkillEditorScreen.label(fx.type)+" · "+trace.reasons()[selected],34,566,Double.isFinite(trace.starts()[selected])?JADE:RED);}text(g,"单个静止目标的预演；移动目标、多人交互请用实战试放验证。",34,584,MUTED);
    }
    @Override public boolean mouseClicked(double x,double y,int button){double mx=vx(x),my=vy(y);if(mx>=32&&mx<=740&&my>=108&&my<415){drag=button;return true;}if(mx>=196&&mx<=731&&my>=489&&my<=548){scrub=true;playing=false;locate(mx);return true;}return super.mouseClicked(x,y,button);}
    private void locate(double x){var trace=WorkshopCombatPreview.trace(skill,scenario);playhead=(float)Math.max(0,Math.min(trace.length(),(x-196)/535*trace.length()));double nearest=Double.POSITIVE_INFINITY;for(int i=0;i<skill.effects.size();i++){double at=trace.starts()[i];if(!Double.isFinite(at))at=skill.effects.get(i).at;double d=Math.abs(playhead-at);if(d<nearest){nearest=d;selected=i;}}}
    @Override public boolean mouseDragged(double x,double y,int button,double dx,double dy){if(drag>=0){if(drag==0)camera.orbit(dx/scale,dy/scale);else camera.pan(dx/scale,dy/scale);return true;}if(scrub){locate(vx(x));return true;}return super.mouseDragged(x,y,button,dx,dy);}
    @Override public boolean mouseReleased(double x,double y,int button){drag=-1;scrub=false;return super.mouseReleased(x,y,button);}
    @Override public boolean mouseScrolled(double x,double y,double amount){if(vx(x)<748&&vy(y)>108&&vy(y)<415){camera.zoom(amount);return true;}return super.mouseScrolled(x,y,amount);}
    @Override public boolean keyPressed(int key,int scan,int mods){if(!(getFocused() instanceof net.minecraft.client.gui.components.EditBox)){if(key==GLFW.GLFW_KEY_SPACE){playing=!playing;rebuildWidgets();return true;}if(key==GLFW.GLFW_KEY_LEFT||key==GLFW.GLFW_KEY_RIGHT){step(key==GLFW.GLFW_KEY_LEFT?-1:1);return true;}}return super.keyPressed(key,scan,mods);}
    @Override public void onClose(){minecraft.setScreen(parent);}
}
