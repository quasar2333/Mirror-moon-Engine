package com.ultimate_kevin.mirror_moon_engine.rpg.client;

import com.ultimate_kevin.mirror_moon_engine.rpg.model.*;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import java.util.*;
import java.util.function.Consumer;
import static com.ultimate_kevin.mirror_moon_engine.rpg.client.WorkshopTheme.*;

/** Browse recognizable forms and choose a composition anchor, without editing JSON. */
public final class FormLibraryScreen extends WorkshopScreen {
    private final Screen parent;private final SkillDefinition draft;private final Consumer<SkillDefinition> apply;
    private final List<SkillDefinition> forms=WorkshopFiles.examples().stream().filter(s->s.id.contains(":forms/")).toList();
    private final List<SkillDefinition> recipes=WorkshopFiles.recipes();private boolean recipesMode;
    private List<SkillDefinition> active(){return recipesMode?recipes:forms;}
    private String search="",category="全部";private int page,source;private SkillDefinition.Trigger trigger=SkillDefinition.Trigger.ON_HIT;
    public FormLibraryScreen(Screen parent,SkillDefinition draft,Consumer<SkillDefinition> apply){super("组合招式");this.parent=parent;this.draft=draft;this.apply=apply;source=-1;for(int i=0;i<draft.effects.size();i++)if(SkillComposer.isHit(draft.effects.get(i))){source=i;break;}if(source<0)trigger=SkillDefinition.Trigger.TIMELINE;}
    private List<SkillDefinition> items(){return active().stream().filter(s->(category.equals("全部")||s.category.equals(category))&&(s.name.contains(search)||s.description.contains(search))).toList();}
    private boolean validSource(int index){return index>=0&&index<draft.effects.size()&&(trigger==SkillDefinition.Trigger.ON_ARRIVE?draft.effects.get(index).type==SkillDefinition.EffectType.DASH:SkillComposer.isHit(draft.effects.get(index)));}
    private void nextSource(){for(int j=1;j<=draft.effects.size();j++){int i=Math.floorMod(source+j,draft.effects.size());if(validSource(i)){source=i;return;}}source=-1;}
    @Override protected void init(){super.init();addRenderableWidget(button(888,25,80,26,"返回工坊",false,this::onClose));
        EditBox field=edit(font,30,80,285,26,"搜索形态");field.setValue(search);field.setHint(net.minecraft.network.chat.Component.literal("搜索形态 / 作用"));field.setResponder(v->{search=v;page=0;});addRenderableWidget(field);
        addRenderableWidget(button(624,25,244,26,recipesMode?"配方库 · 点击切到形态库":"形态库 · 点击切到配方库",true,()->{recipesMode=!recipesMode;category="全部";page=0;rebuildWidgets();}));
        String[] cats=java.util.stream.Stream.concat(java.util.stream.Stream.of("全部"),active().stream().map(s->s.category).distinct()).toArray(String[]::new);
        for(int i=0;i<cats.length;i++){String cat=cats[i];addRenderableWidget(button(30+i*79,120,74,23,cat.replace("配方 · ",""),cat.equals(category),()->{category=cat;page=0;rebuildWidgets();}));}
        addRenderableWidget(button(700,80,90,26,"上一页",false,()->page=Math.max(0,page-1)));addRenderableWidget(button(800,80,90,26,"下一页",false,()->page=Math.min(Math.max(0,(items().size()-1)/12),page+1)));
        addRenderableWidget(button(30,522,180,26,"添加时机 · "+SkillEditorScreen.label(trigger),true,()->{trigger=SkillDefinition.Trigger.values()[(trigger.ordinal()+1)%SkillDefinition.Trigger.values().length];if(!validSource(source))nextSource();rebuildWidgets();}));
        var anchor=button(224,522,240,26,"来源 · "+(source<0?"无可用事件":"#"+(source+1)+" "+SkillEditorScreen.label(draft.effects.get(source).type)),false,()->{nextSource();rebuildWidgets();});anchor.active=trigger==SkillDefinition.Trigger.ON_HIT||trigger==SkillDefinition.Trigger.ON_CRIT||trigger==SkillDefinition.Trigger.ON_ARRIVE;addRenderableWidget(anchor);
    }
    @Override protected void canvas(GuiGraphics g,int mx,int my,float dt){title(g,"从招式库组合",30,28);text(g,"选择一个形态，添加它的效果与独立表现。",210,33,MUTED);divider(g,24,63,952);text(g,active().size()+" 个可编辑"+(recipesMode?"配方":"预制")+" · "+category,336,88,JADE);
        var list=items();for(int i=page*12;i<Math.min(list.size(),page*12+12);i++){int n=i-page*12,x=30+n%3*317,y=160+n/3*83;var s=list.get(i);boolean hover=mx>=x&&mx<x+303&&my>=y&&my<y+75;panel(g,x,y,303,75);if(hover)glowFrame(g,x,y,303,75,JADE);SkillIcons.draw(g,s,x+10,y+13,46);text(g,s.name,x+66,y+12,TEXT);text(g,s.category+" · "+SkillEditorScreen.label(s.visual.shape),x+66,y+30,JADE);text(g,font.plainSubstrByWidth(s.description,228),x+66,y+49,MUTED);}
        text(g,"点击形态添加 · 每个事件都可再改数值、触发条件、颜色和轨迹",488,532,MUTED);
    }
    @Override public boolean mouseClicked(double x,double y,int b){double mx=vx(x),my=vy(y);if(b==0&&mx>=30&&mx<980&&my>=160&&my<492){int col=(int)((mx-30)/317),row=(int)((my-160)/83),idx=page*12+row*3+col;var list=items();if(col<3&&idx<list.size()&&mx<30+col*317+303&&my<160+row*83+75){try{var next=SkillCodec.copy(draft);SkillComposer.append(next,list.get(idx),trigger,source);apply.accept(SkillCodec.copy(next));minecraft.setScreen(parent);}catch(Exception ex){RpgClient.notify(ex.getMessage(),false);}return true;}}return super.mouseClicked(x,y,b);}
    @Override public void onClose(){minecraft.setScreen(parent);}
}
