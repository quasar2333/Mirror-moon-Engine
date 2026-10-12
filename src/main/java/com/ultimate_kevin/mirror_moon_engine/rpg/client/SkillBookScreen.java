package com.ultimate_kevin.mirror_moon_engine.rpg.client;

import com.google.gson.JsonObject;
import com.ultimate_kevin.mirror_moon_engine.rpg.model.*;
import com.ultimate_kevin.mirror_moon_engine.rpg.network.RpgNetwork;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import org.lwjgl.glfw.GLFW;
import java.util.*;
import static com.ultimate_kevin.mirror_moon_engine.rpg.client.WorkshopTheme.*;

/** Routine rows, ranks, learning gates, mutually exclusive talents and both action bars. */
public final class SkillBookScreen extends WorkshopScreen {
    public static net.minecraft.client.gui.screens.Screen create(){return create("");}
    public static net.minecraft.client.gui.screens.Screen create(String id){
        return Jx3UiSkin.layout("skills")!=null&&Jx3UiSkin.has("skills/image_bg_960x624")
                &&Jx3UiSkin.has("skills/checkbox_kungfu_checked")?new Jx3SkillScreen(id):new SkillBookScreen(id);
    }
    private String search="",dragId="",category="全部";private int page,selectedSlot,dragSlot=-1;private boolean talents;
    private SkillDefinition selected;private Button learn,equip,talent,quickCast;private final List<Button> plans=new ArrayList<>();
    private record Row(String name,List<SkillDefinition> skills){}
    public SkillBookScreen(){this("");}
    public SkillBookScreen(String skillId){super("镜月 · 武学");selected=RpgClient.LIBRARY.getOrDefault(skillId,RpgClient.LIBRARY.values().stream().findFirst().orElse(null));}
    private int pageSize(){return talents?4:5;}
    private List<Row> rows(){var grouped=new LinkedHashMap<String,List<SkillDefinition>>();RpgClient.LIBRARY.values().stream().filter(s->talents==!s.growth.talentGroup.isEmpty()).filter(s->(s.name.contains(search)||s.category.contains(search)||s.description.contains(search))&&(category.equals("全部")||s.category.equals(category))).sorted(Comparator.comparingInt((SkillDefinition s)->talents?s.growth.talentTier:0).thenComparing(s->s.category).thenComparing(s->s.name)).forEach(s->grouped.computeIfAbsent(talents?s.growth.talentKey():s.category,k->new ArrayList<>()).add(s));var result=new ArrayList<Row>();grouped.forEach((key,list)->{for(int i=0;i<list.size();i+=9)result.add(new Row(talents?(list.get(0).growth.talentLabel.isEmpty()?list.get(0).category:list.get(0).growth.talentLabel)+" · 第"+list.get(0).growth.talentTier+"层":key,list.subList(i,Math.min(list.size(),i+9))));});return result;}
    public static JsonObject learning(SkillDefinition skill){var all=RpgClient.state.getAsJsonObject("learning");return all!=null&&all.has(skill.id)?all.getAsJsonObject(skill.id):new JsonObject();}
    public static int rank(SkillDefinition skill){var entry=learning(skill);return entry.has("rank")?entry.get("rank").getAsInt():skill.growth.initiallyLearned?1:0;}
    public static boolean active(SkillDefinition skill){var entry=learning(skill);return entry.has("active")?entry.get("active").getAsBoolean():skill.growth.talentGroup.isEmpty();}
    private static String failure(SkillDefinition skill,String key){var entry=learning(skill);return entry.has(key)?entry.get(key).getAsString():"";}
    @Override protected void init(){super.init();plans.clear();
        addRenderableWidget(button(196,25,82,27,"武学",!talents,()->{talents=false;page=0;rebuildWidgets();}));addRenderableWidget(button(286,25,82,27,"奇穴",talents,()->{talents=true;page=0;rebuildWidgets();}));
        addRenderableWidget(button(806,26,78,25,"技能工坊",false,()->minecraft.setScreen(new SkillEditorScreen())));addRenderableWidget(button(892,26,78,25,"返回江湖",false,this::onClose));
        var input=edit(font,32,85,235,26,"搜索武学");input.setValue(search);input.setHint(net.minecraft.network.chat.Component.literal("搜索招式 / 描述"));input.setResponder(v->{search=v;page=0;});addRenderableWidget(input);
        addRenderableWidget(button(280,85,185,26,"分类 · "+category,false,()->minecraft.setScreen(new WorkshopCategoryScreen(this,java.util.stream.Stream.concat(java.util.stream.Stream.of("全部"),RpgClient.LIBRARY.values().stream().map(s->s.category).distinct()).toList(),category,v->{category=v;page=0;}))));
        addRenderableWidget(button(542,85,57,26,"上一页",false,()->page=Math.max(0,page-1)));addRenderableWidget(button(609,85,57,26,"下一页",false,()->page=Math.min(Math.max(0,(rows().size()-1)/pageSize()),page+1)));
        if(talents){for(int i=1;i<=5;i++){int number=i;plans.add(addRenderableWidget(button(34+(i-1)*97,389,89,23,"方案 "+i,RpgClient.state.has("talentPlan")&&RpgClient.state.get("talentPlan").getAsInt()==i,()->{if(RpgClient.connected())RpgNetwork.CHANNEL.sendToServer(new RpgNetwork.TalentPlan(number,false));})));addRenderableWidget(button(34+(i-1)*97,417,89,14,"保存到方案 "+i,false,()->{if(RpgClient.connected())RpgNetwork.CHANNEL.sendToServer(new RpgNetwork.TalentPlan(number,true));}));}
            addRenderableWidget(button(534,389,131,23,"保存到当前方案",false,()->{if(RpgClient.connected())RpgNetwork.CHANNEL.sendToServer(new RpgNetwork.TalentPlan(RpgClient.state.has("talentPlan")?RpgClient.state.get("talentPlan").getAsInt():1,true));}));}
        learn=addRenderableWidget(button(713,339,122,26,"学习招式",true,()->{if(selected!=null&&RpgClient.connected())RpgNetwork.CHANNEL.sendToServer(new RpgNetwork.Learn(selected.id,false));}));
        equip=addRenderableWidget(button(847,339,114,26,"装备到栏位",false,()->equip(selectedSlot,selected==null?"":selected.id)));
        talent=addRenderableWidget(button(713,374,248,26,"激活此奇穴",true,()->{if(selected!=null&&RpgClient.connected())RpgNetwork.CHANNEL.sendToServer(new RpgNetwork.Learn(selected.id,true));}));
        quickCast=addRenderableWidget(button(713,402,248,24,"快捷施法",false,()->{
            if(selected!=null&&selected.targetMode==SkillDefinition.TargetMode.GROUND&&PlayerCastSettings.setQuickGroundCast(selected.id,!PlayerCastSettings.quickGroundCast(selected.id)))updateActions();
        }));
        quickCast.setTooltip(net.minecraft.client.gui.components.Tooltip.create(net.minecraft.network.chat.Component.literal("仅设置当前招式，自动保存。开启：目标脚下 / 鼠标落点；关闭：指示器 + 左键确认")));
        addRenderableWidget(button(825,468,135,24,"清空选中栏位",false,()->equip(selectedSlot,"")));updateActions();
    }
    @Override public void tick(){super.tick();updateActions();}
    private void updateActions(){int current=RpgClient.state.has("talentPlan")?RpgClient.state.get("talentPlan").getAsInt():1;for(int i=0;i<plans.size();i++)plans.get(i).setMessage(net.minecraft.network.chat.Component.literal("方案 "+(i+1)+(current==i+1?" ✓":"")));if(learn==null)return;int r=selected==null?0:rank(selected);learn.setMessage(net.minecraft.network.chat.Component.literal(r==0?"学习招式":selected!=null&&r>=selected.growth.maxRank?"已满重":"升至 "+(r+1)+" 重"));learn.active=selected!=null&&r<selected.growth.maxRank&&failure(selected,"learnFailure").isEmpty()&&RpgClient.connected();equip.active=selected!=null&&r>0&&active(selected)&&failure(selected,"castFailure").isEmpty();talent.visible=selected!=null&&!selected.growth.talentGroup.isEmpty();talent.active=talent.visible&&r>0&&!active(selected);if(talent.visible)talent.setMessage(net.minecraft.network.chat.Component.literal(active(selected)?"当前奇穴已激活":"激活此奇穴 · 同层只能选择一个"));
        quickCast.visible=selected!=null&&selected.targetMode==SkillDefinition.TargetMode.GROUND;quickCast.active=quickCast.visible;
        if(quickCast.visible)quickCast.setMessage(net.minecraft.network.chat.Component.literal("快捷施法 · "+(PlayerCastSettings.quickGroundCast(selected.id)?"开":"关")+" · 当前招式"));
    }
    private void equip(int slot,String id){if(RpgClient.connected())RpgNetwork.CHANNEL.sendToServer(new RpgNetwork.Equip(slot,id));}
    @Override protected void canvas(GuiGraphics g,int mx,int my,float dt){title(g,"武 学",30,27);divider(g,24,63,952);panel(g,24,76,657,354);panel(g,697,76,279,354);panel(g,24,444,952,112);
        var list=rows();int start=Math.min(page*pageSize(),Math.max(0,list.size()-1));for(int row=0;row<pageSize()&&start+row<list.size();row++){var item=list.get(start+row);int y=132+row*57;g.fillGradient(32,y-6,672,y+47,0x501B2834,0x20071018);text(g,font.plainSubstrByWidth(item.name,104),38,y+13,GOLD);g.fill(138,y,139,y+36,LINE);
            for(int col=0;col<item.skills.size();col++){var s=item.skills.get(col);int x=150+col*57;boolean chosen=selected!=null&&selected.id.equals(s.id);SkillIcons.draw(g,s,x,y,37);int r=rank(s);if(r<1)g.fill(x,y,x+37,y+37,0xB2070C14);if(talents){ring(g,x+18,y+18,22,22,0,active(s)?JADE:BRONZE);}else if(chosen)frame(g,x-2,y-2,41,41,GOLD);
                for(int n=0;n<s.growth.maxRank;n++)g.fill(x-5,y+35-n*3,x-2,y+37-n*3,n<r?JADE:0xFF39414A);text(g,r>0?r+"重":s.growth.minimumLevel+"级",x,y+40,r>0?MUTED:RED);
                if(mx>=x&&mx<x+40&&my>=y&&my<y+43&&dragId.isEmpty()){g.pose().pushPose();g.pose().translate(0,0,400);g.renderTooltip(font,net.minecraft.network.chat.Component.literal(s.name+" · "+(r>0?r+"重":"未学会")),mx,my);g.pose().popPose();}
            }
        }
        if(list.isEmpty())text(g,talents?(RpgClient.LIBRARY.values().stream().anyMatch(s->!s.growth.talentGroup.isEmpty())?"没有符合搜索条件的奇穴。":"服务器尚未配置奇穴，创作者可在成长页设置奇穴组。"):"没有符合搜索条件的招式。",45,179,MUTED);
        text(g,"第 "+(page+1)+" / "+Math.max(1,(list.size()+pageSize()-1)/pageSize())+" 页",474,95,MUTED);
        if(selected!=null){int r=rank(selected);var state=learning(selected);SkillIcons.draw(g,selected,713,94,47);title(g,font.plainSubstrByWidth(selected.name,148),775,103);text(g,selected.category+" · "+(r>0?r+" / "+selected.growth.maxRank+" 重":"尚未学会"),775,128,r>0?JADE:RED);divider(g,713,157,248);
            int y=172;for(var line:font.split(net.minecraft.network.chat.Component.literal(selected.description),242)){g.drawString(font,line,713,y,TEXT,false);y+=13;if(y>225)break;}
            var effective=SkillGrowth.atRank(selected,Math.max(1,r));text(g,"运功 "+effective.castTicks/20d+"s  调息 "+effective.cooldownTicks/20d+"s · "+effective.range+"格",713,235,JADE);
            text(g,r>=selected.growth.maxRank?"已学会 · 最高 "+r+" 重":"下重等级 "+selected.growth.levelFor(Math.max(1,r+1))+" · 修为 "+selected.growth.costFor(Math.max(1,r+1)),713,258,MUTED);
            if(r>0&&r<selected.growth.maxRank){int mastery=state.has("mastery")?state.get("mastery").getAsInt():0;int needed=selected.growth.masteryFor(r+1);text(g,"熟练度 "+mastery+" / "+needed,713,280,GOLD);meter(g,713,295,242,4,needed==0?1:mastery/(double)needed,JADE);}
            String blocked=failure(selected,"learnFailure");if(r>=selected.growth.maxRank)blocked=failure(selected,"castFailure");text(g,font.plainSubstrByWidth(blocked.isEmpty()?"已满足条件":blocked,244),713,318,blocked.isEmpty()?MUTED:RED);
            if(quickCast.visible&&!talent.visible){text(g,PlayerCastSettings.quickGroundCast(selected.id)?"目标脚下 / 鼠标落点 · 直接释放":"显示指示器 · 左键确认，右键取消",713,377,MUTED);}
            else if(!quickCast.visible&&!talent.visible)text(g,"地面范围招式可设置快捷施法",713,410,MUTED);
        }
        text(g,"主快捷栏",38,460,GOLD);text(g,"副快捷栏",38,506,GOLD);for(int slot=0;slot<16;slot++){int x=131+slot%8*72,y=452+slot/8*46;var skill=RpgClient.slot(slot);if(skill!=null)SkillIcons.draw(g,skill,x,y,36);else{g.fill(x,y,x+36,y+36,SHADOW);frame(g,x,y,36,36,BRONZE);}if(slot==selectedSlot)frame(g,x-2,y-2,40,40,GOLD);text(g,RpgHud.binding(slot),x+40,y+4,MUTED);if(skill!=null)text(g,font.plainSubstrByWidth(skill.name,33),x,y+37,TEXT);}
        text(g,"修为 "+(RpgClient.state.has("cultivation")?RpgClient.state.get("cultivation").getAsLong():0),821,505,GOLD);text(g,"P 返回 · 拖动已学会的招式配栏 · 右键栏位清空",30,574,MUTED);
        if(!dragId.isEmpty()){var s=RpgClient.LIBRARY.get(dragId);if(s!=null){g.pose().pushPose();g.pose().translate(0,0,450);SkillIcons.draw(g,s,mx-18,my-18,36);g.pose().popPose();}}
    }
    private int slot(double x,double y){if(x<131||x>=131+8*72||y<452||y>=534)return -1;int row=(int)((y-452)/46),col=(int)((x-131)/72);return x<131+col*72+36&&y<452+row*46+36?row*8+col:-1;}
    @Override public boolean mouseClicked(double x,double y,int button){double mx=vx(x),my=vy(y);int slot=slot(mx,my);if(slot>=0){selectedSlot=slot;var skill=RpgClient.slot(slot);if(button==1){equip(slot,"");return true;}if(skill!=null){selected=skill;dragId=skill.id;dragSlot=slot;}updateActions();return true;}
        if(button==0&&mx>=150&&mx<663&&my>=132&&my<417){int col=(int)((mx-150)/57),row=(int)((my-132)/57),index=page*pageSize()+row;var list=rows();if(row<pageSize()&&index<list.size()&&col<list.get(index).skills.size()&&mx<150+col*57+37&&my<132+row*57+49){selected=list.get(index).skills.get(col);if(rank(selected)>0&&active(selected)){dragId=selected.id;dragSlot=-1;}updateActions();return true;}}
        return super.mouseClicked(x,y,button);}
    @Override public boolean mouseReleased(double x,double y,int button){if(!dragId.isEmpty()){int destination=slot(vx(x),vy(y));if(destination>=0){if(dragSlot>=0){if(dragSlot!=destination&&RpgClient.connected())RpgNetwork.CHANNEL.sendToServer(new RpgNetwork.Swap(dragSlot,destination));}else equip(destination,dragId);selectedSlot=destination;}dragId="";dragSlot=-1;updateActions();return true;}return super.mouseReleased(x,y,button);}
    @Override public boolean mouseScrolled(double x,double y,double amount){if(vx(x)<681)page=Math.max(0,Math.min(Math.max(0,(rows().size()-1)/pageSize()),page+(amount<0?1:-1)));return true;}
    @Override public boolean keyPressed(int key,int scan,int mods){if(key==GLFW.GLFW_KEY_P&&!(getFocused() instanceof net.minecraft.client.gui.components.EditBox)){onClose();return true;}return super.keyPressed(key,scan,mods);}
}
