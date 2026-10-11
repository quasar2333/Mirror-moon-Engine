package com.ultimate_kevin.mirror_moon_engine.rpg.client;

import com.ultimate_kevin.mirror_moon_engine.rpg.model.*;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import java.util.*;
import java.util.function.*;
import static com.ultimate_kevin.mirror_moon_engine.rpg.client.WorkshopTheme.*;

public final class GrowthEditorScreen extends WorkshopScreen {
    private final Screen parent;private final SkillGrowth draft;private final Consumer<SkillGrowth> apply;
    private final List<String> errors=new ArrayList<>();private final List<Caption> captions=new ArrayList<>();
    private record Caption(String label,int x,int y){}
    public GrowthEditorScreen(Screen parent,SkillGrowth growth,Consumer<SkillGrowth> apply){super("招式学习与成长");this.parent=parent;this.apply=apply;draft=SkillCodec.GSON.fromJson(SkillCodec.GSON.toJson(growth),SkillGrowth.class);}
    @Override protected void init(){super.init();captions.clear();errors.clear();addRenderableWidget(button(790,25,82,26,"取消",false,this::onClose));addRenderableWidget(button(884,25,82,26,"应用成长",true,()->{var check=draft.validate();if(!errors.isEmpty()||!check.isEmpty()){RpgClient.notify(errors.isEmpty()?check.get(0):errors.get(0),false);return;}apply.accept(draft);onClose();}));
        addRenderableWidget(button(46,120,270,28,draft.initiallyLearned?"初始已学会 · 开":"需要玩家学习 · 开",true,()->{draft.initiallyLearned=!draft.initiallyLearned;rebuildWidgets();}));
        number(46,174,126,"最高重数",draft.maxRank,v->draft.maxRank=(int)v);number(188,174,128,"学习等级",draft.minimumLevel,v->draft.minimumLevel=(int)v);
        number(46,235,126,"每重等级提高",draft.levelPerRank,v->draft.levelPerRank=(int)v);number(188,235,128,"每重熟练度",draft.masteryPerRank,v->draft.masteryPerRank=(int)v);
        number(46,296,126,"每次施放熟练度",draft.masteryPerCast,v->draft.masteryPerCast=(int)v);number(188,296,128,"学习修为消耗",draft.learnCost,v->draft.learnCost=(long)v);
        number(46,357,270,"升重修为消耗",draft.rankCost,v->draft.rankCost=(long)v);
        addRenderableWidget(button(46,426,270,31,"编辑学习 / 解锁条件",true,()->minecraft.setScreen(new RequirementsScreen(this,"学习与解锁条件",draft.unlock,true,value->draft.unlock=value))));
        number(362,123,268,"每重伤害提高 / %",draft.damagePerRank*100,v->draft.damagePerRank=v/100);number(362,194,268,"每重治疗提高 / %",draft.healingPerRank*100,v->draft.healingPerRank=v/100);number(362,265,268,"每重调息缩短 / %",draft.cooldownReductionPerRank*100,v->draft.cooldownReductionPerRank=v/100);
        string(678,123,270,"互斥奇穴组（空表示普通招式）",draft.talentGroup,48,v->draft.talentGroup=v);string(678,194,270,"奇穴组显示名称",draft.talentLabel,48,v->draft.talentLabel=v);number(678,255,270,"奇穴所在层级",draft.talentTier,v->draft.talentTier=(int)v);
    }
    private void string(int x,int y,int w,String label,String value,int max,Consumer<String> setter){captions.add(new Caption(label,x,y));var box=edit(font,x,y+18,w,28,label);box.setMaxLength(max);box.setValue(value);box.setResponder(setter);addRenderableWidget(box);}
    private void number(int x,int y,int w,String label,double value,DoubleConsumer setter){string(x,y,w,label,String.format(Locale.ROOT,value==Math.rint(value)?"%.0f":"%.2f",value),12,s->{try{double n=Double.parseDouble(s);if(!Double.isFinite(n)||!label.contains("%")&&n!=Math.rint(n))throw new NumberFormatException();setter.accept(n);errors.remove(label);}catch(Exception ex){if(!errors.contains(label))errors.add(label);}});}
    @Override protected void canvas(GuiGraphics g,int mx,int my,float dt){title(g,"招式学习与成长",30,28);text(g,"学习门槛 → 修炼重数 → 奇穴选择",282,34,MUTED);divider(g,24,63,952);panel(g,28,81,305,448);panel(g,344,81,306,448);panel(g,663,81,305,448);text(g,"习得与精进",46,99,JADE);text(g,"每重增益",362,99,JADE);text(g,"奇穴方案",678,99,JADE);
        for(var c:captions)text(g,c.label,c.x,c.y,MUTED);text(g,"成功施放会积累熟练度。",46,480,MUTED);text(g,"前置招式、任务标签和状态都可作为门槛。",362,366,MUTED);text(g,"重数增益由服务器结算。",362,397,MUTED);text(g,"伤害、治疗与冷却分别调整。",362,427,MUTED);text(g,"同组同层只能启用一个。",678,332,JADE);text(g,"玩家在武学 → 奇穴中学习与切换。",678,363,MUTED);text(g,"同一套路可按层级设置多个选择。",678,395,MUTED);
        text(g,"现有招式默认已学会、最高一重，保留原有使用方式。",30,566,MUTED);
    }
    @Override public void onClose(){minecraft.setScreen(parent);}
}
