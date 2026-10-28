package com.ultimate_kevin.mirror_moon_engine.rpg.client;

import com.ultimate_kevin.mirror_moon_engine.rpg.model.*;
import com.ultimate_kevin.mirror_moon_engine.rpg.network.RpgNetwork;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.ConfirmScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.network.chat.Component;
import org.lwjgl.glfw.GLFW;
import java.util.*;
import java.util.function.*;
import static com.ultimate_kevin.mirror_moon_engine.rpg.client.WorkshopTheme.*;
import static com.ultimate_kevin.mirror_moon_engine.rpg.model.SkillDefinition.*;

/** One authoring document: library, live preview, time tracks and contextual inspector. */
public final class SkillEditorScreen extends Screen {
    private SkillDefinition draft;
    private final Screen returnTo;
    private String savedJson="",filter="";
    private final List<SkillDefinition> items=new ArrayList<>();
    private final Deque<String> undo=new ArrayDeque<>(),redo=new ArrayDeque<>();
    private final List<Label> labels=new ArrayList<>();
    private boolean eventCards=true;private int effectPage;
    private String category="全部";
    private int tab,libraryPage,selectedEffect,librarySource,equipSlot;
    private float uiScale,offsetX,offsetY,playhead;
    private boolean playing=true,draggingTimeline,previewCritical;
    private int pendingTrial=-1;private long trialStarted,trialState;
    private long lastNanos=System.nanoTime(),lastCheckpoint;
    private String inlineError="";
    private final Map<String,String> fieldErrors=new LinkedHashMap<>();
    private int baseRevision;
    private String sourceId,pendingPublishId,pendingPublishJson;
    private String pendingDeleteId,pendingDeleteJson;
    private long deleteStarted,libraryChanges;
    private Button deleteButton;
    private int pendingRevision;
    private int importMode;
    private float previewYaw=25,previewZoom=60;
    private boolean draggingPreview;
    private record Label(String text,int x,int y) {}

