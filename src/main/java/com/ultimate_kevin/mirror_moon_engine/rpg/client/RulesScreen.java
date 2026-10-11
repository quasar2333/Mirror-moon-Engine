package com.ultimate_kevin.mirror_moon_engine.rpg.client;

import com.ultimate_kevin.mirror_moon_engine.rpg.model.*;
import com.ultimate_kevin.mirror_moon_engine.rpg.network.RpgNetwork;
import com.ultimate_kevin.mirror_moon_engine.rpg.network.PacketJson;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.ConfirmScreen;
import net.minecraft.network.chat.Component;
import java.util.*;
import java.util.function.DoubleConsumer;
import static com.ultimate_kevin.mirror_moon_engine.rpg.client.WorkshopTheme.*;

/** Editable combat coefficients and an explicit economy sandbox based on the supplied workbooks. */
public final class RulesScreen extends Screen {
    private final Screen parent;
    private RuleDocument draft;
    private int revision,pendingRevision;
    private String saved,pending="";
    private final List<Label> labels=new ArrayList<>();
    private final Map<String,String> errors=new LinkedHashMap<>();
    private int tab,stoneLevel=1,materials=3,refineLevel=0,refineStone=1,refineCount=16,equipment=3,activity=80,streak=1;
    private float scale,ox,oy;
    private String status="";
    private record Label(String value,int x,int y) {}
    public RulesScreen(Screen parent){this(parent,0);}
    public RulesScreen(Screen parent,int initialTab){super(Component.literal("镜月 · 数值规则"));this.parent=parent;this.tab=initialTab;draft=RuleDocument.decode(RpgClient.ruleDocument.encode());saved=draft.encode();revision=RpgClient.rulesRevision;}
    @Override protected void init() {
        font=UiFonts.authoring();
        scale=Math.min(width/940f,height/560f);ox=(width-940*scale)/2;oy=(height-560*scale)/2;labels.clear();errors.clear();
        addRenderableWidget(button(28,20,80,25,"‹ 技能工坊",false,this::onClose));
        addRenderableWidget(button(620,20,90,25,"读取本地",false,()->discardGuard(this::loadLocal)));
        addRenderableWidget(button(722,20,90,25,"保存本地",false,()->{try{validateDraft();draft.save(WorkshopFiles.ROOT.resolve("rules.json"));saved=draft.encode();status="已保存 workshop/rules.json";}catch(Exception e){status=e.getMessage();}}));
        addRenderableWidget(button(824,20,90,25,"发布规则",true,()->{try{validateDraft();if(!RpgClient.connected()||!RpgClient.editable)throw new IllegalArgumentException("发布需要连接服务器并拥有管理员权限");String json=draft.encode();PacketJson.pack(json);pending=json;pendingRevision=revision+1;RpgNetwork.CHANNEL.sendToServer(new RpgNetwork.RulesChange(revision,json));status="已提交规则，服务器将检查版本与现有招式的资源依赖";}catch(Exception e){status=e.getMessage();}}));
        String[] tabs={"属性换算","加速与资源","经济沙盘","五行石与精炼","角色成长"};
        for(int i=0;i<tabs.length;i++){int selected=i;addRenderableWidget(button(28+i*177,69,169,28,tabs[i],tab==i,()->{tab=selected;rebuildWidgets();}));}
        var r=draft.combat;var e=draft.economy;
        if(tab==0) {
            number(42,136,"体质 → 生命",r.constitutionToHealth,v->r.constitutionToHealth=v);
            number(42,194,"力量 → 攻击",r.strengthToAttack,v->r.strengthToAttack=v);
            number(42,252,"智力 → 法强",r.intellectToSpell,v->r.intellectToSpell=v);
            number(42,310,"主属性 → 破防",r.primaryToPenetration,v->r.primaryToPenetration=v);
            number(260,136,"敏捷 → 会心率",r.agilityToCrit,v->r.agilityToCrit=v);
            number(260,194,"精神 → 会心率",r.spiritToCrit,v->r.spiritToCrit=v);
            number(260,252,"防御公式常数",r.armorConstant,v->r.armorConstant=v);
            number(260,310,"每级数值压缩",r.levelCompression,v->r.levelCompression=v);
            number(42,368,"原版护甲 → 防御",r.vanillaArmorToDefense,v->r.vanillaArmorToDefense=v);
            addRenderableWidget(button(260,383,181,26,"队友伤害 · "+(r.friendlyFire?"开启":"关闭"),false,()->{r.friendlyFire=!r.friendlyFire;rebuildWidgets();}));
        }else if(tab==1) {
            for(int i=0;i<4;i++){int index=i;number(42,136+i*59,i<3?"公冷第 "+(i+2)+" 档加速阈值":"持续效果额外加速阈值",r.hasteThresholds[i],v->r.hasteThresholds[index]=(int)v);}
            int y=128;for(var entry:new ArrayList<>(r.resources.entrySet())) {
                String key=entry.getKey();var value=entry.getValue();final String resource=key;
                labels.add(new Label(key,500,y));var name=edit(font,500,y+17,100,24,"能量条名称");name.setMaxLength(20);name.setValue(value.name());name.setResponder(v->{var old=r.resources.get(resource);r.resources.put(resource,new RpgRules.Resource(v,old.maximum(),old.initial(),old.regenerationPerSecond()));});addRenderableWidget(name);
                number(610,y,86,"上限",value.maximum(),v->{var old=r.resources.get(resource);r.resources.put(resource,new RpgRules.Resource(old.name(),v,old.initial(),old.regenerationPerSecond()));});
                number(708,y,86,"初始值",value.initial(),v->{var old=r.resources.get(resource);r.resources.put(resource,new RpgRules.Resource(old.name(),old.maximum(),v,old.regenerationPerSecond()));});
                number(806,y,86,"每秒恢复",value.regenerationPerSecond(),v->{var old=r.resources.get(resource);r.resources.put(resource,new RpgRules.Resource(old.name(),old.maximum(),old.initial(),v));});y+=60;
            }
            addRenderableWidget(button(500,455,220,29,"大轻功 · 步行 / 坐骑 / 招式绑定",true,()->minecraft.setScreen(new LightfootRulesScreen(this,r,value->r.lightfoot=value))));
            var add=button(736,455,156,29,"添加能量条",false,()->{int i=1;while(r.resources.containsKey("resource_"+i))i++;r.resources.put("resource_"+i,new RpgRules.Resource("自定义能量",100,100,0));rebuildWidgets();});add.active=r.resources.size()<RpgRules.MAX_RESOURCES;addRenderableWidget(add);
        }else if(tab==2) {
            number(42,136,"赛季长度 / 天",e.seasonDays,v->e.seasonDays=(int)v);
            number(260,136,"单角色日均产金",e.dailyGold,v->e.dailyGold=v);
            number(42,194,"活跃角色系数（模拟）",e.activeCharacters,v->e.activeCharacters=v);
            number(260,194,"平均回收活跃系数",e.averageActivityFactor,v->e.averageActivityFactor=v);
            number(42,252,"精力上限",e.energyMaximum,v->e.energyMaximum=(int)v);
            number(260,252,"每日自然恢复",e.energyDaily,v->e.energyDaily=(int)v);
            number(42,310,"每日额外精力上限",e.energyActivityDaily,v->e.energyActivityDaily=(int)v);
            number(260,310,"每周精力药上限",e.potionsWeekly,v->e.potionsWeekly=(int)v);
            number(42,368,"模拟今日活跃度",activity,v->activity=(int)v);
            number(260,368,"模拟连续天数",streak,v->streak=(int)v);
        }else if(tab==4) {
            number(42,136,"角色等级上限",r.maximumLevel,v->r.maximumLevel=(int)v);number(260,136,"初始升级经验",r.experienceBase,v->r.experienceBase=(int)v);
            number(42,194,"每级经验提高",r.experienceStep,v->r.experienceStep=(int)v);number(260,194,"击败怪物经验",r.killExperience,v->r.killExperience=(int)v);
            number(42,252,"击败怪物修为",r.killCultivation,v->r.killCultivation=(int)v);
        }else {
            String[] names=e.equipmentCapacity.keySet().toArray(String[]::new);equipment=Math.min(equipment,names.length-1);
            addRenderableWidget(button(42,142,399,28,"装备 · "+names[equipment]+" · 容量 "+e.equipmentCapacity.get(names[equipment]),false,()->{equipment=(equipment+1)%names.length;rebuildWidgets();}));
            number(42,194,"精炼当前等级 0–7",refineLevel,v->refineLevel=(int)v);
            number(260,194,"投入五行石等级 1–8",refineStone,v->refineStone=(int)v);
            number(42,252,"精炼投入个数 1–16",refineCount,v->refineCount=(int)v);
            number(260,252,"金币系数 / 精炼",e.refineGoldFactor,v->e.refineGoldFactor=v);
            number(42,310,"合成对象等级 1–7",stoneLevel,v->stoneLevel=(int)v);
            number(260,310,"同级材料个数 1–3",materials,v->materials=(int)v);
            number(42,368,"金币系数 / 合成",e.stoneGoldFactor,v->e.stoneGoldFactor=v);
            number(260,368,"失败后掉级概率",e.refineFailureDowngrade,v->e.refineFailureDowngrade=v);
        }
    }
    private void validateDraft() {
        if(!errors.isEmpty())throw new IllegalArgumentException(errors.values().iterator().next());
        draft.validate();
    }
    private void loadLocal() {
        try {
            var path=WorkshopFiles.ROOT.resolve("rules.json");
            if(!java.nio.file.Files.isRegularFile(path))throw new IllegalArgumentException("尚无本地规则，请先保存本地");
            draft=RuleDocument.load(path);saved=draft.encode();status="已读取本地规则；发布后才会影响服务器";rebuildWidgets();
        }catch(Exception ex){status="读取失败："+ex.getMessage();}
    }
    private void discardGuard(Runnable action) {
        if(errors.isEmpty()&&saved.equals(draft.encode())){action.run();return;}
        minecraft.setScreen(new ConfirmScreen(yes->{minecraft.setScreen(this);if(yes)action.run();},Component.literal("有未保存的规则"),Component.literal("离开会丢弃修改。选择取消后可保存本地或发布。")));
    }
    @Override public void tick() {
        if(pendingRevision>0&&RpgClient.rulesAcknowledged==pendingRevision) {
            revision=pendingRevision;saved=pending;pendingRevision=0;status="规则已发布，可继续修改";
        }
    }
    private void number(int x,int y,String name,double value,DoubleConsumer setter) {
        number(x,y,181,name,value,setter);
    }
    private void number(int x,int y,int w,String name,double value,DoubleConsumer setter) {
        labels.add(new Label(name,x,y));var box=edit(font,x,y+17,w,24,name);
        box.setMaxLength(14);box.setValue(String.format(Locale.ROOT,value==Math.rint(value)?"%.0f":"%.4f",value));
        String errorKey=x+":"+y+":"+name;
        box.setResponder(text->{try{double n=Double.parseDouble(text);if(!Double.isFinite(n))throw new NumberFormatException();setter.accept(n);errors.remove(errorKey);}catch(Exception ex){errors.put(errorKey,name+"：请输入数值");}});
        addRenderableWidget(box);
    }
    @Override public void render(GuiGraphics g,int mouseX,int mouseY,float dt) {
        background(g,width,height);g.pose().pushPose();g.pose().translate(ox,oy,0);g.pose().scale(scale,scale,1);
        text(g,"数值规则与经济沙盘",132,28,TEXT);text(g,"调整战斗与经济参数",358,28,MUTED);
        panel(g,28,113,428,392);panel(g,474,113,440,392);
        for(var l:labels)text(g,l.value,l.x,l.y,MUTED);
        var e=draft.economy;
        try {
            if(tab==0) {
                text(g,"属性、机制.xls · 换算关系",494,136,JADE);
                paragraph(g,"原表定义了换算方向，没有给出具体比例。这里的初始系数是示例，可根据服务器战斗节奏调整。",494,165,390);
                paragraph(g,"外功 / 内功受防御与破防影响；会心抵抗降低会心伤害。固定伤害单独计算，不会会心，并仅用于 PvE。首领克制仅对首领标签中的生物生效。",494,220,390);
                paragraph(g,"韧性只缩短减速和眩晕；击倒、击退不受影响。攻击与位移使用独立公共冷却，时长取自角色属性并受加速影响。",494,300,390);
                text(g,"角色属性可用 /mirror stats 配置",494,404,GOLD);
            }else if(tab==1) {
                text(g,"角色公共冷却 · 基础 1.5 秒",260,142,JADE);text(g,"第 2 档 · 1.4 秒",260,205,TEXT);text(g,"第 3 档 · 1.3 秒",260,264,TEXT);text(g,"第 4 档 · 1.2 秒（封顶）",260,323,TEXT);
                paragraph(g,"前三个阈值逐档减少 0.1 秒；第四个阈值只影响持续效果。基础时长是角色的 gcdTicks 属性，默认 30 tick。攻击与位移分别计时。",42,406,388);
                text(g,"名称对应能量条；消耗在招式的「施放」中配置",500,421,TEXT);
                text(g,"轻功：双击前进并保持，空格逐段腾空",500,490,JADE);
            }else if(tab==2) {
                text(g,"每日产金 · 按表内占比分配",494,136,JADE);int y=166;
                for(var a:e.activities)if(a.goldCap()>0){text(g,a.name()+" × "+a.goldCap(),494,y,TEXT);text(g,e.perRun(a)+" 金 / 次",766,y,GOLD);y+=25;}
                text(g,"玩法合计 "+fmt(e.activityGold())+" 金 / 日",494,310,TEXT);
                text(g,"回收满额度 "+fmt(e.recycleGold())+" 金 / 日",494,337,TEXT);
                text(g,"当前回收模拟 "+fmt(e.recycleGold()*e.activityFactor(activity,streak))+" 金 / 日",494,364,JADE);
                text(g,"赛季供给 "+fmt(e.seasonGold())+" 金 / 模拟账号",494,391,GOLD);
                text(g,"周精力自然 + 活跃上限 "+e.weeklyEnergy(),494,418,TEXT);
                paragraph(g,"经济沙盘只做测算。活动发奖、账号角色映射和市场交易由服务器玩法接入，客户端不能领取模拟收益。",494,450,394);
            }else if(tab==4){
                text(g,"角色成长与学习奖励",494,136,JADE);paragraph(g,"角色经验与招式熟练度分别积累。击败非练功怪物获得经验与修为；成功施放按招式成长页配置增加熟练度。",494,174,388);
                paragraph(g,"升级所需经验 = 初始升级经验 +（当前等级 − 1）× 每级经验提高。任务或活动奖励可通过 /mirror reward 玩家 经验 修为 接入。",494,260,388);
            }else {
                String name=e.equipmentCapacity.keySet().stream().toList().get(equipment);
                var r=e.refine(name,refineLevel,refineStone,refineCount);var s=e.synthesis(stoneLevel,materials);
                text(g,"装备精炼 · "+name,494,136,JADE);text(g,"所需价值 "+fmt(r.required()),494,170,TEXT);
                text(g,"成功 "+pct(r.success())+"    实际掉级 "+pct(r.downgrade()),494,198,TEXT);
                text(g,"消耗 "+fmt(r.gold())+" 金 + "+r.energy()+" 精力",494,226,GOLD);
                text(g,"五行石合成",494,283,JADE);text(g,"成功 "+pct(s.success())+"    跳级 "+pct(s.jump()),494,314,TEXT);
                text(g,"金币 "+fmt(s.gold())+"    精力 "+(s.energySpecified()?s.energy():"原表未给出"),494,342,GOLD);
                paragraph(g,"合成失败保留对象，材料和金币消耗。跳级暂按“溢出成功率 ÷ 等级价值比”测算；这是可审阅的实现假设。3 级及以上合成精力未补造数值。",494,389,392);
            }
        }catch(Exception ex){text(g,"请检查输入："+String.valueOf(ex.getMessage()),494,480,RED);}
        super.render(g,(int)((mouseX-ox)/scale),(int)((mouseY-oy)/scale),dt);
        String error=errors.isEmpty()?status:errors.values().iterator().next();text(g,font.plainSubstrByWidth(error,878),28,525,error.isEmpty()?MUTED:GOLD);
        if(System.currentTimeMillis()<RpgClient.messageUntil)text(g,font.plainSubstrByWidth(RpgClient.message,878),28,542,RpgClient.messageSuccess?JADE:RED);
        g.pose().popPose();
    }
    private void paragraph(GuiGraphics g,String value,int x,int y,int w){for(var line:font.split(Component.literal(value),w)){g.drawString(font,line,x,y,MUTED,false);y+=17;}}
    private static String fmt(double n){return String.format(Locale.ROOT,"%,.2f",n);}
    private static String pct(double n){return String.format(Locale.ROOT,"%.1f%%",n*100);}
    @Override public boolean mouseClicked(double x,double y,int b){return super.mouseClicked((x-ox)/scale,(y-oy)/scale,b);}
    @Override public boolean mouseReleased(double x,double y,int b){return super.mouseReleased((x-ox)/scale,(y-oy)/scale,b);}
    @Override public boolean mouseDragged(double x,double y,int b,double dx,double dy){return super.mouseDragged((x-ox)/scale,(y-oy)/scale,b,dx/scale,dy/scale);}
    @Override public void onClose(){discardGuard(()->minecraft.setScreen(parent));}
    @Override public boolean isPauseScreen(){return false;}
}
