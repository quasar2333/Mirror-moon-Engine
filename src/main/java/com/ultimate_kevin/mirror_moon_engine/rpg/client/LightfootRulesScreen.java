package com.ultimate_kevin.mirror_moon_engine.rpg.client;

import com.ultimate_kevin.mirror_moon_engine.rpg.model.*;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import java.util.*;
import java.util.function.*;
import static com.ultimate_kevin.mirror_moon_engine.rpg.client.WorkshopTheme.*;

/** Input routes bind ordinary authored skills; visiting their editor preserves the rule draft. */
public final class LightfootRulesScreen extends WorkshopScreen {
    private final Screen parent;private final LightfootRules copy;private final RpgRules rules;private final Consumer<LightfootRules> apply;
    private int stage,branch,tab;private final Map<String,String> errors=new LinkedHashMap<>();
    public LightfootRulesScreen(Screen parent,RpgRules rules,Consumer<LightfootRules> apply){super("大轻功配置");this.parent=parent;this.rules=rules;this.copy=SkillCodec.GSON.fromJson(SkillCodec.GSON.toJson(rules.lightfoot),LightfootRules.class);this.apply=apply;}
    private SkillDefinition skill(String id){var s=RpgClient.LIBRARY.get(id);return s!=null?s:WorkshopFiles.examples().stream().filter(e->e.id.equals(id)).findFirst().orElse(null);}
    private String name(String id){if(id.isEmpty())return "未绑定";var s=skill(id);return s==null?"需要发布此招式":s.name;}
    private void pick(String id,Consumer<String> setter){minecraft.setScreen(new SkillChoiceScreen(this,id,setter));}
    private void editSkill(String id,int section){var s=skill(id);if(s==null){RpgClient.notify("先选择已发布的招式，或在技能工坊新建招式",false);return;}minecraft.setScreen(new SkillEditorScreen(this,s,section));}
    private void editors(int x,int y,String id){addRenderableWidget(button(x,y,126,28,"路径与事件",false,()->editSkill(id,2)));addRenderableWidget(button(x+140,y,126,28,"特效",false,()->editSkill(id,3)));addRenderableWidget(button(x+280,y,126,28,"人物动作",false,()->editSkill(id,4)));}
    @Override protected void init(){super.init();stage=Math.max(0,Math.min(stage,copy.stages.size()-1));branch=Math.max(0,Math.min(branch,copy.branches.size()-1));
        addRenderableWidget(button(794,25,80,26,"返回",false,this::onClose));addRenderableWidget(button(888,25,82,26,"应用配置",true,()->{try{if(!errors.isEmpty())throw new IllegalArgumentException(errors.values().iterator().next());copy.validate(rules.resources);apply.accept(copy);onClose();}catch(Exception e){RpgClient.notify(e.getMessage(),false);}}));
        addRenderableWidget(button(510,73,220,28,"启动与连段",tab==0,()->{tab=0;rebuildWidgets();}));addRenderableWidget(button(746,73,224,28,"按键分支 · "+copy.branches.size(),tab==1,()->{tab=1;rebuildWidgets();}));
        if(tab==0)stages();else branches();
    }
    private void stages(){
        addRenderableWidget(button(48,145,396,30,"大轻功 · "+(copy.enabled?"开启":"关闭"),copy.enabled,()->{copy.enabled=!copy.enabled;rebuildWidgets();}));
        addRenderableWidget(button(48,183,396,28,"步行气力 · "+resourceName(copy.resource),false,()->{copy.resource=nextResource(copy.resource,copy.mountedResource);rebuildWidgets();}));
        addRenderableWidget(button(48,221,396,28,"坐骑气力 · "+resourceName(copy.mountedResource),false,()->{copy.mountedResource=nextResource(copy.mountedResource,copy.resource);rebuildWidgets();}));
        addRenderableWidget(button(48,259,396,28,"步行疾跑 · "+name(copy.sprint),false,()->pick(copy.sprint,v->copy.sprint=v)));
        addRenderableWidget(button(48,297,396,28,"坐骑疾跑 · "+name(copy.mountedSprint),false,()->pick(copy.mountedSprint,v->copy.mountedSprint=v)));
        addRenderableWidget(button(48,335,396,28,"气力恢复 · "+(copy.regenerateOnlyIdle?"各自轻功结束后":"始终恢复"),false,()->{copy.regenerateOnlyIdle=!copy.regenerateOnlyIdle;rebuildWidgets();}));
        addRenderableWidget(button(48,373,396,28,"双击前进间隔 · "+copy.doubleTapTicks/20.0+" 秒",false,()->{copy.doubleTapTicks=copy.doubleTapTicks>=20?3:copy.doubleTapTicks+1;rebuildWidgets();}));
        addRenderableWidget(button(48,411,396,28,"持续滑翔 · "+(copy.autoGlide?"开启":"关闭"),copy.autoGlide,()->{copy.autoGlide=!copy.autoGlide;rebuildWidgets();}));
        addRenderableWidget(button(534,145,82,30,"上一段",false,()->{stage=Math.floorMod(stage-1,copy.stages.size());rebuildWidgets();}));addRenderableWidget(button(628,145,212,30,"第 "+(stage+1)+" / "+copy.stages.size()+" 段",true,()->{}));addRenderableWidget(button(852,145,90,30,"下一段",false,()->{stage=(stage+1)%copy.stages.size();rebuildWidgets();}));
        addRenderableWidget(button(534,190,408,32,"步行 · "+name(copy.stages.get(stage)),false,()->pick(copy.stages.get(stage),v->copy.stages.set(stage,v))));editors(534,232,copy.stages.get(stage));
        addRenderableWidget(button(534,276,408,32,"坐骑 · "+name(copy.mountedStages.get(stage)),false,()->pick(copy.mountedStages.get(stage),v->copy.mountedStages.set(stage,v))));editors(534,318,copy.mountedStages.get(stage));
        var add=button(534,365,194,28,"增加一段",false,()->{copy.stages.add("");copy.mountedStages.add("");stage=copy.stages.size()-1;rebuildWidgets();});add.active=copy.stages.size()<LightfootRules.MAX_STAGES;addRenderableWidget(add);
        var remove=button(748,365,194,28,"移除此段",false,()->{copy.stages.remove(stage);copy.mountedStages.remove(stage);rebuildWidgets();});remove.active=copy.stages.size()>1;addRenderableWidget(remove);
        addRenderableWidget(button(534,413,194,30,"步行滑翔 · "+name(copy.glide),false,()->pick(copy.glide,v->copy.glide=v)));addRenderableWidget(button(748,413,194,30,"坐骑滑翔 · "+name(copy.mountedGlide),false,()->pick(copy.mountedGlide,v->copy.mountedGlide=v)));
        addRenderableWidget(button(534,452,194,28,"编辑步行滑翔",false,()->editSkill(copy.glide,2)));addRenderableWidget(button(748,452,194,28,"编辑坐骑滑翔",false,()->editSkill(copy.mountedGlide,2)));
    }
    private String resourceName(String key){return rules.resources.containsKey(key)?rules.resources.get(key).name():"请选择";}
    private String nextResource(String current,String other){var keys=rules.resources.keySet().stream().filter(k->!k.equals(other)).toList();return keys.isEmpty()?current:keys.get(Math.floorMod(keys.indexOf(current)+1,keys.size()));}
    private void branches(){
        var add=button(48,475,188,28,"添加分支",true,()->{copy.branches.add(new LightfootRules.Branch());branch=copy.branches.size()-1;rebuildWidgets();});add.active=copy.branches.size()<LightfootRules.MAX_BRANCHES;addRenderableWidget(add);
        if(copy.branches.isEmpty())return;var b=copy.branches.get(branch);
        addRenderableWidget(button(48,145,80,30,"上一个",false,()->{branch=Math.floorMod(branch-1,copy.branches.size());rebuildWidgets();}));addRenderableWidget(button(140,145,212,30,"第 "+(branch+1)+" / "+copy.branches.size()+" 个分支",true,()->{}));addRenderableWidget(button(364,145,80,30,"下一个",false,()->{branch=(branch+1)%copy.branches.size();rebuildWidgets();}));
        var name=edit(font,48,211,396,29,"分支名称");name.setMaxLength(32);name.setValue(b.name);name.setResponder(v->b.name=v);addRenderableWidget(name);
        addRenderableWidget(button(48,254,396,30,"按键 · "+(b.input==LightfootRules.Input.SHIFT?"Shift":"双击 W"),true,()->{b.input=LightfootRules.Input.values()[(b.input.ordinal()+1)%2];rebuildWidgets();}));
        addRenderableWidget(button(48,298,396,30,"触发位置 · "+switch(b.ground){case AIRBORNE->"空中";case GROUNDED->"地面";case ANY->"空中与地面";},false,()->{b.ground=LightfootRules.Ground.values()[(b.ground.ordinal()+1)%3];rebuildWidgets();}));
        integer(48,361,188,"起始段数（0 启动时）",b.fromStage,v->b.fromStage=v);integer(256,361,188,"结束段数（0 不限）",b.toStage,v->b.toStage=v);
        addRenderableWidget(button(48,424,188,29,"启用 · "+(b.enabled?"是":"否"),b.enabled,()->{b.enabled=!b.enabled;rebuildWidgets();}));addRenderableWidget(button(256,424,188,29,"占用下一段 · "+(b.consumeStage?"是":"否"),false,()->{b.consumeStage=!b.consumeStage;rebuildWidgets();}));
        addRenderableWidget(button(256,475,188,28,"移除此分支",false,()->{copy.branches.remove(branch);errors.clear();rebuildWidgets();}));
        var up=button(48,513,188,24,"优先级上移",false,()->{Collections.swap(copy.branches,branch,branch-1);branch--;rebuildWidgets();});up.active=branch>0;addRenderableWidget(up);var down=button(256,513,188,24,"优先级下移",false,()->{Collections.swap(copy.branches,branch,branch+1);branch++;rebuildWidgets();});down.active=branch+1<copy.branches.size();addRenderableWidget(down);
        addRenderableWidget(button(534,155,408,34,"步行分支 · "+name(b.skill),false,()->pick(b.skill,v->b.skill=v)));editors(534,201,b.skill);
        addRenderableWidget(button(534,257,408,34,"坐骑分支 · "+name(b.mountedSkill),false,()->pick(b.mountedSkill,v->b.mountedSkill=v)));editors(534,303,b.mountedSkill);
    }
    private void integer(int x,int y,int w,String label,int value,IntConsumer setter){var field=edit(font,x,y,w,29,label);field.setMaxLength(3);field.setValue(Integer.toString(value));field.setResponder(v->{try{setter.accept(Integer.parseInt(v));errors.remove(label);}catch(Exception e){errors.put(label,label+"：请输入整数");}});addRenderableWidget(field);}
    @Override protected void canvas(GuiGraphics g,int mx,int my,float dt){title(g,"大轻功配置",30,28);text(g,"编排连段与分支，直接编辑每个招式",268,34,MUTED);divider(g,24,64,952);panel(g,30,113,434,430);panel(g,510,113,460,430);
        if(tab==0){text(g,"启动与气力",48,124,JADE);text(g,"空格连段 · 1–32 段",534,124,JADE);text(g,"双击 W 并保持 → 疾跑，空格 → 下一段",48,466,TEXT);text(g,"保持 W → 连段结束后滑翔，松开结束",48,489,TEXT);text(g,"落地后重新从第一段开始",48,512,MUTED);paragraph(g,"修改路径、特效或动作后，在技能工坊点「发布」，返回这里继续编排。",534,496,408);}
        else {text(g,"按键与条件",48,124,JADE);text(g,"分支招式",534,124,JADE);if(!copy.branches.isEmpty()){text(g,"分支名称",48,192,MUTED);text(g,"起始段数（0 启动时）",48,342,MUTED);text(g,"结束段数（0 不限）",256,342,MUTED);}else paragraph(g,"添加 Shift 或双击 W 分支，然后选择自己制作的招式。",48,202,388);
            paragraph(g,"段数表示已经施展的空格起跳次数。例：起始 1、结束 2，只在第一和第二段时生效。",534,365,408);paragraph(g,"同一按键按优先级选择第一个符合条件且已绑定的分支。分支沿用招式自己的调息、消耗、轨迹与动画。",534,432,408);paragraph(g,"Shift 有分支时施展分支，没有分支时仍可正常潜行或下马。",534,498,408);
        }
        text(g,errors.isEmpty()?"应用配置 → 返回能量与轻功页 → 发布规则。编辑与发布权限沿用服务器设置。":errors.values().iterator().next(),30,568,errors.isEmpty()?MUTED:RED);
    }
    private static void paragraph(GuiGraphics g,String value,int x,int y,int w){int row=0;for(var line:UiFonts.get().split(net.minecraft.network.chat.Component.literal(value),w))g.drawString(UiFonts.get(),line,x,y+row++*17,MUTED,false);}
    @Override public void onClose(){minecraft.setScreen(parent);}
}
