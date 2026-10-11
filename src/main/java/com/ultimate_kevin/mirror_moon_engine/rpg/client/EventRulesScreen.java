package com.ultimate_kevin.mirror_moon_engine.rpg.client;

import com.ultimate_kevin.mirror_moon_engine.rpg.model.*;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import java.util.*;
import java.util.function.*;
import static com.ultimate_kevin.mirror_moon_engine.rpg.client.WorkshopTheme.*;
import static com.ultimate_kevin.mirror_moon_engine.rpg.model.SkillDefinition.*;

/** Every event has its own target query and AND predicates; no script is required. */
public final class EventRulesScreen extends WorkshopScreen {
    private final Screen parent;private final SkillDefinition copy;private final int index;private final Consumer<Effect> apply;
    private final Map<String,String> errors=new LinkedHashMap<>();private final List<Caption> captions=new ArrayList<>();
    private record Caption(String text,int x,int y){}
    public EventRulesScreen(Screen parent,SkillDefinition skill,int index,Consumer<Effect> apply){super("事件目标与条件");this.parent=parent;copy=SkillCodec.GSON.fromJson(SkillCodec.encode(skill),SkillDefinition.class);this.index=index;this.apply=apply;}
    @Override protected void init(){super.init();captions.clear();errors.clear();var fx=copy.effects.get(index);var t=fx.selection;var c=fx.condition;
        addRenderableWidget(button(796,25,80,26,"返回",false,this::onClose));addRenderableWidget(button(888,25,80,26,"应用规则",true,()->{var validation=SkillCodec.validate(copy);if(!errors.isEmpty()||!validation.isEmpty()){RpgClient.notify(errors.isEmpty()?validation.get(0):errors.values().iterator().next(),false);return;}apply.accept(copy.effects.get(index));onClose();}));
        choose(48,118,262,"目标策略",t.policy,TargetPolicy.values(),v->t.policy=v);choose(48,158,262,"范围形状",t.shape,Shape.values(),v->t.shape=v);
        number(48,208,124,"选择距离 / 格",t.range,v->t.range=v);number(186,208,124,"范围半径 / 格",t.radius,v->t.radius=v);
        number(48,270,124,"扇形角度",t.angle,v->t.angle=v);number(186,270,124,"目标数量上限",t.maxTargets,v->t.maxTargets=(int)v);
        number(48,327,262,"范围旋转 / 度",t.angleOffset,v->t.angleOffset=v);
        addRenderableWidget(button(48,389,262,26,"排除原命中目标 · "+(t.excludePrimary?"开":"关"),t.excludePrimary,()->{t.excludePrimary=!t.excludePrimary;rebuildWidgets();}));
        choose(356,118,266,"判断对象",c.subject,ConditionSubject.values(),v->c.subject=v);
        number(356,177,126,"生命至少 / %",c.healthMin*100,v->c.healthMin=v/100);number(496,177,126,"生命至多 / %",c.healthMax*100,v->c.healthMax=v/100);
        number(356,242,266,"触发几率 / %",c.chance*100,v->c.chance=v/100);
        string(356,303,266,"需要实体标签（可留空）",c.entityTag,64,v->c.entityTag=v);string(356,365,266,"互斥分支组（可留空）",c.branch,32,v->c.branch=v);
        string(668,118,284,"需要状态（可留空）",c.requiresBuff,64,v->c.requiresBuff=v);string(668,181,284,"禁止状态（可留空）",c.forbidsBuff,64,v->c.forbidsBuff=v);
        string(668,245,134,"资源标识（可留空）",c.resource,32,v->c.resource=v);number(816,245,136,"资源至少",c.resourceMin,v->c.resourceMin=v);
        number(668,310,134,"距离至少 / 格",c.distanceMin,v->c.distanceMin=v);number(816,310,136,"距离至多 / 格",c.distanceMax,v->c.distanceMax=v);
        addRenderableWidget(button(356,493,266,26,"组合条件 · 全部 / 任一 / 层数",true,()->minecraft.setScreen(new RequirementsScreen(this,"事件组合条件",c.requirements,true,value->c.requirements=value))));
    }
    private void string(int x,int y,int w,String label,String value,int max,Consumer<String> setter){captions.add(new Caption(label,x,y));var f=edit(font,x,y+18,w,26,label);f.setMaxLength(max);f.setValue(value);f.moveCursorToStart();f.setResponder(setter);addRenderableWidget(f);}
    private void number(int x,int y,int w,String label,double value,DoubleConsumer setter){string(x,y,w,label,String.format(Locale.ROOT,"%.2f",value),12,s->{try{double n=Double.parseDouble(s);if(!Double.isFinite(n))throw new NumberFormatException();setter.accept(n);errors.remove(label);}catch(Exception e){errors.put(label,label+"：请输入有效数字");}});}
    private <E extends Enum<E>>void choose(int x,int y,int w,String label,E value,E[] values,Consumer<E> setter){addRenderableWidget(button(x,y,w,28,label+" · "+SkillEditorScreen.label(value),false,()->minecraft.setScreen(new EffectPalette<>(this,values,setter))));}
    @Override protected void canvas(GuiGraphics g,int mx,int my,float dt){title(g,"事件 #"+(index+1)+" · 目标与条件",30,28);text(g,"选择目标 → 判断条件 → 执行效果与动作",310,34,MUTED);divider(g,24,63,952);
        panel(g,30,82,298,450);panel(g,340,82,298,450);panel(g,650,82,320,450);text(g,"作用对象",48,96,JADE);text(g,"触发门槛",356,96,JADE);text(g,"状态与资源",668,96,JADE);
        for(var caption:captions)text(g,caption.text,caption.x,caption.y,MUTED);
        text(g,"继承：沿用招式或命中事件的目标。",48,438,MUTED);text(g,"旋转独立于扇形开口和角色面向。",48,463,MUTED);text(g,"骨骼范围：随自身人物动作移动。",48,490,MUTED);
        text(g,"所有条件都满足时，才执行这个事件。",356,431,MUTED);text(g,"同组只选择一个分支；留空可独立执行。",356,454,MUTED);text(g,"随机几率由服务器判断。",356,480,MUTED);
        text(g,"状态填写事件的关联标识，例如 burn。",668,395,MUTED);text(g,"资源可选 mana、energy 等服务器资源。",668,418,MUTED);text(g,"距离相对于施法者，单位为格。",668,440,MUTED);text(g,"标签可由命中指令添加，供后续判断。",668,470,MUTED);
        text(g,errors.isEmpty()?"规则、条件、动作与独立表现都保存在同一个技能包中。":errors.values().iterator().next(),30,569,errors.isEmpty()?MUTED:RED);
    }
    @Override public void onClose(){minecraft.setScreen(parent);}
}
