package com.ultimate_kevin.mirror_moon_engine.rpg.client;

import com.ultimate_kevin.mirror_moon_engine.rpg.model.*;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import java.util.*;
import java.util.function.*;
import static com.ultimate_kevin.mirror_moon_engine.rpg.client.WorkshopTheme.*;

/** Conditions are authored as named predicates with explicit all/any groups. */
public final class RequirementsScreen extends WorkshopScreen {
    private final Screen parent;private final Consumer<SkillRequirements> apply;private final String purpose;private final boolean consume;
    private final SkillRequirements draft;private int group,page;private final Map<String,String> errors=new LinkedHashMap<>();
    public RequirementsScreen(Screen parent,String purpose,SkillRequirements value,boolean consume,Consumer<SkillRequirements> apply){super(purpose);this.parent=parent;this.purpose=purpose;this.consume=consume;this.apply=apply;draft=SkillCodec.GSON.fromJson(SkillCodec.GSON.toJson(value),SkillRequirements.class);}
    @Override protected void init(){super.init();errors.clear();
        addRenderableWidget(button(793,25,80,26,"取消",false,this::onClose));addRenderableWidget(button(886,25,80,26,"应用条件",true,()->{var validation=draft.validate("");if(!errors.isEmpty()||!validation.isEmpty()){RpgClient.notify(errors.isEmpty()?validation.get(0):errors.values().iterator().next(),false);return;}apply.accept(draft);onClose();}));
        for(int i=0;i<draft.groups.size();i++){int n=i;addRenderableWidget(button(34+i*82,93,76,24,"条件组 "+(i+1),group==i,()->{group=n;page=0;rebuildWidgets();}));}
        addRenderableWidget(button(814,91,150,26,"+ 添加条件组",false,()->{if(draft.groups.size()>=8)return;var next=new SkillRequirements.Group();var predicate=new SkillRequirements.Predicate();predicate.kind=SkillRequirements.Kind.LEVEL;predicate.key="";next.predicates.add(predicate);draft.groups.add(next);group=draft.groups.size()-1;page=0;rebuildWidgets();}));
        addRenderableWidget(button(602,132,200,25,"+ 骑乘状态",false,()->{if(draft.groups.stream().mapToInt(g->g.predicates.size()).sum()>=32)return;if(draft.groups.isEmpty())draft.groups.add(new SkillRequirements.Group());group=Math.min(group,draft.groups.size()-1);var g=draft.groups.get(group);var p=new SkillRequirements.Predicate();p.key=SkillDefinition.RIDING_BUFF;p.minimum=1;p.maximum=32;p.consume=false;g.predicates.add(p);page=(g.predicates.size()-1)/5;rebuildWidgets();}));
        if(draft.groups.isEmpty())return;group=Math.min(group,draft.groups.size()-1);var current=draft.groups.get(group);
        addRenderableWidget(button(34,132,214,25,current.match==SkillRequirements.Match.ALL?"组内关系 · 全部满足（AND）":"组内关系 · 任一满足（OR）",true,()->{current.match=current.match==SkillRequirements.Match.ALL?SkillRequirements.Match.ANY:SkillRequirements.Match.ALL;rebuildWidgets();}));
        addRenderableWidget(button(258,132,118,25,"移除此条件组",false,()->{draft.groups.remove(group);group=Math.max(0,group-1);page=0;rebuildWidgets();}));
        addRenderableWidget(button(831,132,132,25,"+ 添加条件",false,()->{if(draft.groups.stream().mapToInt(g->g.predicates.size()).sum()>=32)return;var p=new SkillRequirements.Predicate();p.key="ready";current.predicates.add(p);page=(current.predicates.size()-1)/5;rebuildWidgets();}));
        int start=page*5;for(int i=start;i<Math.min(start+5,current.predicates.size());i++){var p=current.predicates.get(i);int index=i,y=204+(i-start)*56;
            addRenderableWidget(button(36,y,122,28,SkillRequirements.kindName(p.kind),false,()->minecraft.setScreen(new EffectPalette<>(this,SkillRequirements.Kind.values(),kind->{p.kind=kind;if(Set.of(SkillRequirements.Kind.LEVEL,SkillRequirements.Kind.HEALTH,SkillRequirements.Kind.DISTANCE).contains(kind))p.key="";else if(p.key.isEmpty())p.key=kind==SkillRequirements.Kind.RESOURCE?"mana":kind==SkillRequirements.Kind.HELD_ITEM?"minecraft:iron_sword":"ready";p.consume=false;}))));
            input(168,y,260,p.key,96,"关联标识 "+index,v->p.key=v);numeric(440,y,80,p.minimum,"下限 "+index,v->p.minimum=v);numeric(533,y,80,p.maximum,"上限 "+index,v->p.maximum=v);
            addRenderableWidget(button(625,y,88,28,p.negate?"判断 · 不满足":"判断 · 满足",p.negate,()->{p.negate=!p.negate;p.consume=false;rebuildWidgets();}));
            if(consume&&p.kind==SkillRequirements.Kind.BUFF&&!p.negate&&!SkillDefinition.RIDING_BUFF.equals(p.key))addRenderableWidget(button(724,y,112,28,p.consume?"消耗所需层数":"保留状态",p.consume,()->{p.consume=!p.consume;rebuildWidgets();}));
            addRenderableWidget(button(850,y,110,28,"删除条件",false,()->{current.predicates.remove(index);if(current.predicates.isEmpty())draft.groups.remove(current);page=0;rebuildWidgets();}));
        }
        addRenderableWidget(button(814,498,66,25,"上一页",false,()->{page=Math.max(0,page-1);rebuildWidgets();}));addRenderableWidget(button(891,498,72,25,"下一页",false,()->{page=Math.min(Math.max(0,(current.predicates.size()-1)/5),page+1);rebuildWidgets();}));
    }
    private void input(int x,int y,int w,String text,int max,String label,Consumer<String> setter){var field=edit(font,x,y,w,28,label);field.setMaxLength(max);field.setValue(text);field.setResponder(setter);addRenderableWidget(field);}
    private void numeric(int x,int y,int w,double value,String label,DoubleConsumer setter){input(x,y,w,value==Math.rint(value)?Long.toString((long)value):Double.toString(value),12,label,s->{try{double n=Double.parseDouble(s);if(!Double.isFinite(n))throw new NumberFormatException();setter.accept(n);errors.remove(label);}catch(Exception ex){errors.put(label,"请输入有效数值");}});}
    @Override protected void canvas(GuiGraphics g,int mx,int my,float dt){title(g,purpose,30,28);text(g,"组合条件 · 无需脚本",287,34,MUTED);divider(g,24,63,952);panel(g,24,78,952,465);
        text(g,"各条件组之间全部满足；组内可以选择全部满足或任一满足。",35,168,JADE);
        String[] labels={"判断项","关联状态 / 资源 / 技能 / 物品","至少","至多","逻辑","成功后"};int[] xs={37,169,440,533,625,724};for(int i=0;i<labels.length;i++)text(g,labels[i],xs[i],187,MUTED);
        if(draft.groups.isEmpty()){title(g,"没有额外条件",383,263);text(g,"点击右上角添加条件组，再逐项设置。",335,299,MUTED);}
        else{var current=draft.groups.get(Math.min(group,draft.groups.size()-1));text(g,"第 "+(page+1)+" 页 · "+current.predicates.size()+" 项条件",35,505,MUTED);}
        text(g,"生命使用 0–100；状态使用层数；物品使用 minecraft:iron_sword 等注册名。",30,560,MUTED);
        text(g,errors.isEmpty()?"空条件表示允许；失败时不会消耗资源、状态或充能。":errors.values().iterator().next(),30,578,errors.isEmpty()?JADE:RED);
    }
    @Override public void onClose(){minecraft.setScreen(parent);}
}