    public SkillEditorScreen(){this(null);}
    public SkillEditorScreen(SkillDefinition initial) {
        this(null,initial,0);
    }
    public SkillEditorScreen(Screen parent,SkillDefinition initial,int section) {
        super(Component.literal("镜月 · 技能工坊"));
        returnTo=parent;tab=section;
        reloadItems();
        draft=initial!=null?SkillCodec.copy(initial):items.isEmpty()?new SkillDefinition():SkillCodec.copy(items.get(0));
        savedJson=SkillCodec.encode(draft);sourceId=draft.id;baseRevision=RpgClient.REVISIONS.getOrDefault(draft.id,0);
        libraryChanges=RpgClient.libraryChanges;
        if(section==2)for(int i=0;i<draft.effects.size();i++)if(draft.effects.get(i).type==EffectType.DASH){selectedEffect=i;break;}
    }
    private void reloadItems() {
        items.clear();
        if(librarySource==2)items.addAll(WorkshopFiles.drafts());
        else if(librarySource==1)items.addAll(RpgClient.LIBRARY.values());
        else items.addAll(WorkshopFiles.examples());
    }
    private List<SkillDefinition> filtered() {return items.stream().filter(s->(category.equals("全部")||s.category.equals(category))&&(s.name.contains(filter)||s.id.contains(filter)||s.category.contains(filter)||s.description.contains(filter))).toList();}
    @Override protected void init() {
        font=UiFonts.authoring();
        uiScale=Math.min(width/940f,height/560f);offsetX=(width-940*uiScale)/2;offsetY=(height-560*uiScale)/2;
        labels.clear();
        fieldErrors.clear();inlineError="";
        addRenderableWidget(button(538,20,80,25,"数值规则",false,()->minecraft.setScreen(new RulesScreen(this))));
        addRenderableWidget(button(442,20,88,25,"能量与轻功",false,()->minecraft.setScreen(new RulesScreen(this,1))));
        addRenderableWidget(button(626,20,66,25,"撤销",false,this::undo));
        addRenderableWidget(button(698,20,66,25,"重做",false,this::redo));
        addRenderableWidget(button(772,20,68,25,"保存草稿",false,this::save));
        addRenderableWidget(button(848,20,68,25,"发布",true,this::publish));
        addRenderableWidget(button(26,66,52,21,"招式库",librarySource==0,()->{librarySource=0;libraryPage=0;reloadItems();rebuildWidgets();}));
        addRenderableWidget(button(80,66,52,21,"服务器",librarySource==1,()->{librarySource=1;libraryPage=0;reloadItems();rebuildWidgets();}));
        addRenderableWidget(button(134,66,52,21,"草稿",librarySource==2,()->{librarySource=2;libraryPage=0;reloadItems();rebuildWidgets();}));
        var search=edit(font,30,95,152,23,"搜索招式");search.setHint(Component.literal("搜索招式 / 分类"));search.setValue(filter);
        search.setResponder(v->{filter=v;libraryPage=0;});addRenderableWidget(search);
        addRenderableWidget(button(28,473,74,22,"新建招式",false,()->changeDocument(new SkillDefinition())));
        addRenderableWidget(button(108,473,74,22,"复制当前",false,()->{var copy=rawCopy();copy.id="mirror_moon_engine:skill_"+Long.toString(System.currentTimeMillis(),36);copy.name+=" · 副本";changeDocument(copy);}));
        deleteButton=button(28,451,154,20,librarySource==1?"删除当前招式":librarySource==2?"删除当前草稿":"招式库 · 只读",false,this::deleteCurrent);
        updateDeleteButton();
        addRenderableWidget(deleteButton);
        addRenderableWidget(button(28,494,35,21,"‹",false,()->libraryPage=Math.max(0,libraryPage-1)));
        addRenderableWidget(button(147,494,35,21,"›",false,()->libraryPage=Math.min(Math.max(0,(filtered().size()-1)/7),libraryPage+1)));
        addRenderableWidget(button(30,124,152,21,"分类 · "+category,false,()->{String[] cats=java.util.stream.Stream.concat(java.util.stream.Stream.of("全部"),items.stream().map(v->v.category).distinct()).toArray(String[]::new);minecraft.setScreen(new WorkshopCategoryScreen(this,Arrays.asList(cats),category,v->{category=v;libraryPage=0;}));}));
        String[] tabs={"招式","施放","事件","外观","动作","成长"};
        for(int i=0;i<6;i++){int t=i;addRenderableWidget(button(666+i*41,96,39,22,tabs[i],tab==i,()->{tab=t;rebuildWidgets();}));}
        addRenderableWidget(button(218,318,48,21,playing?"暂停":"播放",false,()->{playing=!playing;rebuildWidgets();}));
        addRenderableWidget(button(270,318,48,21,"重播",false,()->{playhead=0;playing=true;rebuildWidgets();}));
        addRenderableWidget(button(322,318,48,21,"试放",true,this::tryCast));
        addRenderableWidget(button(450,318,34,21,"会心",previewCritical,()->{previewCritical=!previewCritical;playhead=0;rebuildWidgets();}));
        addRenderableWidget(button(534,365,98,21,"+ 添加效果",false,()->{if(draft.effects.size()>=64)return;checkpoint();var fx=new Effect();fx.at=Math.max(0,Math.min(draft.durationTicks-1,(int)playhead));draft.effects.add(fx);selectedEffect=draft.effects.size()-1;tab=2;rebuildWidgets();}));
        addRenderableWidget(button(512,503,32,16,"‹",false,()->{selectedEffect=Math.floorMod(selectedEffect-1,Math.max(1,draft.effects.size()));tab=2;rebuildWidgets();}));
        addRenderableWidget(button(600,503,32,16,"›",false,()->{selectedEffect=(selectedEffect+1)%Math.max(1,draft.effects.size());tab=2;rebuildWidgets();}));
        addRenderableWidget(button(490,318,54,21,"栏位 "+(equipSlot+1),false,()->{equipSlot=(equipSlot+1)%16;rebuildWidgets();}));
        addRenderableWidget(button(550,318,82,21,"装备招式",true,()->{
            if(!RpgClient.connected()||!RpgClient.LIBRARY.containsKey(draft.id)){RpgClient.notify("先将招式发布到服务器，再装备到技能栏",false);return;}
            RpgNetwork.CHANNEL.sendToServer(new RpgNetwork.Equip(equipSlot,draft.id));RpgClient.notify("已请求装备到技能栏 "+(equipSlot+1),true);
        }));
        addRenderableWidget(button(374,318,72,21,"赋予 NPC",false,()->{
            if(!RpgClient.connected()||!RpgClient.LIBRARY.containsKey(draft.id)){RpgClient.notify("先发布招式，再赋给 NPC",false);return;}
            var target=com.ultimate_kevin.mirror_moon_engine.mod.Mod.lockOnTarget;
            RpgNetwork.CHANNEL.sendToServer(new RpgNetwork.NpcEquip(target==null?-1:target.getId(),draft.id,false));
        }));
        addRenderableWidget(button(425,365,102,21,"从库组合",true,()->minecraft.setScreen(new FormLibraryScreen(this,draft,next->{checkpoint();draft=next;selectedEffect=draft.effects.size()-1;tab=2;effectPage=1;}))));
        addRenderableWidget(button(322,365,96,21,eventCards?"切到时间轨":"切到事件卡",false,()->{eventCards=!eventCards;rebuildWidgets();}));
        if(tab==2){String[] pages={"数值","触发","条件","动作"};for(int i=0;i<pages.length;i++){int page=i;addRenderableWidget(button(670+i*60,492,54,22,pages[i],effectPage==i,()->{effectPage=page;rebuildWidgets();}));}}
        addRenderableWidget(button(550,75,82,20,"三维预演",true,()->minecraft.setScreen(new WorkshopPreviewScreen(this,draft,this::tryCast))));
        addRenderableWidget(button(670,73,114,21,"消耗资源",false,this::castSettings));
        addRenderableWidget(button(792,73,114,21,"获得资源",false,this::resourceEvent));
        buildInspector();
    }
    private void castSettings(){minecraft.setScreen(new CastSettingsScreen(this,draft,value->{checkpoint();draft.groundCast=value.groundCast;draft.mountPolicy=value.mountPolicy;draft.angle=value.angle;draft.angleOffset=value.angleOffset;draft.stationaryGraceTicks=value.stationaryGraceTicks;draft.costs=value.costs;}));}
    private void resourceEvent(){
        selectedEffect=-1;for(int i=0;i<draft.effects.size();i++)if(draft.effects.get(i).type==EffectType.RESOURCE&&draft.effects.get(i).amount>=0){selectedEffect=i;break;}
        if(selectedEffect<0){if(draft.effects.size()>=64){RpgClient.notify("事件已达到 64 个，请先选择或移除一个事件",false);return;}checkpoint();var effect=new Effect();effect.type=EffectType.RESOURCE;effect.recipient=Recipient.CASTER;effect.key=RpgClient.rules.resources.containsKey("mana")?"mana":RpgClient.rules.resources.keySet().stream().findFirst().orElse("mana");effect.amount=10;effect.coefficient=0;effect.canCrit=false;effect.at=Math.max(0,Math.min(draft.durationTicks-1,(int)playhead));draft.effects.add(effect);selectedEffect=draft.effects.size()-1;}
        tab=2;effectPage=0;rebuildWidgets();
    }
    private void tryCast(){
        var published=RpgClient.LIBRARY.get(draft.id);
        if(!RpgClient.connected()||published==null||!SkillCodec.encode(published).equals(SkillCodec.encode(draft))){RpgClient.notify("请先发布当前招式或修改，再进入实战试放",false);return;}
        if(!fieldErrors.isEmpty()){RpgClient.notify(fieldErrors.values().iterator().next(),false);return;}
        try{WorkshopFiles.save(draft);savedJson=SkillCodec.encode(draft);}catch(Exception ex){RpgClient.notify(ex.getMessage(),false);return;}
        pendingTrial=equipSlot;trialStarted=System.nanoTime();trialState=RpgClient.stateReceived;RpgNetwork.CHANNEL.sendToServer(new RpgNetwork.Equip(equipSlot,draft.id));
    }
    private SkillDefinition rawCopy(){return SkillCodec.GSON.fromJson(SkillCodec.encode(draft),SkillDefinition.class);}
    private void checkpoint(){String json=SkillCodec.encode(draft);if(undo.isEmpty()||!undo.peek().equals(json)){undo.push(json);if(undo.size()>64)undo.removeLast();}redo.clear();}
    private void typingCheckpoint(){long now=System.currentTimeMillis();if(now-lastCheckpoint>600)checkpoint();lastCheckpoint=now;}
    private void undo(){if(undo.isEmpty())return;redo.push(SkillCodec.encode(draft));draft=SkillCodec.GSON.fromJson(undo.pop(),SkillDefinition.class);selectedEffect=Math.min(selectedEffect,draft.effects.size()-1);rebuildWidgets();}
    private void redo(){if(redo.isEmpty())return;undo.push(SkillCodec.encode(draft));draft=SkillCodec.GSON.fromJson(redo.pop(),SkillDefinition.class);rebuildWidgets();}
    private void changeDocument(SkillDefinition s){
        Runnable change=()->{draft=SkillCodec.GSON.fromJson(SkillCodec.encode(s),SkillDefinition.class);savedJson=SkillCodec.encode(draft);sourceId=draft.id;baseRevision=RpgClient.REVISIONS.getOrDefault(draft.id,0);undo.clear();redo.clear();playhead=0;selectedEffect=0;rebuildWidgets();};
        if(dirty())minecraft.setScreen(new ConfirmScreen(yes->{minecraft.setScreen(this);if(yes)change.run();},Component.literal("离开当前草稿？"),Component.literal("未保存的修改会被舍弃。取消后可先保存草稿。")));
        else change.run();
    }
    private boolean dirty(){return !fieldErrors.isEmpty()||!SkillCodec.encode(draft).equals(savedJson);}
    private void save(){if(!fieldErrors.isEmpty()){RpgClient.notify(fieldErrors.values().iterator().next(),false);return;}try{var p=WorkshopFiles.save(draft);savedJson=SkillCodec.encode(draft);reloadItems();RpgClient.notify("草稿已保存："+p.getFileName(),true);}catch(Exception ex){RpgClient.notify(ex.getMessage(),false);}}
    private void deleteCurrent(){
        if(librarySource==0||pendingDeleteId!=null||pendingPublishId!=null)return;
        var target=items.stream().filter(s->s.id.equals(sourceId)).findFirst().orElse(null);if(target==null)return;
        boolean server=librarySource==1;int revision=baseRevision;String id=target.id;
        String message=target.name+"\n"+id+"\n"+(server?"服务器和技能栏中的招式会移除，原招式会备份。":"仅删除本地草稿，原文件会备份；服务器招式不受影响。")+(dirty()?"\n当前未保存的修改也会舍弃。":"");
        minecraft.setScreen(new ConfirmScreen(yes->{minecraft.setScreen(this);if(!yes)return;
            if(server){
                if(!RpgClient.connected()||!RpgClient.editable){RpgClient.notify("删除服务器招式需要管理员权限",false);return;}
                pendingDeleteId=id;pendingDeleteJson=SkillCodec.encode(draft);deleteStarted=System.nanoTime();RpgClient.DELETE_ACK.remove(id);
                RpgNetwork.CHANNEL.sendToServer(new RpgNetwork.DeleteSkill(id,revision));rebuildWidgets();
            }else try {WorkshopFiles.deleteDraft(target);afterDelete(id);RpgClient.notify("草稿已删除，原文件已备份",true);}catch(Exception ex){RpgClient.notify(ex.getMessage(),false);}
        },Component.literal(server?"删除服务器招式？":"删除本地草稿？"),Component.literal(message),Component.literal("删除"),Component.literal("取消")));
    }
    private void updateDeleteButton(){if(deleteButton!=null)deleteButton.active=librarySource!=0&&pendingDeleteId==null&&pendingPublishId==null&&items.stream().anyMatch(s->s.id.equals(sourceId))&&(librarySource==2||RpgClient.connected()&&RpgClient.editable);}
    private void afterDelete(String id){
        reloadItems();libraryPage=Math.min(libraryPage,Math.max(0,(filtered().size()-1)/7));
        if(sourceId.equals(id)){
            var list=filtered();draft=SkillCodec.copy(list.isEmpty()?new SkillDefinition():list.get(0));
            sourceId=draft.id;baseRevision=RpgClient.REVISIONS.getOrDefault(sourceId,0);savedJson=SkillCodec.encode(draft);undo.clear();redo.clear();selectedEffect=0;playhead=0;
        }
        rebuildWidgets();
    }
    private void publish(){
        if(!fieldErrors.isEmpty()){RpgClient.notify(fieldErrors.values().iterator().next(),false);return;}
        var errors=SkillCodec.validate(draft);if(!errors.isEmpty()){RpgClient.notify(errors.get(0),false);return;}
        if(!RpgClient.connected()||!RpgClient.editable){RpgClient.notify("草稿可在本地保存；发布需要服务器管理员权限",false);return;}
        try{SkillCodec.copy(draft);}catch(Exception ex){RpgClient.notify(ex.getMessage(),false);return;}
        pendingPublishId=draft.id;pendingRevision=draft.id.equals(sourceId)?baseRevision:0;
        pendingPublishJson=SkillCodec.encode(draft);ClientAssets.publish(pendingPublishJson,pendingRevision,draft.visual.asset);
    }
    private void buildInspector(){
        int x=670,y=139,w=236;
        if(tab==0){
            field(x,y,w,"招式名称",draft.name,64,v->draft.name=v);
            field(x,y+44,w,"唯一标识",draft.id,96,v->draft.id=v);
            field(x,y+88,w,"分类",draft.category,40,v->draft.category=v);
            field(x,y+132,w,"技能说明",draft.description,1200,v->draft.description=v);
            field(x,y+176,w,"需要状态（可留空）",draft.requiresBuff,64,v->draft.requiresBuff=v);
            field(x,y+220,w,"禁止状态（可留空）",draft.forbidsBuff,64,v->draft.forbidsBuff=v);
            addRenderableWidget(button(x,y+266,w,25,"编辑组合释放条件",true,()->minecraft.setScreen(new RequirementsScreen(this,"技能释放条件",draft.castRequirements,true,value->{checkpoint();draft.castRequirements=value;}))));
            addRenderableWidget(button(x,y+268,w,24,"需要骑乘状态",false,()->{checkpoint();draft.requiresBuff=RIDING_BUFF;draft.consumeRequiredBuff=false;rebuildWidgets();}));
            toggle(x,y+299,w,"消耗前置状态",draft.consumeRequiredBuff,v->draft.consumeRequiredBuff=v);
            addRenderableWidget(button(x,y+331,114,24,"导入技能",false,()->{importMode=0;chooseFiles();}));
            addRenderableWidget(button(x+122,y+331,114,24,"导出技能包",false,this::export));
        }else if(tab==1){
            cycle(x,y,114,"施法",draft.castMode,CastMode.values(),v->draft.castMode=v);
            cycle(x+122,y,114,"目标",draft.targetMode,TargetMode.values(),v->draft.targetMode=v);
            cycle(x,y+31,114,"范围",draft.shape,Shape.values(),v->draft.shape=v);
            toggle(x+122,y+31,114,"参与公冷",draft.participatesInGcd&&draft.gcdGroup!=GcdGroup.NONE,v->{draft.participatesInGcd=v;if(draft.gcdGroup==GcdGroup.NONE)draft.gcdGroup=GcdGroup.NORMAL;});
            number(x,y+66,110,"施法距离 / 格",draft.range,v->draft.range=v);
            number(x+126,y+66,110,"作用半径 / 格",draft.radius,v->draft.radius=v);
            number(x,y+109,110,"运功 / 秒",draft.castTicks/20.0,v->draft.castTicks=ticks(v));
            number(x+126,y+109,110,"调息 / 秒",draft.cooldownTicks/20.0,v->draft.cooldownTicks=ticks(v));
            number(x,y+152,110,"动作时长 / 秒",draft.durationTicks/20.0,v->draft.durationTicks=ticks(v));
            var group=button(x+126,y+169,110,23,draft.cooldownGroup()==GcdGroup.NONE?"不参与公冷":draft.cooldownGroup()==GcdGroup.MOVEMENT?"位移公冷组":"攻击公冷组",false,()->{});group.active=false;addRenderableWidget(group);
            number(x,y+195,110,"目标上限",draft.maxTargets,v->draft.maxTargets=(int)v);
            number(x+126,y+195,110,"充能层数",draft.charges,v->draft.charges=(int)v);
            addRenderableWidget(button(x,y+238,w,28,"资源消耗 · 旋转 · 坐骑",true,this::castSettings));
            toggle(x,y+284,114,"可移动",draft.allowMovement,v->draft.allowMovement=v);
            toggle(x+122,y+284,114,"需面向",draft.requireFacing,v->draft.requireFacing=v);
            toggle(x,y+314,114,"可打断",draft.interruptible,v->draft.interruptible=v);
            number(x+126,y+314,110,"扇形角度",draft.angle,v->draft.angle=v);
        }else if(tab==2){
            if(draft.effects.isEmpty()){labels.add(new Label("点击时间轴上方的「添加效果」。",x,y));return;}
            selectedEffect=Math.max(0,Math.min(selectedEffect,draft.effects.size()-1));var fx=draft.effects.get(selectedEffect);
            if(effectPage==2){
                addRenderableWidget(button(x,y,w,30,"编辑目标选择与条件判断",true,()->minecraft.setScreen(new EventRulesScreen(this,draft,selectedEffect,next->{checkpoint();draft.effects.set(selectedEffect,next);}))));
                labels.add(new Label("目标策略 · "+label(fx.selection.policy),x,y+55));labels.add(new Label("判断对象 · "+label(fx.condition.subject),x,y+82));
                labels.add(new Label("生命 · "+format(fx.condition.healthMin*100)+"%–"+format(fx.condition.healthMax*100)+"%",x,y+111));labels.add(new Label("触发几率 · "+format(fx.condition.chance*100)+"%",x,y+140));
                labels.add(new Label("需要状态 · "+(fx.condition.requiresBuff.isEmpty()?"无":fx.condition.requiresBuff),x,y+170));labels.add(new Label("同一时间可放置条件相反的多个事件。",x,y+225));labels.add(new Label("条件失败时，此事件的效果与动作均跳过。",x,y+250));return;
            }
            if(effectPage==3){
                addRenderableWidget(button(x,y,w,30,fx.motion==null?"为此事件绑定人物动作":"编辑此事件的人物动作",true,()->minecraft.setScreen(new AnimationEditorScreen(this,fx.motion==null?draft.motion:fx.motion,fx.hitbox==null?draft.hitbox:fx.hitbox,(motion,hitbox)->{checkpoint();fx.motion=motion;fx.hitbox=hitbox;}))));
                toggle(x,y+58,w,"对受影响的对象播放动作",fx.animateRecipient,v->fx.animateRecipient=v);
                addRenderableWidget(button(x,y+96,w,24,"移除此事件的动作",false,()->{checkpoint();fx.motion=null;rebuildWidgets();}));
                addRenderableWidget(button(x,y+136,w,26,"编辑此事件的骨骼命中",false,()->minecraft.setScreen(new AnimationEditorScreen(this,fx.boneMotion==null?draft.motion:fx.boneMotion,fx.hitbox==null?draft.hitbox:fx.hitbox,(motion,hitbox)->{checkpoint();fx.boneMotion=motion;fx.hitbox=hitbox;}))));
                labels.add(new Label("事件动作可与招式起手动作分别编排。",x,y+190));labels.add(new Label("例如：挥剑后施法，命中后播放受击动作。",x,y+217));labels.add(new Label("模型、骨骼映射与关键帧随技能包保存。",x,y+244));return;
            }
            if(effectPage==1){
                cycle(x,y,w,"触发",fx.trigger,Trigger.values(),v->{if((v==Trigger.ON_HIT||v==Trigger.ON_CRIT)&&draft.effects.subList(0,selectedEffect).stream().noneMatch(SkillComposer::isHit)){RpgClient.notify("先添加伤害或飞行物事件，再设置命中触发",false);return;}if(v==Trigger.ON_ARRIVE&&draft.effects.subList(0,selectedEffect).stream().noneMatch(f->f.type==EffectType.DASH)){RpgClient.notify("先添加位移事件，再设置抵达后触发",false);return;}fx.trigger=v;fx.source=-1;fx.sourceMin=0;});
                number(x,y+44,110,"触发延迟 / 秒",fx.at/20.0,v->fx.at=ticks(v));number(x+126,y+44,110,"扩散半径 / 格",fx.area,v->fx.area=v);
                addRenderableWidget(button(x,y+92,w,25,(fx.trigger==Trigger.ON_ARRIVE?"抵达来源 · ":"命中来源 · ")+(fx.source<0?fx.trigger==Trigger.ON_ARRIVE?"之前所有位移":"之前所有伤害":"#"+(fx.source+1)),false,()->{checkpoint();for(int j=fx.source+1;j<selectedEffect;j++)if(fx.trigger==Trigger.ON_ARRIVE?draft.effects.get(j).type==EffectType.DASH:SkillComposer.isHit(draft.effects.get(j))){fx.source=j;rebuildWidgets();return;}fx.source=-1;fx.sourceMin=0;rebuildWidgets();}));
                toggle(x,y+126,w,"每次施放只触发一次",fx.once,v->fx.once=v);
                cycle(x,y+162,w,"表现形态",fx.visual,VisualShape.values(),v->fx.visual=v);
                addRenderableWidget(button(x,y+198,w,27,fx.style==null?"独立表现 · 从招式复制":"编辑此事件的独立表现",true,()->minecraft.setScreen(new VisualEditorScreen(this,fx.style==null?draft.visual:fx.style,v->{checkpoint();fx.style=v;fx.visual=v.shape;}))));
                addRenderableWidget(button(x,y+231,w,22,"使用招式的整体表现",false,()->{checkpoint();fx.style=null;rebuildWidgets();}));
                if(fx.type==EffectType.COMMAND){field(x,y+265,w,"服务器指令（不带 /）",fx.command,256,v->fx.command=v);labels.add(new Label("{target} UUID；{x} {y} {z} 命中坐标",x,y+311));}
                else if(fx.damageKind==DamageKind.SPELL||fx.type==EffectType.HEAL||fx.type==EffectType.HOT){cycle(x,y+267,w,"内功类型",fx.magicSchool,MagicSchool.values(),v->fx.magicSchool=v);labels.add(new Label("按对应内功装备属性计算。",x,y+303));}
                else{labels.add(new Label(fx.trigger==Trigger.ON_ARRIVE?"抵达后事件仅在位移完成时触发。":"命中后事件仅在实际伤害成功时触发。",x,y+272));labels.add(new Label("独立表现可设置颜色、轨迹与缩放变化。",x,y+294));}
                return;
            }
            cycle(x,y,w,"效果",fx.type,EffectType.values(),v->{
                fx.type=v;
                if(v==EffectType.SLOW||v==EffectType.RESISTANCE||v==EffectType.HEALING_REDUCTION)fx.amount=.3;
                if(v==EffectType.RESOURCE&&fx.key.isBlank())fx.key="mana";
                if((v==EffectType.BUFF||v==EffectType.REMOVE_BUFF)&&fx.key.isBlank())fx.key="custom_state";
                if(v==EffectType.RESET_COOLDOWN&&fx.key.isBlank())fx.key=draft.id;
                if(v==EffectType.INVULNERABLE)fx.amount=0;
                if(v==EffectType.DASH)fx.amount=7;
                if(v==EffectType.MOUNT){fx.recipient=Recipient.CASTER;fx.amount=0;}
                if(v==EffectType.PROJECTILE){fx.visual=draft.visual.shape;}
                if(v==EffectType.COMMAND){fx.command="effect give {target} minecraft:glowing 2 0 true";effectPage=1;}
            });
            cycle(x,y+31,114,"作用于",fx.recipient,Recipient.values(),v->fx.recipient=v);
            if(fx.type==EffectType.PARTICLE)cycle(x+122,y+31,114,"形态",fx.visual,VisualShape.values(),v->fx.visual=v);
            else if(fx.type==EffectType.RESOURCE)addRenderableWidget(button(x+122,y+31,114,24,font.plainSubstrByWidth("资源 · "+resourceName(fx.key),100),false,()->{
                var keys=new ArrayList<>(RpgClient.rules.resources.keySet());
                if(keys.isEmpty()){RpgClient.notify("请先在「能量与轻功」里定义资源",false);return;}
                checkpoint();fx.key=keys.get((keys.indexOf(fx.key)+1)%keys.size());rebuildWidgets();
            }));
            else cycle(x+122,y+31,114,"属性",fx.damageKind,DamageKind.values(),v->fx.damageKind=v);
            number(x,y+66,110,"开始 / 秒",fx.at/20.0,v->fx.at=ticks(v));
            if(fx.type==EffectType.RESOURCE){
                boolean legacyDebit=fx.amount<0;
                positiveNumber(x+126,y+66,110,legacyDebit?"旧版扣除数量":"获得数量",Math.abs(fx.amount),v->fx.amount=legacyDebit?-v:v);
            }else number(x+126,y+66,110,fx.type==EffectType.DASH?"位移距离 / 格":"基础数值 / 比例",fx.amount,v->fx.amount=v);
            if(fx.type==EffectType.DASH){
                addRenderableWidget(button(x,y+119,w,32,"位移轨迹 · 编辑路径 / 速度 / 动作",true,()->minecraft.setScreen(new MovementEditorScreen(this,draft,selectedEffect,value->{checkpoint();draft.effects.set(selectedEffect,value);} ))));
                labels.add(new Label("路径点 · "+fx.movement.points.size()+" 个",x,y+173));
                labels.add(new Label("抛物线高度 · "+format(fx.movement.arcHeight)+" 格",x,y+202));
                labels.add(new Label(fx.movement.timing==TravelTiming.SPEED?"恒定速度 · "+format(fx.movement.speed)+" 格/秒":"固定时长 · "+format(fx.movement.ticks/20.0)+" 秒",x,y+231));
                labels.add(new Label("后续效果可用「抵达后」接续。",x,y+260));
                addRenderableWidget(button(x,y+314,114,23,"复制效果",false,()->{checkpoint();draft.effects.add(SkillCodec.GSON.fromJson(SkillCodec.GSON.toJson(fx),Effect.class));selectedEffect=draft.effects.size()-1;rebuildWidgets();}));
                addRenderableWidget(button(x+122,y+314,114,23,"移除效果",false,()->{checkpoint();draft.effects.remove(selectedEffect);selectedEffect=Math.max(0,selectedEffect-1);rebuildWidgets();}));return;
            }
            if(fx.type==EffectType.MOUNT){
                addRenderableWidget(button(x,y+119,w,32,"坐骑 · 召唤 / 附近 / 下马",true,()->minecraft.setScreen(new MountEditorScreen(this,fx.mount,value->{checkpoint();fx.mount=value;}))));
                labels.add(new Label("骑乘状态会随实际上下坐骑变化",x,y+176));labels.add(new Label("可用骑乘状态设置技能释放条件",x,y+206));
                labels.add(new Label("每个角色只保留一只召唤坐骑",x,y+236));
                addRenderableWidget(button(x,y+314,114,23,"复制效果",false,()->{checkpoint();draft.effects.add(SkillCodec.GSON.fromJson(SkillCodec.GSON.toJson(fx),Effect.class));selectedEffect=draft.effects.size()-1;rebuildWidgets();}));
                addRenderableWidget(button(x+122,y+314,114,23,"移除效果",false,()->{checkpoint();draft.effects.remove(selectedEffect);selectedEffect=Math.max(0,selectedEffect-1);rebuildWidgets();}));return;
            }
            if(fx.type==EffectType.RESOURCE){
                labels.add(new Label(fx.amount<0?"兼容旧版扣除事件，数量填正数。":"填获得数量，直接用正数。",x,y+112));
                var resource=RpgClient.rules.resources.get(fx.key);
                labels.add(new Label(resource==null?"请先在「能量与轻功」定义该资源":"上限 "+format(resource.maximum())+" · 初始 "+format(resource.initial()),x,y+134));
                number(x,y+160,110,"重复时长 / 秒",fx.repeatFor/20.0,v->fx.repeatFor=ticks(v));
                number(x+126,y+160,110,"间隔 / 秒",fx.interval/20.0,v->fx.interval=ticks(v));
                field(x,y+205,w,"资源标识（高级）",fx.key,96,v->fx.key=v);
                labels.add(new Label(fx.amount<0?"保留旧技能的扣除行为。":"获得资源不超过该资源的上限。",x,y+252));
                labels.add(new Label("释放消耗请用顶部「消耗资源」。",x,y+277));
            }else{
            number(x,y+109,110,"攻击 / 法强系数",fx.coefficient,v->fx.coefficient=v);
            number(x+126,y+109,110,"固定伤害系数",fx.fixedCoefficient,v->fx.fixedCoefficient=v);
            number(x,y+152,110,"状态持续 / 秒",fx.duration/20.0,v->fx.duration=ticks(v));
            number(x+126,y+152,110,"间隔 / 秒",fx.interval/20.0,v->fx.interval=ticks(v));
            number(x,y+195,110,"重复时长 / 秒",fx.repeatFor/20.0,v->fx.repeatFor=ticks(v));
            number(x+126,y+195,110,"叠层上限",fx.maxStacks,v->fx.maxStacks=(int)v);
            field(x,y+238,w,"状态 / 资源 / 技能标识",fx.key,96,v->fx.key=v);
            boolean beneficial=switch(fx.type){case HOT,SPEED,SHIELD,RESISTANCE,INVULNERABLE,CONTROL_IMMUNITY,BUFF->true;default->false;};
            if(beneficial){
                toggle(x,y+281,74,"允许会心",fx.canCrit,v->fx.canCrit=v);
                toggle(x+81,y+281,74,"刷新时长",fx.refreshDuration,v->fx.refreshDuration=v);
                toggle(x+162,y+281,74,"允许取消",fx.cancelable,v->fx.cancelable=v);
            }else{
                toggle(x,y+281,114,"允许会心",fx.canCrit,v->fx.canCrit=v);
                toggle(x+122,y+281,114,"刷新时长",fx.refreshDuration,v->fx.refreshDuration=v);
            }
            }
            addRenderableWidget(button(x,y+314,114,23,"复制效果",false,()->{checkpoint();draft.effects.add(SkillCodec.GSON.fromJson(SkillCodec.GSON.toJson(fx),Effect.class));selectedEffect=draft.effects.size()-1;rebuildWidgets();}));
            addRenderableWidget(button(x+122,y+314,114,23,"移除效果",false,()->{checkpoint();draft.effects.remove(selectedEffect);selectedEffect=Math.max(0,selectedEffect-1);rebuildWidgets();}));
        }else if(tab==3){
            cycle(x,y,w,"特效形态",draft.visual.shape,VisualShape.values(),v->draft.visual.shape=v);
            field(x,y+42,110,"主色 / HEX",draft.visual.color,6,v->draft.visual.color=v);
            field(x+126,y+42,110,"辅色 / HEX",draft.visual.accent,6,v->draft.visual.accent=v);
            number(x,y+87,110,"模型和特效缩放",draft.visual.scale,v->draft.visual.scale=v);
            cycle(x+122,y+101,114,"挂点",draft.visual.anchor,Anchor.values(),v->draft.visual.anchor=v);
            number(x,y+130,70,"偏移 X / 格",draft.visual.offsetX,v->draft.visual.offsetX=v);
            number(x+82,y+130,70,"偏移 Y / 格",draft.visual.offsetY,v->draft.visual.offsetY=v);
            number(x+164,y+130,72,"偏移 Z / 格",draft.visual.offsetZ,v->draft.visual.offsetZ=v);
            field(x,y+174,w,"动画名称",draft.visual.animation,96,v->draft.visual.animation=v);
            field(x,y+218,w,"音效资源",draft.visual.sound,128,v->draft.visual.sound=v);
            addRenderableWidget(button(x,y+265,114,25,"导入特效模型",true,()->{importMode=0;chooseFiles();}));
            addRenderableWidget(button(x+122,y+265,114,25,"切换动画",false,()->{
                var asset=ClientAssets.get(draft.visual.asset);if(asset==null||asset.bundle().model().animations.isEmpty())return;
                var names=new ArrayList<>(asset.bundle().model().animations.keySet());checkpoint();draft.visual.animation=names.get((names.indexOf(draft.visual.animation)+1)%names.size());playhead=0;rebuildWidgets();
            }));
            addRenderableWidget(button(x,y+297,114,24,"导入技能图标",true,()->{importMode=1;chooseFiles();}));
            addRenderableWidget(button(x+122,y+297,114,24,"切换内置图标",false,()->{checkpoint();draft.icon="";draft.iconIndex=(draft.iconIndex+1)%16;rebuildWidgets();}));
            addRenderableWidget(button(x,y+326,w,26,"形态 · 材质 · 飞行 · 大小变化",true,()->minecraft.setScreen(new VisualEditorScreen(this,draft.visual,v->{checkpoint();for(var fx:draft.effects)if(fx.style==null&&fx.visual==draft.visual.shape)fx.visual=v.shape;draft.visual=v;}))));
        }else if(tab==5){
            addRenderableWidget(button(x,y,w,32,"学习 · 解锁 · 重数 · 奇穴",true,()->minecraft.setScreen(new GrowthEditorScreen(this,draft.growth,value->{checkpoint();draft.growth=value;}))));
            labels.add(new Label("学习方式 · "+(draft.growth.initiallyLearned?"初始已学会":"玩家满足门槛后学习"),x,y+62));
            labels.add(new Label("学习等级 · "+draft.growth.minimumLevel,x,y+94));labels.add(new Label("最高重数 · "+draft.growth.maxRank,x,y+126));
            labels.add(new Label("学习修为 · "+draft.growth.learnCost,x,y+158));labels.add(new Label("奇穴组 · "+(draft.growth.talentGroup.isEmpty()?"普通招式":draft.growth.talentGroup),x,y+190));
            labels.add(new Label("解锁条件决定能否学会。",x,y+246));labels.add(new Label("释放条件决定此刻能否施展。",x,y+275));
        }else{
            labels.add(new Label("人物动作 · 使用真实玩家骨骼",x,y));
            field(x,y+27,w,"动作片段",draft.motion.animation,96,v->draft.motion.animation=v);
            number(x,y+73,110,"播放速度",draft.motion.speed,v->draft.motion.speed=v);
            number(x+126,y+73,110,"裁剪起点 / 秒",draft.motion.trimStart,v->draft.motion.trimStart=v);
            number(x,y+120,110,"裁剪终点 / 秒",draft.motion.trimEnd,v->draft.motion.trimEnd=v);
            number(x+126,y+120,110,"淡入 / 秒",draft.motion.blendIn,v->draft.motion.blendIn=v);
            number(x,y+168,110,"淡出 / 秒",draft.motion.blendOut,v->draft.motion.blendOut=v);
            toggle(x+122,y+181,114,"上半身",draft.motion.upperBodyOnly,v->draft.motion.upperBodyOnly=v);
            addRenderableWidget(button(x,y+220,w,30,"打开骨骼 / 关键帧工坊",true,()->{try{minecraft.setScreen(new AnimationEditorScreen(this,draft.motion,draft.hitbox,(motion,hitbox)->{checkpoint();draft.motion=motion;draft.hitbox=hitbox;playhead=0;}));}catch(Exception ex){RpgClient.notify(ex.getMessage(),false);}}));
            addRenderableWidget(button(x,y+263,114,25,"热导入人物动作",false,()->{importMode=2;chooseFiles();}));
            addRenderableWidget(button(x+122,y+263,114,25,"移除人物动作",false,()->{checkpoint();draft.motion=new Motion();rebuildWidgets();}));
            addRenderableWidget(button(x,y+306,w,27,"新建玩家骨架动作",false,()->{try{minecraft.setScreen(AnimationEditorScreen.playerTemplate(this,draft.motion,draft.hitbox,(motion,hitbox)->{checkpoint();draft.motion=motion;draft.hitbox=hitbox;playhead=0;}));}catch(Exception ex){RpgClient.notify(ex.getMessage(),false);}}));
            labels.add(new Label("标准六部位模板，也可导入自己的骨架。",x,y+346));
        }
    }
    private static int ticks(double seconds){return (int)Math.round(seconds*20);}
    private void field(int x,int y,int w,String label,String value,int max,Consumer<String> setter){
        labels.add(new Label(label,x,y));var field=edit(font,x,y+14,w,22,label);field.setMaxLength(max);field.setValue(value);field.moveCursorToStart();field.setTextColor(TEXT);field.setTextColorUneditable(MUTED);
        field.setResponder(v->{typingCheckpoint();setter.accept(v);});addRenderableWidget(field);
    }
    private void number(int x,int y,int w,String label,double value,DoubleConsumer setter){
        field(x,y,w,label,format(value),12,v->{try{double n=Double.parseDouble(v);if(!Double.isFinite(n))throw new NumberFormatException();setter.accept(n);fieldErrors.remove(label);}catch(NumberFormatException ex){fieldErrors.put(label,label+"：请输入有效数字");}inlineError=fieldErrors.isEmpty()?"":fieldErrors.values().iterator().next();});
    }
    private void positiveNumber(int x,int y,int w,String label,double value,DoubleConsumer setter){
        field(x,y,w,label,format(value),12,v->{try{double n=Double.parseDouble(v);if(!Double.isFinite(n)||n<0)throw new NumberFormatException();setter.accept(n);fieldErrors.remove(label);}catch(NumberFormatException ex){fieldErrors.put(label,label+"：请填零或正数");}inlineError=fieldErrors.isEmpty()?"":fieldErrors.values().iterator().next();});
    }
    private static String format(double value){return value==Math.rint(value)?Long.toString((long)value):String.format(Locale.ROOT,"%.2f",value);}
    private <E extends Enum<E>> void cycle(int x,int y,int w,String prefix,E current,E[] values,Consumer<E> setter){
        addRenderableWidget(button(x,y,w,24,prefix+" · "+label(current),false,()->{
            if(values.length>8)minecraft.setScreen(new EffectPalette<>(this,values,value->{checkpoint();setter.accept(value);}));
            else{checkpoint();setter.accept(values[(current.ordinal()+1)%values.length]);rebuildWidgets();}
        }));
    }
    private void toggle(int x,int y,int w,String label,boolean value,Consumer<Boolean> setter){addRenderableWidget(button(x,y,w,22,label+" · "+(value?"开":"关"),false,()->{checkpoint();setter.accept(!value);rebuildWidgets();}));}
    public static String label(Enum<?> v){if(v==null)return "未选择";if(v instanceof GroundCast)return v==GroundCast.MANUAL?"手动选落点":"快捷 · 目标脚下";if(v instanceof MagicSchool)return switch((MagicSchool)v){case GENERIC->"通用内功";case SOLAR->"阳性";case NEUTRAL->"混元";case LUNAR->"阴性";case POISON->"毒性";};if(v instanceof MountPolicy)return switch((MountPolicy)v){case ALLOW->"步行 / 坐骑均可";case ON_FOOT->"仅步行";case MOUNTED->"仅坐骑";};if(v instanceof TravelDirection)return switch((TravelDirection)v){case HORIZONTAL->"水平面";case TARGET->"三维 · 朝目标";case AIM->"三维 · 朝视线";};if(v instanceof TravelTiming)return v==TravelTiming.SPEED?"恒定速度":"固定时长 / 曲线";return switch(v.name()){
        case "ALL"->"全部满足";case "ANY"->"任一满足";case "LEVEL"->"角色等级";case "SKILL_RANK"->"招式重数";case "TAG"->"实体标签";case "HELD_ITEM"->"手持物品";case "HEALTH"->"生命百分比";case "DISTANCE"->"目标距离";case "INSTANT"->"瞬发";case "CAST"->"读条";case "CHANNEL"->"引导";case "ENEMY"->"敌方";case "ALLY"->"友方";case "SELF","CASTER"->"自身";case "GROUND"->"地面";case "DIRECTION"->"面向";
        case "SINGLE"->"单体";case "SPHERE"->"圆形";case "CONE"->"扇形";case "LINE"->"直线";case "BONE"->"骨骼";case "NORMAL"->"普通";case "MOVEMENT"->"轻功";case "NONE"->"独立";case "TARGETS"->"命中目标";
        case "PHYSICAL"->"外功";case "SPELL"->"内功";case "FIXED"->"固定";case "DAMAGE"->"伤害";case "HEAL"->"治疗";case "DOT"->"持续伤害";case "HOT"->"持续治疗";
        case "SLOW"->"减速";case "SPEED"->"加速";case "STUN"->"眩晕";case "KNOCKDOWN"->"击倒";case "KNOCKBACK"->"击退";case "SILENCE"->"沉默";case "DISARM"->"缴械";
        case "SHIELD"->"护盾";case "INVULNERABLE"->"无敌";case "CONTROL_IMMUNITY"->"免控";case "DASH"->"位移";case "INTERRUPT"->"打断";case "HEALING_REDUCTION"->"减疗";case "RESISTANCE"->"减伤";case "VULNERABILITY"->"易伤";
        case "RESOURCE"->"获得资源";case "RESET_COOLDOWN"->"刷新调息";case "BUFF"->"自定义状态";case "REMOVE_BUFF"->"移除状态";case "PARTICLE"->"特效";case "SOUND"->"声音";case "MOUNT"->"骑乘坐骑";
        case "INHERIT"->"继承目标";case "LOCKED"->"选中目标";case "CENTER_CASTER"->"自身周围";case "CENTER_HIT"->"命中处周围";case "NEAREST_ENEMY"->"最近敌人";case "NEAREST_ALLY"->"最近队友";case "LOWEST_HEALTH_ALLY"->"最低生命队友";case "RECIPIENT"->"受影响对象";case "HIT_TARGET"->"本次命中对象";case "CENTER"->"落点";case "TARGET"->"目标";
        case "TIMELINE"->"时间轴";case "ON_HIT"->"命中后";case "ON_END"->"结束后";case "ON_CRIT"->"暴击后";case "ON_ARRIVE"->"抵达后";case "GLIDE"->"持续滑翔";case "TRAVEL"->"连续移动";case "TELEPORT"->"瞬移";case "LINEAR"->"匀速";case "SMOOTH"->"平滑起落";case "EASE_IN"->"逐渐加速";case "EASE_OUT"->"逐渐减速";case "PROJECTILE"->"飞行物伤害";case "ANIMATION"->"播放人物动作";case "COMMAND"->"服务器指令";
        case "STATIC"->"固定";case "FORWARD"->"向前飞行";case "SEEK"->"朝目标飞行";case "ARC"->"抛物线";case "RETURN"->"飞出折返";
        case "JADE"->"流光玉色";case "FIRE"->"流焰";case "FROST"->"冰晶";case "ARCANE"->"灵光";case "RAINBOW"->"RGB 流光";
        case "CRESCENT"->"月牙斩";case "CROSS_SLASH"->"十字斩";case "THRUST"->"突刺";case "SWORD_RAIN"->"落剑";case "ORBIT"->"环绕";case "LIGHTNING"->"落雷";case "CHAIN"->"雷链";case "FIREBALL"->"火球";case "FLAME_WAVE"->"火浪";case "METEOR"->"陨落";case "ICE_SPIKE"->"冰刺";case "FROST_NOVA"->"霜环";case "TORNADO"->"龙卷";case "SHOCKWAVE"->"冲击波";case "ROCK_SPIRE"->"岩柱";case "RUNE"->"符阵";case "HEAL_WISP"->"治疗流萤";case "DOME"->"穹顶";case "TETHER"->"束缚丝";case "PORTAL"->"光门";
        case "SWORD"->"剑气";case "RING"->"气场";case "LOTUS"->"莲花";case "VORTEX"->"旋风";case "TRAIL"->"流光";case "BURST"->"迸发";case "BEAM"->"光束";default->v.name();};}
    @Override public void tick(){super.tick();
        if(pendingDeleteId!=null&&RpgClient.DELETE_ACK.containsKey(pendingDeleteId)){
            String id=pendingDeleteId;boolean success=RpgClient.DELETE_ACK.remove(id);pendingDeleteId=null;
            if(success&&SkillCodec.encode(draft).equals(pendingDeleteJson))afterDelete(id);
            else {reloadItems();if(success&&sourceId.equals(id))baseRevision=RpgClient.REVISIONS.getOrDefault(id,0);rebuildWidgets();}
        }else if(pendingDeleteId!=null&&System.nanoTime()-deleteStarted>30_000_000_000L){pendingDeleteId=null;RpgClient.notify("删除确认超时，请刷新服务器列表确认结果",false);rebuildWidgets();}
        if(libraryChanges!=RpgClient.libraryChanges){libraryChanges=RpgClient.libraryChanges;reloadItems();libraryPage=Math.min(libraryPage,Math.max(0,(filtered().size()-1)/7));}
        if(pendingTrial>=0&&dirty())pendingTrial=-1;
        if(pendingTrial>=0){var equipped=RpgClient.slot(pendingTrial);if(RpgClient.stateReceived>trialState&&equipped!=null&&equipped.id.equals(draft.id)){int slot=pendingTrial;pendingTrial=-1;minecraft.setScreen(null);RpgClient.castSlot(slot);}else if(System.nanoTime()-trialStarted>5_000_000_000L){pendingTrial=-1;RpgClient.notify("装备确认超时，请稍后再试",false);}}
        if(pendingPublishId!=null&&RpgClient.PUBLISH_ACK.getOrDefault(pendingPublishId,0)>pendingRevision){
            if(draft.id.equals(pendingPublishId)){baseRevision=RpgClient.PUBLISH_ACK.get(pendingPublishId);sourceId=draft.id;savedJson=pendingPublishJson;}
            pendingPublishId=null;
        }
        updateDeleteButton();
    }
    @Override public boolean isPauseScreen(){return false;}
    @Override public void render(GuiGraphics g,int mouseX,int mouseY,float dt){
        background(g,width,height);g.pose().pushPose();g.pose().translate(offsetX,offsetY,0);g.pose().scale(uiScale,uiScale,1);
        int mx=(int)((mouseX-offsetX)/uiScale),my=(int)((mouseY-offsetY)/uiScale);
        long now=System.nanoTime();if(playing)playhead=(playhead+Math.min(.1f,(now-lastNanos)/1e9f)*20)%WorkshopCombatPreview.length(draft,previewCritical);lastNanos=now;
        divider(g,20,54,900);title(g,"镜 月 · 技 能 工 坊",28,22);
        text(g,"预制形态 · 事件组合 · 实时试放",210,31,MUTED);
        panel(g,20,62,172,462);panel(g,204,62,442,286);panel(g,204,357,442,167);panel(g,658,62,262,462);
        renderLibrary(g,mx,my);renderPreview(g);renderTimeline(g);
        text(g,"招式属性",670,75,TEXT);text(g,dirty()?"未保存":"未修改",858,75,dirty()?GOLD:MUTED);
        for(var l:labels)text(g,l.text,l.x,l.y,MUTED);
        super.render(g,mx,my,dt);
        var errors=SkillCodec.validate(draft);String status=inlineError.isEmpty()?(errors.isEmpty()?"F7 返回世界    Ctrl+S 保存    Ctrl+Z 撤销    拖动时间轴节点调整时机":errors.get(0)):inlineError;
        text(g,font.plainSubstrByWidth(status,745),24,537,errors.isEmpty()&&inlineError.isEmpty()?MUTED:RED);
        text(g,RpgClient.connected()?(RpgClient.editable?"服务器 · 可发布":"服务器 · 草稿模式"):"本地创作模式",796,537,JADE);
        if(System.currentTimeMillis()<RpgClient.messageUntil){int w=Math.min(800,font.width(RpgClient.message)+28);g.fill((940-w)/2,16,(940+w)/2,44,0xFA203746);text(g,font.plainSubstrByWidth(RpgClient.message,w-24),(940-w)/2+12,25,RpgClient.messageSuccess?JADE:RED);}
        g.pose().popPose();
    }
    private void renderLibrary(GuiGraphics g,int mx,int my){
        var list=filtered();int from=libraryPage*7;
        for(int i=from;i<Math.min(list.size(),from+7);i++){
            var s=list.get(i);int y=152+(i-from)*43;boolean selected=s.id.equals(draft.id),hover=mx>=26&&mx<186&&my>=y&&my<y+36;
            g.fill(26,y,186,y+36,selected?0xFF24413F:hover?RAISED:PANEL);if(selected){g.fill(26,y,28,y+36,JADE);glowFrame(g,26,y,160,36,JADE);}
            SkillIcons.draw(g,s,30,y+5,26);
            text(g,font.plainSubstrByWidth(s.name,124),57,y+7,TEXT);text(g,font.plainSubstrByWidth(s.category+" · "+label(s.visual.shape),124),57,y+22,MUTED);
        }
        if(list.isEmpty()){text(g,"还没有招式",52,157,MUTED);text(g,"创建或发布后会出现在这里",28,178,MUTED);}
        text(g,(libraryPage+1)+" / "+Math.max(1,(list.size()+6)/7),90,501,MUTED);
    }
    private static int color(String text){try{return 0xFF000000|Integer.parseInt(text,16);}catch(Exception ex){return JADE;}}
    private void renderPreview(GuiGraphics g){
        text(g,draft.name,218,77,TEXT);text(g,"实时动作与特效",553,77,MUTED);
        previewScissor(g,214,99,636,309);WorkshopCombatPreview.render(g,draft,playhead,previewYaw,previewZoom,previewCritical);g.disableScissor();
        // UI text must sit above the depth left by the embedded 3D scene.
        g.pose().pushPose();g.pose().translate(0,0,500);
        g.fill(500,292,631,308,0xE00C191D);
        text(g,String.format(Locale.ROOT,"%.2f / %.2f 秒",playhead/20,WorkshopCombatPreview.length(draft,previewCritical)/20.0),508,296,JADE);
        g.pose().popPose();
    }
    private int lane(Effect fx){return switch(fx.type){case DAMAGE,DOT,HEAL,HOT->1;case PARTICLE,DASH->0;case SOUND->3;default->2;};}
    private void previewScissor(GuiGraphics g,int x1,int y1,int x2,int y2){g.enableScissor((int)(offsetX+x1*uiScale),(int)(offsetY+y1*uiScale),(int)(offsetX+x2*uiScale),(int)(offsetY+y2*uiScale));}
    private void renderTimeline(GuiGraphics g){
        text(g,eventCards?"动作事件序列":"动作时间轴",218,370,TEXT);
        if(eventCards){
            int from=selectedEffect/6*6;for(int i=from;i<Math.min(draft.effects.size(),from+6);i++){var fx=draft.effects.get(i);int n=i-from,x=216+n%3*138,y=398+n/3*50;panel(g,x,y,132,44);if(i==selectedEffect)glowFrame(g,x,y,132,44,JADE);text(g,font.plainSubstrByWidth("#"+(i+1)+" "+eventName(fx),116),x+7,y+7,TEXT);text(g,fx.trigger==Trigger.ON_HIT?"命中 "+(fx.source<0?"任意":"#"+(fx.source+1))+" +"+format(fx.at/20.0)+"s":label(fx.trigger)+" "+format(fx.at/20.0)+"s",x+7,y+23,fx.trigger==Trigger.ON_HIT?GOLD:MUTED);if(n%3<2)text(g,"›",x+131,y+16,JADE);}
            text(g,draft.effects.size()+" 个事件 · 点击查看触发与数值",217,511,MUTED);text(g,(selectedEffect+1)+" / "+draft.effects.size(),550,508,MUTED);return;
        }
        String[] rows={"动作 / 特效","命中 / 治疗","状态 / 资源","声音"};
        for(int r=0;r<4;r++){int y=402+r*25;text(g,rows[r],217,y+4,MUTED);g.fill(286,y,633,y+21,r%2==0?0xFF172531:0xFF14212C);}
        for(int i=0;i<=4;i++){int x=290+i*74;line(g,x,394,x,501,0xFF273C46);text(g,format(draft.durationTicks/20.0*i/4),i==4?x-16:x,389,MUTED);}
        for(int i=0;i<draft.effects.size();i++){var fx=draft.effects.get(i);int x=290+(int)(fx.at/(double)Math.max(1,draft.durationTicks)*335),y=402+lane(fx)*25;
            int w=Math.max(7,Math.min(632-x,(int)(fx.repeatFor/(double)Math.max(1,draft.durationTicks)*335)));g.fill(x,y+3,x+w,y+18,i==selectedEffect?GOLD:JADE);
            if(w>30)text(g,font.plainSubstrByWidth(label(fx.type),w-4),x+2,y+6,0xFF102328);
        }
        int px=290+(int)(playhead/Math.max(1,draft.durationTicks)*335);g.fill(px,395,px+1,502,TEXT);
        text(g,draft.effects.size()+" 个效果",217,511,MUTED);
        text(g,(selectedEffect+1)+" / "+draft.effects.size(),550,508,MUTED);
    }
    private static String resourceName(String key){var resource=RpgClient.rules.resources.get(key);return resource==null?key:resource.name();}
    private String eventName(Effect fx){return switch(fx.type){case RESOURCE->(fx.amount<0?"扣除":"获得")+resourceName(fx.key)+" "+format(Math.abs(fx.amount));case PROJECTILE->label(fx.visual)+" · 飞行";case DAMAGE,PARTICLE->label(fx.visual==VisualShape.BURST&&fx.style!=null?fx.style.shape:fx.visual)+" · "+label(fx.type);case HEAL,HOT->"回春 · "+label(fx.type);default->label(fx.type);};}
    @Override public boolean mouseClicked(double x,double y,int button){
        double mx=(x-offsetX)/uiScale,my=(y-offsetY)/uiScale;
        if(button==0&&mx>=26&&mx<186&&my>=152&&my<448){int row=(int)((my-152)/43)+libraryPage*7;var list=filtered();if(row<list.size()){changeDocument(list.get(row));return true;}}
        if(eventCards&&button==0&&mx>=216&&mx<630&&my>=398&&my<498){int col=(int)((mx-216)/138),row=(int)((my-398)/50),index=selectedEffect/6*6+row*3+col;if(col<3&&row<2&&index<draft.effects.size()){selectedEffect=index;tab=2;effectPage=1;rebuildWidgets();}return true;}
        if(!eventCards&&button==0&&mx>=286&&mx<=633&&my>=400&&my<=502){
            int l=(int)((my-402)/25);int found=-1;double best=12;
            for(int i=0;i<draft.effects.size();i++){var fx=draft.effects.get(i);double d=Math.abs(mx-(290+fx.at/(double)Math.max(1,draft.durationTicks)*335));if(lane(fx)==l&&d<best){found=i;best=d;}}
            if(found>=0){selectedEffect=found;tab=2;checkpoint();draggingTimeline=true;rebuildWidgets();}
            else {playhead=(float)Math.max(0,Math.min(draft.durationTicks-1,(mx-290)/335*draft.durationTicks));playing=false;rebuildWidgets();}return true;
        }
        if(mx>=214&&mx<636&&my>=138&&my<309){draggingPreview=true;return true;}
        return super.mouseClicked(mx,my,button);
    }
    @Override public boolean mouseDragged(double x,double y,int button,double dx,double dy){if(draggingPreview){previewYaw+=(float)(dx/uiScale);return true;}if(draggingTimeline){var fx=draft.effects.get(selectedEffect);fx.at=(int)Math.max(0,Math.min(draft.durationTicks-1,Math.round(((x-offsetX)/uiScale-290)/335*draft.durationTicks)));return true;}return super.mouseDragged((x-offsetX)/uiScale,(y-offsetY)/uiScale,button,dx/uiScale,dy/uiScale);}
    @Override public boolean mouseReleased(double x,double y,int button){if(draggingPreview){draggingPreview=false;return true;}if(draggingTimeline){draggingTimeline=false;rebuildWidgets();return true;}return super.mouseReleased((x-offsetX)/uiScale,(y-offsetY)/uiScale,button);}
    @Override public boolean mouseScrolled(double x,double y,double amount){double mx=(x-offsetX)/uiScale,my=(y-offsetY)/uiScale;if(mx>=214&&mx<636&&my>=99&&my<309){previewZoom=Math.max(30,Math.min(90,previewZoom+(float)amount*4));return true;}if(mx<195){libraryPage=Math.max(0,Math.min(Math.max(0,(filtered().size()-1)/7),libraryPage+(amount<0?1:-1)));return true;}return super.mouseScrolled(mx,my,amount);}
    @Override public boolean keyPressed(int key,int scan,int mods){if(hasControlDown()){if(key==GLFW.GLFW_KEY_S){save();return true;}if(key==GLFW.GLFW_KEY_Z){if(hasShiftDown())redo();else undo();return true;}}
        if(key==GLFW.GLFW_KEY_F7){onClose();return true;}return super.keyPressed(key,scan,mods);}
    @Override public void onClose(){if(dirty())minecraft.setScreen(new ConfirmScreen(yes->{minecraft.setScreen(yes?returnTo:this);},Component.literal("关闭技能工坊？"),Component.literal("尚有未保存的修改。取消后可先保存草稿。")));else minecraft.setScreen(returnTo);}
    private void chooseFiles() {
        String selected=org.lwjgl.util.tinyfd.TinyFileDialogs.tinyfd_openFileDialog("导入 .bbmodel、Bedrock 模型、动画、PNG 或 ZIP","",null,"模型资源",true);
        if(selected!=null)onFilesDrop(Arrays.stream(selected.split("\\|",-1)).map(java.nio.file.Path::of).toList());
    }
    private void export(){try{var path=WorkshopFiles.export(draft);RpgClient.notify("已导出完整技能包："+path.getFileName(),true);}catch(Exception ex){RpgClient.notify(ex.getMessage(),false);}}
    @Override public void onFilesDrop(List<java.nio.file.Path> paths) {
        try {
            if(paths.size()==1&&paths.get(0).toString().toLowerCase(Locale.ROOT).endsWith(".png")){
                var icon=ClientAssets.importIcon(paths.get(0));checkpoint();draft.icon=icon.id();tab=3;rebuildWidgets();RpgClient.notify("技能图标已热导入",true);return;
            }
            if(paths.size()==1&&paths.get(0).toString().toLowerCase(Locale.ROOT).endsWith(".zip")){
                var pack=com.ultimate_kevin.mirror_moon_engine.rpg.asset.SkillPackage.read(paths.get(0));
                if(pack!=null){for(var model:pack.models().values())ClientAssets.install(model);for(var icon:pack.icons().values())icon.save(ClientAssets.DIRECTORY);changeDocument(pack.skill());RpgClient.notify("完整技能、人物动画、图标与特效模型已导入",true);return;}
            }
            if(paths.size()==1&&paths.get(0).toString().endsWith(".json")&&!paths.get(0).toString().endsWith(".geo.json")&&!paths.get(0).toString().endsWith(".animation.json")) {
                if(java.nio.file.Files.size(paths.get(0))>SkillCodec.MAX_JSON_BYTES)throw new IllegalArgumentException("技能 JSON 过大");
                changeDocument(SkillCodec.decode(java.nio.file.Files.readString(paths.get(0))));return;
            }
            com.ultimate_kevin.mirror_moon_engine.rpg.asset.AssetBundle asset;
            if(paths.size()==1&&paths.get(0).toString().endsWith(".animation.json")){
                String id=importMode==2?draft.motion.asset:draft.visual.asset;var base=ClientAssets.get(id.isEmpty()?HumanoidRig.ID:id);asset=ClientAssets.importAnimation(paths.get(0),base.bundle());
            }else asset=ClientAssets.importFiles(paths);
            checkpoint();
            if(importMode==2){draft.motion.asset=asset.id();draft.motion.animation=asset.model().animations.keySet().stream().findFirst().orElse("");draft.motion.bones=com.ultimate_kevin.mirror_moon_engine.rpg.asset.MotionBindings.infer(asset.model());playhead=0;tab=4;rebuildWidgets();RpgClient.notify("已热导入人物动作 · 可在关键帧工坊继续调整",true);return;}
            draft.visual.asset=asset.id();
            draft.visual.animation=asset.model().animations.keySet().stream().findFirst().orElse("");
            if(!draft.visual.animation.isEmpty())draft.durationTicks=Math.max(draft.durationTicks,(int)Math.ceil(asset.model().animations.get(draft.visual.animation).length()*20));
            playhead=0;tab=3;rebuildWidgets();RpgClient.notify("已导入「"+asset.name()+"」· "+asset.model().bones.size()+" 根骨骼 · "+asset.model().animations.size()+" 段动画",true);
        }catch(Exception ex){RpgClient.notify("导入失败："+ex.getMessage(),false);}
    }
}
